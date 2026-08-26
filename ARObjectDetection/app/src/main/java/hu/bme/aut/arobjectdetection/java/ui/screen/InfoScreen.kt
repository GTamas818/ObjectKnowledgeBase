/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.screen

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import hu.bme.aut.arobjectdetection.java.data.dto.MobileDocumentResponse
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.data.storage.DocumentOpener
import hu.bme.aut.arobjectdetection.java.ui.state.KnowledgeUiState
import hu.bme.aut.arobjectdetection.java.ui.viewmodel.KnowledgeViewModel
import hu.bme.aut.arobjectdetection.ml.R
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(
    modelName: String,
    modelVersion: String,
    detectedLabels: List<String>,
    highlightedLabel: String? = null,
    onBack: () -> Unit,
    onAiChatClick: (MobileKnowledgeResponse, List<File>) -> Unit,
    thumbnailProvider: (String) -> Bitmap?,
    viewModel: KnowledgeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var name by remember { mutableStateOf(modelName) }
    var version by remember { mutableStateOf(modelVersion) }
    var label by remember { mutableStateOf(highlightedLabel ?: "") }

    val pagerState = rememberPagerState { 2 }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (!highlightedLabel.isNullOrBlank()) {
            viewModel.loadKnowledge(modelName, modelVersion, highlightedLabel)
        } else {
            viewModel.loadKnowledge(modelName, modelVersion, "")
        }

        viewModel.loadKnowledgeForLabels(modelName, modelVersion, detectedLabels)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        topBar = {
            TopAppBar(
                title = { 
                    Text(stringResource(R.string.object_info_title))
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            // Page indicator or tabs
            TabRow(selectedTabIndex = pagerState.currentPage) {
                Tab(
                    selected = pagerState.currentPage == 0,
                    onClick = { 
                        scope.launch { 
                            pagerState.animateScrollToPage(
                                page = 0,
                                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
                            ) 
                        } 
                    },
                    text = { Text(stringResource(R.string.tab_search)) }
                )
                Tab(
                    selected = pagerState.currentPage == 1,
                    onClick = { 
                        scope.launch { 
                            pagerState.animateScrollToPage(
                                page = 1,
                                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
                            ) 
                        } 
                    },
                    text = { Text(stringResource(R.string.tab_detected)) }
                )
            }

            AnimatedVisibility(
                visible = !uiState.isServerAvailable,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.server_unreachable_hint),
                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 16.dp),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontStyle = FontStyle.Italic
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                        onOpen = { DocumentOpener.open(context, it) },
                        onAiClick = { knowledge -> 
                            val files = knowledge.documents.mapNotNull { uiState.downloadedFiles[it.id] }
                            onAiChatClick(knowledge, files)
                        },
                        thumbnailProvider = if (highlightedLabel != null) thumbnailProvider else { _ -> null }
                    )
                } else {
                    LabelsPage(
                        uiState = uiState,
                        onDownload = { doc -> viewModel.downloadDocument(context, doc.id, doc.fileName) },
                        onOpen = { DocumentOpener.open(context, it) },
                        onAiClick = { knowledge -> 
                            val files = knowledge.documents.mapNotNull { uiState.downloadedFiles[it.id] }
                            onAiChatClick(knowledge, files)
                        },
                        thumbnailProvider = thumbnailProvider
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
    onOpen: (File) -> Unit,
    onAiClick: (MobileKnowledgeResponse) -> Unit,
    thumbnailProvider: (String) -> Bitmap?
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
                label = { Text(stringResource(R.string.model_label)) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = version,
                onValueChange = onVersionChange,
                label = { Text(stringResource(R.string.version_label)) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = label,
                onValueChange = onLabelChange,
                label = { Text(stringResource(R.string.label_optional)) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onLoadClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isLoadingModel && !uiState.isDownloading
            ) {
                Text(stringResource(R.string.query_button))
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

            if (!uiState.isLoadingModel && uiState.knowledgeList.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.no_data_message),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                uiState.error?.let {
                    // Only show error if list is empty to prevent cluttering a local fallback list
                    if (uiState.knowledgeList.isEmpty()) {
                        Text(text = it, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        items(uiState.knowledgeList) { item ->
            KnowledgeItem(
                knowledge = item,
                downloadedFiles = uiState.downloadedFiles,
                isDownloading = uiState.isDownloading,
                onDownload = onDownload,
                onOpen = onOpen,
                onAiClick = { onAiClick(item) },
                thumbnail = thumbnailProvider(item.label)
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun LabelsPage(
    uiState: KnowledgeUiState,
    onDownload: (MobileDocumentResponse) -> Unit,
    onOpen: (File) -> Unit,
    onAiClick: (MobileKnowledgeResponse) -> Unit,
    thumbnailProvider: (String) -> Bitmap?
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column {
            if (uiState.isDownloading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
            }

            if (uiState.isLoadingLabels) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (uiState.labelKnowledgeList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.no_data_message),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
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
                            onOpen = onOpen,
                            onAiClick = { onAiClick(knowledge) },
                            thumbnail = thumbnailProvider(knowledge.label)
                        )
                        Spacer(Modifier.height(16.dp))
                    }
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
    onOpen: (File) -> Unit,
    onAiClick: () -> Unit,
    thumbnail: Bitmap? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = stringResource(R.string.image_description),
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(16.dp))
                }
                
                Text(
                    text = knowledge.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = onAiClick) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = stringResource(R.string.ai_chat_model_label),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(knowledge.description ?: stringResource(R.string.no_description))

            Spacer(Modifier.height(16.dp))

            Text(
                stringResource(R.string.documents_section),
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
            verticalAlignment = Alignment.CenterVertically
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
                    Text(stringResource(R.string.download))
                }
            } else {
                Button(
                    onClick = { onOpen(downloadedFile) }
                ) {
                    Text(stringResource(R.string.open))
                }
            }
        }
    }
}
