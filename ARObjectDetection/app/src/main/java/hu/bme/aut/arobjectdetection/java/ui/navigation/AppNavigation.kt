/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import hu.bme.aut.arobjectdetection.java.ml.AppRenderer
import hu.bme.aut.arobjectdetection.java.ml.ARCoreSessionLifecycleHelper
import hu.bme.aut.arobjectdetection.java.ml.MainViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import hu.bme.aut.arobjectdetection.java.data.ai.AiChatService
import hu.bme.aut.arobjectdetection.java.ui.screen.ARScreen
import hu.bme.aut.arobjectdetection.java.ui.screen.ChatScreen
import hu.bme.aut.arobjectdetection.java.ui.screen.InfoScreen
import hu.bme.aut.arobjectdetection.java.ui.screen.SettingsScreen
import hu.bme.aut.arobjectdetection.java.ui.viewmodel.ChatViewModel
import hu.bme.aut.arobjectdetection.java.ui.viewmodel.ChatViewModelFactory
import hu.bme.aut.arobjectdetection.java.ui.viewmodel.SettingsViewModel
import hu.bme.aut.arobjectdetection.java.ui.viewmodel.SettingsViewModelFactory
import androidx.compose.ui.platform.LocalContext
import java.util.UUID

@Composable
fun AppNavigation(
    renderer: AppRenderer,
    viewModel: MainViewModel,
    arCoreSessionHelper: ARCoreSessionLifecycleHelper,
    modifier: Modifier = Modifier,
) {
    val backStack = remember { mutableStateListOf<Screen>(Screen.AR) }
    
    // Satisfy Navigation 3 / NavigationEvent requirements
    val dispatcherOwner = remember { 
        object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher = NavigationEventDispatcher()
        }
    }

    CompositionLocalProvider(
        LocalNavigationEventDispatcherOwner provides dispatcherOwner
    ) {
        NavDisplay(
            modifier = modifier,
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryProvider = entryProvider {
                entry<Screen.AR> {
                    ARScreen(
                        renderer = renderer,
                        viewModel = viewModel,
                        arCoreSessionHelper = arCoreSessionHelper,
                        onInfoClick = { label ->
                            backStack.add(
                                Screen.Info(
                                    modelName = renderer.currentAnalyzer.modelName,
                                    modelVersion = renderer.currentAnalyzer.modelVersion,
                                    detectedLabels = viewModel.detectedLabels.toList(),
                                    highlightedLabel = label
                                )
                            )
                        },
                        onSettingsClick = {
                            backStack.add(Screen.Settings)
                        }
                    )
                }

                entry<Screen.Info> { key ->
                    InfoScreen(
                        modelName = key.modelName,
                        modelVersion = key.modelVersion,
                        detectedLabels = key.detectedLabels,
                        highlightedLabel = key.highlightedLabel,
                        thumbnailProvider = { label -> viewModel.thumbnailMap[label] },
                        onBack = { backStack.removeLastOrNull() },
                        onAiChatClick = { knowledge, files ->
                            backStack.add(
                                Screen.Chat(
                                    label = knowledge.label,
                                    displayName = knowledge.displayName,
                                    description = knowledge.description,
                                    documentPaths = files.map { it.absolutePath },
                                    sessionId = UUID.randomUUID().toString()
                                )
                            )
                        }
                    )
                }

                entry<Screen.Chat> { key ->
                    val context = LocalContext.current
                    val aiService = remember { AiChatService(context) }
                    val chatViewModel: ChatViewModel = viewModel(
                        key = key.sessionId, // Use sessionId as the unique key
                        factory = ChatViewModelFactory(
                            aiChatService = aiService,
                            displayName = key.displayName,
                            description = key.description,
                            documentPaths = key.documentPaths,
                            context = context.applicationContext
                        )
                    )
                    
                    ChatScreen(
                        viewModel = chatViewModel,
                        onBack = { backStack.removeLastOrNull() }
                    )
                }

                entry<Screen.Settings> {
                    val context = LocalContext.current
                    val settingsViewModel: SettingsViewModel = viewModel(
                        factory = SettingsViewModelFactory(context.applicationContext)
                    )
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onBack = { backStack.removeLastOrNull() }
                    )
                }
            }
        )
    }
}
