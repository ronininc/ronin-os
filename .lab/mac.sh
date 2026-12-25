#!/bin/bash
# The double-click release on a real Mac: every button with stand-in windows, then the first case with the Mac's own windows, pressed by a script.
sw_vers; /bin/bash --version | head -1; cd review/ronin-home-local || exit 1
export ANDROID_HOME=${ANDROID_HOME:-$HOME/Library/Android/sdk}; ls "$ANDROID_HOME/platforms" "$ANDROID_HOME/build-tools" | tr '\n' ' '; echo
[ -d "$ANDROID_HOME/platforms/android-35" ] && [ -x "$ANDROID_HOME/build-tools/35.0.0/aapt2" ] || yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" 'platforms;android-35' 'build-tools;35.0.0' > /dev/null
code=0; /bin/bash tests/release/try.sh || code=1
echo "== as a Mac without JAVA_HOME finds its own Java"; env -u JAVA_HOME /bin/bash build.sh test | tail -1 || code=1
echo "== the Mac's own windows"
python3 - <<'P'
s=open('tests/release/try.sh').read()
a='''  sed "s#/usr/bin/osascript#$T/bin/osascript#" "$HOME_SOURCE/Release Ronin Home.command" > "$T/folder/Release Ronin Home.command"'''; assert s.count(a)==1
s=s.replace(a,'''  cp "$HOME_SOURCE/Release Ronin Home.command" "$T/folder/"''')
i=s.index('# The first case built everything for real.'); s=s[:i]+'echo "$good/$((good+bad)) with real windows"; cat "$T/out"; cat "$T/said"; [ "$bad" = 0 ]\n'
open('tests/release/real.sh','w').write(s)
P
cat > /tmp/press.applescript <<'S'
on run argv
  repeat with what in argv
    set pressed to false
    repeat 200 times
      try
        tell application "System Events"
          repeat with p in (every process whose name is "osascript")
            repeat with w in (every window of p)
              if exists (button (what as text) of w) then
                set said to ""
                try
                  set said to value of every static text of w
                end try
                do shell script "sleep 1; /usr/sbin/screencapture -x " & quoted form of ((system attribute "OUT") & "/window-" & (what as text) & ".png")
                log said
                click button (what as text) of w
                set pressed to true
                exit repeat
              end if
            end repeat
            if pressed then exit repeat
          end repeat
        end tell
      on error m number n
        log (n as text) & " " & m
      end try
      if pressed then exit repeat
      delay 0.5
    end repeat
    log (what as text) & ": " & pressed
  end repeat
end run
S
osascript /tmp/press.applescript "Sign it" "Put it online" "OK" > "$OUT/presser.txt" 2>&1 & p=$!
( sleep 400; echo "too long: taking a picture and ending the windows"; screencapture -x "$OUT/late.png"; pkill -x osascript ) & w=$!
/bin/bash tests/release/real.sh || code=1
kill $p $w 2>/dev/null; sort "$OUT/presser.txt" | uniq -c | sort -rn | head -30; exit $code
