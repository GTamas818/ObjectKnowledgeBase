/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import hu.bme.aut.arobjectdetection.java.data.dto.MobileDocumentResponse
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.data.storage.DocumentOpener
import hu.bme.aut.arobjectdetection.java.ui.state.KnowledgeUiState
import hu.bme.aut.arobjectdetection.java.ui.viewmodel.KnowledgeViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(
    modelName: String,
    modelVersion: String,
    detectedLabels: List<String>,
    highlightedLabel: String? = null,
    onBack: () -> Unit,
    viewModel: KnowledgeViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var name by remember { mutableStateOf(modelName) }
    var version by remember { mutableStateOf(modelVersion) }
    var label by remember { mutableStateOf(highlightedLabel ?: "") }

    val pagerState = rememberPagerState(pageCount = { 2 })

    LaunchedEffect(Unit) {
        if (!highlightedLabel.isNullOrBlank()) {
            viewModel.loadKnowledge(modelName, modelVersion, highlightedLabel)
        } else {
            viewModel.loadKnowledge(modelName, modelVersion, "")
        }
        viewModel.loadKnowledgeForLabels(modelName, modelVersion, detectedLabels)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(if (pagerState.currentPage == 0) "Knowledge Info" else "Detected Labels") 
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            // Page indicator or tabs could go here
            TabRow(selectedTabIndex = pagerState.currentPage) {
                Tab(
                    selected = pagerState.currentPage == 0,
                    onClick = { /* Scroll to page 0 */ },
                    text = { Text("Model Search") }
                )
                Tab(
                    selected = pagerState.currentPage == 1,
                    onClick = { /* Scroll to page 1 */ },
                    text = { Text("Detected Objects") }
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Top
            ) { pageIndex ->
                if (pageIndex == 0) {
                    SearchPage(
                        name = name,
                        onNameChange = { name = it },
                        version = version,
                        onVersionChange = { version = it },
                        label = label,
                        onLabelChange = { label = it },
                        uiState = uiState,
                        onLoadClick = { viewModel.loadKnowledge(name, version, label) },
                        onDownload = { doc -> viewModel.downloadDocument(context, doc.id, doc.fileName) },
                        onOpen = { DocumentOpener.open(context, it) }
                    )
                } else {
                    LabelsPage(
                        uiState = uiState,
                        onDownload = { doc -> viewModel.downloadDocument(context, doc.id, doc.fileName) },
                        onOpen = { DocumentOpener.open(context, it) }
                    )
                }
            }
        }
    }
}

@Composable
fun SearchPage(
    name: String,
    onNameChange: (String) -> Unit,
    version: String,
    onVersionChange: (String) -> Unit,
    label: String,
    onLabelChange: (String) -> Unit,
    uiState: KnowledgeUiState,
    onLoadClick: () -> Unit,
    onDownload: (MobileDocumentResponse) -> Unit,
    onOpen: (File) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        item {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text("Model") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = version,
                onValueChange = onVersionChange,
                label = { Text("Version") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = label,
                onValueChange = onLabelChange,
                label = { Text("Label (optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onLoadClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isLoadingModel && !uiState.isDownloading
            ) {
                Text("Query")
            }

            Spacer(Modifier.height(24.dp))

            if (uiState.isDownloading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
            }

            if (uiState.isLoadingModel) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            uiState.error?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error)
            }
        }

        items(uiState.knowledgeList) { knowledge ->
            KnowledgeItem(
                knowledge = knowledge,
                downloadedFiles = uiState.downloadedFiles,
                isDownloading = uiState.isDownloading,
                onDownload = onDownload,
                onOpen = onOpen
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun LabelsPage(
    uiState: KnowledgeUiState,
    onDownload: (MobileDocumentResponse) -> Unit,
    onOpen: (File) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (uiState.isLoadingLabels) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else if (uiState.labelKnowledgeList.isEmpty()) {
            Text(
                text = "There is no data to be displayed.",
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.bodyLarge
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                items(uiState.labelKnowledgeList) { knowledge ->
                    KnowledgeItem(
                        knowledge = knowledge,
                        downloadedFiles = uiState.downloadedFiles,
                        isDownloading = uiState.isDownloading,
                        onDownload = onDownload,
                        onOpen = onOpen
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
fun KnowledgeItem(
    knowledge: MobileKnowledgeResponse,
    downloadedFiles: Map<Long, File>,
    isDownloading: Boolean,
    onDownload: (MobileDocumentResponse) -> Unit,
    onOpen: (File) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = knowledge.displayName,
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(Modifier.height(8.dp))

            Text(knowledge.description ?: "No description")

            Spacer(Modifier.height(16.dp))

            Text(
                "Documents",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(Modifier.height(8.dp))

            knowledge.documents.forEach { document ->
                DocumentCard(
                    document = document,
                    downloadedFile = downloadedFiles[document.id],
                    isDownloading = isDownloading,
                    onDownload = { onDownload(document) },
                    onOpen = { onOpen(it) }
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun DocumentCard(
    document: MobileDocumentResponse,
    downloadedFile: File?,
    isDownloading: Boolean,
    onDownload: () -> Unit,
    onOpen: (File) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text(
                text = document.fileName,
                modifier = Modifier.weight(1f)
            )

            if (downloadedFile == null) {
                Button(
                    onClick = onDownload,
                    enabled = !isDownloading
                ) {
                    Text("Download")
                }
            } else {
                Button(
                    onClick = { onOpen(downloadedFile) }
                ) {
                    Text("Open")
                }
            }
        }
    }
}
