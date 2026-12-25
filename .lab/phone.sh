# A real Android phone or tablet on GitHub's machine (with hardware help), the test copy of Ronin Home on it, and a walk through the app with pictures.
set -u; read -r API TAG DEVICE <<< "$WHAT"
echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules > /dev/null; sudo udevadm control --reload-rules; sudo udevadm trigger --name-match=kvm; sleep 1; ls -la /dev/kvm
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
yes | sdkmanager --licenses > /dev/null 2>&1; sdkmanager --list 2>/dev/null | grep -oE "system-images;android-[0-9.]+;(google_apis|default|google_apis_ps16k);x86_64" | sort -u > "$OUT/images.txt"
[ "$API" = newest ] && API=$(grep -E ";$TAG;" "$OUT/images.txt" | grep -oE "android-[0-9.]+" | cut -d- -f2 | sort -V | tail -1)
IMG="system-images;android-$API;$TAG;x86_64"; echo "image $IMG"
yes | sdkmanager emulator platform-tools 'platforms;android-35' 'build-tools;35.0.0' "$IMG" > "$OUT/sdk.txt" 2>&1 || { tail -5 "$OUT/sdk.txt"; exit 1; }
avdmanager list device -c > "$OUT/devices.txt" 2>/dev/null; grep -qx "$DEVICE" "$OUT/devices.txt" || { echo "no device $DEVICE, taking pixel_7"; DEVICE=pixel_7; }
export ANDROID_AVD_HOME="$HOME/.android/avd"; mkdir -p "$ANDROID_AVD_HOME"
echo no | avdmanager create avd -f -n t -k "$IMG" -d "$DEVICE" > "$OUT/avd.txt" 2>&1; [ -f "$ANDROID_AVD_HOME/t.avd/config.ini" ] || { echo "the phone was not made"; cat "$OUT/avd.txt"; exit 1; }
sed -i '/^hw.keyboard=/d; /^hw.ramSize=/d; /^disk.dataPartition.size=/d' ~/.android/avd/t.avd/config.ini; printf 'hw.keyboard=no\nhw.ramSize=4096M\ndisk.dataPartition.size=8G\n' >> ~/.android/avd/t.avd/config.ini
(cd review/ronin-home-local && ./build.sh try) || exit 1
nohup emulator -avd t -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -camera-back emulated -camera-front emulated > "$OUT/emulator.txt" 2>&1 &
E=$!; t0=$(date +%s); for i in $(seq 1 120); do kill -0 $E 2>/dev/null || { echo "the phone ended by itself"; tail -20 "$OUT/emulator.txt"; exit 1; }; [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 3; done; echo "started after $(( $(date +%s) - t0 )) s: Android $(adb shell getprop ro.build.version.release), $(adb shell getprop ro.product.model), $(adb shell wm size), $(adb shell wm density)"
# "Started" is not yet "ready": newer Androids restart their own system once or twice after the first start. Wait until it stays up.
calm=; for i in $(seq 1 30); do a=$(adb shell pidof system_server 2>/dev/null | tr -d '\r'); sleep 7; b=$(adb shell pidof system_server 2>/dev/null | tr -d '\r'); [ -n "$a" ] && [ "$a" = "$b" ] && adb shell pm path android > /dev/null 2>&1 && { calm=$i; break; }; done
[ -n "$calm" ] || { echo "the test phone itself keeps restarting: nothing learned about Ronin"; adb logcat -d | grep -E "FATAL|Fatal signal|system_server" | tail -30; exit 7; }
echo "ready after $calm look(s)"; for i in 1 2 3 4 5; do adb install -r review/ronin-home-local/build/*-test-copy.apk && break; [ "$i" = 5 ] && exit 1; sleep 12; done
timeout 1700 python3 .lab/walk.py; code=$?
adb logcat -d > "$OUT/logcat.txt"; grep -nE "FATAL EXCEPTION|ANR in|Process: org.ronininc|StrictMode" "$OUT/logcat.txt" | head -20
grep -A 25 "FATAL EXCEPTION" "$OUT/logcat.txt" > "$OUT/crashes.txt" || true; python3 - <<'P'
import re,os
o=os.environ['OUT']; s=open(o+'/logcat.txt',errors='replace').read(); lines=[l for l in s.splitlines() if re.search(r'ronin',l,re.I)]; open(o+'/ronin-log.txt','w').write('\n'.join(lines[-1500:]))
P
rm -f "$OUT/logcat.txt"; exit $code
