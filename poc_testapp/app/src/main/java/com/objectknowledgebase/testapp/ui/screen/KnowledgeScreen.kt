package com.objectknowledgebase.testapp.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.objectknowledgebase.testapp.ui.viewmodel.KnowledgeViewModel

@Composable
fun KnowledgeScreen(
    viewModel: KnowledgeViewModel = viewModel()
) {

    val uiState by viewModel.uiState.collectAsState()

    var model by remember { mutableStateOf("YOLOv8") }
    var version by remember { mutableStateOf("8.0") }
    var label by remember { mutableStateOf("coffee_mug") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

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
            label = { Text("Label") },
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
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Lekérdezés")
        }

        Spacer(Modifier.height(24.dp))

        when {

            uiState.isLoading -> {

                CircularProgressIndicator()

            }

            uiState.error != null -> {

                Text(
                    text = uiState.error!!,
                    color = MaterialTheme.colorScheme.error
                )

            }

            uiState.knowledge != null -> {

                Text(
                    text = uiState.knowledge!!.displayName,
                    style = MaterialTheme.typography.headlineSmall
                )

                Spacer(Modifier.height(8.dp))

                Text(uiState.knowledge!!.description ?: "")

                Spacer(Modifier.height(16.dp))

                Text(
                    "Dokumentumok",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(8.dp))

                LazyColumn {

                    items(uiState.knowledge!!.documents) { document ->

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        ) {

                            Text(
                                document.fileName,
                                modifier = Modifier.padding(16.dp)
                            )

                        }

                    }

                }

            }

        }

    }

}