# Ronin Home 1.14 — Android emulator acceptance, 23 December 2026 UTC

Public APK SHA-256: `1ae27ab0cbe23aad8bb807bae172b5616840640f77e43b08fe51040a4afab0a4`. Exact public file downloaded and verified before installing. Dedicated nonpersistent API 37 arm64 Android emulator, screen 1280×2856, density 480. Images are actual device screenshots, scaled proportionally to 1800px high for the README; no invented UI, compositing, private account screenshots or live home-node data.

- Cold launch: success, actual Mission Command.
- Horizontal swipe: app grid appears, fixed dock intact.
- Swipe-up search: types Camera and displays matching installed app while the Ronin IME is selected; wallpaper visible.
- Settings: opens and scrolls; side shortcut selection persists; opened left tray with four selected example apps.
- Dock intents: Phone opened Android Dialer; Messages opened installed Messages sign-in screen; Browser opened Chrome first-run screen; Camera opened native camera. No call, message, browser navigation, login or image capture performed.
- Native widget picker opens, Analog Clock provider configured and rendered in the Home Node slot (optional example, not a default clock or Studio connection). Battery provider displayed "Couldn't add widget" on this emulator. Not all installed providers work.
- Still unresolved: physical Pixel haptic feel, actual controller/external keyboard, phone camera hardware, GIF insertion into other apps, photo import persistence on a physical device, home-node telemetry and device-wide PQC/firewall. API 37 emulator screenshot showed system navigation indicator and keyboard controls close/overlapping at bottom; device-specific inset handling needs follow-up.
- Third-party app icons and widget appearances are native installed-app UI shown only in screenshots; they are not bundled product assets.
- No real account or app contents used. Session terminated after verification.
