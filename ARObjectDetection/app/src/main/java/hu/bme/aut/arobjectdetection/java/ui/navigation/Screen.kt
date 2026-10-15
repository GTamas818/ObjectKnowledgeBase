/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

sealed interface Screen : NavKey {
    @Serializable
    data object AR : Screen
    
    @Serializable
    data class Info(
        val modelName: String,
        val modelVersion: String,
        val detectedLabels: List<String>,
        val highlightedLabel: String? = null
    ) : Screen

    @Serializable
    data class Chat(
        val label: String,
        val displayName: String,
        val description: String?,
        val documentPaths: List<String>,
        val sessionId: String
    ) : Screen

    @Serializable
    data object Settings : Screen
}
