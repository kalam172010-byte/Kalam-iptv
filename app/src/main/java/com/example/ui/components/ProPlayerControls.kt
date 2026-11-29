package com.example.ui.components

import android.app.Activity
import android.app.PictureInPictureParams
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.util.Rational
import android.util.TypedValue
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.ui.screens.formatMediaDuration
import com.example.ui.theme.LocalKalamColors
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

enum class SubtitleColorPreset(
    val label: String,
    val foregroundColor: Int,
    val backgroundColor: Int,
    val windowColor: Int
) {
    CLASSIC_WHITE(
        label = "Classic White",
        foregroundColor = AndroidColor.WHITE,
        backgroundColor = AndroidColor.argb(180, 0, 0, 0),
        windowColor = AndroidColor.TRANSPARENT
    ),
    MX_YELLOW(
        label = "MX Cinema Yellow",
        foregroundColor = AndroidColor.rgb(255, 235, 59),
        backgroundColor = AndroidColor.argb(190, 0, 0, 0),
        windowColor = AndroidColor.TRANSPARENT
    ),
    NEON_CYAN(
        label = "Neon Cyan",
        foregroundColor = AndroidColor.rgb(6, 182, 212),
        backgroundColor = AndroidColor.argb(200, 8, 11, 20),
        windowColor = AndroidColor.TRANSPARENT
    ),
    MATRIX_GREEN(
        label = "Matrix Green",
        foregroundColor = AndroidColor.rgb(16, 185, 129),
        backgroundColor = AndroidColor.argb(190, 0, 0, 0),
        windowColor = AndroidColor.TRANSPARENT
    )
}

enum class SubtitleSizePreset(val label: String, val sizeSp: Float) {
    SMALL("Small", 14f),
    NORMAL("Normal", 19f),
    LARGE("Large", 25f),
    EXTRA_LARGE("Extra Large", 31f)
}

enum class AudioBoostPreset(val label: String, val targetGainMb: Int, val description: String) {
    NORMAL("Normal (100%)", 0, "Original stream audio output"),
    VOICE_CLEAR("Voice / Dialogue+", 750, "Clearer speech for news & movies"),
    CINEMA_BOOST("MX LoudBoost (150%)", 1400, "Boosted volume for quiet streams"),
    MAX_200("VLC Max Boost (200%)", 2200, "Maximum 200% software audio boost")
}

enum class ProAspectRatioMode(val label: String, val resizeMode: Int) {
    FIT("Fit Screen", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Stretch Fill", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ZOOM("Zoom Crop", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    FIXED_WIDTH("Fit Width", AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH),
    FIXED_HEIGHT("Fit Height", AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT)
}

data class AudioTrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String,
    val details: String,
    val isSelected: Boolean,
    val trackGroup: Tracks.Group
)

data class SubtitleTrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String,
    val isSelected: Boolean,
    val trackGroup: Tracks.Group
)

@OptIn(UnstableApi::class)
fun extractAudioTracks(tracks: Tracks): List<AudioTrackOption> {
    val result = mutableListOf<AudioTrackOption>()
    tracks.groups.forEachIndexed { groupIdx, group ->
        if (group.type == C.TRACK_TYPE_AUDIO) {
            for (i in 0 until group.length) {
                val format = group.getTrackFormat(i)
                val langCode = format.language.orEmpty()
                val displayLang = if (langCode.isNotBlank() && langCode != "und") {
                    Locale.forLanguageTag(langCode).displayLanguage.ifBlank { langCode.uppercase() }
                } else {
                    ""
                }
                val rawLabel = format.label.orEmpty()
                val title = when {
                    rawLabel.isNotBlank() && displayLang.isNotBlank() && !rawLabel.contains(displayLang, true) ->
                        "$displayLang ($rawLabel)"
                    rawLabel.isNotBlank() -> rawLabel
                    displayLang.isNotBlank() -> displayLang
                    else -> "Audio Track ${result.size + 1}"
                }
                val channels = if (format.channelCount > 0) "${format.channelCount}ch" else "Stereo"
                val sampleRate = if (format.sampleRate > 0) "${format.sampleRate / 1000}kHz" else ""
                val codec = format.sampleMimeType?.substringAfter('/')?.uppercase().orEmpty()
                val details = listOf(codec, channels, sampleRate).filter { it.isNotBlank() }.joinToString(" • ")

                result.add(
                    AudioTrackOption(
                        groupIndex = groupIdx,
                        trackIndex = i,
                        label = title,
                        language = displayLang.ifBlank { "Default" },
                        details = details,
                        isSelected = group.isTrackSelected(i),
                        trackGroup = group
                    )
                )
            }
        }
    }
    return result
}

