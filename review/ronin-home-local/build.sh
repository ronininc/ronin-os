#!/usr/bin/env bash
# Ronin Home: tests, build, test copy and release, on a Mac or on Linux.
#   ./build.sh           all tests, then build/Ronin-Home-<version>-unsigned.apk
#   ./build.sh test      only the tests
#   ./build.sh screens   the screens on a pretend phone (more in screens/run.sh)
#   ./build.sh try       a test copy under its own name; it installs next to the real app
#   ./build.sh release   tests, build, owner's signature, then downloads/, checksum, receipt and the public pages
#   ./build.sh rehearse  the whole release in a copy with a key made for the moment: proves that the real one will work
# release needs RONIN_HOME_KEY (the keystore file) and RONIN_HOME_PASSWORD or RONIN_HOME_PASSWORD_FILE; "fits" says whether that key is the right one.
# On a Mac, double-click "Release Ronin Home.command" instead: it asks with windows and buttons.
set -euo pipefail
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS || true
MODE=${1:-build}; case "$MODE" in build|test|screens|try|release|rehearse|fits) ;; *) sed -n '2,10p' "$0"; exit 2;; esac
stop() { echo "$*" >&2; exit 1; }

SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}; for d in "$HOME/Library/Android/sdk" /opt/homebrew/share/android-commandlinetools /usr/local/share/android-commandlinetools "$HOME/Android/Sdk"; do [ -n "$SDK" ] || [ ! -d "$d/platforms/android-35" ] || SDK=$d; done
TOOLS=$SDK/build-tools/35.0.0; JAR=$SDK/platforms/android-35/android.jar
[ -f "$JAR" ] && [ -x "$TOOLS/aapt2" ] || stop "Needs the Android SDK with platform 35 and build-tools 35.0.0 (looked in ${SDK:-the usual places}; set ANDROID_HOME)."
# A Mac without Java still has a /usr/bin/javac that only complains: take the first one that answers.
JDK=; for d in "${JAVA_HOME:-}" "$(/usr/libexec/java_home -v 17+ 2>/dev/null || true)" "$(dirname "$(dirname "$(readlink -f "$(command -v javac || echo /none/bin/javac)" 2>/dev/null || echo /none/bin/javac)")")" \
  "/Applications/Android Studio.app/Contents/jbr/Contents/Home" /opt/homebrew/opt/openjdk*/libexec/openjdk.jdk/Contents/Home /usr/local/opt/openjdk*/libexec/openjdk.jdk/Contents/Home; do
  [ -n "$d" ] || continue; n=$("$d/bin/javac" -version 2>&1 | sed -n 's/^javac \([0-9]*\).*/\1/p' || true); [ "${n:-0}" -lt 17 ] || { JDK=$d; break; }
done
[ -n "$JDK" ] || stop "Needs a Java development kit, 17 or newer (set JAVA_HOME)."
export JAVA_HOME=$JDK

sha() { if command -v sha256sum >/dev/null; then sha256sum "$1"; else shasum -a 256 "$1"; fi | cut -d' ' -f1; }
fact() { sed -n "s/.*android:$1=\"\([^\"]*\)\".*/\1/p" AndroidManifest.xml | head -1; }
VERSION=$(fact versionName); CODE=$(fact versionCode); NAME=Ronin-Home-$VERSION
PINNED=$(tr -d ' \n' < build-review/ronin-home.cert-sha256)
password() { # where the password comes from, in the words of the tool that asks
  if [ -n "${RONIN_HOME_PASSWORD_FILE:-}" ]; then echo "file${1}$RONIN_HOME_PASSWORD_FILE"
  elif [ -n "${RONIN_HOME_PASSWORD:-}" ]; then echo "env${1}RONIN_HOME_PASSWORD"
  else stop "Set RONIN_HOME_PASSWORD or RONIN_HOME_PASSWORD_FILE."; fi
}
if [ "$MODE" = fits ]; then # prints the name of the right key in that file; a wrong key, a wrong password or another file ends with an error
  p=$(password " "); name=$(LC_ALL=C "$JDK/bin/keytool" -J-Duser.language=en -list -v -keystore "${RONIN_HOME_KEY:-/none}" "-storepass:${p%% *}" "${p#* }" 2>/dev/null < /dev/null |
    awk -v want="$PINNED" '/^Alias name: / { name = substr($0, 13) } /SHA256: / { gsub(/.*SHA256: |:|[ \r]/, ""); if (tolower($0) == want) { print name; exit } }')
  [ -n "$name" ] || stop "Not the key Ronin Home was signed with before, or not its password."; echo "$name"; exit 0
