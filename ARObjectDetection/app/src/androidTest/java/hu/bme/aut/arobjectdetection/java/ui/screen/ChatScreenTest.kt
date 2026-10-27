/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.screen

import android.content.Context
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import hu.bme.aut.arobjectdetection.java.data.ai.AiChatService
import hu.bme.aut.arobjectdetection.java.data.ai.AiResponse
import hu.bme.aut.arobjectdetection.java.ui.viewmodel.ChatViewModel
import hu.bme.aut.arobjectdetection.ml.R
import io.mockk.coEvery
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val aiChatService: AiChatService = mockk(relaxed = true)
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun testChatScreenElementsRendering() {
        val viewModel = ChatViewModel(
            aiChatService = aiChatService,
            displayName = "Laptop",
            description = "A work laptop",
            documentPaths = emptyList(),
            context = context
        )

        composeTestRule.setContent {
            ChatScreen(viewModel = viewModel, onBack = {})
        }

        // Verify title or welcome message exists
        composeTestRule.onAllNodesWithText("Laptop", substring = true).onFirst().assertExists()
    }

    @Test
    fun testChatScreenMessageInputAndSend() {
        val viewModel = ChatViewModel(
            aiChatService = aiChatService,
            displayName = "Laptop",
            description = "A work laptop",
            documentPaths = emptyList(),
            context = context
        )
        coEvery { aiChatService.getResponse(any(), any(), any(), any()) } returns AiResponse("AI answer", "Gemini (Cloud)")

        composeTestRule.setContent {
            ChatScreen(viewModel = viewModel, onBack = {})
        }

        // Wait until extraction completes
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            !viewModel.isExtracting.value
        }

        // Type a message in the text field using semantics matcher
        composeTestRule.onNode(hasSetTextAction()).performTextInput("Hello AI")

        // Click send button using localized string resource
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.ai_chat_send)).performClick()

        // Verify user message appears in the chat
        composeTestRule.onNodeWithText("Hello AI").assertExists()
    }

    @Test
    fun testChatScreenBackNavigation() {
        var backClicked = false
        val viewModel = ChatViewModel(
            aiChatService = aiChatService,
            displayName = "Laptop",
            description = "A work laptop",
            documentPaths = emptyList(),
            context = context
        )

        composeTestRule.setContent {
            ChatScreen(viewModel = viewModel, onBack = { backClicked = true })
        }

        // Click back navigation icon
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.back)).performClick()
        assert(backClicked)
    }

    @Test
    fun testChatScreenEmptyMessageNotSent() {
        val viewModel = ChatViewModel(
            aiChatService = aiChatService,
            displayName = "Laptop",
            description = "A work laptop",
            documentPaths = emptyList(),
            context = context
        )

        composeTestRule.setContent {
            ChatScreen(viewModel = viewModel, onBack = {})
        }

        // Wait until initial welcome message is loaded asynchronously
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            viewModel.messages.value.isNotEmpty()
        }

        val initialSize = viewModel.messages.value.size

        // Try clicking send with empty input
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.ai_chat_send)).performClick()

        // Size should remain unchanged
        assertEquals(initialSize, viewModel.messages.value.size)
    }

    @Test
    fun testChatScreenAiResponseAndPlayButton() {
        val viewModel = ChatViewModel(
            aiChatService = aiChatService,
            displayName = "Laptop",
            description = "A work laptop",
            documentPaths = emptyList(),
            context = context
        )
        coEvery { aiChatService.getResponse(any(), any(), any(), any()) } returns AiResponse("Here is your laptop info.", "Gemini (Cloud)")

        composeTestRule.setContent {
            ChatScreen(viewModel = viewModel, onBack = {})
        }

        // Wait until initial extraction completes before sending
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            !viewModel.isExtracting.value
        }

        viewModel.sendMessage("Tell me about laptop")

        // Wait until AI response arrives (messages size >= 2)
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            viewModel.messages.value.size >= 2
        }

        // Verify AI response appears
        composeTestRule.onNodeWithText("Here is your laptop info.").assertExists()
        // Verify speaker play button exists (at least one exists)
        composeTestRule.onAllNodesWithContentDescription(context.getString(R.string.ai_chat_speaker_desc)).onFirst().assertExists()
    }

    @Test
    fun testChatScreenTtsPlayButtonIsClickable() {
        val viewModel = ChatViewModel(
            aiChatService = aiChatService,
            displayName = "Laptop",
            description = "A work laptop",
            documentPaths = emptyList(),
            context = context
        )
        coEvery { aiChatService.getResponse(any(), any(), any(), any()) } returns AiResponse("Here is your laptop info.", "Gemini (Cloud)")

        composeTestRule.setContent {
            ChatScreen(viewModel = viewModel, onBack = {})
        }

        // Wait until initial extraction completes before sending
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            !viewModel.isExtracting.value
        }

        viewModel.sendMessage("Tell me about laptop")

        // Wait until AI response arrives
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            viewModel.messages.value.size >= 2
        }

        // Click the play speaker button to ensure it responds and is clickable
        composeTestRule.onAllNodesWithContentDescription(context.getString(R.string.ai_chat_speaker_desc)).onLast().performClick()
        composeTestRule.waitForIdle()
    }
}
