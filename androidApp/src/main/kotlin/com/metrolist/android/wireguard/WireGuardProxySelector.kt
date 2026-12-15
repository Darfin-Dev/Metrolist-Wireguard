package com.metrolist.android.wireguard

import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI

/** Process-local HTTP(S) proxy routing. This is not Android's device-wide VpnService. */
internal object WireGuardProxyState {
    @Volatile var localProxyPort: Int? = null
    @Volatile var requireTunnel: Boolean = false
}

internal class WireGuardProxySelector private constructor() : ProxySelector() {
    companion object {
        val instance: WireGuardProxySelector by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { WireGuardProxySelector() }
        fun install() { ProxySelector.setDefault(instance) }
    }
    override fun select(uri: URI): List<Proxy> {
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return listOf(Proxy.NO_PROXY)
        val host = uri.host?.lowercase().orEmpty()
        if (host == "localhost" || host == "127.0.0.1" || host == "::1") return listOf(Proxy.NO_PROXY)
        val port = WireGuardProxyState.localProxyPort?.takeIf { it in 1..65535 }
        if (port == null && !WireGuardProxyState.requireTunnel) return listOf(Proxy.NO_PROXY)
        // Fail closed while starting or after a proxy failure; never fall back to DIRECT.
        return listOf(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", port ?: 1)))
    }
    override fun connectFailed(uri: URI?, socketAddress: SocketAddress?, error: IOException?) = Unit
}