fi
SHORT=${VERSION%-local}; SHOP=../../downloads; PAGES=(../../README.md "$SHOP/README.md"); TEXTS=release-pages/$SHORT

if [ "$MODE" = rehearse ]; then
  if grep -q "ersion code $CODE\([^0-9]\|$\)" "$SHOP/README.md"; then echo "$SHORT is already the one on offer: nothing to rehearse."; exit 0; fi
  copy=$(mktemp -d "${TMPDIR:-/tmp}/ronin-home-rehearsal.XXXXXX"); trap 'rm -rf "${copy:?}"' EXIT; own=$copy/review/ronin-home-local
  (cd ../.. && tar -cf - --exclude='./review/ronin-home-local/build' ./README.md ./downloads ./docs ./review/ronin-home-local) | tar -xf - -C "$copy"
  before=$(sed -n 's/^#.*Ronin Home \([0-9.]*\).*/\1/p' README.md ../../README.md | tail -1)
  "$JDK/bin/keytool" -genkeypair -keystore "$copy/key" -storepass rehearsal -keypass rehearsal -alias owner -keyalg RSA -keysize 2048 -validity 2 -dname "CN=Rehearsal" > /dev/null 2>&1
  "$JDK/bin/keytool" -exportcert -keystore "$copy/key" -storepass rehearsal -alias owner -file "$copy/cert" > /dev/null 2>&1; sha "$copy/cert" > "$own/build-review/ronin-home.cert-sha256"
  unset RONIN_HOME_PASSWORD_FILE RONIN_HOME_ALIAS; RONIN_HOME_KEY=$copy/key RONIN_HOME_PASSWORD=rehearsal "$own/build.sh" release || stop "The release would not work."
  for page in "$copy/README.md" "$copy/downloads/README.md"; do
    if grep -n "Ronin Home $before\|ronin-home-$before\|-$before\.\|@[a-z]*@" "$page"; then stop "$(basename "$(dirname "$page")")/README.md would still speak of $before."; fi
  done
  grep -q "^## $SHORT\$" "$own/README.md" || stop "The notes of $SHORT would still say it is not signed."
  echo "The release of $SHORT works: signed, checked, and both pages speak of $SHORT. That was a copy with a key made for the moment; nothing here has changed."; exit 0
fi
# The pages people read must not go on describing the version before: their new texts and pictures have to be there first.
if [ "$MODE" = release ]; then
  for part in $(sed -n 's/.*<!-- page \([a-z-]*\) -->.*/\1/p' "${PAGES[@]}"); do [ -s "$TEXTS/$part.md" ] || stop "$TEXTS/$part.md is missing: the pages would go on describing the version before. Nothing was changed."; done
  for picture in $(sed -n 's/.*<img src="\([^"]*\)".*/\1/p' "$TEXTS/in-action.md") $(sed -n 's/.*<img src="[^"]*".*<img src="\([^"]*\)".*/\1/p' "$TEXTS/in-action.md"); do [ -s "../../$picture" ] || stop "$picture is missing. Nothing was changed."; done
  [ -s "build-review/WALK-$SHORT.md" ] || stop "build-review/WALK-$SHORT.md is missing. Nothing was changed."
fi
OUT=$PWD/build; rm -rf "$OUT/work"; mkdir -p "$OUT/work"

