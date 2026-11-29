package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.local.VaultMediaEntity
import com.example.data.repository.AnalyzedMediaLink
import com.example.data.repository.DownloadQualityOption
import com.example.data.repository.MediaDownloaderRepository
import com.example.ui.theme.LocalKalamColors
import kotlin.math.roundToInt

@Composable
fun DownloaderScreen(
    selectedTab: Int,
    inputUrl: String,
    isAnalyzing: Boolean,
    analyzedMedia: AnalyzedMediaLink?,
    selectedFormatType: String,
    selectedQuality: DownloadQualityOption,
    saveToPrivateFolder: Boolean,
    isDownloading: Boolean,
    downloadProgress: Float,
    publicDownloads: List<VaultMediaEntity>,
    privateVaultItems: List<VaultMediaEntity>,
    isPrivatePasswordSet: Boolean,
    isPrivateVaultUnlocked: Boolean,
    privateVaultHint: String,
    vaultError: String?,
    onSelectTab: (Int) -> Unit,
    onInputUrlChange: (String) -> Unit,
    onAnalyzeLink: () -> Unit,
    onSelectFormatType: (String) -> Unit,
    onSelectQuality: (DownloadQualityOption) -> Unit,
    onToggleSaveToPrivate: (Boolean) -> Unit,
    onStartDownload: () -> Unit,
    onPlayMediaItem: (VaultMediaEntity) -> Unit,
    onToggleItemPrivate: (VaultMediaEntity) -> Unit,
    onDeleteItem: (VaultMediaEntity) -> Unit,
    onSetupPassword: (String, String, String) -> Unit,
    onUnlockVault: (String) -> Unit,
    onLockVault: () -> Unit,
    onChangePassword: (String, String, String) -> Unit,
    onImportToPrivateVault: (List<Uri>) -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("downloader_screen")
    ) {
        // Screen Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.downloader_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.downloader_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = kalam.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Top Segmented Tab Switcher: [Reels Downloader] | [🔒 Private Folder]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val isReelsTab = selectedTab == 0
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectTab(0) }
                    .testTag("tab_reels_downloader"),
                shape = RoundedCornerShape(14.dp),
                color = if (isReelsTab) kalam.neonPurple.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (isReelsTab) 1.5.dp else 1.dp,
                    color = if (isReelsTab) kalam.neonPurple else kalam.cardBorder
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        tint = if (isReelsTab) Color.White else kalam.subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.downloader_tab_reels),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isReelsTab) Color.White else kalam.subtleText
                    )
                }
            }

            val isVaultTab = selectedTab == 1
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectTab(1) }
                    .testTag("tab_private_folder"),
                shape = RoundedCornerShape(14.dp),
                color = if (isVaultTab) kalam.neonCyan.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (isVaultTab) 1.5.dp else 1.dp,
                    color = if (isVaultTab) kalam.neonCyan else kalam.cardBorder
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isPrivateVaultUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = if (isVaultTab) kalam.neonCyan else kalam.subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.downloader_tab_private),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isVaultTab) Color.White else kalam.subtleText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 0) {
            ReelsDownloaderTabContent(
                inputUrl = inputUrl,
                isAnalyzing = isAnalyzing,
                analyzedMedia = analyzedMedia,
                selectedFormatType = selectedFormatType,
                selectedQuality = selectedQuality,
                saveToPrivateFolder = saveToPrivateFolder,
                isDownloading = isDownloading,
                downloadProgress = downloadProgress,
                publicDownloads = publicDownloads,
                onInputUrlChange = onInputUrlChange,
                onAnalyzeLink = onAnalyzeLink,
                onSelectFormatType = onSelectFormatType,
                onSelectQuality = onSelectQuality,
                onToggleSaveToPrivate = onToggleSaveToPrivate,
                onStartDownload = onStartDownload,
                onPlayMediaItem = onPlayMediaItem,
                onMoveToPrivate = onToggleItemPrivate,
                onDeleteItem = onDeleteItem
            )
        } else {
            PrivateFolderTabContent(
                isPasswordSet = isPrivatePasswordSet,
                isUnlocked = isPrivateVaultUnlocked,
                passwordHint = privateVaultHint,
                vaultError = vaultError,
                privateItems = privateVaultItems,
                onSetupPassword = onSetupPassword,
                onUnlock = onUnlockVault,
                onLock = onLockVault,
                onChangePassword = onChangePassword,
                onImportFiles = onImportToPrivateVault,
                onPlayItem = onPlayMediaItem,
                onMoveToPublic = onToggleItemPrivate,
                onDeleteItem = onDeleteItem
            )
        }
    }
}

