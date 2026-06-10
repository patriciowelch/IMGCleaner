package com.imgcleaner.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.imgcleaner.data.model.MediaAlbum
import com.imgcleaner.ui.theme.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val threshold by viewModel.swipeThreshold.collectAsStateWithLifecycle()
    val albumState by viewModel.albumState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ajustes", color = TextPrimary, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBackground)
            )
        },
        containerColor = DarkBackground
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            item {
                SwipeThresholdSetting(
                    threshold = threshold,
                    onThresholdChange = viewModel::setSwipeThreshold
                )
            }
            item {
                HorizontalDivider(color = SurfaceCard)
            }
            item {
                AlbumExclusionHeader(
                    isLoading = albumState.isLoading,
                    excludedCount = albumState.excludedIds.size
                )
            }
            if (!albumState.isLoading) {
                items(albumState.albums, key = { it.id }) { album ->
                    AlbumRow(
                        album = album,
                        isExcluded = album.id in albumState.excludedIds,
                        onToggle = { viewModel.toggleAlbum(album.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeThresholdSetting(
    threshold: Float,
    onThresholdChange: (Float) -> Unit
) {
    val percent = (threshold * 100).roundToInt()
    val label = when {
        threshold <= 0.15f -> "Muy fácil"
        threshold <= 0.22f -> "Fácil"
        threshold <= 0.30f -> "Normal"
        else -> "Difícil"
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Sensibilidad del swipe", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(
                text = "$label ($percent%)",
                color = AccentGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = "Distancia mínima para confirmar el deslizamiento.",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Slider(
            value = threshold,
            onValueChange = onThresholdChange,
            valueRange = 0.10f..0.40f,
            steps = 5,
            colors = SliderDefaults.colors(
                thumbColor = AccentGreen,
                activeTrackColor = AccentGreen,
                inactiveTrackColor = SurfaceCard
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Más fácil", color = TextSecondary, fontSize = 11.sp)
            Text("Más difícil", color = TextSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun AlbumExclusionHeader(isLoading: Boolean, excludedCount: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Álbumes excluidos", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            if (excludedCount > 0) {
                Text(
                    text = "$excludedCount excluido${if (excludedCount != 1) "s" else ""}",
                    color = AccentRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Text(
            text = "Los álbumes marcados no aparecerán durante la revisión.",
            color = TextSecondary,
            fontSize = 12.sp
        )
        if (isLoading) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                color = AccentGreen,
                trackColor = SurfaceCard,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AlbumRow(
    album: MediaAlbum,
    isExcluded: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album.name,
                color = if (isExcluded) TextSecondary else TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${album.itemCount} elemento${if (album.itemCount != 1) "s" else ""}",
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
        Switch(
            checked = isExcluded,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = AccentRed,
                checkedTrackColor = AccentRed.copy(alpha = 0.4f),
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceCard
            )
        )
    }
}
