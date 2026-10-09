/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.e2e

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import hu.bme.aut.arobjectdetection.java.data.dto.MobileDocumentResponse
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeListResponse
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.data.repository.KnowledgeRepository
import hu.bme.aut.arobjectdetection.java.data.repository.RepositoryResult
import hu.bme.aut.arobjectdetection.java.ml.AppRenderer
import hu.bme.aut.arobjectdetection.java.ml.ARCoreSessionLifecycleHelper
import hu.bme.aut.arobjectdetection.java.ml.MainViewModel
import hu.bme.aut.arobjectdetection.java.ui.navigation.AppNavigation
import hu.bme.aut.arobjectdetection.ml.R
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class E2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var repository: KnowledgeRepository

    @Before
    fun setUp() {
        mockkObject(KnowledgeRepository.Companion)
        repository = mockk(relaxed = true)

        val mockDocument = MobileDocumentResponse(
            id = 1L,
            fileName = "laptop_manual.pdf",
            downloadUrl = "https://example.com/laptop_manual.pdf"
        )
        val mockKnowledge = MobileKnowledgeResponse(
            label = "laptop",
            displayName = "Laptop",
            description = "A portable computer",
            documents = listOf(mockDocument)
        )
        val mockListResponse = MobileKnowledgeListResponse(listOf(mockKnowledge))

        coEvery { repository.getKnowledge(any(), any(), any()) } returns RepositoryResult(mockKnowledge, true)
        coEvery { repository.getAllKnowledge(any(), any()) } returns RepositoryResult(mockListResponse, true)

        coEvery { KnowledgeRepository.getInstance(any()) } returns repository
        coEvery { KnowledgeRepository.getInstance() } returns repository
    }

    @After
    fun tearDown() {
        unmockkObject(KnowledgeRepository.Companion)
    }

    @Test
    fun testCompleteUserJourneyArToInfoAndChat() {
        val renderer = mockk<AppRenderer>(relaxed = true)
        val viewModel = MainViewModel()
        val arCoreHelper = mockk<ARCoreSessionLifecycleHelper>(relaxed = true)

        // 1. Simulate object detection in MainViewModel
        viewModel.updateTrackingStability(true)
        viewModel.addDetectedLabel("laptop")
        viewModel.fetchKnowledge("laptop", "YOLOv8", "8.1")

        composeTestRule.waitUntil(timeoutMillis = 3000) {
            viewModel.knowledgeMap.containsKey("laptop")
        }

        viewModel.selectLabel("laptop")
        viewModel.updateSelectedObjectPosition(Offset(200f, 200f))

        composeTestRule.setContent {
            AppNavigation(
                renderer = renderer,
                viewModel = viewModel,
                arCoreSessionHelper = arCoreHelper
            )
        }

        composeTestRule.waitForIdle()

        // 2. Verify floating info card appears and click details button to open InfoScreen
        composeTestRule.onNodeWithText("A portable computer").assertExists()
        composeTestRule.onNodeWithText(context.getString(R.string.details)).performClick()

        // 3. Verify InfoScreen opens and renders knowledge item and document
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            try {
                composeTestRule.onNodeWithText("Search", substring = true).assertExists()
                composeTestRule.onNodeWithText("Laptop").assertExists()
                composeTestRule.onNodeWithText("laptop_manual.pdf").assertExists()
                true
            } catch (_: AssertionError) {
                false
            }
        }

        // 4. Click the AI chat icon button on InfoScreen to transition to ChatScreen
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.ai_chat_model_label)).performClick()

        // 5. Verify ChatScreen renders successfully and starts the AI chat assistant session
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(context.getString(R.string.ai_chat_title, "Laptop")).assertExists()
    }
}
