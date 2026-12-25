<!-- on offer -->
# Ronin Home 1.14 for Android

Current signed public launcher download: [Ronin-Home.apk](https://github.com/ronininc/ronin-os/raw/refs/heads/main/downloads/Ronin-Home.apk).
Package: `org.ronininc.home`; version code 15, version name 1.14-local. Android 12 (API 31) or newer.
<!-- end -->

The launcher is a separate local-only app: Mission Command, selectable favorites, app pages, swipe-up app search, native Phone/Messages/Browser/Camera dock, custom photo wallpaper, side shortcuts, settings, keyboard, emoji and GIF picker. Choose the standard Android Home or input-method role yourself. The Home Node widget needs a separately installed, configured provider. No live AI backend, device-wide firewall or PQC coverage is included or asserted.

<!-- page downloads -->
Evidence: [fresh source/packaging audit](../review/ronin-home-local/build-review/TEST-RECEIPT-1.14.txt), [SHA-256](Ronin-Home.apk.sha256). The exact signed package passed compile/signature and 83 local checks. The API 37 emulator subsequently verified cold launch, search and keyboard rendering, Settings, side trays, all four native dock app launches and an Analog Clock widget. One Battery provider failed to render; physical-device visuals, haptics and live Studio telemetry remain unverified. See the [emulator receipt](../review/ronin-home-local/build-review/EMULATOR-1.14-RECEIPT.md). This is not a full Android firmware replacement.
<!-- end -->

License: [Apache-2.0](../LICENSE) for Ronin-owned code and [NOTICE](../NOTICE). Included Microsoft Fluent Emoji images retain their [MIT license](../review/ronin-home-local/assets/emoji/LICENSE.txt) and [source attribution](../review/ronin-home-local/assets/emoji/SOURCE.json). No signing private key is distributed.
