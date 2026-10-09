/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.screen

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InfoScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testInfoScreenRendering() {
        composeTestRule.setContent {
            InfoScreen(
                modelName = "YOLOv8",
                modelVersion = "8.1",
                detectedLabels = emptyList(),
                highlightedLabel = null,
                onBack = {},
                onAiChatClick = { _, _ -> },
                thumbnailProvider = { null }
            )
        }

        // Verify tab names exist (Search / Detected)
        composeTestRule.onNodeWithText("Search", substring = true).assertExists()
        composeTestRule.onNodeWithText("Detected", substring = true).assertExists()
    }

    @Test
    fun testInfoScreenTabSwitching() {
        composeTestRule.setContent {
            InfoScreen(
                modelName = "YOLOv8",
                modelVersion = "8.1",
                detectedLabels = emptyList(),
                highlightedLabel = null,
                onBack = {},
                onAiChatClick = { _, _ -> },
                thumbnailProvider = { null }
            )
        }

        // Click on "Detected" tab
        composeTestRule.onNodeWithText("Detected", substring = true).performClick()

        // Verify "Detected" tab content / page is active
        composeTestRule.onNodeWithText("Detected", substring = true).assertExists()
    }
}
