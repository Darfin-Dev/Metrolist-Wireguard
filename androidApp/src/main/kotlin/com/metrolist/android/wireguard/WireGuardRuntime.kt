package com.metrolist.android.wireguard

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Owns the native engine for the lifetime of the MetroList process. */
internal object WireGuardRuntime {
    private const val PREFS = "metrolist_wireguard"
    private const val CONFIG_KEY = "encrypted_config"
    private const val ENABLED_KEY = "enabled_after_restart"
    private const val KEY_ALIAS = "metrolist_wireguard_config_v1"
    private val mutex = Mutex()
    private var handle: Long? = null
    private var activeConfig: String? = null

    fun installEarly(context: Context) {
        WireGuardProxySelector.install()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(ENABLED_KEY, false)) {
            // Set fail-closed before any asynchronous native startup or HTTP client creation.
            WireGuardProxyState.requireTunnel = true
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO).launch {
                runCatching { setEnabled(context, true) }
            }
        }
    }

    suspend fun setEnabled(context: Context, enabled: Boolean) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (!enabled) {
                WireGuardProxyState.requireTunnel = false
                WireGuardProxyState.localProxyPort = null
                handle?.let { runCatching { WireGuardNative.stop(it) } }
                handle = null
                activeConfig = null
                prefs.edit().putBoolean(ENABLED_KEY, false).apply()
                return@withLock
            }
            val encrypted = prefs.getString(CONFIG_KEY, null)
                ?: error("Import a WireGuard .conf profile first")
            val config = decryptConfig(encrypted)
            if (handle != null && activeConfig == config && WireGuardProxyState.localProxyPort != null) {
                prefs.edit().putBoolean(ENABLED_KEY, true).apply()
                return@withLock
            }
            WireGuardProxySelector.install()
            WireGuardProxyState.requireTunnel = true
            WireGuardProxyState.localProxyPort = null
            handle?.let { runCatching { WireGuardNative.stop(it) } }
            handle = null
            activeConfig = null
            WireGuardNative.check(config)?.let { error(it) }
            val result = WireGuardNative.start(config)
            require(result.size >= 2 && result[0] != 0L && result[1] in 1L..65535L) {
                "Native WireGuard returned an invalid proxy endpoint"
            }
            handle = result[0]
            activeConfig = config
            WireGuardProxyState.localProxyPort = result[1].toInt()
            prefs.edit().putBoolean(ENABLED_KEY, true).apply()
        }
    }

    fun encryptConfig(config: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        return Base64.encodeToString(cipher.iv + cipher.doFinal(config.toByteArray()), Base64.NO_WRAP)
    }

    private fun decryptConfig(encoded: String): String {
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        require(bytes.size > 12) { "Invalid encrypted WireGuard configuration" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        return cipher.doFinal(bytes.copyOfRange(12, bytes.size)).decodeToString()
    }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }
}