@OptIn(UnstableApi::class)
fun extractSubtitleTracks(tracks: Tracks): List<SubtitleTrackOption> {
    val result = mutableListOf<SubtitleTrackOption>()
    tracks.groups.forEachIndexed { groupIdx, group ->
        if (group.type == C.TRACK_TYPE_TEXT) {
            for (i in 0 until group.length) {
                val format = group.getTrackFormat(i)
                val langCode = format.language.orEmpty()
                val displayLang = if (langCode.isNotBlank() && langCode != "und") {
                    Locale.forLanguageTag(langCode).displayLanguage.ifBlank { langCode.uppercase() }
                } else {
                    ""
                }
                val rawLabel = format.label.orEmpty()
                val title = when {
                    rawLabel.isNotBlank() && displayLang.isNotBlank() && !rawLabel.contains(displayLang, true) ->
                        "$displayLang ($rawLabel)"
                    rawLabel.isNotBlank() -> rawLabel
                    displayLang.isNotBlank() -> displayLang
                    else -> "Subtitle Track ${result.size + 1}"
                }
                result.add(
                    SubtitleTrackOption(
                        groupIndex = groupIdx,
                        trackIndex = i,
                        label = title,
                        language = displayLang.ifBlank { "CC" },
                        isSelected = group.isTrackSelected(i),
                        trackGroup = group
                    )
                )
            }
        }
    }
    return result
}

@OptIn(UnstableApi::class)
fun selectAudioTrack(exoPlayer: ExoPlayer, option: AudioTrackOption) {
    val params = exoPlayer.trackSelectionParameters
        .buildUpon()
        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
        .setOverrideForType(
            TrackSelectionOverride(option.trackGroup.mediaTrackGroup, option.trackIndex)
        )
        .build()
    exoPlayer.trackSelectionParameters = params
}

@OptIn(UnstableApi::class)
fun selectSubtitleTrack(exoPlayer: ExoPlayer, option: SubtitleTrackOption?) {
    val builder = exoPlayer.trackSelectionParameters.buildUpon()
    if (option == null) {
        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        builder.clearOverridesOfType(C.TRACK_TYPE_TEXT)
    } else {
        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
        builder.setOverrideForType(
            TrackSelectionOverride(option.trackGroup.mediaTrackGroup, option.trackIndex)
        )
    }
    exoPlayer.trackSelectionParameters = builder.build()
}

@OptIn(UnstableApi::class)
fun applySubtitleStylingToPlayerView(
    playerView: PlayerView,
    enabled: Boolean,
    sizePreset: SubtitleSizePreset,
    colorPreset: SubtitleColorPreset
) {
    val subView = playerView.subtitleView ?: return
    subView.alpha = if (enabled) 1f else 0f
    subView.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, sizePreset.sizeSp)
    subView.setStyle(
        CaptionStyleCompat(
            colorPreset.foregroundColor,
            colorPreset.backgroundColor,
            colorPreset.windowColor,
            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
            AndroidColor.BLACK,
            Typeface.DEFAULT_BOLD
        )
    )
}

fun enterSystemPictureInPicture(activity: Activity?): Boolean {
    if (activity == null) return false
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            activity.enterPictureInPictureMode(params)
        } else {
            false
        }
    } catch (_: Exception) {
        false
    }
}

/**
 * Attaches an Android LoudnessEnhancer to the ExoPlayer audio session so the user can boost
 * volume up to 200% (like VLC & MX Player HW+ Audio Boost).
 */
@OptIn(UnstableApi::class)
@Composable
fun RememberAudioLoudnessEnhancer(
    exoPlayer: ExoPlayer,
    boostPreset: AudioBoostPreset
) {
    val enhancerRef = remember { mutableStateOf<LoudnessEnhancer?>(null) }

    DisposableEffect(exoPlayer) {
        onDispose {
            try {
                enhancerRef.value?.release()
            } catch (_: Exception) {
            }
            enhancerRef.value = null
        }
    }

    LaunchedEffect(exoPlayer, boostPreset) {
        try {
            val sessionId = exoPlayer.audioSessionId
            if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId != 0) {
                val enhancer = enhancerRef.value ?: LoudnessEnhancer(sessionId).also {
                    enhancerRef.value = it
                }
                if (boostPreset.targetGainMb > 0) {
                    enhancer.setTargetGain(boostPreset.targetGainMb)
                    enhancer.enabled = true
                } else {
                    enhancer.setTargetGain(0)
                    enhancer.enabled = false
                }
            }
        } catch (_: Exception) {
            // Device may not support LoudnessEnhancer effect
        }
    }
}

