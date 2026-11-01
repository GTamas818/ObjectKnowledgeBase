/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import hu.bme.aut.arobjectdetection.java.data.ai.DownloadState
import hu.bme.aut.arobjectdetection.java.ui.viewmodel.SettingsViewModel
import hu.bme.aut.arobjectdetection.ml.R
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val markerSize by viewModel.markerSize.collectAsState()
    val markerColor by viewModel.markerColor.collectAsState()
    val labelSize by viewModel.labelSize.collectAsState()
    val labelColor by viewModel.labelColor.collectAsState()
    val arrowSize by viewModel.arrowSize.collectAsState()
    val aiMode by viewModel.aiMode.collectAsState()
    val handTrackingEnabled by viewModel.handTrackingEnabled.collectAsState()
    val isModelInstalled by viewModel.isModelInstalled.collectAsState()
    val downloadState by viewModel.downloadState.collectAsState()
    val showModelMissingAlert by viewModel.showModelMissingAlert.collectAsState()
    val showLackOfMemoryAlert by viewModel.showLackOfMemoryAlert.collectAsState()

    if (showModelMissingAlert) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissAlert() },
            title = { Text(stringResource(R.string.settings_model_missing_title)) },
            text = { Text(stringResource(R.string.settings_model_missing_message)) },
            confirmButton = {
                Button(onClick = { viewModel.dismissAlert() }) {
                    Text(stringResource(R.string.settings_ok))
                }
            }
        )
    }

    if(showLackOfMemoryAlert) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissAlert() },
            title = { Text(stringResource(R.string.settings_lack_of_memory_title)) },
            text = { Text(stringResource(R.string.settings_lack_of_memory_message)) },
            confirmButton = {
                Button(onClick = { viewModel.dismissAlert() }) {
                    Text(stringResource(R.string.settings_ok))
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // AR Marker Settings
            SettingsSection(title = stringResource(R.string.settings_marker_points)) {
                SliderSetting(
                    title = stringResource(R.string.settings_size_label, String.format(Locale.getDefault(), "%.1f", markerSize)),
                    value = markerSize,
                    range = 0.5f..3.0f,
                    onValueChange = { viewModel.updateMarkerSize(it) }
                )
                ColorSetting(
                    title = stringResource(R.string.settings_color),
                    selectedColor = Color(markerColor),
                    onColorSelected = { viewModel.updateMarkerColor(it.toArgb()) }
                )
            }

            // AR Label Settings
            SettingsSection(title = stringResource(R.string.settings_label_texts)) {
                SliderSetting(
                    title = stringResource(R.string.settings_text_size, labelSize.toInt()),
                    value = labelSize,
                    range = 10f..24f,
                    onValueChange = { viewModel.updateLabelSize(it) }
                )
                ColorSetting(
                    title = stringResource(R.string.settings_text_color),
                    selectedColor = Color(labelColor),
                    onColorSelected = { viewModel.updateLabelColor(it.toArgb()) }
                )
            }

            // 3D Object (Arrow) Settings
            SettingsSection(title = stringResource(R.string.settings_arrow_object)) {
                SliderSetting(
                    title = stringResource(R.string.settings_size_label, String.format(Locale.getDefault(), "%.1f", arrowSize)),
                    value = arrowSize,
                    range = 0.5f..3.0f,
                    onValueChange = { viewModel.updateArrowSize(it) }
                )
            }

            // Hand Tracking Settings
            SettingsSection(title = stringResource(R.string.settings_hand_tracking)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_hand_tracking),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = handTrackingEnabled,
                        onCheckedChange = { viewModel.updateHandTrackingEnabled(it) }
                    )
                }
            }

            // AI Model Mode
            SettingsSection(title = stringResource(R.string.settings_ai_mode)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = aiMode == "AUTO",
                        onClick = { viewModel.updateAiMode("AUTO") },
                        label = { Text(stringResource(R.string.settings_ai_auto)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    FilterChip(
                        selected = aiMode == "OFFLINE_ONLY",
                        onClick = { viewModel.updateAiMode("OFFLINE_ONLY") },
                        label = { Text(stringResource(R.string.settings_ai_offline_only)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Local Gemma Model Status & Paired Action Card
            SettingsSection(title = stringResource(R.string.settings_local_model)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                downloadState is DownloadState.Downloading -> stringResource(R.string.settings_model_installing)
                                isModelInstalled -> stringResource(R.string.settings_model_installed)
                                else -> stringResource(R.string.settings_model_not_installed)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                downloadState is DownloadState.Downloading -> MaterialTheme.colorScheme.secondary
                                isModelInstalled -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.error
                            }
                        )
                        if (downloadState is DownloadState.Downloading) {
                            Spacer(Modifier.height(4.dp))
                            val progress = (downloadState as DownloadState.Downloading).progress
                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    when (downloadState) {
                        is DownloadState.Downloading -> {
                            Text("${((downloadState as DownloadState.Downloading).progress * 100).toInt()}%")
                        }
                        else -> {
                            if (isModelInstalled) {
                                OutlinedButton(
                                    onClick = { viewModel.deleteModel() },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text(stringResource(R.string.settings_delete))
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.downloadModel() }
                                ) {
                                    Text(stringResource(R.string.settings_install))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
fun SliderSetting(title: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

@Composable
fun ColorSetting(title: String, selectedColor: Color, onColorSelected: (Color) -> Unit) {
    val colors = listOf(Color.Blue, Color.Red, Color.Green, Color.Yellow, Color.White, Color.Cyan)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            colors.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(color, CircleShape)
                        .border(
                            width = if (selectedColor == color) 3.dp else 1.dp,
                            color = if (selectedColor == color) MaterialTheme.colorScheme.primary else Color.Gray,
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(color) }
                )
            }
        }
    }
}
