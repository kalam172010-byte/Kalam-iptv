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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.VaultMediaEntity
import com.example.data.repository.IptvRepository
import com.example.ui.theme.AmoledBg
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalKalamColors
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanBright
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.ObsidianBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    themeMode: AppThemeMode,
    activeStreamingUrl: String,
    customStreamTitle: String,
    channelCount: Int,
    lastSyncedAt: Long,
    isRefreshing: Boolean,
    privateVaultItems: List<VaultMediaEntity>,
    isPrivatePasswordSet: Boolean,
    isPrivateVaultUnlocked: Boolean,
    privateVaultHint: String,
    vaultError: String?,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSaveStreamingLink: (url: String, customTitle: String) -> Unit,
    onResetDefaultTamilPlaylist: () -> Unit,
    onRefreshPlaylist: () -> Unit,
    onClearHistory: () -> Unit,
    onSetupVaultPassword: (String, String, String) -> Unit,
    onUnlockVault: (String) -> Unit,
    onLockVault: () -> Unit,
    onChangeVaultPassword: (String, String, String) -> Unit,
    onImportToPrivateVault: (List<Uri>) -> Unit,
    onPlayPrivateItem: (VaultMediaEntity) -> Unit,
    onToggleItemPrivate: (VaultMediaEntity) -> Unit,
    onDeletePrivateItem: (VaultMediaEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    val isCustomDefault = !activeStreamingUrl.equals(IptvRepository.TAMIL_M3U_URL, ignoreCase = true)

    var linkInput by rememberSaveable(activeStreamingUrl) {
        mutableStateOf(activeStreamingUrl)
    }
    var titleInput by rememberSaveable(customStreamTitle) {
        mutableStateOf(customStreamTitle)
    }

    var showChangePasswordDialog by remember { mutableStateOf(false) }

    val privateFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportToPrivateVault(uris)
        }
    }

    val formattedSync = remember(lastSyncedAt) {
        if (lastSyncedAt <= 0L) {
            null
        } else {
            SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(lastSyncedAt))
        }
    }

    if (showChangePasswordDialog) {
        ChangePrivateFolderPasswordModal(
            errorText = vaultError,
            onConfirm = { oldPass, newPass, hint ->
                onChangeVaultPassword(oldPass, newPass, hint)
                showChangePasswordDialog = false
            },
            onDismiss = { showChangePasswordDialog = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("settings_screen")
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Password-Protected Private Folder (Inside Settings Option as requested!)
            item(key = "private_folder_settings_section") {
                SettingsSectionCard(
                    title = stringResource(R.string.private_vault_title),
                    icon = if (isPrivateVaultUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                    accent = kalam.neonPurple
                ) {
                    SettingsPrivateFolderContent(
                        privateVaultItems = privateVaultItems,
                        isPrivatePasswordSet = isPrivatePasswordSet,
                        isPrivateVaultUnlocked = isPrivateVaultUnlocked,
                        privateVaultHint = privateVaultHint,
                        vaultError = vaultError,
                        onSetupPassword = onSetupVaultPassword,
                        onUnlockVault = onUnlockVault,
                        onLockVault = onLockVault,
                        onOpenChangePassword = { showChangePasswordDialog = true },
                        onAddFilesFromPhone = {
                            privateFilePicker.launch(arrayOf("video/*", "audio/*", "image/*"))
                        },
                        onPlayMediaItem = onPlayPrivateItem,
                        onToggleItemPrivate = onToggleItemPrivate,
                        onDeleteItem = onDeletePrivateItem
                    )
                }
            }

            // 2. Add Your Streaming Link (Set as Default & Load to Home)
            item(key = "add_streaming_link_section") {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_add_streaming_link),
                    icon = Icons.Filled.AddLink,
                    accent = kalam.neonCyan
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.settings_playlist_source),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (isCustomDefault) {
                                            kalam.neonPurple.copy(alpha = 0.22f)
                                        } else {
                                            kalam.neonCyan.copy(alpha = 0.18f)
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (isCustomDefault) kalam.neonPurple else kalam.neonCyan,
                                        RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (isCustomDefault) {
                                        stringResource(R.string.settings_custom_badge)
                                    } else {
                                        stringResource(R.string.settings_default_badge)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCustomDefault) kalam.neonPurple else kalam.neonCyan
                                )
                            }
                        }

                        Text(
                            text = activeStreamingUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = kalam.neonCyan,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = stringResource(R.string.settings_streaming_link_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = kalam.subtleText
                        )

                        OutlinedTextField(
                            value = linkInput,
                            onValueChange = { linkInput = it },
                            label = {
                                Text(stringResource(R.string.settings_add_streaming_link))
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.settings_streaming_link_placeholder),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = kalam.subtleText
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Link,
                                    contentDescription = null,
                                    tint = kalam.neonCyan
                                )
                            },
                            trailingIcon = {
                                if (linkInput.isNotEmpty()) {
                                    IconButton(
                                        onClick = { linkInput = "" },
                                        modifier = Modifier.testTag("settings_clear_link_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = stringResource(R.string.search_clear),
                                            tint = kalam.subtleText
                                        )
                                    }
                                }
                            },
                            singleLine = true,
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
                                .testTag("settings_streaming_link_input")
                        )

                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = {
                                Text(stringResource(R.string.settings_channel_name_optional))
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Tv,
                                    contentDescription = null,
                                    tint = kalam.neonPurple
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                                focusedBorderColor = kalam.neonPurple,
                                unfocusedBorderColor = kalam.cardBorder,
                                focusedLabelColor = kalam.neonPurple,
                                unfocusedLabelColor = kalam.subtleText,
                                cursorColor = kalam.neonPurple
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_custom_title_input")
                        )

                        Button(
                            onClick = {
                                onSaveStreamingLink(linkInput, titleInput)
                            },
                            enabled = !isRefreshing && linkInput.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = kalam.neonPurple,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_save_streaming_link_button")
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(stringResource(R.string.settings_refreshing))
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.PlaylistPlay,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.settings_save_and_load))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.home_channels_count, channelCount),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = formattedSync?.let {
                                    stringResource(R.string.settings_last_synced, it)
                                } ?: stringResource(R.string.settings_never_synced),
                                style = MaterialTheme.typography.bodySmall,
                                color = kalam.subtleText
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRefreshPlaylist,
                                enabled = !isRefreshing,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, kalam.neonCyan.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = kalam.neonCyan
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_refresh_playlist_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_refresh_playlist),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isCustomDefault) {
                                OutlinedButton(
                                    onClick = {
                                        linkInput = IptvRepository.TAMIL_M3U_URL
                                        titleInput = ""
                                        onResetDefaultTamilPlaylist()
                                    },
                                    enabled = !isRefreshing,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, kalam.cardBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_reset_default_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Restore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.settings_reset_default_tamil),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = kalam.cardBorder.copy(alpha = 0.5f))

                        OutlinedButton(
                            onClick = onClearHistory,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, kalam.cardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_clear_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = null,
                                tint = kalam.subtleText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_clear_history))
                        }
                    }
                }
            }

            // 3. App Theme Selection
            item(key = "theme_section") {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_appearance),
                    icon = Icons.Filled.Palette,
                    accent = kalam.neonPurple
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ThemeOptionRow(
                            title = stringResource(R.string.settings_theme_neon_dark),
                            subtitle = "#080B14 • Neon Purple & Cyan",
                            swatchBg = ObsidianBg,
                            swatchPrimary = NeonPurple,
                            swatchSecondary = NeonCyan,
                            selected = themeMode == AppThemeMode.OBSIDIAN_NEON,
                            onClick = { onSelectTheme(AppThemeMode.OBSIDIAN_NEON) },
                            tag = "theme_obsidian_neon"
                        )
                        ThemeOptionRow(
                            title = stringResource(R.string.settings_theme_midnight_cyan),
                            subtitle = "Deep Sapphire • Electric Cyan Lead",
                            swatchBg = MidnightBg,
                            swatchPrimary = NeonCyan,
                            swatchSecondary = NeonPurple,
                            selected = themeMode == AppThemeMode.MIDNIGHT_CYAN,
                            onClick = { onSelectTheme(AppThemeMode.MIDNIGHT_CYAN) },
                            tag = "theme_midnight_cyan"
                        )
                        ThemeOptionRow(
                            title = stringResource(R.string.settings_theme_amoled),
                            subtitle = "Pure Black • Battery Saver OLED",
                            swatchBg = AmoledBg,
                            swatchPrimary = NeonPurpleBright,
                            swatchSecondary = NeonCyanBright,
                            selected = themeMode == AppThemeMode.TRUE_AMOLED,
                            onClick = { onSelectTheme(AppThemeMode.TRUE_AMOLED) },
                            tag = "theme_true_amoled"
                        )
                    }
                }
            }

            // 4. Brand / About Card
            item(key = "about_section") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            colors = listOf(
                                kalam.neonPurple.copy(alpha = 0.55f),
                                kalam.neonCyan.copy(alpha = 0.55f)
                            )
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(kalam.neonPurple, kalam.neonCyan)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.brand_display_name),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = kalam.neonCyan
                        )
                        Text(
                            text = "Developer: ${stringResource(R.string.brand_developer)} • ${stringResource(R.string.settings_version)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = kalam.subtleText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPrivateFolderContent(
    privateVaultItems: List<VaultMediaEntity>,
    isPrivatePasswordSet: Boolean,
    isPrivateVaultUnlocked: Boolean,
    privateVaultHint: String,
    vaultError: String?,
    onSetupPassword: (String, String, String) -> Unit,
    onUnlockVault: (String) -> Unit,
    onLockVault: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onAddFilesFromPhone: () -> Unit,
    onPlayMediaItem: (VaultMediaEntity) -> Unit,
    onToggleItemPrivate: (VaultMediaEntity) -> Unit,
    onDeleteItem: (VaultMediaEntity) -> Unit
) {
    val kalam = LocalKalamColors.current
    var isPrivateSectionOpened by rememberSaveable { mutableStateOf(false) }

    when {
        !isPrivateSectionOpened && !isPrivateVaultUnlocked -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Keep your private photos & media hidden with a password. Tap below to enter your password and view your Private Folder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = kalam.subtleText
                )
                Button(
                    onClick = { isPrivateSectionOpened = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = kalam.neonPurple,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_open_private_folder_button")
                ) {
                    Icon(imageVector = Icons.Filled.Lock, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open Private Folder",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        !isPrivatePasswordSet -> {
            var pass by rememberSaveable { mutableStateOf("") }
            var confirmPass by rememberSaveable { mutableStateOf("") }
            var hint by rememberSaveable { mutableStateOf("") }
            var showPass by remember { mutableStateOf(false) }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.private_vault_setup_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = kalam.subtleText
                )

                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text(stringResource(R.string.private_vault_password_label)) },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_vault_setup_password_input")
                )

                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it },
                    label = { Text(stringResource(R.string.private_vault_confirm_label)) },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_vault_setup_confirm_input")
                )

                OutlinedTextField(
                    value = hint,
                    onValueChange = { hint = it },
                    label = { Text(stringResource(R.string.private_vault_hint_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!vaultError.isNullOrBlank()) {
                    Text(
                        text = vaultError,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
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
                        .height(48.dp)
                        .testTag("settings_vault_create_button")
                ) {
                    Icon(imageVector = Icons.Filled.Key, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.private_vault_create_button),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        !isPrivateVaultUnlocked -> {
            var pass by rememberSaveable { mutableStateOf("") }
            var showPass by remember { mutableStateOf(false) }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.private_vault_unlock_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = kalam.subtleText
                )

                if (privateVaultHint.isNotBlank()) {
                    Text(
                        text = "Hint: $privateVaultHint",
                        style = MaterialTheme.typography.labelMedium,
                        color = kalam.neonCyan
                    )
                }

                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text(stringResource(R.string.private_vault_enter_password)) },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_vault_unlock_input")
                )

                if (!vaultError.isNullOrBlank()) {
                    Text(
                        text = vaultError,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = { onUnlockVault(pass) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = kalam.neonPurple,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_vault_unlock_button")
                ) {
                    Icon(imageVector = Icons.Filled.LockOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.private_vault_unlock_button),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${privateVaultItems.size} Private Photo(s)/File(s) • Unlocked",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = kalam.neonCyan
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onOpenChangePassword) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = null,
                                tint = kalam.neonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Password",
                                style = MaterialTheme.typography.labelMedium,
                                color = kalam.neonCyan
                            )
                        }
                        TextButton(
                            onClick = {
                                isPrivateSectionOpened = false
                                onLockVault()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = kalam.neonPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Lock",
                                style = MaterialTheme.typography.labelMedium,
                                color = kalam.neonPurple
                            )
                        }
                    }
                }

                Button(
                    onClick = onAddFilesFromPhone,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = kalam.neonPurple,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_vault_add_files_button")
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Upload Photos / Move Files to Private Folder",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (privateVaultItems.isEmpty()) {
                    Text(
                        text = "No private photos yet. Upload photos using the button above, or tap 'Move to Folder' while viewing any photo in Phone Files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = kalam.subtleText
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        privateVaultItems.forEach { item ->
                            SettingsPrivateVaultItemRow(
                                item = item,
                                onPlay = { onPlayMediaItem(item) },
                                onRestorePublic = { onToggleItemPrivate(item) },
                                onDelete = { onDeleteItem(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPrivateVaultItemRow(
    item: VaultMediaEntity,
    onPlay: () -> Unit,
    onRestorePublic: () -> Unit,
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
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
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
                        imageVector = if (isMp3) Icons.Filled.AudioFile else Icons.Filled.VideoFile,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.qualityLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1
                )
            }

            IconButton(
                onClick = onPlay,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isPhoto) Icons.Filled.Visibility else Icons.Filled.PlayArrow,
                    contentDescription = "Open",
                    tint = kalam.neonCyan
                )
            }

            IconButton(
                onClick = onRestorePublic,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LockOpen,
                    contentDescription = "Move out of Private Folder",
                    tint = kalam.subtleText
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(36.dp)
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

@Composable
private fun ChangePrivateFolderPasswordModal(
    errorText: String?,
    onConfirm: (currentPass: String, newPass: String, hint: String) -> Unit,
    onDismiss: () -> Unit
) {
    val kalam = LocalKalamColors.current
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, kalam.neonPurple.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.private_vault_change_password),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = currentPass,
                    onValueChange = { currentPass = it },
                    label = { Text("Current Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text("New Password (4+ chars)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = hint,
                    onValueChange = { hint = it },
                    label = { Text(stringResource(R.string.private_vault_hint_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = kalam.subtleText)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(currentPass, newPass, hint) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = kalam.neonPurple,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Save Password")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    content: @Composable () -> Unit
) {
    val kalam = LocalKalamColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, kalam.cardBorder.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun ThemeOptionRow(
    title: String,
    subtitle: String,
    swatchBg: Color,
    swatchPrimary: Color,
    swatchSecondary: Color,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val kalam = LocalKalamColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.background.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) kalam.neonCyan else kalam.cardBorder.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(swatchBg)
                    .border(1.dp, kalam.cardBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(swatchPrimary)
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(swatchSecondary)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = kalam.subtleText
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = kalam.neonCyan,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
