# RONIN OS

**Your phone. Your workspace. Your choice.**

Ronin Home is an open-source native Android launcher and keyboard that puts the apps and information you choose at the center of your phone. Its silver-and-black glass-inspired interface combines horizontal app pages, a fixed quick-access dock, customizable shortcuts and a first-page Mission Command dashboard. The launcher operates locally, without requiring an AI account or cloud connection.

<!-- on offer -->
## Download Ronin Home 1.14

[**↓ Download the signed Android APK**](https://github.com/ronininc/ronin-os/raw/refs/heads/main/downloads/Ronin-Home.apk)

Android 12 or newer (API 31+) · Package `org.ronininc.home` · Version code 15 · [SHA-256 checksum](downloads/Ronin-Home.apk.sha256) · [Download details](downloads/README.md) · [Apache License 2.0](LICENSE)
<!-- end -->

## In action

Actual screenshots of the exact public 1.14 APK running in a dedicated Android API 37 emulator. These are not design mockups or screenshots of a connected Studio.

| Mission Command and quick dock | Horizontal app pages |
|:---:|:---:|
| <img src="docs/screenshots/ronin-home-1.14/01-home.png" width="280" alt="Mission Command with Home Node widget slot, favorites and four quick dock buttons"> | <img src="docs/screenshots/ronin-home-1.14/02-app-pages.png" width="280" alt="Native app grid over wallpaper with the persistent quick dock"> |
| **Wallpaper-preserving app search and keyboard** | **Ronin Settings** |
| <img src="docs/screenshots/ronin-home-1.14/03-search-keyboard.png" width="280" alt="Search for Camera using the native Ronin keyboard"> | <img src="docs/screenshots/ronin-home-1.14/04-settings.png" width="280" alt="Favorites, grid, icon size, wallpaper and keyboard settings"> |
| **Unfolding shortcut tray** | **Motion, haptic and keyboard controls** |
| <img src="docs/screenshots/ronin-home-1.14/06-side-tray.png" width="280" alt="Left shortcut tray containing four selected apps"> | <img src="docs/screenshots/ronin-home-1.14/05-settings-more.png" width="280" alt="Side shortcuts, reduced motion and touch feedback settings"> |

Third-party app icons in screenshots are supplied by installed Android apps, not distributed as Ronin icon assets.

## Features

### Mission Command
- Dedicated first page, with six large, editable favorites. Pick your own apps or use the local most-launched ranking. Ranking counts only explicit launches from Ronin Home.
- One large native Android widget slot for an installed Home Node status provider or other compatible widget.
- Honest disconnected state when no widget is chosen. Pairing and telemetry belong to the provider; the launcher does not invent project progress or RAM readings.

### Navigation and quick access
- Horizontally swipeable app pages that track finger movement and settle using distance-based transitions. The pill indicator tracks the selected page.
- Long-press and drag app icons to reorder them; a final customization page provides access to settings. From 1.15, holding an app also offers Delete app and App info, and Home follows a tablet, or a phone if you want it to, when it is turned.
- Persistent glass dock for the native Phone, Messages, Browser and Camera apps. Tapping opens the corresponding app; Ronin does not automatically call, send messages, capture photos or navigate to a website.
- Swipe up for local app search and swipe down or use Back to return home. Search initially shows no results until a name is typed.
- Two unfolding edge shortcut trays, up to four installed apps on each side. Optionally hide pinned apps from the regular app grid.
- External keyboard navigation and controller bindings are implemented for supported focus and page controls.

### Appearance and interaction
- Black and silver translucent gradient surfaces, rounded choices, depth and pressed-state feedback.
- Shared touch-driven motion for app pages, tiles, dock, trays, settings and Ronin Keyboard.
- User-selectable photo wallpaper with local, private storage and center-crop rendering. The wallpaper remains visible under Search and Settings.
- Adjustable three-, four- or five-column app grid, icon sizes and label visibility.
- Reduced-motion option respects Android animation settings. Touch and keyboard feedback request short haptic pulses, subject to the device's vibration settings.

### Ronin Keyboard
- Native Android input method, enabled and selected using Android's standard settings.
- Obsidian keys with silver lettering or the inverse silver-on-black style.
- Inverted keypress colors and responsive press states, letters, symbols, number and phone layouts, Unicode emoji and included Microsoft Fluent Emoji artwork.
- Local GIF picker and explicit insertion in editors that support GIF content. No cloud GIF search, input-history collection, clipboard monitoring or text personalization.
- In the 1.16 **source candidate**, language layouts include English, Spanish, French and German; hold the globe for options and one-handed layout. Local optional completion comes from a small static vocabulary and only the current composed word. No automatic correction, learned dictionary or swipe-to-type is claimed.
- The candidate utility row has language, edit/clipboard, on-device dictation, offline Read and lower-keyboard actions. The keyboard delegates explicit cut/copy/paste to the active editor, never reads the clipboard or records history. Dictation asks for Android microphone permission only after a Mic tap and uses Android’s on-device recognizer exclusively. Read requires an explicit selection and an installed offline TTS voice; it never sends text to a network voice. Dictation, selection read, rich content and editing tools are withheld in password/private fields.

### Protection and device settings
- Opens real Android default Home, keyboard, security, network/VPN, wallpaper, system update and vibration settings.
- Choose an already installed protection provider and open its own interface. Displays a read-only view of Android's active network VPN transport.
- **This APK is a launcher, not a replacement for Android firmware or its security model.** It requests only `VIBRATE`, `ACCESS_NETWORK_STATE` and, from 1.15, `REQUEST_DELETE_PACKAGES` (so that holding an app can offer Android's own uninstall question). The 1.16 source candidate additionally declares `RECORD_AUDIO` for microphone permission requested after an explicit Mic tap. It has no `INTERNET` permission, and does not activate a device-wide firewall, PQC encryption or private remote network.

## Get started

1. [Download the APK](https://github.com/ronininc/ronin-os/raw/refs/heads/main/downloads/Ronin-Home.apk) and install through Android's normal package installer.
2. Open **Ronin Home**, then open **Ronin Settings → Default Home** and select Ronin in Android's Home app chooser.
3. Set your wallpaper and grid. Use **Favorites home** or **Left tray / Right tray** to customize shortcuts.
4. To use the keyboard in other apps, select **Enable Ronin Keyboard**, then **Choose keyboard** in Ronin Settings.
5. To restore your previous launcher or keyboard, use Android's corresponding default-app/input-method settings.

## Verification and known limits

The exact published APK is signed and independently re-downloadable. A fresh Android 35 source compile generated identical DEX and resource/manifest/asset bytes; **83/83 local regression checks passed**. The API 37 emulator subsequently confirmed cold launch, horizontal swipes, swipe-up search, native keyboard rendering, Settings, four configured side shortcuts and **all four dock targets opening**. It also confirmed Android's widget picker and an [optional native Analog Clock widget](docs/screenshots/ronin-home-1.14/widget-analog-result.png).

Not everything is proven on a physical phone. The emulator Battery widget reported “Couldn't add widget,” and the system navigation indicator can overlap bottom keyboard controls on that emulator. Real Pixel gesture feel, haptics, physical controller behavior, GIF insertion in third-party editors, wallpaper persistence on device, live home-node metrics and device-wide PQC remain unverified. No fake telemetry or live backend is included.

- [Fresh 83-check build receipt](review/ronin-home-local/build-review/TEST-RECEIPT-1.14.txt)
- [Actual emulator test receipt and known limitations](review/ronin-home-local/build-review/EMULATOR-1.14-RECEIPT.md)
- [Screenshot digests](docs/screenshots/ronin-home-1.14/screenshots-manifest.json)

## Source and contributions

- [Ronin Home 1.14 source and revision notes](review/ronin-home-local/README.md)
- [Android launcher implementation](review/ronin-home-local/src)
- [Local regression tests](review/ronin-home-local/tests), run on every change together with a build: `review/ronin-home-local/build.sh`
- [Download details and checksum](downloads/README.md)

The repository separately retains Android assistant and native transport source and design references. Those components are not bundled in this Ronin Home APK; see [native source instructions](native/README.md). No Kingmaker or Solomon compute runtime, model weights, private deployment settings, live enrollment or release signing credentials are distributed in the launcher.

## The Ronin family

Every public app works on its own. None of them needs the Launcher. Where an app has an account, it is your email address.

| App | What it does | How to get it |
|---|---|---|
| Kingmaker | A voice-driven agent that runs on your own computer | [Public repo](https://github.com/ronininc/kingmaker). Free for independent creators; companies need a paid licence |
| Scripture Armor | Seals your files, reads code for flaws, and keeps apps out of your personal information | [Public repo](https://github.com/ronininc/scripture-armor). The app is free |
| Brain Library | Which local AI models work best on which Mac, with the benchmarks | [Public repo](https://github.com/ronininc/kingmaker-brain-library) |
| Skill Library | 197 reusable build skills for coding agents | [Public repo](https://github.com/ronininc/ronin-skill-library) |
| **Ronin Home** (this one) | An Android home screen and keyboard | [Public repo](https://github.com/ronininc/ronin-os). Open source |
| Ronin Launcher | One place to install and set up every Ronin app, and to reach your computer from your phone | Private. Ronin installs it for you, [by appointment](https://www.ronininc.org/schedule/) |
| Solomon | The paid layer on top: takes the request in, checks the result, hands it over | Private. Comes with the Launcher |

Ronin Inc charges when you want us to set things up and configure them for you.

## License

Ronin Inc.'s launcher code is licensed under [Apache License 2.0](LICENSE). See [NOTICE](NOTICE). Commercial and noncommercial use, modification and redistribution are permitted under the license's terms. Bundled Microsoft Fluent Emoji artwork remains [MIT-licensed](review/ronin-home-local/assets/emoji/LICENSE.txt); [asset provenance](review/ronin-home-local/assets/emoji/SOURCE.json) is included. Other third-party components retain their own licenses. The launcher license does not extend to separately distributed Studio services, Kingmaker or Solomon backends, model weights or private release tooling.

### 1.17 source / separate test-copy QA (not a public release)

Hold an app-grid icon until it jiggles and corner X buttons appear, keep
holding and drag directly to another icon, then let go to reorder. The other
icons shift into place. Hold at a screen side to turn to another app page while
dragging. Tap **Done** or Back to finish. The arrangement persists in Home's
existing order preference. Tap an X to explicitly choose **Remove from Home
(keep installed)** or, where Android allows it, **Uninstall app (Android
confirmation)**. Search can find hidden apps and its long-press menu offers
**Add back to Home**. Android system apps and Ronin Settings retain their
appropriate protection. The visual jiggle follows Android's reduced-motion
setting and Home's own motion preference. The existing production package,
permissions, keyboard and published download are unchanged.

See [the 1.17 isolated emulator receipt](review/ronin-home-local/build-review/EMULATOR-1.17-RECEIPT.md).
