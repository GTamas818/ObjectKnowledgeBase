/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.settings

import android.content.Context
import android.graphics.Color
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

/**
 * Repository for managing app settings using Jetpack Preferences DataStore.
 */
class SettingsRepository(private val context: Context) {

    companion object {
        val MARKER_SIZE_KEY = floatPreferencesKey("marker_size")
        val MARKER_COLOR_KEY = intPreferencesKey("marker_color")
        val LABEL_SIZE_KEY = floatPreferencesKey("label_size")
        val LABEL_COLOR_KEY = intPreferencesKey("label_color")
        val ARROW_SIZE_KEY = floatPreferencesKey("arrow_size")
        val AI_MODE_KEY = stringPreferencesKey("ai_mode")
        val HAND_TRACKING_ENABLED_KEY = booleanPreferencesKey("hand_tracking_enabled")
    }

    val markerSize: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[MARKER_SIZE_KEY] ?: 1.0f
    }

    val markerColor: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[MARKER_COLOR_KEY] ?: Color.BLUE
    }

    val labelSize: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[LABEL_SIZE_KEY] ?: 14f
    }

    val labelColor: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[LABEL_COLOR_KEY] ?: Color.WHITE
    }

    val arrowSize: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[ARROW_SIZE_KEY] ?: 1.0f
    }

    val aiMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[AI_MODE_KEY] ?: "AUTO" // "AUTO" or "OFFLINE_ONLY"
    }

    val handTrackingEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[HAND_TRACKING_ENABLED_KEY] ?: false
    }

    suspend fun updateMarkerSize(size: Float) {
        context.dataStore.edit { prefs -> prefs[MARKER_SIZE_KEY] = size }
    }

    suspend fun updateMarkerColor(color: Int) {
        context.dataStore.edit { prefs -> prefs[MARKER_COLOR_KEY] = color }
    }

    suspend fun updateLabelSize(size: Float) {
        context.dataStore.edit { prefs -> prefs[LABEL_SIZE_KEY] = size }
    }

    suspend fun updateLabelColor(color: Int) {
        context.dataStore.edit { prefs -> prefs[LABEL_COLOR_KEY] = color }
    }

    suspend fun updateArrowSize(size: Float) {
        context.dataStore.edit { prefs -> prefs[ARROW_SIZE_KEY] = size }
    }

    suspend fun updateAiMode(mode: String) {
        context.dataStore.edit { prefs -> prefs[AI_MODE_KEY] = mode }
    }

    suspend fun updateHandTrackingEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[HAND_TRACKING_ENABLED_KEY] = enabled }
    }
}
