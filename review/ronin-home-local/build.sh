#!/usr/bin/env bash
# Ronin Home: tests, build, test copy and release, on a Mac or on Linux.
#   ./build.sh           all tests, then build/Ronin-Home-<version>-unsigned.apk
#   ./build.sh test      only the tests
#   ./build.sh try       a test copy under its own name; it installs next to the real app
#   ./build.sh release   tests, build, owner's signature, then downloads/, checksum and receipt
# release needs RONIN_HOME_KEY (the keystore file) and RONIN_HOME_PASSWORD or RONIN_HOME_PASSWORD_FILE.
# On a Mac, double-click "Release Ronin Home.command" instead: it asks with windows and buttons.
set -euo pipefail
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS || true
MODE=${1:-build}; case "$MODE" in build|test|try|release) ;; *) sed -n '2,8p' "$0"; exit 2;; esac
stop() { echo "$*" >&2; exit 1; }

SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}; TOOLS=$SDK/build-tools/35.0.0; JAR=$SDK/platforms/android-35/android.jar
[ -f "$JAR" ] && [ -x "$TOOLS/aapt2" ] || stop "Needs the Android SDK with platform 35 and build-tools 35.0.0 (looked in $SDK; set ANDROID_HOME)."
JDK=${JAVA_HOME:-}
[ -n "$JDK" ] || JDK=$(/usr/libexec/java_home -v 17+ 2>/dev/null || true)
[ -n "$JDK" ] || JDK=$(dirname "$(dirname "$(readlink -f "$(command -v javac || echo /none/bin/javac)" 2>/dev/null || true)")")
[ -x "$JDK/bin/javac" ] || JDK="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
[ -x "$JDK/bin/javac" ] || stop "Needs a Java development kit, 17 or newer (set JAVA_HOME)."
export JAVA_HOME=$JDK

sha() { if command -v sha256sum >/dev/null; then sha256sum "$1"; else shasum -a 256 "$1"; fi | cut -d' ' -f1; }
fact() { sed -n "s/.*android:$1=\"\([^\"]*\)\".*/\1/p" AndroidManifest.xml | head -1; }
VERSION=$(fact versionName); CODE=$(fact versionCode); NAME=Ronin-Home-$VERSION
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

compile AndroidManifest.xml "$OUT/work/app"; tests "$OUT/work/app/classes"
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
PINNED=$(tr -d ' \n' < build-review/ronin-home.cert-sha256); SHOP=../../downloads
[ -s "${RONIN_HOME_KEY:-}" ] || stop "Set RONIN_HOME_KEY to the keystore Ronin Home is signed with."
if [ -n "${RONIN_HOME_PASSWORD_FILE:-}" ]; then pass=file:$RONIN_HOME_PASSWORD_FILE
elif [ -n "${RONIN_HOME_PASSWORD:-}" ]; then export RONIN_HOME_PASSWORD; pass=env:RONIN_HOME_PASSWORD
else stop "Set RONIN_HOME_PASSWORD or RONIN_HOME_PASSWORD_FILE."; fi
online=$("$TOOLS/aapt2" dump badging "$SHOP/Ronin-Home.apk" | sed -n "s/^package:.* versionCode='\([0-9]*\)'.*/\1/p")
[ "$CODE" -gt "$online" ] || stop "Version code $CODE is not newer than the $online in downloads."
"$TOOLS/apksigner" sign --ks "$RONIN_HOME_KEY" ${RONIN_HOME_ALIAS:+--ks-key-alias "$RONIN_HOME_ALIAS"} --ks-pass "$pass" --min-sdk-version 31 --out "$OUT/$NAME.apk" "$OUT/work/app/aligned.apk" || stop "The key did not open. Nothing was changed."
signer=$("$TOOLS/apksigner" verify --min-sdk-version 31 --print-certs "$OUT/$NAME.apk" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p')
[ "$signer" = "$PINNED" ] || { rm -f "$OUT/$NAME.apk"; stop "That is a different key: phones with Ronin Home would refuse the update. Nothing was changed."; }
cp "$OUT/$NAME.apk" "$SHOP/Ronin-Home.apk"; hash=$(sha "$SHOP/Ronin-Home.apk"); echo "$hash  Ronin-Home.apk" > "$SHOP/Ronin-Home.apk.sha256"
short=${VERSION%-local}
cat > "build-review/TEST-RECEIPT-$short.txt" <<R
Ronin Home $short, version code $CODE
Source commit: $(git rev-parse HEAD 2>/dev/null || echo unknown)$(git diff --quiet HEAD -- . ':!build-review' 2>/dev/null || echo ' with uncommitted changes')
APK SHA-256: $hash
classes.dex SHA-256: $(sha "$OUT/work/app/dex/classes.dex")
Certificate SHA-256: $signer
Built and signed: $(date -u '+%Y-%m-%d %H:%M UTC'), Android SDK platform 35, build-tools 35.0.0, $("$JDK/bin/javac" -version 2>&1)
Local checks: $CHECKS of $CHECKS passed. APK signature scheme v3 verified.
R
for page in ../../README.md "$SHOP/README.md"; do # the one block on each page that names the version on offer
  awk -v v="$short" -v c="$CODE" '/<!-- on offer -->/{on=1} on{gsub(/Ronin Home [0-9]+\.[0-9]+/,"Ronin Home " v); gsub(/[Vv]ersion code [0-9]+/,"version code " c); gsub(/version name [0-9.]+-local/,"version name " v "-local"); gsub(/TEST-RECEIPT-[0-9.]+\.txt/,"TEST-RECEIPT-" v ".txt")} /<!-- end -->/{on=0} {print}' "$page" > "$OUT/work/page" && cat "$OUT/work/page" > "$page"
done
echo "downloads/Ronin-Home.apk is now $short (version code $CODE), signed with the owner's key. SHA-256 $hash"
echo "Nothing is online yet: that happens when this change is merged on GitHub."
