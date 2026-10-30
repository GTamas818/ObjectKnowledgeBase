/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.screen

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.compose.ui.layout.layout
import hu.bme.aut.arobjectdetection.java.common.samplerender.SampleRender
import hu.bme.aut.arobjectdetection.java.ml.AppRenderer
import hu.bme.aut.arobjectdetection.java.ml.ARCoreSessionLifecycleHelper
import hu.bme.aut.arobjectdetection.java.ml.MainViewModel
import hu.bme.aut.arobjectdetection.ml.R
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import hu.bme.aut.arobjectdetection.java.data.settings.SettingsRepository
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.ui.view.OverlayView

private fun isNetworkAvailable(context: Context): Boolean {
    val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

@Composable
fun ARScreen(
    renderer: AppRenderer,
    viewModel: MainViewModel,
    arCoreSessionHelper: ARCoreSessionLifecycleHelper,
    onInfoClick: (String?) -> Unit,
    onSettingsClick: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var surfaceView by remember { mutableStateOf<GLSurfaceView?>(null) }
    val density = LocalDensity.current
    val context = LocalContext.current
    val settingsRepo = remember { SettingsRepository(context.applicationContext) }
    val aiMode by settingsRepo.aiMode.collectAsState(initial = "AUTO")
    
    val selectedLabel = viewModel.selectedLabel
    var hasInternet by remember { mutableStateOf(true) }

    LaunchedEffect(selectedLabel) {
        if (selectedLabel != null) {
            hasInternet = isNetworkAvailable(context)
        }
    }
    val isUnavailable = aiMode == "OFFLINE_ONLY" || !hasInternet

    Box(modifier = Modifier.fillMaxSize()) {
        ARView(
            renderer = renderer,
            onSurfaceViewCreated = { surfaceView = it }
        )

        val handResult = viewModel.handLandmarkerResult
        val handH = viewModel.handImageHeight
        val handW = viewModel.handImageWidth
        if (handResult != null) {
            AndroidView(
                factory = { ctx ->
                    OverlayView(ctx, null).apply {
                        setResults(handResult, handH, handW)
                    }
                },
                update = { view ->
                    view.setResults(handResult, handH, handW)
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        LifecycleManager(
            lifecycleOwner = lifecycleOwner,
            arCoreSessionHelper = arCoreSessionHelper,
            renderer = renderer,
            surfaceView = surfaceView
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsButton(onClick = onSettingsClick)
            InfoButton(
                onClick = { onInfoClick(null) },
                enabled = viewModel.trackingStable
            )
        }

        // Floating Info Card
        val screenPos = viewModel.selectedObjectScreenPosition
        val knowledge = selectedLabel?.let { viewModel.knowledgeMap[it] }

        if (viewModel.trackingStable && selectedLabel != null && screenPos != null && knowledge != null) {
            val offsetX = with(density) { screenPos.x.toDp() }
            val offsetY = with(density) { screenPos.y.toDp() }

            FloatingInfoCard(
                modifier = Modifier.offset(x = offsetX, y = offsetY),
                knowledge = knowledge,
                isListening = viewModel.isListening,
                isThinking = viewModel.isThinking,
                isSpeaking = viewModel.isSpeaking,
                isUnavailable = isUnavailable,
                onClose = {
                    viewModel.selectLabel(null)
                    renderer.selectedLabel = null
                },
                onDetailsClick = { onInfoClick(selectedLabel) },
                onMicClick = {
                    viewModel.startVoiceAssistant(renderer.activity, selectedLabel)
                }
            )
        }

        BottomControls(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp),
            isScanning = viewModel.isScanning,
            canReset = viewModel.canReset,
            onScanClick = { viewModel.triggerScan() },
            onResetClick = { viewModel.triggerReset() },
            enabled = viewModel.trackingStable
        )

        // Move Phone Instruction Overlay
        AnimatedVisibility(
            visible = !viewModel.trackingStable,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            MovePhoneInstructionOverlay()
        }

        MessageSnackbar(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 120.dp),
            message = viewModel.snackbarMessage,
            onDismiss = { viewModel.clearSnackbar() }
        )
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
fun ARView(
    renderer: AppRenderer,
    onSurfaceViewCreated: (GLSurfaceView) -> Unit
) {
    AndroidView(
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                SampleRender(this, renderer, ctx.assets)
                onSurfaceViewCreated(this)
                setOnTouchListener { _, event ->
                    if (event.action == MotionEvent.ACTION_UP) {
                        renderer.handleTap(event.x, event.y)
                    }
                    true
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
fun LifecycleManager(
    lifecycleOwner: LifecycleOwner,
    arCoreSessionHelper: ARCoreSessionLifecycleHelper,
    renderer: AppRenderer,
    surfaceView: GLSurfaceView?
) {
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    arCoreSessionHelper.onResume(lifecycleOwner)
                    renderer.onResume(lifecycleOwner)
                    surfaceView?.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    surfaceView?.onPause()
                    renderer.onPause(lifecycleOwner)
                    arCoreSessionHelper.onPause(lifecycleOwner)
                }
                Lifecycle.Event.ON_DESTROY -> {
                    renderer.onDestroy(lifecycleOwner)
                    arCoreSessionHelper.onDestroy(lifecycleOwner)
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            renderer.onResetTriggered()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}

@Composable
fun InfoButton(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(48.dp),
        color = Color.Black.copy(alpha = if (enabled) 0.5f else 0.2f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.Info,
                contentDescription = stringResource(R.string.information),
                tint = if (enabled) Color.White else Color.Gray
            )
        }
    }
}

@Composable
fun SettingsButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        color = Color.Black.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.Settings,
                contentDescription = stringResource(R.string.settings_title),
                tint = Color.White
            )
        }
    }
}

@Composable
fun FloatingInfoCard(
    modifier: Modifier = Modifier,
    knowledge: MobileKnowledgeResponse,
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    isUnavailable: Boolean,
    onClose: () -> Unit,
    onDetailsClick: () -> Unit,
    onMicClick: () -> Unit
) {
    // Align the top-center of the card with the provided position
    Box(
        modifier = modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) {
                placeable.placeRelative(-placeable.width / 2, 0)
            }
        }
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 220.dp)
                .padding(8.dp)
                .clickable { /* prevent click through */ },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = knowledge.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val micTint = when {
                            isUnavailable -> Color.Gray
                            isListening -> Color.Red
                            isThinking -> Color.Yellow
                            isSpeaking -> Color.Green
                            else -> MaterialTheme.colorScheme.primary
                        }
                        IconButton(
                            onClick = onMicClick,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isUnavailable) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = stringResource(if (isUnavailable) R.string.voice_assistant_unavailable else R.string.voice_assistant_available),
                                tint = micTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = stringResource(R.string.close),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (isListening || isThinking || isSpeaking) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            isListening -> "Listening..."
                            isThinking -> "Thinking..."
                            isSpeaking -> "Speaking..."
                            else -> ""
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                if (!knowledge.description.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = knowledge.description,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onDetailsClick,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(stringResource(R.string.details), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun BottomControls(
    modifier: Modifier = Modifier,
    isScanning: Boolean,
    canReset: Boolean,
    enabled: Boolean = true,
    onScanClick: () -> Unit,
    onResetClick: () -> Unit
) {
    Row(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = canReset,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally()
        ) {
            ActionButton(
                onClick = onResetClick,
                icon = Icons.Default.Clear,
                text = stringResource(R.string.clear),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                enabled = enabled
            )
        }

        ScanButton(
            isScanning = isScanning,
            onClick = onScanClick,
            enabled = enabled && !isScanning
        )
    }
}

@Composable
fun ActionButton(
    onClick: () -> Unit,
    icon: ImageVector,
    text: String,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(56.dp),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 24.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = containerColor,
            disabledContainerColor = containerColor.copy(alpha = 0.3f)
        )
    ) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(text = text)
    }
}

