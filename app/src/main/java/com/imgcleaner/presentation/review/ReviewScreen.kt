package com.imgcleaner.presentation.review

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.imgcleaner.data.model.MediaItem
import com.imgcleaner.data.model.MediaType
import com.imgcleaner.presentation.settings.SettingsViewModel
import com.imgcleaner.presentation.video.VideoPlayer
import com.imgcleaner.ui.theme.*
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ReviewScreen(
    onNavigateToTrash: () -> Unit,
    onNavigateToSettings: () -> Unit,
    reviewViewModel: ReviewViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by reviewViewModel.uiState.collectAsStateWithLifecycle()
    val swipeThreshold by settingsViewModel.swipeThreshold.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Progreso del drag actual (0..1) para animar la siguiente tarjeta
    var dragProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        scope.launch {
            snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
            reviewViewModel.clearSnackbar()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = DarkBackground
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TopBar(
                    reviewed = uiState.reviewed,
                    remaining = (uiState.total - uiState.reviewed).coerceAtLeast(0),
                    trashed = uiState.trashed,
                    onTrashClick = onNavigateToTrash,
                    onSettingsClick = onNavigateToSettings
                )

                Spacer(Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        uiState.isLoading -> CircularProgressIndicator(color = AccentGreen)
                        uiState.isDone -> DoneMessage()
                        uiState.stack.isEmpty() -> CircularProgressIndicator(color = AccentGreen)
                        else -> {
                            val stack = uiState.stack
                            if (stack.size > 1) {
                                NextCard(item = stack[1], dragProgress = dragProgress)
                            }
                            SwipeCard(
                                item = stack[0],
                                thresholdFraction = swipeThreshold,
                                onDragProgress = { dragProgress = it },
                                onSwipeLeft = {
                                    dragProgress = 0f
                                    reviewViewModel.onSwipeLeft(stack[0])
                                },
                                onSwipeRight = {
                                    dragProgress = 0f
                                    reviewViewModel.onSwipeRight(stack[0])
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                BottomActions(
                    canUndo = uiState.lastTrashedEntity != null,
                    onUndo = reviewViewModel::onUndo,
                    onTrash = {
                        val item = uiState.stack.firstOrNull() ?: return@BottomActions
                        dragProgress = 0f
                        reviewViewModel.onSwipeLeft(item)
                    },
                    onKeep = {
                        val item = uiState.stack.firstOrNull() ?: return@BottomActions
                        dragProgress = 0f
                        reviewViewModel.onSwipeRight(item)
                    },
                    enabled = uiState.stack.isNotEmpty() && !uiState.isDone
                )

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun TopBar(
    reviewed: Int,
    remaining: Int,
    trashed: Int,
    onTrashClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatChip(label = "Revisados", value = reviewed, color = AccentGreen)
            StatChip(label = "Restantes", value = remaining, color = TextSecondary)
            StatChip(label = "Papelera", value = trashed, color = AccentRed)
        }
        Row {
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Default.Settings, contentDescription = "Ajustes", tint = TextSecondary)
            }
            IconButton(onClick = onTrashClick) {
                BadgedBox(badge = {
                    if (trashed > 0) Badge { Text(trashed.toString()) }
                }) {
                    Icon(Icons.Default.Delete, contentDescription = "Papelera", tint = AccentRed)
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value.toString(), color = color, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(text = label, color = TextSecondary, fontSize = 10.sp)
    }
}

@Composable
private fun NextCard(item: MediaItem, dragProgress: Float) {
    val scale by animateFloatAsState(
        targetValue = androidx.compose.ui.util.lerp(0.93f, 1.0f, dragProgress),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh),
        label = "nextCardScale"
    )
    Card(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .fillMaxHeight(0.85f)
            .scale(scale),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Always show a static thumbnail — never start a video player here.
            // VideoFrameDecoder (registered in IMGCleanerApp) handles video URIs automatically.
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(item.uri)
                    .crossfade(true)
                    .build(),
                contentDescription = item.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            if (item.type == MediaType.VIDEO) {
                VideoIndicator(modifier = Modifier.align(Alignment.TopStart))
            }
        }
    }
}

@Composable
private fun SwipeCard(
    item: MediaItem,
    thresholdFraction: Float,
    onDragProgress: (Float) -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit
) {
    val density = LocalDensity.current
    val screenWidthPx = with(density) { 400.dp.toPx() }
    val threshold = screenWidthPx * thresholdFraction
    val scope = rememberCoroutineScope()

    val offsetX = remember(item.id) { Animatable(0f) }
    var offsetY by remember(item.id) { mutableFloatStateOf(0f) }

    // Notificar el progreso del drag al padre para animar la siguiente tarjeta
    LaunchedEffect(item.id) {
        snapshotFlow { offsetX.value }
            .distinctUntilChanged()
            .collect { x ->
                onDragProgress((abs(x) / threshold).coerceIn(0f, 1f))
            }
    }

    val rotation = (offsetX.value / screenWidthPx) * 18f
    val swipeProgress = (offsetX.value / threshold).coerceIn(-1f, 1f)
    val keepAlpha = swipeProgress.coerceAtLeast(0f)
    val trashAlpha = (-swipeProgress).coerceAtLeast(0f)

    Card(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .fillMaxHeight(0.85f)
            .offset { IntOffset(offsetX.value.roundToInt(), offsetY.roundToInt()) }
            .graphicsLayer { rotationZ = rotation }
            .pointerInput(item.id) {
                detectDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (abs(offsetX.value) >= threshold) {
                                val direction = if (offsetX.value > 0) 1f else -1f
                                offsetX.animateTo(
                                    targetValue = direction * screenWidthPx * 2.5f,
                                    animationSpec = tween(260, easing = FastOutLinearInEasing)
                                )
                                if (direction > 0) onSwipeRight() else onSwipeLeft()
                            } else {
                                offsetY = 0f
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 300f)
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            offsetY = 0f
                            offsetX.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 300f))
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch { offsetX.snapTo(offsetX.value + dragAmount.x) }
                        offsetY += dragAmount.y * 0.3f
                    }
                )
            },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        elevation = CardDefaults.cardElevation(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MediaContent(item = item, isMuted = false)

            // Badge de video
            if (item.type == MediaType.VIDEO) {
                VideoIndicator(modifier = Modifier.align(Alignment.TopStart))
            }

            // Overlay conservar
            if (keepAlpha > 0.05f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(OverlayKeep.copy(alpha = keepAlpha))
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(24.dp)
                            .size(60.dp)
                            .alpha(keepAlpha)
                    )
                }
            }

            // Overlay papelera
            if (trashAlpha > 0.05f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(OverlayTrash.copy(alpha = trashAlpha))
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(24.dp)
                            .size(60.dp)
                            .alpha(trashAlpha)
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoIndicator(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(10.dp)
            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Videocam,
                contentDescription = "Video",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Text("VIDEO", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MediaContent(item: MediaItem, isMuted: Boolean) {
    if (item.type == MediaType.VIDEO) {
        VideoPlayer(
            uri = item.uri,
            isMuted = isMuted,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(item.uri)
                .crossfade(true)
                .build(),
            contentDescription = item.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun BottomActions(
    canUndo: Boolean,
    onUndo: () -> Unit,
    onTrash: () -> Unit,
    onKeep: () -> Unit,
    enabled: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FloatingActionButton(
            onClick = { if (enabled) onTrash() },
            containerColor = if (enabled) AccentRed else Color.Gray,
            shape = CircleShape,
            modifier = Modifier.size(64.dp)
        ) {
            Icon(Icons.Default.Close, contentDescription = "Papelera", tint = Color.White, modifier = Modifier.size(32.dp))
        }

        FilledTonalIconButton(
            onClick = onUndo,
            enabled = canUndo,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Deshacer")
        }

        FloatingActionButton(
            onClick = { if (enabled) onKeep() },
            containerColor = if (enabled) AccentGreen else Color.Gray,
            shape = CircleShape,
            modifier = Modifier.size(64.dp)
        ) {
            Icon(Icons.Default.Favorite, contentDescription = "Conservar", tint = Color.White, modifier = Modifier.size(32.dp))
        }
    }
}

@Composable
private fun DoneMessage() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = AccentGreen,
            modifier = Modifier.size(80.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text("¡Todo revisado!", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("No quedan elementos por revisar.", color = TextSecondary, fontSize = 14.sp)
    }
}
