/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.screen

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.data.repository.KnowledgeRepository
import hu.bme.aut.arobjectdetection.java.data.repository.RepositoryResult
import hu.bme.aut.arobjectdetection.java.ml.AppRenderer
import hu.bme.aut.arobjectdetection.java.ml.ARCoreSessionLifecycleHelper
import hu.bme.aut.arobjectdetection.java.ml.MainViewModel
import hu.bme.aut.arobjectdetection.ml.R
import io.mockk.coEvery
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ARScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun testMainViewModelInitialStateForAR() {
        val viewModel = MainViewModel()
        assert(!viewModel.isScanning)
        assert(!viewModel.trackingStable)
    }

    @Test
    fun testResetButtonAppearanceAndDisappearance() {
        val renderer = mockk<AppRenderer>(relaxed = true)
        val viewModel = MainViewModel()
        val arCoreSessionHelper = mockk<ARCoreSessionLifecycleHelper>(relaxed = true)

        viewModel.updateTrackingStability(true)

        composeTestRule.setContent {
            ARScreen(
                renderer = renderer,
                viewModel = viewModel,
                arCoreSessionHelper = arCoreSessionHelper,
                onInfoClick = {},
                onSettingsClick = {}
            )
        }

        // Set reset enabled to show reset button
        viewModel.setResetEnabled(true)
        composeTestRule.waitForIdle()

        // Verify reset button exists
        composeTestRule.onNodeWithText(context.getString(R.string.clear), substring = true).assertExists()

        // Trigger reset / disable reset
        viewModel.setResetEnabled(false)
        viewModel.triggerReset()
        composeTestRule.waitForIdle()

        // Verify reset button is no longer visible
        composeTestRule.onNodeWithText(context.getString(R.string.clear), substring = true).assertDoesNotExist()
    }

    @Test
    fun testFloatingInfoCardAppearanceWithContent() {
        val renderer = mockk<AppRenderer>(relaxed = true)
        val repository = mockk<KnowledgeRepository>(relaxed = true)
        val arCoreSessionHelper = mockk<ARCoreSessionLifecycleHelper>(relaxed = true)

        val mockKnowledge = MobileKnowledgeResponse(
            label = "laptop",
            displayName = "Laptop",
            description = "A portable computer",
            documents = emptyList()
        )
        coEvery { repository.getKnowledge(any(), any(), any()) } returns RepositoryResult(mockKnowledge, true)

        val viewModel = MainViewModel(repository)

        viewModel.updateTrackingStability(true)
        viewModel.addDetectedLabel("laptop")
        viewModel.fetchKnowledge("laptop", "YOLOv8", "8.1")

        composeTestRule.waitUntil(timeoutMillis = 3000) {
            viewModel.knowledgeMap.containsKey("laptop")
        }

        viewModel.selectLabel("laptop")
        viewModel.updateSelectedObjectPosition(Offset(250f, 250f))

        composeTestRule.setContent {
            ARScreen(
                renderer = renderer,
                viewModel = viewModel,
                arCoreSessionHelper = arCoreSessionHelper,
                onInfoClick = {},
                onSettingsClick = {}
            )
        }

        composeTestRule.waitForIdle()

        // Verify FloatingInfoCard appears with correct content
        composeTestRule.onNodeWithText("Laptop").assertExists()
        composeTestRule.onNodeWithText("A portable computer").assertExists()
    }

    @Test
    fun testFloatingInfoCardMicIconStateAvailable() {
        val mockKnowledge = MobileKnowledgeResponse(
            label = "laptop",
            displayName = "Laptop",
            description = "A portable computer",
            documents = emptyList()
        )

        composeTestRule.setContent {
            FloatingInfoCard(
                knowledge = mockKnowledge,
                isListening = false,
                isThinking = false,
                isSpeaking = false,
                isUnavailable = false,
                onClose = {},
                onDetailsClick = {},
                onMicClick = {}
            )
        }
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.voice_assistant_available)).assertExists()
    }

    @Test
    fun testFloatingInfoCardMicIconStateUnavailable() {
        val mockKnowledge = MobileKnowledgeResponse(
            label = "laptop",
            displayName = "Laptop",
            description = "A portable computer",
            documents = emptyList()
        )

        composeTestRule.setContent {
            FloatingInfoCard(
                knowledge = mockKnowledge,
                isListening = false,
                isThinking = false,
                isSpeaking = false,
                isUnavailable = true,
                onClose = {},
                onDetailsClick = {},
                onMicClick = {}
            )
        }
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.voice_assistant_unavailable)).assertExists()
    }
}
