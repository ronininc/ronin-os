# Build Ronin OS from source

Use JDK 17 or newer, Android SDK platform 35, and a Gradle 8.x version
compatible with Android Gradle Plugin 8.9.2. Set `ANDROID_HOME` to your
Android SDK. Obtain build dependencies from the repositories in
[`settings.gradle`](settings.gradle).

1. Build the app-local native library as described in
   [`mesh-native/README.md`](mesh-native/README.md), placing it at
   `app/libs/ronin-nativepeer.aar`. The AAR is not shipped in this repository.
2. From this directory, run `gradle :app:assembleDebug`. The debug APK is
   generated under `app/build/outputs/apk/debug/`.
3. Install your own debug build on a test device. In Android Settings, choose
   Ronin as Home or Digital assistant if you want to test those roles.
   Permissions are requested separately. Use a compatible Pixel or emulator;
   the source includes paths that need newer Android APIs than the manifest
   minimum, and older Android releases have not been fully verified.

`verification/` has host checks for routing, roles and app policies.
`dock/` contains standalone JavaScript contract checks and reference-side
helpers; none configure a real company account.

This source build has a separate application ID. It is not an in-place
update to any privately signed APK. Do not copy signing files, managed
account settings, grants or credentials into this repository.
