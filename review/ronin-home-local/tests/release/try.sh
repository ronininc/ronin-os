#!/usr/bin/env bash
# Presses every button of "Release Ronin Home.command" against a stand-in for GitHub, with keys made for the moment. Nothing leaves this computer.
# On a Mac and on Linux; it needs what build.sh needs, and git. The windows are stand-ins that note what they said and press what the case tells them.
set -uo pipefail
cd "$(dirname "$0")/../.."; HOME_SOURCE=$PWD; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
export ANDROID_HOME=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}; [ -d "$ANDROID_HOME/platforms/android-35" ] || { echo "Set ANDROID_HOME to an Android SDK with platform 35."; exit 1; }
T=$(mktemp -d "${TMPDIR:-/tmp}/ronin-home-release-test.XXXXXX"); T=$(cd "$T" && pwd -P); trap 'rm -rf "${T:?}"' EXIT
good=0; bad=0; is() { if eval "$2"; then good=$((good+1)); else bad=$((bad+1)); echo "    WRONG: $1"; sed 's/^/      | /' "$T/said" 2>/dev/null | head -20; fi; }
keytool=$(command -v keytool || echo "${JAVA_HOME:-}/bin/keytool"); sha() { if command -v sha256sum > /dev/null; then sha256sum "$1"; else shasum -a 256 "$1"; fi | cut -d' ' -f1; }
key() { "$keytool" -genkeypair -keystore "$1" -storepass "$2" -keypass "$2" -alias "$3" -keyalg RSA -keysize 2048 -validity 2 -dname "CN=$3" > /dev/null 2>&1; }
g() { git -c user.name=test -c user.email=test@example.org -c init.defaultBranch=main -c commit.gpgsign=false "$@"; }

# The stand-ins: windows, the browser, and the Mac's search for files.
mkdir -p "$T/bin"; cat > "$T/bin/osascript" <<'S'
#!/usr/bin/env bash
cat > /dev/null; shift; what=$1; shift; echo "$what: $*" >> "$T/said"; [ "$what" != say ] || exit 0
n=$(( $(cat "$T/pressed" 2>/dev/null || echo 0) + 1 )); echo $n > "$T/pressed"; a=$(sed -n "${n}p" "$T/presses"); [ -n "$a" ] && [ "$a" != "Not now" ] || exit 1
[ "$what" = ask ] || echo "$a"
S
printf '#!/usr/bin/env bash\necho "open $*" >> "$T/said"\n' > "$T/bin/open"; printf '#!/usr/bin/env bash\n[ ! -d "$HOME/Elsewhere" ] || find "$HOME/Elsewhere" -type f\n' > "$T/bin/mdfind"; chmod +x "$T"/bin/*; export T
key "$T/right" secret-1 owner; key "$T/wrong" secret-2 somebody; "$keytool" -exportcert -keystore "$T/right" -storepass secret-1 -alias owner -file "$T/cert" > /dev/null 2>&1

# GitHub's stand-in: this source as it lies here, one quick test, the pinned certificate of the key made above.
W=$T/work/review/ronin-home-local; mkdir -p "$W"; (cd ../.. && tar -cf - --exclude='./review/ronin-home-local/build' ./README.md ./downloads ./docs ./review/ronin-home-local) | tar -xf - -C "$T/work"
sha "$T/cert" > "$W/build-review/ronin-home.cert-sha256"; find "$W/tests" -name '*Test.java' ! -name 'GridFitTest.java' -exec rm -f {} +
SHORT=$(sed -n 's/.*android:versionName="\([^"]*\)-local".*/\1/p' "$W/AndroidManifest.xml" | head -1); touch "$W/build-review/WALK-$SHORT.md"; [ -s "$W/build-review/WALK-$SHORT.md" ] || echo walked > "$W/build-review/WALK-$SHORT.md"
grep -o 'src="[^"]*"' "$W/release-pages/$SHORT/in-action.md" | sed 's/src="//; s/"$//' | while read -r p; do mkdir -p "$T/work/$(dirname "$p")"; [ -s "$T/work/$p" ] || echo picture > "$T/work/$p"; done
(cd "$T/work" && g init -q . && g add -A . && g commit -q -m source) || exit 1
export GIT_CONFIG_COUNT=1 GIT_CONFIG_KEY_0="url.$T/github.git.insteadOf" GIT_CONFIG_VALUE_0=https://github.com/ronininc/ronin-os.git GIT_CONFIG_GLOBAL=/dev/null
fresh() { # a new GitHub, a new home folder, a new folder with the double-click file
  rm -rf "${T:?}/github.git" "${T:?}/home" "${T:?}/folder"; g clone -q --bare "$T/work" "$T/github.git"; mkdir -p "$T/home/Library/Application Support/Ronin/keys" "$T/folder"; KEYS="$T/home/Library/Application Support/Ronin/keys"
  sed "s#/usr/bin/osascript#$T/bin/osascript#" "$HOME_SOURCE/Release Ronin Home.command" > "$T/folder/Release Ronin Home.command"
}
press() { rm -f "$T/said" "$T/pressed"; printf '%s\n' "$@" > "$T/presses"; (cd / && HOME="$T/home" PATH="$T/bin:$PATH" bash "$T/folder/Release Ronin Home.command" > "$T/out" 2>&1); code=$?; }
said() { grep -q -- "$1" "$T/said" 2>/dev/null; }; branches() { git -C "$T/github.git" branch --format='%(refname:short)' | grep -vx main; }

