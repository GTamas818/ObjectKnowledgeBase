/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.screen

import android.annotation.SuppressLint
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import hu.bme.aut.arobjectdetection.java.common.samplerender.SampleRender
import hu.bme.aut.arobjectdetection.java.ml.AppRenderer
import hu.bme.aut.arobjectdetection.java.ml.ARCoreSessionLifecycleHelper
import hu.bme.aut.arobjectdetection.java.ml.MainViewModel
import hu.bme.aut.arobjectdetection.ml.R
import kotlin.math.roundToInt

@Composable
fun ARScreen(
    renderer: AppRenderer,
    viewModel: MainViewModel,
    arCoreSessionHelper: ARCoreSessionLifecycleHelper,
    onInfoClick: (String?) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var surfaceView by remember { mutableStateOf<GLSurfaceView?>(null) }
    val density = LocalDensity.current

    Box(modifier = Modifier.fillMaxSize()) {
        ARView(
            renderer = renderer,
            onSurfaceViewCreated = { surfaceView = it }
        )

        LifecycleManager(
            lifecycleOwner = lifecycleOwner,
            arCoreSessionHelper = arCoreSessionHelper,
            renderer = renderer,
            surfaceView = surfaceView
        )

        InfoButton(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp),
            onClick = { onInfoClick(null) }
        )

        // Floating Info Card
        val selectedLabel = viewModel.selectedLabel
        val screenPos = viewModel.selectedObjectScreenPosition
        val knowledge = selectedLabel?.let { viewModel.knowledgeMap[it] }

        if (selectedLabel != null && screenPos != null && knowledge != null) {
            val offsetX = with(density) { screenPos.x.toDp() }
            val offsetY = with(density) { screenPos.y.toDp() }

            Card(
                modifier = Modifier
                    .offset(x = offsetX, y = offsetY)
                    .widthIn(max = 200.dp)
                    .padding(8.dp)
                    .clickable { /* prevent click through */ },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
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
                        IconButton(
                            onClick = { viewModel.selectLabel(null); renderer.selectedLabel = null },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = "Close", modifier = Modifier.size(16.dp))
                        }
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
                        onClick = { onInfoClick(selectedLabel) },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Details", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        BottomControls(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp),
            isScanning = viewModel.isScanning,
            canReset = viewModel.canReset,
            onScanClick = { viewModel.triggerScan() },
            onResetClick = { viewModel.triggerReset() }
        )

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
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    arCoreSessionHelper: ARCoreSessionLifecycleHelper,
    renderer: AppRenderer,
    surfaceView: GLSurfaceView?
) {
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { owner, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    arCoreSessionHelper.onResume(owner)
                    renderer.onResume(owner)
                    surfaceView?.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    surfaceView?.onPause()
                    renderer.onPause(owner)
                    arCoreSessionHelper.onPause(owner)
                }
                Lifecycle.Event.ON_DESTROY -> {
                    renderer.onDestroy(owner)
                    arCoreSessionHelper.onDestroy(owner)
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
                Icons.Default.Info,
                contentDescription = "Information",
                tint = Color.White
            )
        }
    }
}

@Composable
fun BottomControls(
    modifier: Modifier = Modifier,
    isScanning: Boolean,
    canReset: Boolean,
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
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        }

        ScanButton(
            isScanning = isScanning,
            onClick = onScanClick
        )
    }
}

@Composable
fun ActionButton(
    onClick: () -> Unit,
    icon: ImageVector,
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.height(56.dp),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 24.dp),
        colors = ButtonDefaults.filledTonalButtonColors(containerColor = containerColor)
    ) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(text = text)
    }
}

@Composable
fun ScanButton(
    isScanning: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !isScanning,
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
fun MessageSnackbar(
    modifier: Modifier = Modifier,
    message: String?,
    onDismiss: () -> Unit
) {
    message?.let {
        Snackbar(
            modifier = modifier.padding(horizontal = 16.dp),
            action = {
                TextButton(onClick = onDismiss) {
                    Text("Dismiss")
                }
            }
        ) {
            Text(text = it)
        }
    }
}
