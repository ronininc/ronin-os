# Ronin Home Local
Standalone Android HOME launcher candidate, separate from the older Ronin companion package; no old app is replaced. No orb, network, assistant or other privileged services. Uses Android's wallpaper, installed app launcher intents, local search and keyboard, page gestures, local-only tile rearrangement, and native system settings. No device-wide firewall or PQC claim. The native Android protection surface links to settings; a verified Android security transport would be a separate implementation.
Build proof: Android 35 compile, D8, APK v3 signature, zero requested permissions. No connected Android test device; visual and touch acceptance is not yet performed. Use Android's default Home setting to select or revert. 

## 1.1
Same package and signer as 1.0. Version code 2. Adds a real Ronin Settings launcher activity and home icon, removes the permanent Settings header button, inserts Settings into the normal page order, and exposes Android's HOME role chooser after opening Ronin Home. Android still requires the owner to select the launcher. Manifest checked: HOME and LAUNCHER filters, separate Settings LAUNCHER activity, zero permissions. No physical-device confirmation of this update.

## 1.2
Native horizontal scroll deck follows the touch stream; snap picks one page from distance or velocity and clamps at edges. No duplicated clock in Home. Actual app icons, simple page indicators, and unobtrusive search. Search keyboard uses larger labels and less-rounded satin keys. Settings directly persists grid, icon-size and app-label choices; system settings remain real Android screens. Ten page snap and six search-edit checks passed. Android device performance and visual acceptance are not yet verified.

## 1.3
True neutral grayscale (no blue cast), obsidian keyboard panel, near-rectangular silver-lettered keycaps with subtle depth and inverted pressed/active states, no oversized toggle controls. Android keyboard fallback remains a bottom-row key. Live app-name suggestions sit above the keyboard. Settings allows switching the actual search keyboard between obsidian/silver and silver/obsidian. Compiled and signed under the existing app identity; local snap and search-edit checks pass. No device screenshot or UX acceptance for 1.3 yet.

## 1.4
Replaces the app-local overlay with an actual Android InputMethodService, declared with the platform-protected BIND_INPUT_METHOD binding. Explicit owner enable and selection are required in Ronin Settings. Search uses the system-selected IME. Keyboard emits only explicit key taps to the current editor, does not read editor content, save typed text, access clipboard/network, or collect telemetry. Basic text, number and phone layouts; no predictive typing engine yet. Key/launcher/settings actions request Android haptic feedback respecting device preferences. Home pager lays out adjacent pages simultaneously and follows the drag offset continuously; downward swipe dismisses search at the top of results. APK signature, manifest, compile, snap checks verified. Actual Pixel keyboard enrollment, app typing, haptics, and visual motion not verified.

## 1.5
Grid pages use the measured viewport rather than full display width: icons clamp to allocated tile width and height after padding and labels, and rows respect current window insets. Native IME includes 58 emoji choices, 23 with pinned Microsoft Fluent 3D assets (MIT notice and source hashes bundled), others using Android Unicode rendering. The linked applemojis library packages Apple image data from a vendor chart rather than a verified independently drawn art set, so its images were not redistributed here. GIF support uses Android's document picker and a read-only one-file content grant to a supporting editor only after the owner explicitly taps Insert GIF. GIF size capped at 10 MiB; no network lookup, no clipboard, no input history. The local picker caches the selected file until replacement; Android app cache can be cleared. Compiles and signed under existing package, 20 local geometry/snap checks and 23 pinned asset hashes pass. Actual Pixel viewport, emoji and GIF insertion remain unverified.

## 1.6
Adds Android VIBRATE as the only requested permission. All primary launcher, Settings and keyboard taps use a single short direct vibration request (18 ms key / 24 ms button), labeled USAGE_TOUCH on supported Android versions, with native haptic fallback. Ronin's on/off switch and system touch vibration preference are honored. Settings includes a test and links to Android's vibration controls; a successful API call is not proof of a physical pulse. Compile, signature, manifest and 20 regression checks passed. Pixel motor behavior needs owner verification.