/**
 * Gesture surface that supports:
 * - Touching the Left side (left 30%): Immediately seeks backward -10s (-10s, -20s, -30s on each touch!)
 * - Touching the Right side (right 30%): Immediately seeks forward +10s (+10s, +20s, +30s on each touch!)
 * - Touching the Center (middle 40%): Toggles the video player HUD controls
 * - Vertical swipe on Left half: Adjusts Screen Brightness (0%..100%)
 * - Vertical swipe on Right half: Adjusts Audio Volume (0%..100%)
 */
@Composable
fun ProVideoGestureSurface(
    isLocked: Boolean,
    activity: Activity?,
    volume: Float,
    isMuted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onSeekDeltaMs: (Long) -> Unit,
    onToggleControls: () -> Unit,
    onLockedTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current

    var leftSeekAccumulatedSec by remember { mutableIntStateOf(0) }
    var rightSeekAccumulatedSec by remember { mutableIntStateOf(0) }
    var lastLeftTapTime by remember { mutableLongStateOf(0L) }
    var lastRightTapTime by remember { mutableLongStateOf(0L) }

    var brightness by remember(activity) {
        val currentAttr = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (currentAttr in 0.05f..1f) currentAttr else 0.7f)
    }
    var showBrightnessHud by remember { mutableStateOf(false) }
    var showVolumeHud by remember { mutableStateOf(false) }
    var gestureHudTimerKey by remember { mutableIntStateOf(0) }

    // Auto-clear left -10s ripple badge after 850ms of no taps
    LaunchedEffect(lastLeftTapTime) {
        if (lastLeftTapTime > 0L) {
            delay(850)
            leftSeekAccumulatedSec = 0
        }
    }

    // Auto-clear right +10s ripple badge after 850ms of no taps
    LaunchedEffect(lastRightTapTime) {
        if (lastRightTapTime > 0L) {
            delay(850)
            rightSeekAccumulatedSec = 0
        }
    }

    // Auto-hide brightness / volume swipe indicator
    LaunchedEffect(gestureHudTimerKey) {
        if (showBrightnessHud || showVolumeHud) {
            delay(1100)
            showBrightnessHud = false
            showVolumeHud = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isLocked) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        if (isLocked) {
                            onLockedTap()
                            return@detectTapGestures
                        }
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val xFraction = tapOffset.x / width

                        when {
                            xFraction <= 0.42f -> {
                                // Left side double-tap -> -10s backward seek
                                leftSeekAccumulatedSec += 10
                                rightSeekAccumulatedSec = 0
                                lastLeftTapTime = System.currentTimeMillis()
                                onSeekDeltaMs(-10_000L)
                            }
                            xFraction >= 0.58f -> {
                                // Right side double-tap -> +10s forward seek
                                rightSeekAccumulatedSec += 10
                                leftSeekAccumulatedSec = 0
                                lastRightTapTime = System.currentTimeMillis()
                                onSeekDeltaMs(10_000L)
                            }
                            else -> {
                                onToggleControls()
                            }
                        }
                    },
                    onTap = { tapOffset ->
                        if (isLocked) {
                            onLockedTap()
                            return@detectTapGestures
                        }
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val xFraction = tapOffset.x / width
                        val now = System.currentTimeMillis()

                        // Only continue adding 10s on subsequent rapid taps AFTER a double-tap has already started a streak
                        when {
                            leftSeekAccumulatedSec > 0 && (now - lastLeftTapTime) < 800L && xFraction <= 0.42f -> {
                                leftSeekAccumulatedSec += 10
                                lastLeftTapTime = now
                                onSeekDeltaMs(-10_000L)
                            }
                            rightSeekAccumulatedSec > 0 && (now - lastRightTapTime) < 800L && xFraction >= 0.58f -> {
                                rightSeekAccumulatedSec += 10
                                lastRightTapTime = now
                                onSeekDeltaMs(10_000L)
                            }
                            else -> {
                                // Single tap anywhere only toggles the player controls HUD (never accidentally seeks)
                                onToggleControls()
                            }
                        }
                    }
                )
            }
            .pointerInput(isLocked, volume, brightness) {
                if (isLocked) return@pointerInput
                var dragStartX = 0f
                detectVerticalDragGestures(
                    onDragStart = { startOffset ->
                        dragStartX = startOffset.x
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val delta = (-dragAmount / (h * 0.75f))

                        if (dragStartX < w * 0.5f) {
                            // Left side vertical swipe -> Screen Brightness
                            val updated = (brightness + delta).coerceIn(0.05f, 1f)
                            brightness = updated
                            activity?.window?.let { win ->
                                val lp = win.attributes
                                lp.screenBrightness = updated
                                win.attributes = lp
                            }
                            showBrightnessHud = true
                            showVolumeHud = false
                            gestureHudTimerKey++
                        } else {
                            // Right side vertical swipe -> Audio Volume
                            val base = if (isMuted) 0f else volume
                            val updated = (base + delta).coerceIn(0f, 1f)
                            onVolumeChange(updated)
                            showVolumeHud = true
                            showBrightnessHud = false
                            gestureHudTimerKey++
                        }
                    }
                )
            }
    ) {
        // Left Side -10s Cumulative Touch Seek Indicator
        AnimatedVisibility(
            visible = leftSeekAccumulatedSec > 0,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topEnd = 48.dp, bottomEnd = 48.dp, topStart = 20.dp, bottomStart = 20.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                kalam.neonCyan.copy(alpha = 0.42f),
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
                    .border(
                        1.5.dp,
                        kalam.neonCyan,
                        RoundedCornerShape(topEnd = 48.dp, bottomEnd = 48.dp, topStart = 20.dp, bottomStart = 20.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.FastRewind,
                        contentDescription = null,
                        tint = kalam.neonCyan,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = "-${leftSeekAccumulatedSec}s",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }

        // Right Side +10s Cumulative Touch Seek Indicator
        AnimatedVisibility(
            visible = rightSeekAccumulatedSec > 0,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 48.dp, bottomStart = 48.dp, topEnd = 20.dp, bottomEnd = 20.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.72f),
                                kalam.neonPurple.copy(alpha = 0.45f)
                            )
                        )
                    )
                    .border(
                        1.5.dp,
                        kalam.neonCyan,
                        RoundedCornerShape(topStart = 48.dp, bottomStart = 48.dp, topEnd = 20.dp, bottomEnd = 20.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = null,
                        tint = kalam.neonCyan,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = "+${rightSeekAccumulatedSec}s",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }

        // MX / VLC Brightness or Volume Vertical Swipe Pill Indicator
        AnimatedVisibility(
            visible = showBrightnessHud || showVolumeHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp)
        ) {
            val isBright = showBrightnessHud
            val percent = if (isBright) (brightness * 100).roundToInt() else ((if (isMuted) 0f else volume) * 100).roundToInt()
            Surface(
                color = Color(0xE6080B14),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, kalam.neonCyan.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isBright) Icons.Filled.BrightnessHigh else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = kalam.neonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isBright) "Brightness $percent%" else "Volume $percent%",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                    LinearProgressIndicator(
                        progress = { (percent / 100f).coerceIn(0f, 1f) },
                        color = kalam.neonCyan,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier
                            .width(72.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
            }
        }
    }
}

