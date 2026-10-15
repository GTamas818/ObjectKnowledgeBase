/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.screen

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import hu.bme.aut.arobjectdetection.java.data.settings.SettingsRepository
import hu.bme.aut.arobjectdetection.java.ui.viewmodel.SettingsViewModel
import hu.bme.aut.arobjectdetection.ml.R
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun testSettingsScreenDisplaysAllSections() {
        val settingsRepository = mockk<SettingsRepository>(relaxed = true)
        val viewModel = SettingsViewModel(settingsRepository)

        composeTestRule.setContent {
            SettingsScreen(
                viewModel = viewModel,
                onBack = {}
            )
        }

        // Verify sections and titles exist
        composeTestRule.onNodeWithText(context.getString(R.string.settings_title)).assertExists()
        composeTestRule.onNodeWithText("Marker Points").assertExists()
        composeTestRule.onNodeWithText("Label Texts").assertExists()
        composeTestRule.onNodeWithText("3D Arrow Object").assertExists()
        composeTestRule.onNodeWithText("AI Assistant Mode").assertExists()
        composeTestRule.onNodeWithText("Auto (Cloud + Fallback)").assertExists()
        composeTestRule.onNodeWithText("Offline Only").assertExists()
    }

    @Test
    fun testSettingsScreenAiModeClick() {
        val settingsRepository = mockk<SettingsRepository>(relaxed = true)
        val viewModel = SettingsViewModel(settingsRepository)

        composeTestRule.setContent {
            SettingsScreen(
                viewModel = viewModel,
                onBack = {}
            )
        }

        // Click "Offline Only" chip
        composeTestRule.onNodeWithText("Offline Only").performClick()
        composeTestRule.waitForIdle()

        // Verify chip exists and can be clicked
        composeTestRule.onNodeWithText("Offline Only").assertExists()
    }
}