@Composable
private fun ReelsDownloaderTabContent(
    inputUrl: String,
    isAnalyzing: Boolean,
    analyzedMedia: AnalyzedMediaLink?,
    selectedFormatType: String,
    selectedQuality: DownloadQualityOption,
    saveToPrivateFolder: Boolean,
    isDownloading: Boolean,
    downloadProgress: Float,
    publicDownloads: List<VaultMediaEntity>,
    onInputUrlChange: (String) -> Unit,
    onAnalyzeLink: () -> Unit,
    onSelectFormatType: (String) -> Unit,
    onSelectQuality: (DownloadQualityOption) -> Unit,
    onToggleSaveToPrivate: (Boolean) -> Unit,
    onStartDownload: () -> Unit,
    onPlayMediaItem: (VaultMediaEntity) -> Unit,
    onMoveToPrivate: (VaultMediaEntity) -> Unit,
    onDeleteItem: (VaultMediaEntity) -> Unit
) {
    val kalam = LocalKalamColors.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    val videoOptions = analyzedMedia?.videoQualities ?: MediaDownloaderRepository.defaultVideoQualities()
    val audioOptions = analyzedMedia?.audioQualities ?: MediaDownloaderRepository.defaultAudioQualities()
    val currentQualityList = if (selectedFormatType == "MP3") audioOptions else videoOptions

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Instagram Share Integration Banner
        item(key = "ig_share_guide") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(kalam.neonPurple.copy(alpha = 0.65f), kalam.neonCyan.copy(alpha = 0.65f))
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    kalam.neonPurple.copy(alpha = 0.16f),
                                    kalam.neonCyan.copy(alpha = 0.12f)
                                )
                            )
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(listOf(kalam.neonPurple, kalam.neonCyan))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Direct Instagram Reels Share Enabled",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "In Instagram Reels, tap Share → select Kalam IPTV to automatically open and download in MP3 or MP4 HD!",
                            style = MaterialTheme.typography.bodySmall,
                            color = kalam.subtleText
                        )
                    }
                }
            }
        }

        // 2. Link Input & Paste / Analyze Card
        item(key = "url_input_card") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, kalam.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = inputUrl,
                        onValueChange = onInputUrlChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.downloader_url_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = kalam.subtleText
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (inputUrl.isNotEmpty()) {
                                    IconButton(onClick = { onInputUrlChange("") }) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear link",
                                            tint = kalam.subtleText
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val clipText = clipboardManager.getText()?.text.orEmpty()
                                        if (clipText.isNotBlank()) {
                                            onInputUrlChange(clipText)
                                            onAnalyzeLink()
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentPaste,
                                        contentDescription = "Paste link",
                                        tint = kalam.neonCyan
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = kalam.neonCyan,
                            unfocusedBorderColor = kalam.cardBorder,
                            cursorColor = kalam.neonCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reel_url_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipText = clipboardManager.getText()?.text.orEmpty()
                                if (clipText.isNotBlank()) {
                                    onInputUrlChange(clipText)
                                }
                                onAnalyzeLink()
                            },
                            enabled = !isAnalyzing,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, kalam.neonCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = kalam.neonCyan),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("analyze_reel_button")
                        ) {
                            if (isAnalyzing) {
                                CircularProgressIndicator(
                                    color = kalam.neonCyan,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Checking Reel…")
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.HighQuality,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.downloader_analyze_button))
                            }
                        }
                    }

                    if (analyzedMedia != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = kalam.neonCyan.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, kalam.neonCyan.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = kalam.neonCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = analyzedMedia.platformBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = kalam.neonCyan
                                    )
                                    Text(
                                        text = analyzedMedia.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = analyzedMedia.authorOrCode,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = kalam.subtleText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. YouTube-Style Format (MP4 / MP3) & Multi-Resolution Quality Selector Card
        item(key = "quality_selector_card") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, kalam.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "SELECT FORMAT & HD RESOLUTION",
                        style = MaterialTheme.typography.labelMedium,
                        color = kalam.neonCyan
                    )

                    // MP4 Video vs MP3 Audio Switcher Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isMp4 = selectedFormatType == "MP4"
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectFormatType("MP4") }
                                .testTag("format_mp4_tab"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMp4) kalam.neonPurple else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isMp4) kalam.neonPurple else kalam.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VideoFile,
                                    contentDescription = null,
                                    tint = if (isMp4) Color.White else kalam.subtleText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "MP4 Video (HD)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isMp4) Color.White else kalam.subtleText
                                )
                            }
                        }

                        val isMp3 = selectedFormatType == "MP3"
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectFormatType("MP3") }
                                .testTag("format_mp3_tab"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMp3) kalam.neonCyan.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isMp3) kalam.neonCyan else kalam.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AudioFile,
                                    contentDescription = null,
                                    tint = if (isMp3) kalam.neonCyan else kalam.subtleText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "MP3 Audio (HQ)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isMp3) Color.White else kalam.subtleText
                                )
                            }
                        }
                    }

                    // Quality / Resolution List (YouTube style: 1080p Full HD, 720p HD, 480p, 360p / 320kbps, 192kbps, 128kbps)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        currentQualityList.forEach { option ->
                            val selected = selectedQuality.id == option.id
                            val accent = if (option.formatType == "MP3") kalam.neonCyan else kalam.neonPurple
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectQuality(option) }
                                    .testTag("quality_option_${option.id}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent else kalam.cardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (selected) {
                                                Icons.Filled.CheckCircle
                                            } else {
                                                Icons.Filled.RadioButtonUnchecked
                                            },
                                            contentDescription = null,
                                            tint = if (selected) kalam.neonCyan else kalam.subtleText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = option.resolutionLabel,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = option.badgeText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = kalam.neonCyan,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(kalam.neonCyan.copy(alpha = 0.16f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = option.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = kalam.subtleText
                                            )
                                        }
                                    }

                                    Text(
                                        text = option.estimatedSizeLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) Color.White else kalam.subtleText
                                    )
                                }
                            }
                        }
                    }

                    // Toggle: Save Directly to Password-Protected Private Folder
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (saveToPrivateFolder) kalam.neonCyan else kalam.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (saveToPrivateFolder) kalam.neonCyan else kalam.subtleText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.downloader_save_to_private),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Switch(
                                checked = saveToPrivateFolder,
                                onCheckedChange = onToggleSaveToPrivate,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = kalam.neonCyan
                                )
                            )
                        }
                    }

                    // Live Progress Indicator when downloading
                    AnimatedVisibility(visible = isDownloading) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Downloading ${selectedQuality.formatType} (${selectedQuality.resolutionLabel})…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = kalam.neonCyan
                                )
                                Text(
                                    text = "${(downloadProgress * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                            LinearProgressIndicator(
                                progress = { downloadProgress.coerceIn(0f, 1f) },
                                color = kalam.neonCyan,
                                trackColor = kalam.cardBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }

                    // Primary Download Now CTA
                    Button(
                        onClick = onStartDownload,
                        enabled = !isDownloading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = kalam.neonPurple,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_download_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDownloading) {
                                "Downloading ${(downloadProgress * 100).roundToInt()}%…"
                            } else {
                                "Download ${selectedQuality.formatType} (${selectedQuality.resolutionLabel})"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // 4. Downloaded Reels & Media List
        if (publicDownloads.isNotEmpty()) {
            item(key = "downloads_header") {
                Text(
                    text = "Downloaded Reels & Media (${publicDownloads.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(publicDownloads, key = { "dl_${it.id}" }) { item ->
                VaultMediaRowCard(
                    item = item,
                    isPrivateView = false,
                    onClick = { onPlayMediaItem(item) },
                    onTogglePrivate = { onMoveToPrivate(item) },
                    onDelete = { onDeleteItem(item) }
                )
            }
        }
    }
}

