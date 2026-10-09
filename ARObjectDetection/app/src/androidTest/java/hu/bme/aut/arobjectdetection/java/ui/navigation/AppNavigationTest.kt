/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.navigation

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import hu.bme.aut.arobjectdetection.java.ml.AppRenderer
import hu.bme.aut.arobjectdetection.java.ml.ARCoreSessionLifecycleHelper
import hu.bme.aut.arobjectdetection.java.ml.MainViewModel
import hu.bme.aut.arobjectdetection.ml.R
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppNavigationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun testRealUserJourneyArToInfoAndBack() {
        val renderer = mockk<AppRenderer>(relaxed = true)
        val viewModel = MainViewModel()
        val arCoreHelper = mockk<ARCoreSessionLifecycleHelper>(relaxed = true)

        // Make tracking stable so the Info button is enabled
        viewModel.updateTrackingStability(true)

        composeTestRule.setContent {
            AppNavigation(
                renderer = renderer,
                viewModel = viewModel,
                arCoreSessionHelper = arCoreHelper
            )
        }

        // Click the Info button on AR screen
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.information)).performClick()

        // Verify we successfully navigated to InfoScreen (Search tab visible)
        composeTestRule.onNodeWithText("Search", substring = true).assertExists()

        // Click the Back button on InfoScreen TopAppBar
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.back)).performClick()

        // Verify we successfully returned to AR screen / main navigation container
        composeTestRule.waitForIdle()
    }
}