## 1.7
Settings icon now opens its own native Settings activity explicitly, without generic external app task-reset flags. A guarded settings render has a native-device-settings fallback. Haptic errors cannot swallow a deliberate tap. This addresses probable launch failures; without a device crash log it is not a confirmed diagnosis.
Two local expandable side trays show at most four installed-app shortcuts each; defaults recognize common agent app labels if installed, and the owner may edit either tray and optionally hide pinned icons from Home. All launches are explicit user-selected Android launcher intents, not remote jobs or commands. The launcher handles gamepad L1/R1 to open trays, A to click focused controls, B/Escape to dismiss, and keyboard PageUp/PageDown to page. Other apps receive their own native controller and keyboard events after launch. No background input interception or additional permission. 25 local grid, snap and slot policy checks pass; signed APK compiled. Pixel settings launch, animation, haptics and physical controller behavior remain unverified.

## 1.8
On the isolated Studio API 37 emulator, the exact 1.7 APK installed, Settings opened both directly and from its launcher tile, and L1 opened the left tray. D-pad then focused a Home tile underneath the tray; B dismissal was unverified because the emulator disconnected. No actual agent app was launched. 1.8 isolates modal focus, starts on the first pinned app (or Edit for an empty tray), gives visible focus indication, and confines D-pad/Tab/A/B to the tray while it is open. Slot checkbox state is assigned explicitly. All 33 local grid/snap/slot/modal checks pass; signed APK compiled. The new APK still needs emulator retest, and real Pixel/controller/vibration validation remains outstanding.

## 1.9
Mission Command is the dedicated first Home page. A wide black/silver status card can host a user-selected Android AppWidget using Android’s picker and normal approval/configuration; it shows an explicit disconnected state without a selected provider. No project feed is included or fabricated. Below it are six larger, two-column satin app shortcut tiles with optional empty slots. The owner can choose up to six apps using Edit or Ronin Settings, or use the local most-launched ranking. Ranking counts only successful explicit launches initiated in Ronin, never system-wide usage; switching to manually chosen favorites clears counts and stops collection. No additional permissions. All existing regular app pages follow, then the customization page; the search and side trays remain separate. These are selectable app shortcuts, not arbitrary live Android AppWidgets. Physical-device acceptance pending.

## 1.10
Mission Command includes a silver evidence glyph with an explicit disconnected state and three separate home-node telemetry cards: memory capacity, RAM used, system load. Unconnected cards display dashes, never invented percentages or machine health. A user-selected native Android status widget is optional; real per-project characters, progress, and node metrics require an existing authorized provider. No remote connection, polling, notifications, or new permissions are added. Existing app pages and side shortcuts retain their prior layout.

## 1.11
Ronin Settings includes a protection-provider selection and an explicit normal app launcher shortcut, plus Android VPN settings and a read-only report of Android's current active-network VPN transport. User selects an already installed provider; no provider trust, actual coverage, identity, PQC, or firewall claim is inferred from its name or the transport flag. No protection commands or tool execution, background service, network connections, or credential handling. ACCESS_NETWORK_STATE is added only for local Android connectivity readback (VIBRATE retained). Scripture Armor and any other installed apps are untouched.

## 1.12
Home background uses Android’s image document picker. The app imports an explicitly selected image into private local storage, limits source size to 24 MiB and decoded dimensions, replaces its previous copied background atomically, and renders that photo edge-to-edge behind launcher pages with center crop. The original file remains untouched; remove the custom copy to return to Android’s current wallpaper. No broad storage permission or network request is required. Mission Command replaces the unused three telemetry placeholders with one larger native Android AppWidgetHost slot, labeled Home Node. It supports an owner-selected installed Android widget provider regardless of host brand or home-node location. The widget provider itself must already expose authenticated read-only node metrics and manage pairing; this launcher neither embeds credentials, performs remote calls nor asserts any live connection. No home-node metrics provider has been verified.

## 1.13
Replaces the bottom search pill on every Home page with a translucent black/silver glass-style dock containing Phone, Messages, Browser and Camera, with individual vector icons, captions, focus and pressed states, and native haptic feedback. The owner can still swipe upward to open the existing app search. Each button only opens Android's corresponding native app or handler after a tap: dialer (not a direct call), messaging (with a blank compose fallback), browser application, or still camera (no automatic capture). No extra permissions, network calls, or security-provider changes. The glass appearance is a layered translucent gradient, not platform-level blur. Android 35 compile and same-signer APK verification passed; existing 65 local checks passed. Device launch routing, haptics and appearance are not yet verified on the Pixel. No active PQC or device-wide firewall claim.

