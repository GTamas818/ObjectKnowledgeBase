/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.viewmodel

import androidx.test.ext.junit.runners.AndroidJUnit4
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeListResponse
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
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class KnowledgeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: KnowledgeRepository = mockk(relaxed = true)
    private lateinit var viewModel: KnowledgeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = KnowledgeViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialUiState() = runTest {
        assertFalse(viewModel.uiState.value.isLoadingModel)
        assertFalse(viewModel.uiState.value.isDownloading)
    }

    @Test
    fun testLoadKnowledgeSuccess() = runTest(testDispatcher) {
        val mockKnowledge = MobileKnowledgeResponse("laptop", "Laptop", "Portable PC", emptyList())
        val mockListResponse = MobileKnowledgeListResponse(listOf(mockKnowledge))
        coEvery { repository.getAllKnowledge("YOLOv8", "8.1") } returns RepositoryResult(mockListResponse, true)

        viewModel.loadKnowledge("YOLOv8", "8.1", "")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoadingModel)
        assertEquals(1, state.knowledgeList.size)
        assertEquals("Laptop", state.knowledgeList[0].displayName)
    }

    @Test
    fun testLoadKnowledgeForLabelsSuccess() = runTest(testDispatcher) {
        val mockKnowledge = MobileKnowledgeResponse("laptop", "Laptop", "Portable PC", emptyList())
        coEvery { repository.getKnowledge("YOLOv8", "8.1", "laptop") } returns RepositoryResult(mockKnowledge, true)

        viewModel.loadKnowledgeForLabels("YOLOv8", "8.1", listOf("laptop"))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoadingLabels)
        assertEquals(1, state.labelKnowledgeList.size)
        assertEquals("Laptop", state.labelKnowledgeList[0].displayName)
    }

    @Test
    fun testLoadKnowledgeErrorHandling() = runTest(testDispatcher) {
        coEvery { repository.getAllKnowledge(any(), any()) } throws RuntimeException("Server error")

        viewModel.loadKnowledge("YOLOv8", "8.1", "")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoadingModel)
        assertEquals("Server error", state.error)
    }
}
