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
        val viewModel = SettingsViewModel(settingsRepository, context)

        composeTestRule.setContent {
            SettingsScreen(
                viewModel = viewModel,
                onBack = {}
            )
        }

        // Verify sections and titles exist
        composeTestRule.onNodeWithText(context.getString(R.string.settings_title)).assertExists()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_marker_points)).assertExists()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_label_texts)).assertExists()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_arrow_object)).assertExists()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_ai_mode)).assertExists()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_ai_auto)).assertExists()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_ai_offline_only)).assertExists()
    }

    @Test
    fun testSettingsScreenAiModeClick() {
        val settingsRepository = mockk<SettingsRepository>(relaxed = true)
        val viewModel = SettingsViewModel(settingsRepository, context)

        composeTestRule.setContent {
            SettingsScreen(
                viewModel = viewModel,
                onBack = {}
            )
        }

        // Click "Offline Only" chip
        composeTestRule.onNodeWithText(context.getString(R.string.settings_ai_offline_only)).performClick()
        composeTestRule.waitForIdle()

        // Verify chip exists and can be clicked
        composeTestRule.onNodeWithText(context.getString(R.string.settings_ai_offline_only)).assertExists()
    }
}