echo "Everything is there: two presses, and it is on GitHub"; fresh; cp "$T/right" "$KEYS/home.p12"; echo secret-1 > "$KEYS/store-password"; press "Sign it" "Put it online"; B=release/ronin-home-$SHORT
is "ends well" '[ $code = 0 ]'; is "no key and no password is asked for" '! said "^list" && ! said "^secret" && ! said "^file"'; is "the branch is there" '[ "$(branches)" = "$B" ]'
git -C "$T/github.git" diff --name-only main "$B" | sort > "$T/changed"
is "only the release's files are in it" '[ "$(cat "$T/changed")" = "$(printf "%s\n" README.md downloads/README.md downloads/Ronin-Home.apk downloads/Ronin-Home.apk.sha256 review/ronin-home-local/README.md "review/ronin-home-local/build-review/TEST-RECEIPT-$SHORT.txt" | sort)" ]'
is "the checksum is the file's" '[ "$(git -C "$T/github.git" show "$B:downloads/Ronin-Home.apk.sha256" | cut -d" " -f1)" = "$(git -C "$T/github.git" show "$B:downloads/Ronin-Home.apk" > "$T/apk"; sha "$T/apk")" ]'
is "both pages name it" 'git -C "$T/github.git" show "$B:README.md" | grep -q "^## Download Ronin Home $SHORT\$" && git -C "$T/github.git" show "$B:downloads/README.md" | grep -q "^# Ronin Home $SHORT for Android\$"'
is "nobody's name or address is in it" '[ "$(git -C "$T/github.git" log -1 --format="%an %ae" "$B")" = "Ronin Home noreply@ronininc.org" ]'
is "the page with the last press opens" 'said "^open https://github.com/ronininc/ronin-os/compare/main...$B?expand=1"'; is "the signed file lies beside the double-click file" 'cmp -s "$T/apk" "$T/folder/build/Ronin-Home-$SHORT.apk"'
# The first case built everything for real. The others only press buttons: they take over what a build of the same source gives.
"$W/build.sh" build > "$T/made.log" 2>&1 || { tail -5 "$T/made.log"; exit 1; }
mv "$W/build/work/app" "$T/made"; sed -i.old 's#^compile() {$#compile() { cp -R "$T/made/." "$2/"; return 0#' "$W/build.sh"; rm "$W/build.sh.old"; grep -q 'cp -R "$T/made/."' "$W/build.sh" || exit 1
(cd "$T/work" && g commit -q -a -m quick && g push -q "$T/github.git" HEAD:main) || exit 1
echo "Once more: the first branch stays as it is"; press "Sign it" "Put it online"; is "a second branch" '[ $code = 0 ] && [ "$(branches | sort)" = "$(printf "%s\n" "$B" "$B-2" | sort)" ]'

