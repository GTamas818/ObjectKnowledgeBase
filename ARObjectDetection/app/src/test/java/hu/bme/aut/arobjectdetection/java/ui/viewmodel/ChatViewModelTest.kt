/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.viewmodel

import android.content.Context
import hu.bme.aut.arobjectdetection.java.data.ai.AiChatService
import hu.bme.aut.arobjectdetection.java.data.ai.AiResponse
import hu.bme.aut.arobjectdetection.java.data.settings.SettingsRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val aiChatService: AiChatService = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val context: Context = mockk(relaxed = true)
    private lateinit var viewModel: ChatViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { context.applicationContext } returns context
        every { context.filesDir } returns File(System.getProperty("java.io.tmpdir") ?: ".")
        every { settingsRepository.aiMode } returns flowOf("AUTO")
        coEvery { aiChatService.extractTextFromFile(any()) } returns "Extracted context text"
        coEvery { context.getString(any(), any()) } returns "Mock string"
        coEvery { context.getString(any()) } returns "Mock string"

        viewModel = ChatViewModel(
            aiChatService = aiChatService,
            displayName = "Chair",
            description = "Comfortable chair",
            documentPaths = emptyList(),
            context = context,
            settingsRepository = settingsRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialProperties() {
        assertEquals("Chair", viewModel.displayName)
        assertFalse(viewModel.isLoading.value)
    }

    @Test
    fun testSendMessageAddsUserAndModelMessages() = runTest(testDispatcher) {
        coEvery { aiChatService.getResponse(any(), any(), any(), any()) } returns AiResponse("AI response text", "Gemini (Cloud)")

        viewModel.sendMessage("Hello AI")
        testDispatcher.scheduler.advanceUntilIdle()

        val messages = viewModel.messages.value
        // Initial welcome message + user message + model response = 3 messages
        assertEquals(3, messages.size)
        assertEquals("Hello AI", messages[1].text)
        assertEquals("user", messages[1].role)
        assertEquals("AI response text", messages[2].text)
        assertEquals("model", messages[2].role)
        assertEquals("Gemini (Cloud)", messages[2].source)
    }

    @Test
    fun testSendMessageOfflineFallbackSource() = runTest(testDispatcher) {
        coEvery { aiChatService.getResponse(any(), any(), any(), any()) } returns AiResponse("Offline Gemma response", "Gemma (Offline)")

        viewModel.sendMessage("Offline question")
        testDispatcher.scheduler.advanceUntilIdle()

        val messages = viewModel.messages.value
        assertEquals(3, messages.size)
        assertEquals("Offline Gemma response", messages[2].text)
        assertEquals("model", messages[2].role)
        assertEquals("Gemma (Offline)", messages[2].source)
    }
}
