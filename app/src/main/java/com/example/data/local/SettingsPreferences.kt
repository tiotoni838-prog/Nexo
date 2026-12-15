package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "studio_settings")

data class StudioPreferences(
    val defaultAspectRatio: String = "16:9",
    val ttsSpeechRate: Float = 1.05f,
    val creatorStyle: String = "Dinámico y directo",
    val aiDepthMode: String = "PROFUNDO",
    val updateChannel: String = "BOTH",
    val remoteManifestUrl: String = "",
    val connectedConnectorIds: Set<String> = emptySet(),
)

class SettingsPreferences(private val context: Context) {
    private object Keys {
        val DEFAULT_ASPECT_RATIO = stringPreferencesKey("default_aspect_ratio")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val CREATOR_STYLE = stringPreferencesKey("creator_style")
        val AI_DEPTH_MODE = stringPreferencesKey("ai_depth_mode")
        val UPDATE_CHANNEL = stringPreferencesKey("update_channel")
        val REMOTE_MANIFEST_URL = stringPreferencesKey("remote_manifest_url")
        val CONNECTED_CONNECTORS = stringSetPreferencesKey("connected_connectors")
    }

    val preferencesFlow: Flow<StudioPreferences> = context.studioDataStore.data.map { prefs ->
        StudioPreferences(
            defaultAspectRatio = prefs[Keys.DEFAULT_ASPECT_RATIO] ?: "16:9",
            ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 1.05f,
            creatorStyle = prefs[Keys.CREATOR_STYLE] ?: "Dinámico y directo",
            aiDepthMode = prefs[Keys.AI_DEPTH_MODE] ?: "PROFUNDO",
            updateChannel = prefs[Keys.UPDATE_CHANNEL] ?: "BOTH",
            remoteManifestUrl = prefs[Keys.REMOTE_MANIFEST_URL] ?: "",
            connectedConnectorIds = prefs[Keys.CONNECTED_CONNECTORS] ?: emptySet(),
        )
    }

    suspend fun setDefaultAspectRatio(ratio: String) {
        context.studioDataStore.edit { it[Keys.DEFAULT_ASPECT_RATIO] = ratio }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.studioDataStore.edit { it[Keys.TTS_SPEECH_RATE] = rate }
    }

    suspend fun setCreatorStyle(style: String) {
        context.studioDataStore.edit { it[Keys.CREATOR_STYLE] = style }
    }

    suspend fun setAiDepthMode(mode: String) {
        context.studioDataStore.edit { it[Keys.AI_DEPTH_MODE] = mode }
    }

    suspend fun setUpdateChannel(channel: String) {
        context.studioDataStore.edit { it[Keys.UPDATE_CHANNEL] = channel }
    }

    suspend fun setRemoteManifestUrl(url: String) {
        context.studioDataStore.edit { it[Keys.REMOTE_MANIFEST_URL] = url.trim() }
    }

    suspend fun toggleConnectorActive(connectorId: String) {
        context.studioDataStore.edit { prefs ->
            val current = prefs[Keys.CONNECTED_CONNECTORS] ?: emptySet()
            prefs[Keys.CONNECTED_CONNECTORS] = if (connectorId in current) {
                current - connectorId
            } else {
                current + connectorId
            }
        }
    }

    suspend fun markConnectorActive(connectorId: String) {
        context.studioDataStore.edit { prefs ->
            val current = prefs[Keys.CONNECTED_CONNECTORS] ?: emptySet()
            prefs[Keys.CONNECTED_CONNECTORS] = current + connectorId
        }
    }
}
