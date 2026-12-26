# Ronin Home 1.16 native keyboard viewport QA

## Exact build
- Package: org.ronininc.home.test (isolated QA only), version 1.16-local, code 17.
- Existing QA certificate SHA-256: 4b7b1e05a2dd83c08d43a0745a43bd241132b552a84f169e74b0be1ad4f8f621. No new signing key was generated. This is not the production org.ronininc.home signing identity.
- Final QA APK SHA-256: 8168e4988b45847a4a6d2263e4f40b97cd11a2026b6ddc65e4549733ccc33af0.
- Official build script, JDK 17, SDK platform/build tools 35: 280/280 checks passed, including 44 keyboard policy assertions. APK signature v3 and 16 KB alignment verified.
- Official Android 37 Google APIs 16 KB ARM64 SDK image restored on the Studio. Dedicated read-only emulator; no physical phone or personal editor. Package under test actually installed, selected as Android's input method, and interacted with through screen taps in a permission-free synthetic Android EditText fixture.

## Viewport results and fixes
- Default portrait 1280×2856, density 480, Android gesture navigation mode 2. Letters, both symbol pages, emoji panel and bottom utility row fit. Initial UI had Android's system globe touching the lower utility border; the revised 42dp navigation floor plus margin leaves the OS controls entirely below the utility row. The opaque charcoal background maintains contrast over a white editor.
- Narrow portrait 720×1600, density 360 (320dp width), all keys and utilities fit; no navigation overlap. Synthetic Spanish input typed on this viewport.
- Narrow landscape 1600×720, density 360 (320dp height). Initial fit concealed active editor; compact 26dp key/utility rows, 18dp suggestions, 36dp nav floor and adaptive label sizing leave the focused editor visible and labels unclipped. Actual landscape taps yielded the exact expected "hola". Gesture controls are below the utility row. Orientation and display overrides restored afterward.
- Accent popup initially appeared near the bottom because screen coordinates were used in the IME window. Anchoring it directly above the held key fixed the position; an accented character was inserted.
- Final synthetic portrait/landscape screenshots and local receipts were captured on Studio (not included in the distributed source or APK).

## Runtime interactions
- 11 sequential real touchscreen injection commands, elapsed 0.09s in the shell, produced the exact "hello world" in the final build: no missing or duplicate characters. This is a synthetic burst check, not a claim about physical touchscreen latency.
- Space drag then typed x moved the cursor and produced "hello worlxd" exactly.
- Local completion of the explicit prefix "hel", selection of "hello", Spanish language switch, ñ and long-press á, one-handed right option, native phone number layout, and withheld rich actions in empty synthetic password and private fields exercised. No password content was entered or read.
- Editor-delegated select-all/copy/end/paste produced "hello worldhello world" exactly; cut emptied the synthetic editor. No clipboard contents were read by the keyboard itself.
- Emoji inserted in the synthetic editor; local Android file picker selected a newly created 35-byte synthetic GIF. Explicit Insert sent a real Android content grant and the fixture verified the GIF signature and reported "GIF received through Android content grant".
- Read aloud on explicit synthetic selection chose an offline installed voice, displayed the reading state and completed; emulator audio was disabled, so acoustic output remains unverified. Mic opened the explicit on-device dictation permission explanation and was declined; no microphone recording or spoken transcription occurred. Physical speech, real-device haptics and target-editor compatibility still require owner acceptance.

No production deployment, account, user data, safety permissions, signer, firmware, or public download was changed. The test-only APK is not an in-place update to public Ronin Home 1.14.