echo "Not now, both times"; press "Not now"; is "nothing signed" '[ $code = 0 ] && [ "$(branches | wc -l | tr -d " ")" = 2 ]'
press "Sign it" "Not now"; is "signed, shown, not online" '[ $code = 0 ] && said "^open -R .*/build/Ronin-Home-$SHORT.apk" && [ "$(branches | wc -l | tr -d " ")" = 2 ]'

echo "The password is nowhere: pick the key, mistype once"; fresh; cp "$T/right" "$KEYS/home.p12"; press "Sign it" "$KEYS/home.p12" "mistyped" "Try again" "$KEYS/home.p12" "secret-1" "Put it online"
is "it says so and goes on" '[ $code = 0 ] && said "Either the password is not right" && [ "$(branches)" = "$B" ]'
echo "Only a different key is there"; fresh; mkdir -p "$T/home/Elsewhere"; cp "$T/wrong" "$T/home/Elsewhere/other.jks"; press "Sign it" "$T/home/Elsewhere/other.jks" "secret-2" "Not now"
is "it is found, and refused" '[ $code = 0 ] && said "Phones only take an update with the same key" && [ -z "$(branches)" ] && [ ! -e "$T/folder/build" ]'
echo "No key at all: the file window opens"; fresh; press "Sign it" "$T/right" "secret-1" "Put it online"; is "a picked file is enough" '[ $code = 0 ] && said "^file: Choose the key" && ! said "^list" && [ "$(branches)" = "$B" ]'

echo "This Mac may not upload"; fresh; cp "$T/right" "$KEYS/home.p12"; echo secret-1 > "$KEYS/store-password"; printf '#!/bin/sh\nexit 1\n' > "$T/github.git/hooks/pre-receive"; chmod +x "$T/github.git/hooks/pre-receive"; press "Sign it" "Put it online"
is "the browser takes the files instead" '[ $code = 0 ] && said "^open https://github.com/ronininc/ronin-os/upload/main" && said "One more drag"'; is "the folder holds the release and nothing else" '[ "$(cd "$T/folder/build/For GitHub" && find . -type f | sed "s#^\./##" | sort)" = "$(cat "$T/changed")" ]'

echo "What cannot go on says why"; fresh; rm -rf "${T:?}/github.git"; press; is "no GitHub" '[ $code = 1 ] && said "Check the internet connection"'
fresh; rm -rf "${T:?}/older"; g clone -q "$T/github.git" "$T/older" && (cd "$T/older" && g rm -q -r review/ronin-home-local/build.sh && g commit -q -m older && g push -q origin HEAD:main) > /dev/null 2>&1; press; is "not merged yet" '[ $code = 1 ] && said "not merged on GitHub yet"'
fresh; (cd "$T/older" && g fetch -q && g reset -q --hard HEAD~1 && t=$(find review/ronin-home-local/tests -name GridFitTest.java) && sed -i.old 's/public static void main(String\[\] [a-z]*)[^{]*{/&if(true)throw new AssertionError("made to fail");/' "$t" && rm "$t.old" && g commit -q -a -m broken && g push -q origin HEAD:main) > /dev/null 2>&1; press; is "a failed check" '[ $code = 1 ] && said "A check failed, so nothing was signed"'
fresh; (cd "$T/older" && g reset -q --hard HEAD~1 && sed -i.old "s/Ronin Home 1\.[0-9]*/Ronin Home $SHORT/" README.md && rm README.md.old && g commit -q -a -m online && g push -q origin HEAD:main) > /dev/null 2>&1; press; is "already online" '[ $code = 0 ] && said "already the one people download"'
echo "$good/$((good+bad)) release checks passed."; [ "$bad" = 0 ]