# compile <manifest> <folder> [more aapt2 options]: resources, classes and an aligned, unsigned APK. The same source gives the same bytes.
# Java 11 is what Android 12 carries: a newer Java call would compile and then crash there.
compile() {
  local manifest=$1 to=$2; shift 2; mkdir -p "$to/gen" "$to/classes" "$to/dex"
  "$TOOLS/aapt2" compile --dir res -o "$to/res.zip"
  "$TOOLS/aapt2" link -I "$JAR" --manifest "$manifest" -A assets --java "$to/gen" -o "$to/app.apk" "$@" "$to/res.zip"
  find src "$to/gen" -name '*.java' | LC_ALL=C sort > "$to/sources"
  "$JDK/bin/javac" -nowarn -Xlint:-options --release 11 -classpath "$JAR" -d "$to/classes" @"$to/sources" 2> "$to/javac.log" || { cat "$to/javac.log" >&2; exit 1; }
  (cd "$to/classes" && find . -name '*.class' | LC_ALL=C sort > ../list && "$TOOLS/d8" --release --lib "$JAR" --min-api 31 --output ../dex @../list)
  touch -t 198001010000 "$to/dex/classes.dex"; (cd "$to/dex" && TZ=UTC zip -q -X ../app.apk classes.dex)
  "$TOOLS/zipalign" -f -P 16 4 "$to/app.apk" "$to/aligned.apk"
}
tests() {
  local classes=$1 to=$OUT/work/tests total=0 n line; mkdir -p "$to"
  "$JDK/bin/javac" -nowarn -Xlint:-options --release 11 -classpath "$classes:$JAR" -d "$to" $(find tests -name '*.java' | LC_ALL=C sort)
  for t in $(cd tests && find . -name '*Test.java' | LC_ALL=C sort | sed 's#^\./##; s#\.java$##; s#/#.#g'); do
    line=$("$JDK/bin/java" -ea -cp "$to:$classes:$JAR" "$t") || stop "FAILED: $t"
    n=$(echo "$line" | sed -n 's#.*[^0-9]*\([0-9][0-9]*\)/\1 .*#\1#p' | tail -1); [ -n "$n" ] || stop "$t did not say how many checks passed: $line"
    total=$((total+n)); echo "  $line"
  done
  CHECKS=$total; echo "All $total checks passed."
}

compile AndroidManifest.xml "$OUT/work/app"
[ "$MODE" != screens ] || { shift; exec screens/run.sh "$OUT/work/app" "$JAR" "$@"; }
tests "$OUT/work/app/classes"
[ "$MODE" = test ] && exit 0
if [ "$MODE" = build ]; then
  cp "$OUT/work/app/aligned.apk" "$OUT/$NAME-unsigned.apk"; echo "build/$NAME-unsigned.apk  $(sha "$OUT/$NAME-unsigned.apk")"; exit 0
fi

if [ "$MODE" = try ]; then
  own=org.ronininc.home.test; sed -e "s/android:authorities=\"org.ronininc.home/android:authorities=\"$own/; s/android:taskAffinity=\"org.ronininc.home/android:taskAffinity=\"$own/; s/android:label=\"Ronin Home\"/android:label=\"Ronin Home (test)\"/; s/android:label=\"Ronin Settings\"/android:label=\"Ronin Settings (test)\"/; s/android:label=\"Ronin Keyboard\"/android:label=\"Ronin Keyboard (test)\"/" AndroidManifest.xml > "$OUT/work/AndroidManifest.xml"
  compile "$OUT/work/AndroidManifest.xml" "$OUT/work/try" --rename-manifest-package "$own"
  key=$OUT/test-copy.keystore; [ -f "$key" ] || "$JDK/bin/keytool" -genkeypair -keystore "$key" -storepass android -keypass android -alias test -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Ronin Home test copy" >/dev/null 2>&1
  "$TOOLS/apksigner" sign --ks "$key" --ks-pass pass:android --min-sdk-version 31 --out "$OUT/$NAME-test-copy.apk" "$OUT/work/try/aligned.apk"
  "$TOOLS/apksigner" verify --min-sdk-version 31 "$OUT/$NAME-test-copy.apk"; echo "build/$NAME-test-copy.apk  $(sha "$OUT/$NAME-test-copy.apk")"; exit 0