@Composable
private fun PrivateFolderTabContent(
    isPasswordSet: Boolean,
    isUnlocked: Boolean,
    passwordHint: String,
    vaultError: String?,
    privateItems: List<VaultMediaEntity>,
    onSetupPassword: (String, String, String) -> Unit,
    onUnlock: (String) -> Unit,
    onLock: () -> Unit,
    onChangePassword: (String, String, String) -> Unit,
    onImportFiles: (List<Uri>) -> Unit,
    onPlayItem: (VaultMediaEntity) -> Unit,
    onMoveToPublic: (VaultMediaEntity) -> Unit,
    onDeleteItem: (VaultMediaEntity) -> Unit
) {
    val kalam = LocalKalamColors.current
    var showChangePasswordDialog by remember { mutableStateOf(false) }

    val privateFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportFiles(uris)
        }
    }

    if (showChangePasswordDialog) {
        ChangePrivatePasswordDialog(
            vaultError = vaultError,
            onSave = { oldPass, newPass, hint ->
                onChangePassword(oldPass, newPass, hint)
                showChangePasswordDialog = false
            },
            onDismiss = { showChangePasswordDialog = false }
        )
    }

    if (!isPasswordSet) {
        // 1. Create Private Folder Password Screen
        var pass by rememberSaveable { mutableStateOf("") }
        var confirmPass by rememberSaveable { mutableStateOf("") }
        var hint by rememberSaveable { mutableStateOf("") }
        var showPass by remember { mutableStateOf(false) }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "create_vault_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.5.dp, kalam.neonCyan.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(kalam.neonPurple.copy(alpha = 0.3f), kalam.neonCyan.copy(alpha = 0.3f))
                                    )
                                )
                                .border(1.5.dp, kalam.neonCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = kalam.neonCyan,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.private_folder_title),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.private_folder_create_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = kalam.subtleText,
                            textAlign = TextAlign.Center
                        )

                        OutlinedTextField(
                            value = pass,
                            onValueChange = { pass = it },
                            label = { Text("Create Password / PIN (min 4 chars)") },
                            singleLine = true,
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                IconButton(onClick = { showPass = !showPass }) {
                                    Icon(
                                        imageVector = if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Toggle password visibility",
                                        tint = kalam.subtleText
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_create_password_input")
                        )

                        OutlinedTextField(
                            value = confirmPass,
                            onValueChange = { confirmPass = it },
                            label = { Text("Confirm Password / PIN") },
                            singleLine = true,
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_confirm_password_input")
                        )

                        OutlinedTextField(
                            value = hint,
                            onValueChange = { hint = it },
                            label = { Text("Password Hint (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!vaultError.isNullOrBlank()) {
                            Text(
                                text = vaultError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }

                        Button(
                            onClick = { onSetupPassword(pass, confirmPass, hint) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = kalam.neonPurple,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("vault_create_submit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Create & Open Private Folder",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
        return
    }

    if (!isUnlocked) {
        // 2. Unlock Private Folder Screen
        var enteredPass by rememberSaveable { mutableStateOf("") }
        var showPass by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.5.dp, kalam.neonCyan.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(kalam.neonPurple.copy(alpha = 0.28f), kalam.neonCyan.copy(alpha = 0.28f))
                                )
                            )
                            .border(1.5.dp, kalam.neonCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = kalam.neonCyan,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Text(
                        text = "Private Folder Locked",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Enter your password to view and play your protected Reels, MP4 videos, MP3 audio & Photos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = kalam.subtleText,
                        textAlign = TextAlign.Center
                    )

                    if (passwordHint.isNotBlank()) {
                        Text(
                            text = "Hint: $passwordHint",
                            style = MaterialTheme.typography.labelMedium,
                            color = kalam.neonCyan
                        )
                    }

                    OutlinedTextField(
                        value = enteredPass,
                        onValueChange = { enteredPass = it },
                        label = { Text("Enter Password / PIN") },
                        singleLine = true,
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPass = !showPass }) {
                                Icon(
                                    imageVector = if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle password visibility",
                                    tint = kalam.subtleText
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_unlock_password_input")
                    )

                    if (!vaultError.isNullOrBlank()) {
                        Text(
                            text = vaultError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    Button(
                        onClick = { onUnlock(enteredPass) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = kalam.neonPurple,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("vault_unlock_submit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Unlock Private Folder",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
        return
    }

    // 3. Unlocked Private Folder Vault View
    Column(modifier = Modifier.fillMaxSize()) {
        // Vault Actions Bar: Add Phone Files | Change Password | Lock Now
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    privateFilePicker.launch(arrayOf("video/*", "audio/*", "image/*"))
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = kalam.neonPurple,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .testTag("add_to_private_vault_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add Phone Files",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = { showChangePasswordDialog = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, kalam.cardBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = kalam.subtleText),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.height(46.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = "Change Password",
                    modifier = Modifier.size(16.dp)
                )
            }

            OutlinedButton(
                onClick = onLock,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, kalam.neonCyan),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = kalam.neonCyan),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                    .height(46.dp)
                    .testTag("lock_private_vault_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Lock")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (privateItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.LockOpen,
                        contentDescription = null,
                        tint = kalam.neonCyan,
                        modifier = Modifier.size(46.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Your Private Folder is Empty",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Download Instagram Reels directly into this Private Folder, or tap 'Add Phone Files' above to protect your MP3, MP4 & Photo files with your password.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = kalam.subtleText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(privateItems, key = { "pv_${it.id}" }) { item ->
                    VaultMediaRowCard(
                        item = item,
                        isPrivateView = true,
                        onClick = { onPlayItem(item) },
                        onTogglePrivate = { onMoveToPublic(item) },
                        onDelete = { onDeleteItem(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultMediaRowCard(
    item: VaultMediaEntity,
    isPrivateView: Boolean,
    onClick: () -> Unit,
    onTogglePrivate: () -> Unit,
    onDelete: () -> Unit
) {
    val kalam = LocalKalamColors.current
    val isAudio = item.formatType.equals("MP3", ignoreCase = true)
    val isPhoto = item.formatType.equals("PHOTO", ignoreCase = true)
    val accent = when {
        isAudio -> kalam.neonCyan
        isPhoto -> Color(0xFF10B981)
        else -> kalam.neonPurple
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("vault_media_row_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, kalam.cardBorder.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        isAudio -> Icons.Filled.MusicNote
                        isPhoto -> Icons.Filled.Image
                        else -> Icons.Filled.Movie
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.qualityLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    if (item.sizeBytes > 0L) {
                        Text(
                            text = formatFileSize(item.sizeBytes),
                            style = MaterialTheme.typography.bodySmall,
                            color = kalam.subtleText
                        )
                    }
                }
            }

            IconButton(
                onClick = onTogglePrivate,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = if (isPrivateView) Icons.Filled.LockOpen else Icons.Filled.Lock,
                    contentDescription = if (isPrivateView) "Move out of Private Folder" else "Move to Private Folder",
                    tint = kalam.neonCyan,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete",
                    tint = kalam.subtleText,
                    modifier = Modifier.size(20.dp)
                )
            }

            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Play",
                tint = accent,
                modifier = Modifier.padding(start = 2.dp, end = 4.dp)
            )
        }
    }
}

@Composable
private fun ChangePrivatePasswordDialog(
    vaultError: String?,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val kalam = LocalKalamColors.current
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var newHint by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, kalam.neonCyan.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Change Private Folder Password",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = currentPass,
                    onValueChange = { currentPass = it },
                    label = { Text("Current Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text("New Password (min 4 chars)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = newHint,
                    onValueChange = { newHint = it },
                    label = { Text("New Hint (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!vaultError.isNullOrBlank()) {
                    Text(
                        text = vaultError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(currentPass, newPass, newHint) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = kalam.neonPurple,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Update Password")
                    }
                }
            }
        }
    }
}
