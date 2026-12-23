# Ronin OS for Android

## Download for Android — Ronin Home 1.14

[**Download the signed APK**](https://github.com/ronininc/ronin-os/raw/refs/heads/main/downloads/Ronin-Home.apk) · [Download details and verification](downloads/README.md) · [SHA-256](downloads/Ronin-Home.apk.sha256)

The default downloadable APK is the standalone Ronin Home launcher for Android
12 or newer, with first-page Mission Command, a glass shortcut dock, horizontal
app pages, touch-driven motion, custom wallpaper, Settings and Ronin Keyboard.
Select it as Home using Android's standard settings. It does not replace
Android firmware, root the device, or grant blanket permissions.

- [Source and revision notes for the downloadable launcher](review/ronin-home-local/README.md)
- [Fresh 1.14 test receipt](review/ronin-home-local/build-review/TEST-RECEIPT-1.14.txt)
- [License: Apache 2.0](LICENSE)

The repository also retains its separate Android assistant/transport source
and design reference. Those components are not included in the downloadable
Ronin Home APK, and their separate source-build instructions are
[native/README.md](native/README.md). No models, private deployment settings
or release signing credentials are distributed.

## Access and connections

For the separate assistant source, Android grants Home, assistant, microphone, and notification access
separately. Select files through Android's file picker. The Studio receives
a file only after an explicit, scoped share over a configured and approved
connection. Changing the launcher does not grant access to other apps'
private data.

Company connection addresses in this source copy are reserved placeholders;
they do not enroll against a live CRM. A live Studio also needs its own
enrollment, permissions, and backend setup. This repository does not claim
that an unconfigured phone is paired or that third-party voice providers
are connected.

## License

The Ronin OS launcher source in this repository is licensed by Ronin Inc.
under [Apache License 2.0](LICENSE), which permits commercial and
noncommercial use, modification, and redistribution under its terms.
See [NOTICE](NOTICE) for attribution. Microsoft Fluent Emoji assets included in
the APK remain [MIT-licensed](review/ronin-home-local/assets/emoji/LICENSE.txt).
Third-party dependencies obtained during a build retain their own licenses. This license does not apply to
separately distributed Studio services, Kingmaker or Solomon backends,
model weights, or private release tooling.