## 1.14
Introduces shared native glass-style presentation and press/release depth for app tiles, favorites, dock, side shortcuts, Settings rows and Ronin Keyboard (including emoji). Page content follows the finger and lightly scales/fades at the edges, page indicators track fractional position, and swipe settling is distance-based. Swipe-up search tracks the initial gesture, then opens with the existing wallpaper beneath a light scrim rather than an opaque page; Settings also keeps the selected wallpaper behind legible glass sections. Swipe down or back returns to Home. App tile long-press now starts native local rearrangement directly instead of opening an action menu; the app-owned automatic default-Home prompt is removed, with the explicit system role choice retained in Ronin Settings. Remaining deliberately opened app-owned choices use a rounded dialog theme. Android's own permission and default-app dialogs, other apps and the lock screen remain Android-controlled. Motion preference and Android animator scale are honored. Native press feedback still uses the same haptic path; no new permissions or networking. 83 local regression checks, including 18 motion-policy bounds tests, and APK compile/signature checks passed. No physical Pixel or emulator was attached to the MacBook, so animation smoothness, dialog appearance, touch behavior and visual acceptance remain unverified on-device.

## 1.15 (source only until the owner signs it: the APK in `downloads/` is 1.14)
- **Hold an app to delete it.** Hold and let go for a menu with Delete app and App info; hold and move to drop it on either one where the dock was. Android asks for the final yes. Built-in apps open App info instead, since Android can only turn those off. The menu also works on favorites, search results and side shortcuts.
- **Drag and drop reaches every page.** Holding an app at the left or right edge turns the page, and an empty spot takes the app too. Before, a drag could not leave its page. The list is redrawn after the drop finishes, not during it.
- Home stays on the page you were on when you come back, and only redraws when something changed. The Home button goes to the first page.
- New, removed and updated apps show up straight away.
- Search: Enter opens the first result, names that start with what you typed come first, and the keyboard no longer covers results.
- Settings keeps its place after a change. Edit shortcuts in a side tray opens that tray's list. Side trays no longer lose to Android's Back swipe.
- Back on the first page does nothing when Ronin is the Home app, and a widget whose app was deleted can be replaced.
- Keyboard: hold backspace to keep deleting, apostrophe, quotes and a second page of symbols, comma and period keys, double-tap shift for capitals, plus on the phone pad, and room for the navigation bar.
- **The dock opens apps in their own place.** Phone, Messages, Browser, Camera, the protection app and App info used to open inside Home: they were missing from Recents and closed when you pressed Home.
- **Turning the phone.** Home stays upright on a phone, as most home screens do. Settings has Turn sideways for those who want it, with a layout of its own: the dock stands on the right, Mission Command shows the computer beside the six favorites, and search keeps room for results. Tablets always turn and get more columns. The page and a search in progress survive every turn; before, both were lost.
- Your background photo reaches every edge on Android 12 to 14 too, not only on 15.
- **Large text.** With Android's text size turned up, names get a little smaller instead of breaking inside a word, and the title, dock and tray names stay on one line.
- **Pale wallpapers.** White names were hard to read over a bright sky. Ronin now darkens a pale wallpaper a little, and leaves a dark one alone. It goes by all colors of the wallpaper: the three that Android names first can be dark although the picture is not, as with the pink one of Android 12. Settings has a switch for it.
- **A search button beside the page dots**, for everyone who never swipes up. Swiping up works as before. The dots of many pages share the row instead of running off the screen, and the words in the dock keep their distance from the edge of their button.
- Search finds names with accents when you type without them. A list inside a widget scrolls instead of opening search. The side handles move along when the phone is turned over, away from the camera and Android's buttons.
- A keyboard or game controller brings its page along, a page never stops halfway, and the pale box around lists is gone.
- The first favorites are the apps this phone really calls, writes, takes pictures and browses with, in any language. On a low screen a favorite shows its icon beside the name, so it stays large. The clock keeps a dark ground on a pale wallpaper. No name ends under a side handle any more, at any text size.
- When Android has been told no twice, it stops asking who the Home app is. Ronin then opens Android's own list of Home apps instead of doing nothing.
- Faster with many apps: names and icons are read once and again only after an app was updated, icons load beside the screen instead of before it, and an update in the background no longer redraws Home when nothing you see has changed.
- Large text in Android's settings no longer cuts off app names.
- **+ Add widget opens Ronin's own list.** Android's list ends by itself on Android 15 when one of the system's own icons cannot be read, so nothing opened there. A widget of a Ronin app, for your home computer, stands first. Android still asks, with a button of its own, before Ronin may show one, and a widget that needs no setup is there at once.
- Keyboard: symbols, capitals and emoji stay up in apps that start their text field again after every letter, and keys are lower when the phone lies on its side.

