#!/usr/bin/env bash
# The screens of Ronin Home on a pretend phone: Android's own code for text, layouts and drawing, no device needed.
#   ./build.sh screens                          every check, on Android 15
#   ./build.sh screens LooksTest                one class; LooksTest#dock_wordsStayInsideTheirButtons is one check
#   SCREENS_ANDROID=31 ./build.sh screens       the same on Android 12
#   SCREENS_PICTURES=/a/folder ./build.sh screens   also keeps pictures of the screens there
# The first run loads about 400 MB (libraries.txt) into ~/.cache/ronin-home-screens; every file is checked against its SHA-256.
set -euo pipefail
cd "$(dirname "$0")"; APP=$1; JAR=$2; shift 2; HOME_SOURCE=$(cd .. && pwd)
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS || true
stop() { echo "$*" >&2; exit 1; }
ANDROID=${SCREENS_ANDROID:-35}; case "$ANDROID" in 31) version=12-;; 35) version=15-;; *) stop "SCREENS_ANDROID is 31 or 35.";; esac
CACHE=${SCREENS_CACHE:-${XDG_CACHE_HOME:-$HOME/.cache}/ronin-home-screens}; mkdir -p "$CACHE/android"
sha() { if command -v sha256sum >/dev/null; then sha256sum "$1"; else shasum -a 256 "$1"; fi | cut -d' ' -f1; }
fetch() { # <sha256> <path>: into the cache, or not at all
  local name=${2##*/} to=$CACHE; case "$name" in android-all-*) to=$CACHE/android;; esac
  [ -s "$to/${name%.aar}.ok" ] && return 0
  local from=(https://repo1.maven.org/maven2 https://maven-central.storage-download.googleapis.com/maven2); case "$2" in androidx/*) from=(https://dl.google.com/dl/android/maven2);; esac
  for try in 1 2 3; do for m in "${from[@]}"; do
    curl -fsSL -m 600 -o "$to/$name.part" "$m/$2" 2> /dev/null && [ "$(sha "$to/$name.part")" = "$1" ] || continue
    case "$name" in *.aar) unzip -qo -p "$to/$name.part" classes.jar > "$to/${name%.aar}.jar"; rm -f "$to/$name.part";; *) mv "$to/$name.part" "$to/$name";; esac
    echo "$1" > "$to/${name%.aar}.ok"; return 0
  done; sleep $((try*2)); done
  echo "Could not load $name." >&2; return 1
}
export CACHE; export -f fetch sha
sed -n 's/^\([0-9a-f]\{64\}\) /\1 /p' libraries.txt | grep -v "android-all-instrumented/" > "$CACHE/wanted"; grep "android-all-instrumented/$version" libraries.txt >> "$CACHE/wanted"
xargs -P 6 -L 1 bash -c 'fetch "$1" "$2"' - < "$CACHE/wanted" || stop "Not everything could be loaded; run it again."
LIBS=$(ls "$CACHE"/*.jar | paste -sd: -)
T=$(mktemp -d "${TMPDIR:-/tmp}/ronin-home-screens.XXXXXX"); trap 'rm -rf "${T:?}"' EXIT; mkdir -p "$T/com/android/tools" "$T/org/ronininc/home"
printf 'android_custom_package=org.ronininc.home\nandroid_merged_manifest=%s\nandroid_merged_assets=%s\nandroid_resource_apk=%s\n' "$HOME_SOURCE/AndroidManifest.xml" "$HOME_SOURCE/assets" "$APP/app.apk" > "$T/com/android/tools/test_config.properties"
echo "sdk=$ANDROID" > "$T/org/ronininc/home/robolectric.properties"
"${JAVA_HOME:+$JAVA_HOME/bin/}javac" -nowarn -Xlint:-options -source 17 -target 17 -d "$T" -cp "$APP/classes:$LIBS:$JAR" $(find . -name '*.java') 2>&1 | grep -v '^Note' || true
[ -s "$T/Run.class" ] || stop "The checks do not compile."
[ $# -gt 0 ] || set -- $(cd org/ronininc/home && ls *Test.java | sed 's/\.java//')
one() {
  local open=(java.lang java.util java.lang.reflect java.io java.net) opts=(); for p in "${open[@]}"; do opts+=("--add-opens=java.base/$p=ALL-UNNAMED"); done
  "${JAVA_HOME:+$JAVA_HOME/bin/}java" -Xmx2g -XX:+UseSerialGC "${opts[@]}" -Drobolectric.offline=true -Drobolectric.dependency.dir="$CACHE/android" -Drobolectric.graphicsMode=NATIVE -Drobolectric.pixelCopyRenderMode=hardware \
    -Dshots="${SCREENS_PICTURES:-$T}" -Dpictures="$([ -n "${SCREENS_PICTURES:-}" ] && echo true || echo false)" -cp "$T:$APP/classes:$LIBS:$JAR" Run "$1" 2> "$T/$1.log" || { grep -v '^\s*at ' "$T/$1.log" | tail -5 >&2; return 1; }
}
export T APP LIBS JAR; export -f one
cores=$(getconf _NPROCESSORS_ONLN 2>/dev/null || echo 2); jobs=${SCREENS_JOBS:-$(( cores > 3 ? 3 : cores > 1 ? 2 : 1 ))}
bad=0; printf '%s\n' "$@" | xargs -P "$jobs" -I{} bash -c 'one "{}"' | tee "$T/said" || bad=1
seen=$(sed -n 's/.*: \([0-9]*\) of \([0-9]*\) .*/\1 \2/p' "$T/said" | awk '{ a += $1; b += $2 } END { print a + 0, b + 0 }')
[ "$bad" = 0 ] && [ "${seen% *}" = "${seen#* }" ] && [ "${seen% *}" -gt 0 ] || stop "FAILED: ${seen% *} of ${seen#* } screen checks passed on Android $([ "$ANDROID" = 31 ] && echo 12 || echo 15)."
echo "All ${seen% *} screen checks passed on Android $([ "$ANDROID" = 31 ] && echo 12 || echo 15)."
