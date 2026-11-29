package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.VaultMediaEntity
import com.example.data.repository.AnalyzedMediaLink
import com.example.data.repository.DownloadQualityOption
import com.example.data.repository.MediaDownloaderRepository
import com.example.ui.theme.LocalKalamColors
import kotlin.math.roundToInt

@Composable
fun DownloaderScreen(
    inputUrl: String,
    isAnalyzing: Boolean,
    analyzedMedia: AnalyzedMediaLink?,
    selectedFormatType: String,
    selectedQuality: DownloadQualityOption,
    isDownloading: Boolean,
    downloadProgress: Float,
    lastSavedGalleryItem: VaultMediaEntity?,
    publicDownloads: List<VaultMediaEntity>,
    onInputUrlChange: (String) -> Unit,
    onAnalyzeLink: () -> Unit,
    onSelectFormatType: (String) -> Unit,
    onSelectQuality: (DownloadQualityOption) -> Unit,
    onStartDownload: () -> Unit,
    onPlayMediaItem: (VaultMediaEntity) -> Unit,
    onDeleteItem: (VaultMediaEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    val clipboardManager = LocalClipboardManager.current

    val activeQualities = if (selectedFormatType == "MP3") {
        analyzedMedia?.audioQualities ?: MediaDownloaderRepository.defaultAudioQualities()
    } else {
        analyzedMedia?.videoQualities ?: MediaDownloaderRepository.defaultVideoQualities()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("downloader_screen")
    ) {
        // Screen Header (Pure Reels & Video Gallery Downloader — no Private Folder reference here)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Text(
                text = stringResource(R.string.downloader_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Share from Instagram Reels or paste link -> Saves directly to Phone Gallery",
                style = MaterialTheme.typography.bodySmall,
                color = kalam.neonCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Instagram Share Sheet Banner
            item(key = "ig_share_banner") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFEC4899).copy(alpha = 0.65f),
                                kalam.neonPurple.copy(alpha = 0.65f),
                                kalam.neonCyan.copy(alpha = 0.65f)
                            )
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFEC4899).copy(alpha = 0.14f),
                                        kalam.neonPurple.copy(alpha = 0.14f),
                                        kalam.neonCyan.copy(alpha = 0.10f)
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFFEC4899),
                                            kalam.neonPurple,
                                            kalam.neonCyan
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Instagram Reels -> Direct Gallery Save",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tap Share in Instagram Reels & choose Kalam IPTV — or paste any Reel/video link below to check exact MB per resolution and save to your Phone Gallery.",
                                style = MaterialTheme.typography.bodySmall,
                                color = kalam.subtleText
                            )
                        }
                    }
                }
            }

            // 1.5 Instant Play Banner when a Reel was just saved to Gallery
            if (lastSavedGalleryItem != null) {
                item(key = "last_saved_gallery_banner") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.5.dp, kalam.neonCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayMediaItem(lastSavedGalleryItem) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(kalam.neonCyan.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = kalam.neonCyan,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Saved to Phone Gallery!",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = kalam.neonCyan
                                )
                                Text(
                                    text = lastSavedGalleryItem.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onPlayMediaItem(lastSavedGalleryItem) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = kalam.neonCyan,
                                    contentColor = Color(0xFF080B14)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Play Now",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Link Input + Paste + Analyze Card
            item(key = "url_input_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, kalam.cardBorder.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = inputUrl,
                            onValueChange = onInputUrlChange,
                            label = { Text(stringResource(R.string.downloader_url_label)) },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.downloader_url_placeholder),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = kalam.subtleText
                                )
                            },
                            singleLine = true,
                            trailingIcon = {
                                if (inputUrl.isNotEmpty()) {
                                    IconButton(onClick = { onInputUrlChange("") }) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear link",
                                            tint = kalam.subtleText
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                                focusedBorderColor = kalam.neonCyan,
                                unfocusedBorderColor = kalam.cardBorder,
                                focusedLabelColor = kalam.neonCyan,
                                unfocusedLabelColor = kalam.subtleText,
                                cursorColor = kalam.neonCyan
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("downloader_url_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clip = clipboardManager.getText()?.text.orEmpty()
                                    if (clip.isNotBlank()) {
                                        onInputUrlChange(clip)
                                        onAnalyzeLink()
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, kalam.neonCyan.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = kalam.neonCyan),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("downloader_paste_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentPaste,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.downloader_paste_link),
                                    maxLines = 1
                                )
                            }

                            Button(
                                onClick = onAnalyzeLink,
                                enabled = !isAnalyzing && inputUrl.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = kalam.neonPurple,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("downloader_fetch_button")
                            ) {
                                if (isAnalyzing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Checking MB...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.HighQuality,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.downloader_fetch_qualities),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Analyzed Link Preview Banner with Exact Video MB
                        AnimatedVisibility(visible = analyzedMedia != null) {
                            val media = analyzedMedia ?: return@AnimatedVisibility
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.background.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, kalam.neonCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(kalam.neonCyan.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = kalam.neonCyan,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = media.platformBadge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = kalam.neonCyan
                                        )
                                        Text(
                                            text = media.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = media.authorOrCode,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = kalam.subtleText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Format Selector (MP4 Video vs MP3 Audio) + YouTube-Style HD Resolution Picker (Only shows exact MB after link analysis!)
            item(key = "format_and_quality_picker") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, kalam.cardBorder.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.downloader_choose_format),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // MP4 Video / MP3 Audio Big Toggle Cards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FormatChoiceCard(
                                selected = selectedFormatType == "MP4",
                                icon = Icons.Filled.Movie,
                                title = stringResource(R.string.downloader_format_mp4),
                                subtitle = "1080p Full HD • 720p • 480p • 360p",
                                accent = kalam.neonCyan,
                                onClick = { onSelectFormatType("MP4") },
                                testTag = "format_choice_mp4",
                                modifier = Modifier.weight(1f)
                            )
                            FormatChoiceCard(
                                selected = selectedFormatType == "MP3",
                                icon = Icons.Filled.MusicNote,
                                title = stringResource(R.string.downloader_format_mp3),
                                subtitle = "320kbps HQ • 192kbps • 128kbps",
                                accent = kalam.neonPurple,
                                onClick = { onSelectFormatType("MP3") },
                                testTag = "format_choice_mp3",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.downloader_select_quality),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = kalam.subtleText
                            )
                            if (analyzedMedia == null) {
                                Text(
                                    text = "Paste link & tap Load Qualities for exact MB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = kalam.neonCyan
                                )
                            }
                        }

                        // Quality Option Rows (No default MB shown before analysis; exact MB shown once analyzed)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeQualities.forEach { option ->
                                val isSelected = selectedQuality.id == option.id
                                QualityOptionRow(
                                    option = option,
                                    selected = isSelected,
                                    onClick = { onSelectQuality(option) }
                                )
                            }
                        }

                        // Download Progress Bar when active
                        AnimatedVisibility(visible = isDownloading) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = buildString {
                                            append("Saving ${selectedQuality.formatType} (${selectedQuality.resolutionLabel}")
                                            if (selectedQuality.estimatedSizeLabel.isNotBlank()) {
                                                append(" • ${selectedQuality.estimatedSizeLabel}")
                                            }
                                            append(") to Phone Gallery...")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = kalam.neonCyan
                                    )
                                    Text(
                                        text = "${(downloadProgress * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = kalam.neonCyan
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { downloadProgress.coerceIn(0.05f, 1f) },
                                    color = kalam.neonCyan,
                                    trackColor = kalam.cardBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }

                        // Primary Download Straight to Gallery Button
                        Button(
                            onClick = onStartDownload,
                            enabled = !isDownloading && inputUrl.isNotBlank(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = kalam.neonCyan,
                                contentColor = Color(0xFF080B14)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("downloader_start_download_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val sizeSuffix = if (selectedQuality.estimatedSizeLabel.isNotBlank()) {
                                " • ${selectedQuality.estimatedSizeLabel}"
                            } else {
                                ""
                            }
                            Text(
                                text = "Download ${selectedQuality.formatType} (${selectedQuality.resolutionLabel}$sizeSuffix) to Gallery",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // 4. Downloaded Reels & Videos (Saved in Phone Gallery)
            item(key = "public_downloads_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Gallery Downloads (${publicDownloads.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            if (publicDownloads.isEmpty()) {
                item(key = "public_downloads_empty") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, kalam.cardBorder.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                tint = kalam.subtleText,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = stringResource(R.string.downloader_empty_recent),
                                style = MaterialTheme.typography.bodyMedium,
                                color = kalam.subtleText
                            )
                        }
                    }
                }
            } else {
                items(publicDownloads, key = { it.id }) { item ->
                    DownloadedGalleryMediaCard(
                        item = item,
                        onPlay = { onPlayMediaItem(item) },
                        onDelete = { onDeleteItem(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatChoiceCard(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else kalam.cardBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) accent else kalam.subtleText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) MaterialTheme.colorScheme.onSurface else kalam.subtleText
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else kalam.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QualityOptionRow(
    option: DownloadQualityOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    val kalam = LocalKalamColors.current
    val accent = if (option.formatType == "MP3") kalam.neonPurple else kalam.neonCyan

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("quality_option_${option.id}"),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.background.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else kalam.cardBorder.copy(alpha = 0.65f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) accent else kalam.subtleText,
                modifier = Modifier.size(22.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = option.resolutionLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = 0.2f))
                            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = option.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                    }
                }
                Text(
                    text = option.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = kalam.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Only show exact MB when analyzed (never show a default MB before analysis!)
            if (option.estimatedSizeLabel.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = if (selected) 0.22f else 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = option.estimatedSizeLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadedGalleryMediaCard(
    item: VaultMediaEntity,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    val kalam = LocalKalamColors.current
    val isMp3 = item.formatType.equals("MP3", ignoreCase = true)
    val isPhoto = item.formatType.equals("PHOTO", ignoreCase = true)
    val accent = when {
        isMp3 -> kalam.neonPurple
        isPhoto -> Color(0xFF10B981)
        else -> kalam.neonCyan
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .testTag("vault_media_item_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        isMp3 -> Icons.Filled.AudioFile
                        isPhoto -> Icons.Filled.Image
                        else -> Icons.Filled.VideoFile
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.qualityLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }

            IconButton(
                onClick = onPlay,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f))
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play",
                    tint = accent
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                )
            }
        }
    }
}
