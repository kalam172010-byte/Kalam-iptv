package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.LocalMediaItem
import com.example.data.model.LocalMediaType
import com.example.data.repository.LocalMediaRepository
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalKalamColors
import java.util.Locale

@Composable
fun LocalMediaScreen(
    mediaItems: List<LocalMediaItem>,
    totalCount: Int,
    hasPermission: Boolean,
    isScanning: Boolean,
    searchQuery: String,
    selectedType: LocalMediaType?,
    onSearchQueryChange: (String) -> Unit,
    onSelectType: (LocalMediaType?) -> Unit,
    onPermissionResult: () -> Unit,
    onRefreshScan: () -> Unit,
    onMediaClick: (LocalMediaItem) -> Unit,
    onMoveToPrivateFolder: ((LocalMediaItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var autoPrompted by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onPermissionResult()
    }

    // Automatically request file/media access permission on first open if not yet granted
    LaunchedEffect(hasPermission) {
        if (!hasPermission && !autoPrompted) {
            autoPrompted = true
            permissionLauncher.launch(LocalMediaRepository.requiredPermissions())
        }
    }

    // Re-check permissions & re-scan when returning to the screen
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onPermissionResult()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LiquidGlassBackground(
        modifier = modifier
            .fillMaxSize()
            .testTag("local_media_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header with Auto-Scan Status & Refresh Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.local_media_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (hasPermission && totalCount > 0) {
                            "$totalCount files on your phone • Tap any file to open directly"
                        } else {
                            stringResource(R.string.local_media_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = kalam.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasPermission) {
                    IconButton(
                        onClick = onRefreshScan,
                        enabled = !isScanning,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("rescan_local_media_button")
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                color = kalam.neonCyan,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.local_media_rescan),
                                tint = kalam.neonCyan
                            )
                        }
                    }
                }
            }

            if (!hasPermission) {
                // Permission Request State
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(
                        cornerRadius = 26.dp,
                        accentColor = kalam.neonCyan,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                kalam.neonPurple.copy(alpha = 0.25f),
                                                kalam.neonCyan.copy(alpha = 0.25f)
                                            )
                                        )
                                    )
                                    .border(1.5.dp, kalam.neonCyan.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FolderOpen,
                                    contentDescription = null,
                                    tint = kalam.neonCyan,
                                    modifier = Modifier.size(42.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = stringResource(R.string.local_media_permission_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.local_media_permission_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = kalam.subtleText,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = {
                                    permissionLauncher.launch(LocalMediaRepository.requiredPermissions())
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = kalam.neonPurple,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("grant_media_permission_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.local_media_grant_button),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
                return@LiquidGlassBackground
            }

            // Liquid Glass Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.local_media_search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = kalam.subtleText
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = kalam.neonCyan
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.search_clear),
                                tint = kalam.subtleText
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.08f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                    focusedBorderColor = kalam.neonCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                    cursorColor = kalam.neonCyan
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("local_media_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Filter Chips: All Files, MP4 Videos, MP3 Audio, Photos
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "lm_all") {
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { onSelectType(null) },
                        label = { Text(stringResource(R.string.local_media_filter_all)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = kalam.neonPurple.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.06f),
                            labelColor = kalam.subtleText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedType == null,
                            borderColor = Color.White.copy(alpha = 0.2f),
                            selectedBorderColor = kalam.neonPurple
                        ),
                        modifier = Modifier.testTag("local_filter_all")
                    )
                }
                item(key = "lm_video") {
                    FilterChip(
                        selected = selectedType == LocalMediaType.VIDEO,
                        onClick = { onSelectType(LocalMediaType.VIDEO) },
                        label = { Text(stringResource(R.string.local_media_filter_video)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = kalam.neonPurple.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.06f),
                            labelColor = kalam.subtleText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedType == LocalMediaType.VIDEO,
                            borderColor = Color.White.copy(alpha = 0.2f),
                            selectedBorderColor = kalam.neonPurple
                        ),
                        modifier = Modifier.testTag("local_filter_mp4")
                    )
                }
                item(key = "lm_audio") {
                    FilterChip(
                        selected = selectedType == LocalMediaType.AUDIO,
                        onClick = { onSelectType(LocalMediaType.AUDIO) },
                        label = { Text(stringResource(R.string.local_media_filter_audio)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = kalam.neonCyan.copy(alpha = 0.24f),
                            selectedLabelColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.06f),
                            labelColor = kalam.subtleText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedType == LocalMediaType.AUDIO,
                            borderColor = Color.White.copy(alpha = 0.2f),
                            selectedBorderColor = kalam.neonCyan
                        ),
                        modifier = Modifier.testTag("local_filter_mp3")
                    )
                }
                item(key = "lm_photo") {
                    FilterChip(
                        selected = selectedType == LocalMediaType.PHOTO,
                        onClick = { onSelectType(LocalMediaType.PHOTO) },
                        label = { Text(stringResource(R.string.local_media_filter_photo)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = kalam.neonCyan.copy(alpha = 0.24f),
                            selectedLabelColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.06f),
                            labelColor = kalam.subtleText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedType == LocalMediaType.PHOTO,
                            borderColor = Color.White.copy(alpha = 0.2f),
                            selectedBorderColor = kalam.neonCyan
                        ),
                        modifier = Modifier.testTag("local_filter_photo")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isScanning && mediaItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = kalam.neonCyan,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Loading files from your phone…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = kalam.subtleText
                        )
                    }
                }
            } else if (mediaItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(
                        cornerRadius = 24.dp,
                        accentColor = kalam.neonCyan,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FolderOpen,
                                contentDescription = null,
                                tint = kalam.neonCyan,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.local_media_empty_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.local_media_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = kalam.subtleText,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = onRefreshScan,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = kalam.neonPurple,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(R.string.local_media_rescan))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(mediaItems, key = { "lm_${it.id}" }) { item ->
                        LocalMediaRowCard(
                            item = item,
                            onClick = { onMediaClick(item) },
                            onMoveToPrivateFolder = onMoveToPrivateFolder?.let { callback ->
                                { callback(item) }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LocalMediaRowCard(
    item: LocalMediaItem,
    onClick: () -> Unit,
    isPlaying: Boolean = false,
    onMoveToPrivateFolder: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    val isAudio = item.mediaType == LocalMediaType.AUDIO
    val isPhoto = item.mediaType == LocalMediaType.PHOTO
    val accent = when (item.mediaType) {
        LocalMediaType.AUDIO -> kalam.neonCyan
        LocalMediaType.VIDEO -> kalam.neonPurple
        LocalMediaType.PHOTO -> Color(0xFF10B981)
    }

    LiquidGlassCard(
        cornerRadius = 18.dp,
        accentColor = accent,
        isHighlighted = isPlaying,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("local_media_row_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail or Media Emblem
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (isPhoto) {
                    AsyncImage(
                        model = Uri.parse(item.uriString),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (isAudio) Icons.Filled.MusicNote else Icons.Filled.Movie,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.mediaType.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    val metaText = buildString {
                        if (item.subtitle.isNotBlank()) {
                            append(item.subtitle)
                        }
                        if (!isPhoto && item.durationMs > 0L) {
                            if (isNotEmpty()) append(" • ")
                            append(formatMediaDuration(item.durationMs))
                        }
                        if (item.sizeBytes > 0L) {
                            if (isNotEmpty()) append(" • ")
                            append(formatFileSize(item.sizeBytes))
                        }
                    }
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = kalam.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (onMoveToPrivateFolder != null) {
                Surface(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onMoveToPrivateFolder)
                        .testTag("move_to_folder_${item.id}"),
                    shape = RoundedCornerShape(10.dp),
                    color = kalam.neonPurple.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Move to Folder",
                            tint = kalam.neonCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Move to Folder",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Icon(
                imageVector = if (isPhoto) Icons.Filled.Visibility else Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.padding(end = 4.dp)
            )
        }
    }
}

internal fun formatMediaDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "00:00"
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

internal fun formatFileSize(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}
