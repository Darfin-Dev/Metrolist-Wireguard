package com.metrolist.android.wireguard

/** JNI bridge to the Rust/BoringTun local HTTP proxy engine. */
internal object WireGuardNative {
    init { System.loadLibrary("metrolist_wireguard") }
    external fun check(config: String): String?
    /** Returns [nativeHandle, localHttpProxyPort]. */
    external fun start(config: String): LongArray
    external fun stop(handle: Long): Boolean
    external fun status(handle: Long): String
}
