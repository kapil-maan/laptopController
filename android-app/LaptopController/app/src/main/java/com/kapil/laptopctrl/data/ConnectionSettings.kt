// data/ConnectionSettings.kt
package com.kapil.laptopctrl.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class ServerConfig(
    val ip: String = "",
    val port: Int = 8765,
    val token: String = "",
    val isConfigured: Boolean = false
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val IP_KEY = stringPreferencesKey("server_ip")
    private val PORT_KEY = intPreferencesKey("server_port")
    private val TOKEN_KEY = stringPreferencesKey("auth_token")

    val serverConfig: Flow<ServerConfig> = context.dataStore.data.map { prefs ->
        ServerConfig(
            ip = prefs[IP_KEY] ?: "",
            port = prefs[PORT_KEY] ?: 8765,
            token = prefs[TOKEN_KEY] ?: "",
            isConfigured = (prefs[IP_KEY] ?: "").isNotEmpty()
        )
    }

    suspend fun saveConfig(config: ServerConfig) {
        context.dataStore.edit { prefs ->
            prefs[IP_KEY] = config.ip
            prefs[PORT_KEY] = config.port
            prefs[TOKEN_KEY] = config.token
        }
    }
}