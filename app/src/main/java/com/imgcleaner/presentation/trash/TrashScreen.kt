package com.imgcleaner.presentation.trash

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.imgcleaner.data.db.TrashEntity
import com.imgcleaner.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    onBack: () -> Unit,
    viewModel: TrashViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.onDeleteComplete()
        }
    }

    LaunchedEffect(uiState.pendingDeleteSender) {
        val sender = uiState.pendingDeleteSender ?: return@LaunchedEffect
        val request = androidx.activity.result.IntentSenderRequest.Builder(sender).build()
        deleteLauncher.launch(request)
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        scope.launch {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearSnackbar()
        }
    }

    if (uiState.showConfirmEmpty) {
        AlertDialog(
            onDismissRequest = viewModel::cancelEmptyTrash,
            title = { Text("Vaciar papelera") },
            text = { Text("Se eliminarán permanentemente ${uiState.items.size} elementos. ¿Continuar?") },
            confirmButton = {
                TextButton(onClick = viewModel::confirmEmptyTrash) {
                    Text("Eliminar", color = AccentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelEmptyTrash) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Papelera (${uiState.items.size})",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = TextPrimary)
                    }
                },
                actions = {
                    if (uiState.items.isNotEmpty()) {
                        IconButton(onClick = viewModel::restoreAll) {
                            Icon(Icons.Default.RestoreFromTrash, contentDescription = "Restaurar todo", tint = AccentGreen)
                        }
                        IconButton(onClick = viewModel::requestEmptyTrash) {
                            Icon(Icons.Default.DeleteForever, contentDescription = "Vaciar papelera", tint = AccentRed)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBackground)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = DarkBackground
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                uiState.isLoading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = AccentGreen
                )
                uiState.items.isEmpty() -> EmptyTrashMessage(modifier = Modifier.align(Alignment.Center))
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.items, key = { it.mediaId }) { entity ->
                        TrashItemCard(
                            entity = entity,
                            onRestore = { viewModel.restoreItem(entity) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrashItemCard(entity: TrashEntity, onRestore: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(SurfaceCard, RoundedCornerShape(8.dp))
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(Uri.parse(entity.uri))
                .crossfade(true)
                .build(),
            contentDescription = entity.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (entity.isVideo) {
            Icon(
                Icons.Default.PlayCircle,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.Center).size(32.dp)
            )
        }

        IconButton(
            onClick = onRestore,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(32.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
        ) {
            Icon(
                Icons.Default.Restore,
                contentDescription = "Restaurar",
                tint = AccentGreen,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EmptyTrashMessage(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Delete, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(12.dp))
        Text("La papelera está vacía", color = TextSecondary, fontSize = 18.sp)
    }
}