fi

# release: only the owner's key, and only upwards.
[ -s "${RONIN_HOME_KEY:-}" ] || stop "Set RONIN_HOME_KEY to the keystore Ronin Home is signed with."
pass=$(password ":")
online=$("$TOOLS/aapt2" dump badging "$SHOP/Ronin-Home.apk" | sed -n "s/^package:.* versionCode='\([0-9]*\)'.*/\1/p")
[ "$CODE" -gt "$online" ] || stop "Version code $CODE is not newer than the $online in downloads."
"$TOOLS/apksigner" sign --ks "$RONIN_HOME_KEY" ${RONIN_HOME_ALIAS:+--ks-key-alias "$RONIN_HOME_ALIAS"} --ks-pass "$pass" --min-sdk-version 31 --out "$OUT/$NAME.apk" "$OUT/work/app/aligned.apk" || stop "The key did not open. Nothing was changed."
signer=$("$TOOLS/apksigner" verify --min-sdk-version 31 --print-certs "$OUT/$NAME.apk" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p')
[ "$signer" = "$PINNED" ] || { rm -f "$OUT/$NAME.apk"; stop "That is a different key: phones with Ronin Home would refuse the update. Nothing was changed."; }
cp "$OUT/$NAME.apk" "$SHOP/Ronin-Home.apk"; hash=$(sha "$SHOP/Ronin-Home.apk"); echo "$hash  Ronin-Home.apk" > "$SHOP/Ronin-Home.apk.sha256"
cat > "build-review/TEST-RECEIPT-$SHORT.txt" <<R
Ronin Home $SHORT, version code $CODE
Source commit: $(git rev-parse HEAD 2>/dev/null || echo unknown)$(git diff --quiet HEAD -- . ':!build-review' 2>/dev/null || echo ' with uncommitted changes')
APK SHA-256: $hash
classes.dex SHA-256: $(sha "$OUT/work/app/dex/classes.dex")
Certificate SHA-256: $signer
Built and signed: $(date -u '+%Y-%m-%d %H:%M UTC'), Android SDK platform 35, build-tools 35.0.0, $("$JDK/bin/javac" -version 2>&1)
Local checks: $CHECKS of $CHECKS passed. APK signature scheme v3 verified.
R
# On both pages: the block that names the version on offer, and the parts that tell of its pictures and checks.
for page in "${PAGES[@]}"; do
  awk -v v="$SHORT" -v c="$CODE" -v n="$CHECKS" -v texts="$TEXTS" '
    /<!-- page [a-z-]+ -->/ { print; match($0, /page [a-z-]+/); f = texts "/" substr($0, RSTART+5, RLENGTH-5) ".md"
      while ((getline line < f) > 0) { gsub(/@version@/, v, line); gsub(/@checks@/, n, line); print line } close(f); skip = 1; next }
    /<!-- on offer -->/ { on = 1 }
    on { gsub(/Ronin Home [0-9]+\.[0-9]+/, "Ronin Home " v); gsub(/[Vv]ersion code [0-9]+/, "version code " c); gsub(/version name [0-9.]+-local/, "version name " v "-local") }
    /<!-- end -->/ { on = 0; skip = 0 }
    !skip { print }' "$page" > "$OUT/work/page" && cat "$OUT/work/page" > "$page"
done
sed "s/^## $SHORT (.*/## $SHORT/" README.md > "$OUT/work/page" && cat "$OUT/work/page" > README.md
echo "downloads/Ronin-Home.apk is now $SHORT (version code $CODE), signed with the owner's key. SHA-256 $hash"
echo "Nothing is online yet: that happens when this change is merged on GitHub."
