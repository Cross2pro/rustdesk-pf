package com.cross2pro.rustdeskpf

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** Persisted tunnel settings. Secrets stay on-device; never bake them into the APK. */
class Prefs(ctx: Context) {
    private val sp: SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var server: String
        get() = sp.getString(KEY_SERVER, "") ?: ""
        set(v) = sp.edit { putString(KEY_SERVER, v.trim()) }

    var key: String
        get() = sp.getString(KEY_KEY, "") ?: ""
        set(v) = sp.edit { putString(KEY_KEY, v.trim()) }

    var relay: String
        get() = sp.getString(KEY_RELAY, "") ?: ""
        set(v) = sp.edit { putString(KEY_RELAY, v.trim()) }

    var api: String
        get() = sp.getString(KEY_API, "") ?: ""
        set(v) = sp.edit { putString(KEY_API, v.trim()) }

    var apiHost: String
        get() = sp.getString(KEY_API_HOST, "") ?: ""
        set(v) = sp.edit { putString(KEY_API_HOST, v.trim()) }

    var accountUser: String
        get() = sp.getString(KEY_USER, "") ?: ""
        set(v) = sp.edit { putString(KEY_USER, v.trim()) }

    var accountPassword: String
        get() = sp.getString(KEY_ACCOUNT_PASSWORD, "") ?: ""
        set(v) = sp.edit { putString(KEY_ACCOUNT_PASSWORD, v) }

    var peerId: String
        get() = sp.getString(KEY_PEER_ID, "") ?: ""
        set(v) = sp.edit { putString(KEY_PEER_ID, v.filter { !it.isWhitespace() }) }

    var peerPassword: String
        get() = sp.getString(KEY_PEER_PASSWORD, "") ?: ""
        set(v) = sp.edit { putString(KEY_PEER_PASSWORD, v) }

    var localPort: Int
        get() = sp.getInt(KEY_LOCAL_PORT, 2222)
        set(v) = sp.edit { putInt(KEY_LOCAL_PORT, v.coerceIn(1024, 65535)) }

    var remoteHost: String
        get() = sp.getString(KEY_REMOTE_HOST, "127.0.0.1") ?: "127.0.0.1"
        set(v) = sp.edit { putString(KEY_REMOTE_HOST, v.trim().ifEmpty { "127.0.0.1" }) }

    var remotePort: Int
        get() = sp.getInt(KEY_REMOTE_PORT, 22)
        set(v) = sp.edit { putInt(KEY_REMOTE_PORT, v.coerceIn(1, 65535)) }

    var forceRelay: Boolean
        get() = sp.getBoolean(KEY_FORCE_RELAY, false)
        set(v) = sp.edit { putBoolean(KEY_FORCE_RELAY, v) }

    var autoStartOnBoot: Boolean
        get() = sp.getBoolean(KEY_AUTO_BOOT, false)
        set(v) = sp.edit { putBoolean(KEY_AUTO_BOOT, v) }

    fun isConfigured(): Boolean =
        server.isNotBlank() && key.isNotBlank() && peerId.isNotBlank() && peerPassword.isNotBlank()

    companion object {
        private const val PREFS = "rustdesk_pf"
        private const val KEY_SERVER = "server"
        private const val KEY_KEY = "key"
        private const val KEY_RELAY = "relay"
        private const val KEY_API = "api"
        private const val KEY_API_HOST = "api_host"
        private const val KEY_USER = "account_user"
        private const val KEY_ACCOUNT_PASSWORD = "account_password"
        private const val KEY_PEER_ID = "peer_id"
        private const val KEY_PEER_PASSWORD = "peer_password"
        private const val KEY_LOCAL_PORT = "local_port"
        private const val KEY_REMOTE_HOST = "remote_host"
        private const val KEY_REMOTE_PORT = "remote_port"
        private const val KEY_FORCE_RELAY = "force_relay"
        private const val KEY_AUTO_BOOT = "auto_boot"
    }
}
