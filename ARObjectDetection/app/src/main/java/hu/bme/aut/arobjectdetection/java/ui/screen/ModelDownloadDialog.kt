/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import hu.bme.aut.arobjectdetection.java.data.ai.DownloadState
import hu.bme.aut.arobjectdetection.java.data.ai.ModelDownloadManager
import hu.bme.aut.arobjectdetection.ml.R
import kotlinx.coroutines.launch

@Composable
fun ModelDownloadDialog(
    downloadManager: ModelDownloadManager,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(!downloadManager.isModelInstalled()) }
    val downloadState by downloadManager.downloadState.collectAsState()
    val scope = rememberCoroutineScope()
    var errorMessage by remember { mutableStateOf<String?>(null) }

    if (!showDialog) return

    AlertDialog(
        onDismissRequest = {
            if (downloadState !is DownloadState.Downloading) {
                showDialog = false
                onDismiss()
            }
        },
        title = { Text(stringResource(R.string.download_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (val state = downloadState) {
                    is DownloadState.Idle -> {
                        Text(stringResource(R.string.download_dialog_message))
                        errorMessage?.let {
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    is DownloadState.Downloading -> {
                        Text(stringResource(R.string.download_dialog_progress, (state.progress * 100).toInt()))
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is DownloadState.Completed -> {
                        Text(stringResource(R.string.download_dialog_complete))
                    }
                    is DownloadState.Error -> {
                        Text(stringResource(R.string.download_dialog_error, state.message), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            when (downloadState) {
                is DownloadState.Idle, is DownloadState.Error -> {
                    Button(
                        onClick = {
                            if (!downloadManager.hasEnoughStorage()) {
                                errorMessage = context.getString(R.string.error_not_enough_storage)
                            } else {
                                errorMessage = null
                                scope.launch {
                                    downloadManager.downloadModel()
                                }
                            }
                        }
                    ) {
                        Text(stringResource(R.string.settings_install))
                    }
                }
                is DownloadState.Downloading -> {
                    // Disabled during download
                }
                is DownloadState.Completed -> {
                    Button(
                        onClick = {
                            showDialog = false
                            onDismiss()
                        }
                    ) {
                        Text(stringResource(R.string.settings_done))
                    }
                }
            }
        },
        dismissButton = {
            if (downloadState !is DownloadState.Downloading && downloadState !is DownloadState.Completed) {
                TextButton(
                    onClick = {
                        showDialog = false
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.settings_cancel))
                }
            }
        }
    )
}
