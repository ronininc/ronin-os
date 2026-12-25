#!/bin/bash
# Double-click on the Mac. Takes the newest source from GitHub, runs every check, then asks with windows and buttons:
# once before it signs, once before anything goes online. The signed file also lands in "build" beside this file.
cd "$(dirname "$0")" || exit 1
HERE=$PWD; GITHUB=https://github.com/ronininc/ronin-os; SAVED="$HOME/Library/Application Support/Ronin"; NOTE=$SAVED/ronin-home-key-path
WORK=$(mktemp -d "${TMPDIR:-/tmp}/ronin-home.XXXXXX") || exit 1; LOG=$WORK/log; trap 'rm -rf "${WORK:?}"' EXIT
window() { /usr/bin/osascript - "$@" <<'S'
on run argv
  set what to item 1 of argv
  tell current application to activate
  if what is "say" then
    display dialog (item 2 of argv) with title "Ronin Home" buttons {"OK"} default button "OK"
  else if what is "ask" then
    display dialog (item 2 of argv) with title "Ronin Home" buttons {"Not now", (item 3 of argv)} default button (item 3 of argv) cancel button "Not now"
  else if what is "file" then
    return POSIX path of (choose file with prompt (item 2 of argv))
  else if what is "list" then
    set picked to choose from list (items 3 thru -1 of argv) with title "Ronin Home" with prompt (item 2 of argv) OK button name "Use it" cancel button name "Not now"
    if picked is false then error number -128
    return item 1 of picked
  else if what is "secret" then
    return text returned of (display dialog (item 2 of argv) with title "Ronin Home" default answer "" with hidden answer buttons {"Not now", "Go on"} default button "Go on" cancel button "Not now")
  end if
end run
S
}
end() { window say "$1" > /dev/null; exit "${2:-1}"; }

echo "Taking the newest source from GitHub, then checking and building it. A window opens when that is done."
# People can only check what they can read: the signed file is built from the source on GitHub, never from this folder.
git clone -q --depth 1 "$GITHUB.git" "$WORK/ronin-os" > "$LOG" 2>&1 || end "The newest source could not be fetched from GitHub. Check the internet connection, then double-click again.

$(tail -2 "$LOG")"
cd "$WORK/ronin-os/review/ronin-home-local" 2>/dev/null && [ -x build.sh ] || end "The change that brings this version is not merged on GitHub yet. Merge it there first, then double-click again."
VERSION=$(sed -n 's/.*android:versionName="\([^"]*\)-local".*/\1/p' AndroidManifest.xml | head -1)
sed -n '/<!-- on offer -->/,/<!-- end -->/p' ../../README.md | grep -q "Ronin Home $VERSION\([^0-9.]\|\.[^0-9]\|$\)" && end "Ronin Home $VERSION is already the one people download. There is nothing new to sign." 0
./build.sh build > "$LOG" 2>&1 || end "A check failed, so nothing was signed:

$(tail -3 "$LOG")"
window ask "Ronin Home $VERSION is built from the source on GitHub.
$(grep '^All .* checks passed' "$LOG")

Sign it with your key?" "Sign it" > /dev/null || exit 0

