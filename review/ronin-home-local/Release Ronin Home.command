#!/bin/bash
# Double-click on the Mac. Runs every check, then asks with windows and buttons before it signs.
cd "$(dirname "$0")" || exit 1
LOG=$(mktemp -t ronin-home-release); NOTE="$HOME/Library/Application Support/Ronin/ronin-home-key-path"
window() { /usr/bin/osascript - "$@" <<'S'
on run argv
  set what to item 1 of argv
  if what is "say" then
    display dialog (item 2 of argv) with title "Ronin Home" buttons {"OK"} default button "OK"
  else if what is "ask" then
    display dialog (item 2 of argv) with title "Ronin Home" buttons {"Not now", (item 3 of argv)} default button (item 3 of argv) cancel button "Not now"
  else if what is "file" then
    return POSIX path of (choose file with prompt (item 2 of argv))
  else if what is "secret" then
    return text returned of (display dialog (item 2 of argv) with title "Ronin Home" default answer "" with hidden answer buttons {"Not now", "Sign"} default button "Sign" cancel button "Not now")
  end if
end run
S
}
echo "Checking and building Ronin Home. A window opens when it is ready."
if ! ./build.sh build > "$LOG" 2>&1; then tail -5 "$LOG"; window say "A check failed, so nothing was signed:

$(tail -3 "$LOG")"; exit 1; fi
VERSION=$(sed -n 's/.*android:versionName="\([^"]*\)-local".*/\1/p' AndroidManifest.xml | head -1)
window ask "Ronin Home $VERSION is built.
$(grep '^All .* checks passed' "$LOG")

Sign it with your key and put it in downloads?" "Sign it" >/dev/null || exit 0
KEY=$(cat "$NOTE" 2>/dev/null); [ -s "$KEY" ] || KEY=$(window file "Choose the key file Ronin Home is signed with") || exit 0
RONIN_HOME_PASSWORD=$(window secret "Password of the key") || exit 0
export RONIN_HOME_KEY=$KEY RONIN_HOME_PASSWORD
if ./build.sh release > "$LOG" 2>&1; then
  mkdir -p "$(dirname "$NOTE")" && printf '%s' "$KEY" > "$NOTE"; unset RONIN_HOME_PASSWORD
  window say "Ronin Home $VERSION is signed and lies in downloads.

It goes online when this change is merged on GitHub."
else unset RONIN_HOME_PASSWORD; window say "It was not signed and nothing was changed:

$(tail -2 "$LOG")"; exit 1; fi
