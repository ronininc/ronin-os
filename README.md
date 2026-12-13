# Ronin OS for Android

Ronin OS is an open-source Android launcher and assistant harness. It can
be selected as the default Home app and digital assistant. It does not
replace Android firmware, root the device, or acquire blanket permissions.

This repository contains Android and native transport source, a screen
design reference, and test fixtures. It does not distribute a signed APK,
models, product logos from other vendors, private deployment settings, or
release signing credentials. A local source build uses its own app ID and
does not upgrade Ronin's privately distributed launcher.

- [Build and test the launcher](native/README.md)
- [Build the native transport](native/mesh-native/README.md)
- [License: Apache 2.0](LICENSE)

## Access and connections

Android grants Home, assistant, microphone, and notification access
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
See [NOTICE](NOTICE) for attribution. Third-party dependencies obtained
during a build retain their own licenses. This license does not apply to
separately distributed Studio services, Kingmaker or Solomon backends,
model weights, or private release tooling.