# The key: the one from last time, or one on this Mac that fits and has its password beside it. Only without those it has to be picked.
fits() { # <key file> [password]: true when it is the key Ronin Home was always signed with
  local file words; export RONIN_HOME_KEY=$1; unset RONIN_HOME_PASSWORD RONIN_HOME_PASSWORD_FILE RONIN_HOME_ALIAS
  if [ $# = 2 ]; then export RONIN_HOME_PASSWORD=$2; words=$(./build.sh fits 2>> "$LOG") || return 1; export RONIN_HOME_ALIAS=$words; return 0; fi
  for file in "$(dirname "$1")"/*[Pp]ass*; do
    [ -f "$file" ] && export RONIN_HOME_PASSWORD_FILE=$file && words=$(./build.sh fits 2>> "$LOG") && { export RONIN_HOME_ALIAS=$words; return 0; }
  done; return 1
}
KEYS=(); while IFS= read -r k; do [ -s "$k" ] && KEYS+=("$k"); done < <({ cat "$NOTE" && echo
  find "$SAVED" "$HOME/.android" -maxdepth 6 -type f \( -name '*.jks' -o -name '*.keystore' -o -name '*.p12' \)
  mdfind -onlyin "$HOME" 'kMDItemFSName == "*.jks" || kMDItemFSName == "*.keystore" || kMDItemFSName == "*.p12"'; } 2>/dev/null | grep -v '/debug\.keystore$' | awk 'NF && !seen[$0]++' | head -20)
found=; for k in ${KEYS[@]+"${KEYS[@]}"}; do fits "$k" && { found=1; break; }; done
while [ -z "$found" ]; do
  other="Another file ..."; k=$other
  if [ "${#KEYS[@]}" -gt 0 ]; then k=$(window list "Which key was Ronin Home signed with before?" "${KEYS[@]}" "$other") || exit 0; fi
  if [ "$k" = "$other" ]; then k=$(window file "Choose the key file Ronin Home was signed with before") || exit 0; fi
  word=$(window secret "The password of this key:") || exit 0
  if fits "$k" "$word"; then found=1; else window ask "Either the password is not right, or this is not the key Ronin Home was signed with before. Phones only take an update with the same key." "Try again" > /dev/null || exit 0; fi
done
./build.sh release > "$LOG" 2>&1 || end "It was not signed and nothing was changed:

$(tail -2 "$LOG")"
unset RONIN_HOME_PASSWORD word; mkdir -p "$SAVED" "$HERE/build" && printf '%s' "$RONIN_HOME_KEY" > "$NOTE"; APK=$HERE/build/Ronin-Home-$VERSION.apk; cp ../../downloads/Ronin-Home.apk "$APK"

window ask "Ronin Home $VERSION is signed. The file also lies in the folder \"build\", in case you want to try it on your phone first.

Put it online now? GitHub opens in your browser, and the last press is there." "Put it online" > /dev/null || { open -R "$APK"; exit 0; }
cd "$WORK/ronin-os" || exit 1
branch=release/ronin-home-$VERSION; n=1; while git ls-remote --exit-code --heads origin "$branch" > /dev/null 2>&1; do n=$((n+1)); branch=release/ronin-home-$VERSION-$n; done
{ git checkout -q -b "$branch" && git add README.md downloads review/ronin-home-local/README.md review/ronin-home-local/build-review &&
  git -c user.name="Ronin Home" -c user.email=noreply@ronininc.org commit -q -m "Ronin Home $VERSION, signed"; } > "$LOG" 2>&1 || end "The signed files could not be put together:

$(tail -2 "$LOG")"
export GIT_TERMINAL_PROMPT=0
if git push -q origin "$branch" >> "$LOG" 2>&1 || git -c credential.helper= -c credential.helper='!gh auth git-credential' push -q origin "$branch" >> "$LOG" 2>&1; then
  open "$GITHUB/compare/main...$branch?expand=1&title=Ronin%20Home%20$VERSION"
  end "GitHub is open in your browser. Press \"Create pull request\" there, then merge it like the ones before. From then on people download Ronin Home $VERSION." 0
fi
# Uploads from this Mac are not signed in: GitHub's own page takes the files as well, with a drag.
box="$HERE/build/For GitHub"; rm -rf "${box:?}"; git diff --name-only HEAD~1 | while IFS= read -r f; do mkdir -p "$box/$(dirname "$f")" && cp "$f" "$box/$f"; done
open "$GITHUB/upload/main"; open "$box"
end "One more drag: a GitHub page and the folder \"For GitHub\" are open. Drag everything in the folder onto the page, then press the green button below it." 0