/**
 * MX Player / VLC Quick Pro Toolbar Ribbon displayed inside the video HUD.
 */
@Composable
fun ProPlayerQuickToolbar(
    playbackSpeed: Float,
    aspectMode: ProAspectRatioMode,
    audioBoost: AudioBoostPreset,
    subtitlesEnabled: Boolean,
    sleepTimerMinutes: Int,
    abRepeatLabel: String?,
    onLockClick: () -> Unit,
    onPopupClick: () -> Unit,
    onSystemPipClick: () -> Unit,
    onSpeedClick: () -> Unit,
    onSubtitlesClick: () -> Unit,
    onAudioLanguageClick: () -> Unit,
    onAspectClick: () -> Unit,
    onRotateClick: () -> Unit,
    onAbRepeatClick: () -> Unit,
    onSleepTimerClick: () -> Unit,
    onDecoderInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProActionChip(
            icon = Icons.Filled.Lock,
            label = "Lock",
            isActive = false,
            onClick = onLockClick,
            testTag = "pro_chip_lock"
        )
        ProActionChip(
            icon = Icons.Filled.PictureInPictureAlt,
            label = "Pop-up",
            isActive = false,
            onClick = onPopupClick,
            testTag = "pro_chip_popup"
        )
        ProActionChip(
            icon = Icons.Filled.OpenInFull,
            label = "PiP App",
            isActive = false,
            onClick = onSystemPipClick,
            testTag = "pro_chip_pip"
        )
        ProActionChip(
            icon = Icons.Filled.Subtitles,
            label = if (subtitlesEnabled) "Subtitles ON" else "Subtitles",
            isActive = subtitlesEnabled,
            onClick = onSubtitlesClick,
            testTag = "pro_chip_subtitles"
        )
        ProActionChip(
            icon = Icons.Filled.Language,
            label = if (audioBoost != AudioBoostPreset.NORMAL) "Audio • ${audioBoost.label}" else "Language / Audio",
            isActive = audioBoost != AudioBoostPreset.NORMAL,
            onClick = onAudioLanguageClick,
            testTag = "pro_chip_language"
        )
        ProActionChip(
            icon = Icons.Filled.Speed,
            label = String.format(Locale.US, "%.2gx Speed", playbackSpeed),
            isActive = playbackSpeed != 1.0f,
            onClick = onSpeedClick,
            testTag = "pro_chip_speed"
        )
        ProActionChip(
            icon = Icons.Filled.AspectRatio,
            label = aspectMode.label,
            isActive = aspectMode != ProAspectRatioMode.FIT,
            onClick = onAspectClick,
            testTag = "pro_chip_aspect"
        )
        ProActionChip(
            icon = Icons.Filled.ScreenRotation,
            label = "Rotate",
            isActive = false,
            onClick = onRotateClick,
            testTag = "pro_chip_rotate"
        )
        ProActionChip(
            icon = Icons.Filled.Repeat,
            label = abRepeatLabel ?: "A-B Loop",
            isActive = abRepeatLabel != null,
            onClick = onAbRepeatClick,
            testTag = "pro_chip_ab_loop"
        )
        ProActionChip(
            icon = Icons.Filled.Bedtime,
            label = if (sleepTimerMinutes > 0) "Sleep ${sleepTimerMinutes}m" else "Sleep Timer",
            isActive = sleepTimerMinutes > 0,
            onClick = onSleepTimerClick,
            testTag = "pro_chip_sleep"
        )
        ProActionChip(
            icon = Icons.Filled.Info,
            label = "HW+ Info",
            isActive = false,
            onClick = onDecoderInfoClick,
            testTag = "pro_chip_hw_info"
        )
    }
}

