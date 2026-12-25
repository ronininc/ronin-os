#!/bin/bash
# The repo's own screen checks, on a machine that has never seen them: loads what they need, runs them all, keeps the pictures.
cd review/ronin-home-local || exit 1; yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" 'platforms;android-35' 'build-tools;35.0.0' > /dev/null
nproc; free -g | sed -n 2p; mkdir -p "$OUT/pictures"; t=$(date +%s)
SCREENS_ANDROID=$WHAT SCREENS_PICTURES="$OUT/pictures" ./build.sh screens > "$OUT/said.txt" 2>&1; code=$?; echo "took $(( $(date +%s) - t )) s, exit $code"; grep -v "^Intent = " "$OUT/said.txt" | cut -c1-900 | tail -60; du -sh ~/.cache/ronin-home-screens; exit $code
