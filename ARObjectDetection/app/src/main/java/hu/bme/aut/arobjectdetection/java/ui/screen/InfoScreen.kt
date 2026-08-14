/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import hu.bme.aut.arobjectdetection.java.data.dto.MobileDocumentResponse
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.data.storage.DocumentOpener
import hu.bme.aut.arobjectdetection.java.ui.viewmodel.KnowledgeViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(
    modelName: String,
    modelVersion: String,
    onBack: () -> Unit,
    viewModel: KnowledgeViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var model by remember { mutableStateOf(modelName) }
    var version by remember { mutableStateOf(modelVersion) }
    var label by remember { mutableStateOf("") } // Üresen hagyva listát kér le

    androidx.compose.runtime.LaunchedEffect(modelName, modelVersion) {
        viewModel.loadKnowledge(modelName, modelVersion, "")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Knowledge Objects Info") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Kereső mezők
            item {
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = version,
                    onValueChange = { version = it },
                    label = { Text("Version") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label (opcionális)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        viewModel.loadKnowledge(
                            model,
                            version,
                            label
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isLoading && !uiState.isDownloading
                ) {
                    Text("Lekérdezés")
                }

                Spacer(Modifier.height(24.dp))

                if (uiState.isDownloading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                }

                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                uiState.error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Találatok listája
            items(uiState.knowledgeList) { knowledge ->
                KnowledgeItem(
                    knowledge = knowledge,
                    downloadedFiles = uiState.downloadedFiles,
                    isDownloading = uiState.isDownloading,
                    onDownload = { doc ->
                        viewModel.downloadDocument(context, doc.id, doc.fileName)
                    },
                    onOpen = { file ->
                        DocumentOpener.open(context, file)
                    }
                )
                Spacer(Modifier.height(16.dp))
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

            Text(knowledge.description ?: "Nincs leírás")

            Spacer(Modifier.height(16.dp))

            Text(
                "Dokumentumok",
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
                    Text("Letöltés")
                }
            } else {
                Button(
                    onClick = { onOpen(downloadedFile) }
                ) {
                    Text("Megnyitás")
                }
            }
        }
    }
}