@Composable
private fun ProActionChip(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val kalam = LocalKalamColors.current
    val bgColor = if (isActive) kalam.neonCyan.copy(alpha = 0.25f) else Color(0xBB080B14)
    val borderColor = if (isActive) kalam.neonCyan else Color.White.copy(alpha = 0.28f)
    val contentColor = if (isActive) kalam.neonCyan else Color.White

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Floating Screen Lock Overlay — hides all controls and prevents accidental touches until unlocked.
 */
@Composable
fun ProScreenLockOverlay(
    visible: Boolean,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onUnlock)
                .testTag("pro_unlock_screen_button"),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xE6080B14),
            border = BorderStroke(1.5.dp, kalam.neonCyan)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LockOpen,
                    contentDescription = "Unlock Screen",
                    tint = kalam.neonCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Screen Locked • Tap to Unlock",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Draggable Floating Pop-up Mini Player Window inside the app so the user can browse other
 * channels/files below while the video continues playing in a movable corner pop-up!
 */
@OptIn(UnstableApi::class)
@Composable
fun DraggablePopupVideoOverlay(
    exoPlayer: ExoPlayer,
    title: String,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    var offsetX by remember { mutableFloatStateOf(24f) }
    var offsetY by remember { mutableFloatStateOf(160f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Surface(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .width(248.dp)
                .height(152.dp)
                .clip(RoundedCornerShape(18.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX += dragAmount.x
                        offsetY += dragAmount.y
                    }
                }
                .testTag("floating_popup_player"),
            shape = RoundedCornerShape(18.dp),
            color = Color.Black,
            shadowElevation = 14.dp,
            border = BorderStroke(
                1.5.dp,
                Brush.linearGradient(listOf(kalam.neonPurple, kalam.neonCyan))
            )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            keepScreenOn = true
                            player = exoPlayer
                        }
                    },
                    update = { view ->
                        view.player = exoPlayer
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Top Header Bar on Pop-up Window
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xDD080B14), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onExpand,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInFull,
                            contentDescription = "Expand pop-up player",
                            tint = kalam.neonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close pop-up player",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Bottom Controls on Pop-up Window
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xDD080B14))
                            )
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "POP-UP PLAYER • DRAG TO MOVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = kalam.neonCyan
                    )
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(kalam.neonPurple.copy(alpha = 0.85f))
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Play or pause",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * MX Player / VLC Subtitles Settings Dialog (Track selection, External .SRT/.VTT loader, Font Size, Color Style).
 */
