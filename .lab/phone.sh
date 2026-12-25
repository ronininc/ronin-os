# A real Android phone or tablet on GitHub's machine (with hardware help), the test copy of Ronin Home on it, and a walk through the app with pictures.
set -u; read -r API TAG DEVICE JOB <<< "$WHAT"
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
if [ "${JOB:-walk}" = pictures ]; then # the app under its own name, signed with a key made here, and a small app that may be deleted
  export APP=org.ronininc.home; B=$PWD/review/ronin-home-local/build; T=$ANDROID_HOME/build-tools/35.0.0; (cd review/ronin-home-local && ./build.sh try && ./build.sh build) || exit 1
  "$T/apksigner" sign --ks "$B/test-copy.keystore" --ks-pass pass:android --min-sdk-version 31 --out "$B/pictures.apk" "$B"/Ronin-Home-*-unsigned.apk || exit 1
else (cd review/ronin-home-local && ./build.sh try) || exit 1; fi
if [ "${JOB:-walk}" = pictures ] || [ "${JOB:-walk}" = others ]; then B=$PWD/review/ronin-home-local/build; T=$ANDROID_HOME/build-tools/35.0.0
  e=$(mktemp -d); mkdir -p "$e/res/drawable"; cat > "$e/res/drawable/i.xml" <<'X'
<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108"><path android:fillColor="#FF2F6F4F" android:pathData="M54,54m-50,0a50,50 0,1 1,100 0a50,50 0,1 1,-100 0"/><path android:fillColor="#FFFFFFFF" android:pathData="M34,32h40v6h-40zM34,48h40v6h-40zM34,64h26v6h-26z"/></vector>
X
  cat > "$e/AndroidManifest.xml" <<'X'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="org.example.app" android:versionCode="1" android:versionName="1"><uses-sdk android:minSdkVersion="31" android:targetSdkVersion="35"/><application android:label="Example app" android:hasCode="false" android:icon="@drawable/i"><activity android:name="android.app.Activity" android:exported="true"><intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter></activity></application></manifest>
X
  "$T/aapt2" compile --dir "$e/res" -o "$e/r.zip" && "$T/aapt2" link -I "$ANDROID_HOME/platforms/android-35/android.jar" --manifest "$e/AndroidManifest.xml" -o "$e/a.apk" "$e/r.zip" && "$T/zipalign" -f 4 "$e/a.apk" "$e/b.apk" && "$T/apksigner" sign --ks "$B/test-copy.keystore" --ks-pass pass:android --out "$B/example.apk" "$e/b.apk" || exit 1
fi
nohup emulator -avd t -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -camera-back emulated -camera-front emulated > "$OUT/emulator.txt" 2>&1 &
E=$!; t0=$(date +%s); for i in $(seq 1 120); do kill -0 $E 2>/dev/null || { echo "the phone ended by itself"; tail -20 "$OUT/emulator.txt"; exit 1; }; [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 3; done; echo "started after $(( $(date +%s) - t0 )) s: Android $(adb shell getprop ro.build.version.release), $(adb shell getprop ro.product.model), $(adb shell wm size), $(adb shell wm density)"
# "Started" is not yet "ready": newer Androids restart their own system once or twice after the first start. Wait until it stays up.
calm=; for i in $(seq 1 30); do a=$(adb shell pidof system_server 2>/dev/null | tr -d '\r'); sleep 7; b=$(adb shell pidof system_server 2>/dev/null | tr -d '\r'); [ -n "$a" ] && [ "$a" = "$b" ] && adb shell pm path android > /dev/null 2>&1 && { calm=$i; break; }; done
[ -n "$calm" ] || { echo "the test phone itself keeps restarting: nothing learned about Ronin"; adb logcat -d | grep -E "FATAL|Fatal signal|system_server" | tail -30; exit 7; }
echo "ready after $calm look(s)"; WHICH=(review/ronin-home-local/build/*-test-copy.apk); [ "${JOB:-walk}" = pictures ] && { WHICH=(review/ronin-home-local/build/pictures.apk); }; for i in 1 2 3 4 5; do adb install -r "${WHICH[0]}" && break; [ "$i" = 5 ] && exit 1; sleep 12; done
[ "${JOB:-walk}" = pictures ] && { adb install review/ronin-home-local/build/example.apk || exit 1; }
timeout 1700 python3 ".lab/${JOB:-walk}.py"; code=$?
adb logcat -d > "$OUT/logcat.txt"; grep -nE "FATAL EXCEPTION|ANR in|Process: org.ronininc|StrictMode" "$OUT/logcat.txt" | head -20
grep -A 25 "FATAL EXCEPTION" "$OUT/logcat.txt" > "$OUT/crashes.txt" || true; python3 - <<'P'
import re,os
o=os.environ['OUT']; s=open(o+'/logcat.txt',errors='replace').read(); lines=[l for l in s.splitlines() if re.search(r'ronin',l,re.I)]; open(o+'/ronin-log.txt','w').write('\n'.join(lines[-1500:]))
P
rm -f "$OUT/logcat.txt"; exit $code
