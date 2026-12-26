# Ronin Home 1.17 edit interaction — Studio isolated QA

## Exact build

- Source stacked on 1.16 review (#6) and preserves the keyboard code.
- Android SDK platform and build tools 35, JDK17; 296/296 local build checks,
  including 15 pure order/eligibility tests and 44 existing keyboard tests.
- Android lint CLI run with the actual compiled classpath on both 1.16 and
  1.17: identical 1 error and 6 warnings, zero new diagnostics. Existing fatal
  HardcodedDebugMode is explicit android:debuggable=false in the custom
  non-Gradle build; existing warnings are old target API, data extraction
  rule suggestion, and four allocation warnings in FavoriteCard.
- Test-only signed APK package org.ronininc.home.test, version 1.17-local,
  code18, size 1,022,762 bytes, SHA-256
  `26d3262e566f34e12c65a3c676d1267371575e8e426ffe5947a0d696305501b3`.
  Existing 1.16 QA certificate unchanged:
  `4b7b1e05a2dd83c08d43a0745a43bd241132b552a84f169e74b0be1ad4f8f621`.
  APK v3 signature and 16KiB ZIP alignment verified.
- Production package org.ronininc.home unsigned 1.17:
  SHA-256 `ee07fc3b41a70985be237cac61e8b6125524bbf8de6ac98f3bcacccc2a18582f`.
  Original public signer unavailable; do not install as production update.
  No keys, APKs, fixture binaries, or changes to public download in this PR.

## Actual Android interactions

Official API37 ARM64 Google APIs AVD, emulator-5572, 1280x2856 pixels at 480dpi.
A separate synthetic fixture package org.ronininc.home.editfixture added 20
launcher-only QA icons to force multiple app-grid pages. First installed
1.16 QA, then updated to 1.17 with same QA signer. No device data reset.

- **PASS** long hold then release: persistent edit mode, visible per-icon X
  controls and Done. Own Settings has no remove X.
- **PASS** direct Android touchscreen drag-and-drop from normal (not yet
  editing) mode: held QA Icon 02 until native drag then dropped after another
  icon; neighboring icons shifted. No app launched.
- **PASS** direct held drag to right edge, dwell to app page 2, then move and
  release: QA Icon 02 shifted onto page 2 ahead of QA Icon 11; QA Icon 10
  shifted onto the prior page. Force-stop/relaunch preserved layout.
- **PASS** exact final build upgrade preserved the already-reordered page.
  Final direct drag changed page2 order to 11,12,02,13; hold to left edge
  then drop shifted QA Icon 02 back to page1 after QA Icon 03.
- **PASS** corner X offers Remove from Home (keep installed), Uninstall app
  (Android confirmation), App info, Cancel. On synthetic fixture, uninstall
  opens actual Google Android Package Installer confirmation; Cancel leaves
  the package installed. Calendar system app only offers remove and info,
  no uninstall.
- **PASS** remove synthetic QA Icon 02 from Home only; fixture app remains
  installed. Force-stop/relaunch preserves hidden state; native Search finds
  it, hold Search result -> Add back to Home -> icon restored in its saved
  order (QA01, QA03, QA02, QA04).
- **PASS** actual jiggle motion: final icon crop successive frame differences
  with Android animator duration scale 1.0 (322.75, 29.1265, 433.118 pixel
  equivalents); exact same crop with scale 0 (0, 0, 0). Corner X appears
  with reduced motion too. No system setting left modified.
- **PASS** final page display fits whole app-grid, Done and dock above system
  navigation. Touch target = 48dp independently from animated icon.
  Existing keyboard byte sources remain unchanged; this task was launcher
  gesture QA, not a fresh IME/talkback physical-device benchmark.

Only synthetic fixture was uninstalled; actual Ronin Home test package left
installed and force-stopped. No real apps or personal data uninstalled.
Original emulator animator setting restored (unset). Physical Pixel update,
gesture timing on physical hardware, live device haptics/voice and production
signer remain gated. This is source-only QA, not a public 1.14 update.
