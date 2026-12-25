#!/bin/bash
# How a script presses a button in a window of osascript on this Mac.
sw_vers | tr '\n' ' '; echo
win() { /usr/bin/osascript - ask "Sign it?" "Sign it" <<'S' > "$OUT/said-$1.txt" 2>&1 &
on run argv
  tell current application to activate
  display dialog (item 2 of argv) with title "Ronin Home" buttons {"Not now", (item 3 of argv)} default button (item 3 of argv) cancel button "Not now"
end run
S
W=$!; sleep 4; }
over() { sleep 2; if kill -0 $W 2>/dev/null; then echo "$1: the window is still open"; kill $W; else echo "$1: pressed, it said $(cat "$OUT/said-$1.txt")"; fi; }
win list; ps -o pid,comm -p $W; osascript -e 'tell application "System Events" to get {name, unix id, background only} of every process whose background only is false' 2>&1
osascript -e "tell application \"System Events\" to get {name, count of windows} of (first process whose unix id is $W)" 2>&1; osascript -e "tell application \"System Events\" to get entire contents of window 1 of (first process whose unix id is $W)" 2>&1 | cut -c1-600
screencapture -x "$OUT/window.png"; kill $W
win click; osascript -e "tell application \"System Events\" to click button \"Sign it\" of window 1 of (first process whose unix id is $W)" 2>&1; over click
win key; osascript -e "tell application \"System Events\" to set frontmost of (first process whose unix id is $W) to true" 2>&1; osascript -e 'tell application "System Events" to key code 36' 2>&1; over key
win mouse; cat > /tmp/mouse.js <<'S'
ObjC.import('CoreGraphics'); function run(a) { const p = $.CGPointMake(+a[0], +a[1]); for (const t of [$.kCGEventMouseMoved, $.kCGEventLeftMouseDown, $.kCGEventLeftMouseUp]) { $.CGEventPost($.kCGHIDEventTap, $.CGEventCreateMouseEvent($(), t, p, $.kCGMouseButtonLeft)); delay(.15) } return 'sent' }
S
osascript -l JavaScript /tmp/mouse.js 662 294 2>&1; over mouse
sqlite3 "/Library/Application Support/com.apple.TCC/TCC.db" "select service, client, auth_value from access" 2>&1 | grep -iE "accessib|postevent|osascript|bash" | head -20
exit 0
