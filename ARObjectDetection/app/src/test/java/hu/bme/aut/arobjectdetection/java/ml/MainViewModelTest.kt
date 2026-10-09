/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ml

import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.data.repository.KnowledgeRepository
import hu.bme.aut.arobjectdetection.java.data.repository.RepositoryResult
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: KnowledgeRepository = mockk(relaxed = true)
    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = MainViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialState() {
        assertTrue(viewModel.detectedLabels.isEmpty())
        assertEquals(null, viewModel.selectedLabel)
    }

    @Test
    fun testScansAndResets() {
        var scanTriggered = false
        var resetTriggered = false

        viewModel.setOnScanTriggered { scanTriggered = true }
        viewModel.setOnResetTriggered { resetTriggered = true }

        viewModel.triggerScan()
        assertTrue(scanTriggered)

        viewModel.triggerReset()
        assertTrue(resetTriggered)
        assertTrue(viewModel.detectedLabels.isEmpty())
    }

    @Test
    fun testThumbnailsAndLabels() {
        viewModel.addDetectedLabel("cup")
        assertTrue(viewModel.detectedLabels.contains("cup"))

        viewModel.selectLabel("cup")
        assertEquals("cup", viewModel.selectedLabel)

        viewModel.selectLabel(null)
        assertEquals(null, viewModel.selectedLabel)

        viewModel.clearSnackbar()
        assertEquals(null, viewModel.snackbarMessage)
    }

    @Test
    fun testFetchKnowledgeSuccess() = runTest(testDispatcher) {
        val mockResponse = MobileKnowledgeResponse(
            label = "laptop",
            displayName = "Laptop",
            description = "A portable computer",
            documents = emptyList()
        )
        coEvery { repository.getKnowledge("YOLOv8", "8.1", "laptop") } returns RepositoryResult(mockResponse, true)

        viewModel.fetchKnowledge("laptop", "YOLOv8", "8.1")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Laptop", viewModel.displayNameMap["laptop"])
        assertEquals(mockResponse, viewModel.knowledgeMap["laptop"])
    }

    @Test
    fun testFetchKnowledgeErrorHandling() = runTest(testDispatcher) {
        coEvery { repository.getKnowledge(any(), any(), any()) } throws RuntimeException("Network error")

        viewModel.fetchKnowledge("laptop", "YOLOv8", "8.1")
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.knowledgeMap.isEmpty())
    }
}
