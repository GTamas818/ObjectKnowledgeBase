/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.screen

import android.content.Context
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import hu.bme.aut.arobjectdetection.java.data.ai.DownloadState
import hu.bme.aut.arobjectdetection.java.data.ai.ModelDownloadManager
import hu.bme.aut.arobjectdetection.java.data.settings.SettingsRepository
import hu.bme.aut.arobjectdetection.java.ui.viewmodel.SettingsViewModel
import hu.bme.aut.arobjectdetection.ml.R
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModelDownloadAndSettingsTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun testModelDownloadDialogAppearsWhenNotInstalled() {
        val downloadManager = mockk<ModelDownloadManager>(relaxed = true)
        every { downloadManager.isModelInstalled() } returns false
        every { downloadManager.downloadState } returns MutableStateFlow(DownloadState.Idle)

        composeTestRule.setContent {
            ModelDownloadDialog(
                downloadManager = downloadManager,
                onDismiss = {}
            )
        }

        // Verify download dialog appears with title
        composeTestRule.onNodeWithText(context.getString(R.string.download_dialog_title)).assertExists()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_install)).assertExists()
    }

    @Test
    fun testSettingsMenuModelManagementAndAlert() {
        val settingsRepository = mockk<SettingsRepository>(relaxed = true)
        every { settingsRepository.aiMode } returns flowOf("AUTO")
        every { settingsRepository.markerSize } returns flowOf(1.0f)
        every { settingsRepository.markerColor } returns flowOf(Color.BLUE)
        every { settingsRepository.labelSize } returns flowOf(14f)
        every { settingsRepository.labelColor } returns flowOf(Color.WHITE)
        every { settingsRepository.arrowSize } returns flowOf(1.0f)

        val viewModel = SettingsViewModel(settingsRepository, context)

        composeTestRule.setContent {
            SettingsScreen(
                viewModel = viewModel,
                onBack = {}
            )
        }

        // Verify local model section exists
        composeTestRule.onNodeWithText(context.getString(R.string.settings_local_model)).assertExists()

        // Click Offline Only filter chip when model is not installed -> triggers alert
        composeTestRule.onNodeWithText(context.getString(R.string.settings_ai_offline_only)).performClick()
        composeTestRule.waitForIdle()

        // Verify alert title appears
        composeTestRule.onNodeWithText(context.getString(R.string.settings_model_missing_title)).assertExists()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_model_missing_message)).assertExists()
    }
}
