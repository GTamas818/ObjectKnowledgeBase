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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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

    Scaffold(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            SettingsSection(title = "Marker Points") {
                SliderSetting(
                    title = "Size: ${String.format(Locale.getDefault(), "%.1f", markerSize)}x",
                    value = markerSize,
                    range = 0.5f..3.0f,
                    onValueChange = { viewModel.updateMarkerSize(it) }
                )
                ColorSetting(
                    title = "Color",
                    selectedColor = Color(markerColor),
                    onColorSelected = { viewModel.updateMarkerColor(it.toArgb()) }
                )
            }

            // AR Label Settings
            SettingsSection(title = "Label Texts") {
                SliderSetting(
                    title = "Text Size: ${labelSize.toInt()} sp",
                    value = labelSize,
                    range = 10f..24f,
                    onValueChange = { viewModel.updateLabelSize(it) }
                )
                ColorSetting(
                    title = "Text Color",
                    selectedColor = Color(labelColor),
                    onColorSelected = { viewModel.updateLabelColor(it.toArgb()) }
                )
            }

            // 3D Object (Arrow) Settings
            SettingsSection(title = "3D Arrow Object") {
                SliderSetting(
                    title = "Size: ${String.format(Locale.getDefault(), "%.1f", arrowSize)}x",
                    value = arrowSize,
                    range = 0.5f..3.0f,
                    onValueChange = { viewModel.updateArrowSize(it) }
                )
            }

            // AI Model Mode
            SettingsSection(title = "AI Assistant Mode") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = aiMode == "AUTO",
                        onClick = { viewModel.updateAiMode("AUTO") },
                        label = { Text("Auto (Cloud + Fallback)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    FilterChip(
                        selected = aiMode == "OFFLINE_ONLY",
                        onClick = { viewModel.updateAiMode("OFFLINE_ONLY") },
                        label = { Text("Offline Only") },
                        modifier = Modifier.fillMaxWidth()
                    )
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
