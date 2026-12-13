# App-local mesh transport

This Go module builds the Android native transport AAR. Use the pinned
dependencies in `go.mod` and `go.sum`, Go 1.27.5, Android NDK r27d, JDK 21,
Android SDK platform 35, and gomobile/gobind
`v0.0.0-20261210021432-8278c22f72ca`.

From this directory, with the SDK and NDK configured:

```sh
mkdir -p ../app/libs
gomobile bind -target=android/arm64 -androidapi 28 \
  -ldflags="-s -w -extldflags=-Wl,-z,max-page-size=16384" \
  -o ../app/libs/ronin-nativepeer.aar ./nativepeer
```

The result is for ARM64 Android; it is not a prebuilt artifact supplied by
this repository. This app-local transport grants no device-wide VPN or
administrator access. A Studio connection requires separate enrollment
and authorization on that Studio.