@Composable
fun ScanButton(
    isScanning: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .height(56.dp)
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        AnimatedContent(
            targetState = isScanning,
            transitionSpec = {
                (fadeIn(animationSpec = tween(150, delayMillis = 75)) + scaleIn(initialScale = 0.8f)) togetherWith
                (fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.8f))
            },
            label = "ScanButtonAnimation"
        ) { scanning ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (scanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = LocalContentColor.current,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(text = stringResource(R.string.scan_busy))
                } else {
                    Icon(Icons.Default.Search, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Text(text = stringResource(R.string.scan_available))
                }
            }
        }
    }
}

@Composable
fun MovePhoneInstructionOverlay() {
    val infiniteTransition = rememberInfiniteTransition(label = "phone_movement")
    val translationX by infiniteTransition.animateFloat(
        initialValue = -40f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "translationX"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Hand-drawn phone silhouette using Box
            Box(
                modifier = Modifier
                    .size(width = 60.dp, height = 110.dp)
                    .graphicsLayer {
                        this.translationX = translationX.dp.toPx()
                        this.rotationZ = translationX / 4f
                    }
                    .border(3.dp, Color.White, RoundedCornerShape(8.dp))
                    .padding(4.dp)
            ) {
                // Screen area
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                )
                // Home button / Speaker areas
                Box(
                    modifier = Modifier
                        .size(15.dp, 2.dp)
                        .background(Color.White, CircleShape)
                        .align(Alignment.TopCenter)
                        .offset(y = (-2).dp)
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .border(2.dp, Color.White, CircleShape)
                        .align(Alignment.BottomCenter)
                        .offset(y = 2.dp)
                )
            }

            Spacer(Modifier.height(32.dp))

            Text(
                text = stringResource(R.string.move_phone_instruction),
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall.copy(
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Medium
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    }
}

@Composable
fun MessageSnackbar(
    modifier: Modifier = Modifier,
    message: String?,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
    ) {
        message?.let {
            Surface(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.8f),
                tonalElevation = 4.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(12.dp, 8.dp, 8.dp, 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = it,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(stringResource(R.string.dismiss), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