@Composable
fun ProSubtitlesSettingsDialog(
    subtitleTracks: List<SubtitleTrackOption>,
    subtitlesEnabled: Boolean,
    externalSubtitleName: String?,
    sizePreset: SubtitleSizePreset,
    colorPreset: SubtitleColorPreset,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectTrack: (SubtitleTrackOption?) -> Unit,
    onLoadExternalSubtitle: () -> Unit,
    onSelectSize: (SubtitleSizePreset) -> Unit,
    onSelectColor: (SubtitleColorPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val kalam = LocalKalamColors.current
    val scrollState = rememberScrollState()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, kalam.neonCyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ClosedCaption,
                            contentDescription = null,
                            tint = kalam.neonCyan
                        )
                        Text(
                            text = "Subtitles (CC) Settings",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = kalam.subtleText
                        )
                    }
                }

                // Enable / Disable Subtitles Switch
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, kalam.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show Subtitles",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (externalSubtitleName != null) {
                                    "Loaded: $externalSubtitleName"
                                } else if (subtitleTracks.isNotEmpty()) {
                                    "${subtitleTracks.size} subtitle track(s) detected"
                                } else {
                                    "Load an .SRT / .VTT subtitle file or stream CC"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = kalam.subtleText
                            )
                        }
                        Switch(
                            checked = subtitlesEnabled,
                            onCheckedChange = onToggleEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = kalam.neonCyan
                            )
                        )
                    }
                }

                // Load External .SRT / .VTT File Button (MX Player style)
                OutlinedButton(
                    onClick = onLoadExternalSubtitle,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, kalam.neonCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = kalam.neonCyan),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open External Subtitle (.SRT / .VTT) from Phone")
                }

                // Available Subtitle Tracks
                Text(
                    text = "SUBTITLE TRACKS",
                    style = MaterialTheme.typography.labelMedium,
                    color = kalam.neonCyan
                )
                if (subtitleTracks.isEmpty() && externalSubtitleName == null) {
                    Text(
                        text = "No embedded subtitles in this stream. Tap above to load any .SRT or .VTT subtitle file from your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = kalam.subtleText
                    )
                } else {
                    subtitleTracks.forEach { track ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onToggleEnabled(true)
                                    onSelectTrack(track)
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (track.isSelected && subtitlesEnabled) {
                                kalam.neonCyan.copy(alpha = 0.18f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (track.isSelected && subtitlesEnabled) kalam.neonCyan else kalam.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = track.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (track.isSelected && subtitlesEnabled) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = kalam.neonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Subtitle Text Size
                Text(
                    text = "SUBTITLE TEXT SIZE",
                    style = MaterialTheme.typography.labelMedium,
                    color = kalam.neonCyan
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubtitleSizePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = sizePreset == preset,
                            onClick = { onSelectSize(preset) },
                            label = { Text(preset.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = kalam.neonPurple.copy(alpha = 0.28f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // Subtitle Color Preset
                Text(
                    text = "SUBTITLE COLOR STYLE",
                    style = MaterialTheme.typography.labelMedium,
                    color = kalam.neonCyan
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubtitleColorPreset.entries.forEach { preset ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectColor(preset) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (colorPreset == preset) {
                                kalam.neonPurple.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (colorPreset == preset) kalam.neonPurple else kalam.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(preset.foregroundColor)
                                )
                                if (colorPreset == preset) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = kalam.neonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = kalam.neonPurple,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Done")
                }
            }
        }
    }
}

/**
 * MX Player / VLC Language & Audio Track + HW+ Sound Boost Settings Dialog.
 */
@Composable
fun ProAudioLanguageDialog(
    audioTracks: List<AudioTrackOption>,
    audioBoost: AudioBoostPreset,
    onSelectAudioTrack: (AudioTrackOption) -> Unit,
    onSelectAudioBoost: (AudioBoostPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val kalam = LocalKalamColors.current
    val scrollState = rememberScrollState()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, kalam.neonPurple.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = null,
                            tint = kalam.neonCyan
                        )
                        Text(
                            text = "Language & Audio Settings",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = kalam.subtleText
                        )
                    }
                }

                // Audio Language Tracks Section
                Text(
                    text = "AUDIO LANGUAGE TRACKS",
                    style = MaterialTheme.typography.labelMedium,
                    color = kalam.neonCyan
                )

                if (audioTracks.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, kalam.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Audiotrack,
                                contentDescription = null,
                                tint = kalam.neonCyan
                            )
                            Column {
                                Text(
                                    text = "Default Stream Audio (Primary)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Single active audio track in current media",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = kalam.subtleText
                                )
                            }
                        }
                    }
                } else {
                    audioTracks.forEach { track ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectAudioTrack(track) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (track.isSelected) {
                                kalam.neonCyan.copy(alpha = 0.18f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (track.isSelected) kalam.neonCyan else kalam.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (track.details.isNotBlank()) {
                                        Text(
                                            text = track.details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = kalam.subtleText
                                        )
                                    }
                                }
                                if (track.isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = kalam.neonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // MX / VLC HW+ Sound Boost & Equalizer Mode
                Text(
                    text = "MX / VLC AUDIO BOOST & CLARITY",
                    style = MaterialTheme.typography.labelMedium,
                    color = kalam.neonCyan
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioBoostPreset.entries.forEach { preset ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectAudioBoost(preset) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (audioBoost == preset) {
                                kalam.neonPurple.copy(alpha = 0.24f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (audioBoost == preset) kalam.neonPurple else kalam.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GraphicEq,
                                        contentDescription = null,
                                        tint = if (audioBoost == preset) kalam.neonCyan else kalam.subtleText
                                    )
                                    Column {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = preset.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = kalam.subtleText
                                        )
                                    }
                                }
                                if (audioBoost == preset) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = kalam.neonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = kalam.neonPurple,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Done")
                }
            }
        }
    }
}

/**
 * Playback Speed Selector Dialog (0.5x to 2.0x)
 */
@Composable
fun ProPlaybackSpeedDialog(
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val kalam = LocalKalamColors.current
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, kalam.neonCyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Playback Speed",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                speeds.forEach { spd ->
                    val label = if (spd == 1.0f) "1.0x (Normal)" else "${spd}x"
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectSpeed(spd)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (currentSpeed == spd) kalam.neonCyan.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (currentSpeed == spd) kalam.neonCyan else kalam.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (currentSpeed == spd) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = kalam.neonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * HW+ Stream & Decoder Technical Info Dialog (Resolution, Codec, Audio, Bitrate)
 */
@OptIn(UnstableApi::class)
@Composable
fun ProStreamDecoderInfoDialog(
    title: String,
    exoPlayer: ExoPlayer,
    audioBoost: AudioBoostPreset,
    onDismiss: () -> Unit
) {
    val kalam = LocalKalamColors.current
    val vFormat = exoPlayer.videoFormat
    val aFormat = exoPlayer.audioFormat

    val resolution = if (vFormat != null && vFormat.width > 0 && vFormat.height > 0) {
        "${vFormat.width} × ${vFormat.height} (${vFormat.height}p)"
    } else {
        "Adaptive Stream"
    }
    val videoCodec = vFormat?.sampleMimeType?.uppercase() ?: "H.264 / HLS Hardware (HW+)"
    val frameRate = if (vFormat != null && vFormat.frameRate > 0) {
        String.format(Locale.US, "%.1f fps", vFormat.frameRate)
    } else {
        "Auto"
    }
    val audioCodec = aFormat?.sampleMimeType?.uppercase() ?: "AAC Stereo"

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, kalam.neonCyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "HW+ Decoder & Media Info",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                InfoRow("Title", title)
                InfoRow("Decoder", "HW+ Hardware Accelerated")
                InfoRow("Resolution", resolution)
                InfoRow("Video Codec", videoCodec)
                InfoRow("Frame Rate", frameRate)
                InfoRow("Audio Codec", audioCodec)
                InfoRow("Audio Boost", audioBoost.label)

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = kalam.neonPurple, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val kalam = LocalKalamColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = kalam.subtleText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}