### Build, try and release
`./build.sh` runs every check and builds; the same source always gives the same bytes. `./build.sh try` makes a test copy under its own name that installs next to the real app. On a Mac, double-click **Release Ronin Home.command**: it runs the checks, asks with a button, signs with the owner's key, refuses any other key or an older version, and updates `downloads/`, its checksum, the receipt and the version on both pages. GitHub runs the checks on every change.

## 1.16 (source candidate, no new production APK)
- Rebuilt fixed keyboard hit areas: visual gutters are background insets, not physical gaps; key scaling animations are removed from the typing surface; one-shot Shift changes letter labels in place rather than rebuilding the keyboard.
- Dedicated bottom utility row above a navigation-safe inset, including the OS’s globe and dismiss controls, with language switching by tap/hold, Edit, Mic, Read, and hide keyboard. Compact landscape rows and adaptive key labels; one-handed left/right layouts selectable by holding the language key.
- English, Spanish, French and German layout choices with per-letter long-press diacritics; optional local prefix completion against a small built-in vocabulary using only the current composing word. It never reads editor surroundings or learns from typed text. Suggestions must be selected explicitly; there is no automatic correction or glide typing.
- Space drag moves the cursor; editing panel offers explicit arrow repeat, select all, cut/copy/paste, undo/redo when the editor supports them. No clipboard history or clipboard read API. Emoji categories and local GIF selection/insertion/clear; no cloud media search.
- Mic requires Android's permission after an explicit tap and Android's on-device recognizer. No cloud recognizer fallback. Read aloud requires an explicitly selected text range and an installed offline TTS voice. Input switch/hide cancels speech and discards any late callbacks. Password, numeric credentials, unknown or private editor flags disable rich tools and prediction; ordinary typing remains available. No Internet permission.
- Existing Home identity and published APK unchanged. Flagship predictive language models, learned autocorrection, glide/QuickPath, cloud GIF search, and clipboard history are not implemented. Device acceptance and release-signing are separate gates.

Studio emulator viewport/runtime receipt: [EMULATOR-1.16-RECEIPT.md](build-review/EMULATOR-1.16-RECEIPT.md). This is synthetic, isolated QA, not physical-phone or production signer acceptance.

## Home edit mode — 1.17 test-copy candidate

On an app-grid page, hold an icon until all icons on the current page begin
the small iPhone-inspired jiggle and corner remove controls appear. Without
lifting, move the held icon onto the left/right half of a target icon (before/
after), or hold on a side edge to turn pages. Release to reorder; the rest of
the grid compacts and shifts. You can also use the icon's edit menu and
accessibility Move earlier/Move later actions. Tap Done or Back to leave
editing. Motion is disabled when Android or Ronin Home reduces motion.
The corner button has an independent 48dp target and remains stable during
the visual icon animation.

The X opens a distinct choice: remove only that component from Home while
keeping the app installed and in search; or, for an eligible third-party app,
request Android's own uninstall confirmation. System apps never receive an
uninstall option and Ronin Settings cannot be hidden. Favorites, shortcuts,
the keyboard, launcher identity and existing appearance settings are not
reset. Long-press a hidden app in Search and choose Add back to Home to return
it to its saved position. This does not change favorite/dock placement.
The test candidate is package org.ronininc.home.test, code18; the production
update requires the original release key and remains unpublished.
