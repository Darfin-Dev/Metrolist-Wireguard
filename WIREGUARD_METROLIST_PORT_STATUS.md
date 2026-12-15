# MetroList WireGuard integration status

This source tree now includes a process-local Rust/BoringTun engine bridge, JNI build hook, Android Keystore-backed profile storage, startup restoration, and a dynamic Java ProxySelector for HTTP(S) requests. The settings toggle starts/stops the engine without killing the app process.

## Scope and limitations
- This is the SimpMusic-style app-local HTTP proxy architecture, not Android `VpnService`; it does not route other apps or all device traffic.
- HTTP(S) clients that use the JVM default `ProxySelector` after startup can use the local proxy. Clients with explicit proxy settings, independent native sockets, UDP, or separately managed network stacks may bypass it.
- The selector fails closed for HTTP(S) while enabled and the local proxy is unavailable. Non-HTTP(S) schemes are not routed by this selector.
- The engine starts asynchronously on app startup when the persisted enabled flag is true.
- No claim of successful compilation, handshake, or real-device traffic routing is made in this archive. Build and runtime verification are still required.

## Native build
`androidApp`'s `preBuild` task runs `native/build-wireguard-android.sh`, which expects Rust stable, `cargo-ndk`, Android SDK command-line tools, and the NDK pinned by the MetroList version catalog (`30.0.16248370`).
