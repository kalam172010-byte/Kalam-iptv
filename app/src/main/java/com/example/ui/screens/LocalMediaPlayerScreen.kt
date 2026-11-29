package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.net.Uri
import android.provider.OpenableColumns
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.LocalMediaItem
import com.example.data.model.LocalMediaType
import com.example.ui.components.AudioBoostPreset
import com.example.ui.components.AudioTrackOption
import com.example.ui.components.DraggablePopupVideoOverlay
import com.example.ui.components.ProAspectRatioMode
import com.example.ui.components.ProAudioLanguageDialog
import com.example.ui.components.ProPlaybackSpeedDialog
import com.example.ui.components.ProPlayerQuickToolbar
import com.example.ui.components.ProScreenLockOverlay
import com.example.ui.components.ProStreamDecoderInfoDialog
import com.example.ui.components.ProSubtitlesSettingsDialog
import com.example.ui.components.ProVideoGestureSurface
import com.example.ui.components.RememberAudioLoudnessEnhancer
import com.example.ui.components.SubtitleColorPreset
import com.example.ui.components.SubtitleSizePreset
import com.example.ui.components.SubtitleTrackOption
import com.example.ui.components.applySubtitleStylingToPlayerView
import com.example.ui.components.enterSystemPictureInPicture
import com.example.ui.components.extractAudioTracks
import com.example.ui.components.extractSubtitleTracks
import com.example.ui.components.selectAudioTrack
import com.example.ui.components.selectSubtitleTrack
import com.example.ui.theme.LocalKalamColors
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun LocalMediaPlayerScreen(
    initialMediaId: String,
    allMediaItems: List<LocalMediaItem>,
    onRecordPlayed: (String) -> Unit,
    onMoveToPrivateFolder: ((LocalMediaItem) -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findLocalActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalConfiguration.current
    val kalam = LocalKalamColors.current

    var currentMediaId by remember(initialMediaId) { mutableStateOf(initialMediaId) }
    val currentItem = remember(allMediaItems, currentMediaId) {
        allMediaItems.firstOrNull { it.id == currentMediaId } ?: allMediaItems.firstOrNull()
    }
    val isAudio = currentItem?.mediaType == LocalMediaType.AUDIO
    val isPhoto = currentItem?.mediaType == LocalMediaType.PHOTO

    // Keep Next/Prev navigation within the same media type
    val sameTypeQueue = remember(allMediaItems, currentItem?.mediaType) {
        val type = currentItem?.mediaType
        val filtered = if (type != null) allMediaItems.filter { it.mediaType == type } else allMediaItems
        filtered.ifEmpty { allMediaItems }
    }
    val currentIndexInType = remember(sameTypeQueue, currentItem?.id) {
        sameTypeQueue.indexOfFirst { it.id == currentItem?.id }.coerceAtLeast(0)
    }

    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var isFullscreenForced by remember { mutableStateOf(false) }
    val isFullScreenVideo = !isAudio && !isPhoto && (isLandscape || isFullscreenForced)

    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var repeatOne by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    // MX Player / VLC Pro Video States
    var isLocked by remember { mutableStateOf(false) }
    var showUnlockButton by remember { mutableStateOf(false) }
    var isPopupMode by remember { mutableStateOf(false) }
    var aspectMode by remember { mutableStateOf(ProAspectRatioMode.FIT) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var audioBoost by remember { mutableStateOf(AudioBoostPreset.NORMAL) }
    var subtitlesEnabled by remember { mutableStateOf(true) }
    var subtitleSizePreset by remember { mutableStateOf(SubtitleSizePreset.NORMAL) }
    var subtitleColorPreset by remember { mutableStateOf(SubtitleColorPreset.MX_YELLOW) }
    var externalSubtitleUri by remember(currentMediaId) { mutableStateOf<Uri?>(null) }
    var externalSubtitleName by remember(currentMediaId) { mutableStateOf<String?>(null) }

    var audioTracks by remember { mutableStateOf<List<AudioTrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<SubtitleTrackOption>>(emptyList()) }

    var showSubtitlesDialog by remember { mutableStateOf(false) }
    var showAudioLanguageDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showDecoderInfoDialog by remember { mutableStateOf(false) }

    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var pointAMs by remember(currentMediaId) { mutableStateOf<Long?>(null) }
    var pointBMs by remember(currentMediaId) { mutableStateOf<Long?>(null) }

    var proBannerText by remember { mutableStateOf<String?>(null) }
    var proBannerTrigger by remember { mutableIntStateOf(0) }

    fun showProBanner(msg: String) {
        proBannerText = msg
        proBannerTrigger++
    }

    LaunchedEffect(proBannerTrigger) {
        if (proBannerText != null) {
            delay(1800)
            proBannerText = null
        }
    }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val initialVolume = remember(audioManager) {
        if (audioManager != null) {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            (current.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        } else {
            0.85f
        }
    }
    var volume by remember { mutableFloatStateOf(if (initialVolume > 0f) initialVolume else 0.85f) }
    var isMuted by remember { mutableStateOf(false) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    RememberAudioLoudnessEnhancer(exoPlayer = exoPlayer, boostPreset = audioBoost)

    // External Subtitle (.SRT / .VTT) File Picker
    val subtitleFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            externalSubtitleUri = uri
            var displayName = "External Subtitle.srt"
            try {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx != -1) displayName = c.getString(idx).orEmpty().ifBlank { displayName }
                    }
                }
            } catch (_: Exception) {
            }
            externalSubtitleName = displayName
            subtitlesEnabled = true
            showProBanner("Subtitle loaded: $displayName")
        }
    }

    fun switchRelative(delta: Int) {
        if (sameTypeQueue.size <= 1) return
        val next = (currentIndexInType + delta + sameTypeQueue.size) % sameTypeQueue.size
        currentMediaId = sameTypeQueue[next].id
        controlsVisible = true
    }

    fun seekByDelta(deltaMs: Long) {
        val current = exoPlayer.currentPosition.coerceAtLeast(0L)
        val dur = exoPlayer.duration
        val target = if (dur > 0L) {
            (current + deltaMs).coerceIn(0L, dur)
        } else {
            (current + deltaMs).coerceAtLeast(0L)
        }
        exoPlayer.seekTo(target)
        currentPositionMs = target
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    audioTracks = extractAudioTracks(exoPlayer.currentTracks)
                    subtitleTracks = extractSubtitleTracks(exoPlayer.currentTracks)
                } else if (playbackState == Player.STATE_ENDED && !repeatOne && sameTypeQueue.size > 1) {
                    switchRelative(1)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                audioTracks = extractAudioTracks(tracks)
                subtitleTracks = extractSubtitleTracks(tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                isPlaying = false
                playbackError = "Unable to play this file (${error.errorCodeName})."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(currentItem?.uriString, currentItem?.mediaType, externalSubtitleUri) {
        val item = currentItem ?: return@LaunchedEffect
        playbackError = null
        val savedPos = if (externalSubtitleUri != null) exoPlayer.currentPosition.coerceAtLeast(0L) else 0L
        currentPositionMs = savedPos
        durationMs = item.durationMs.coerceAtLeast(0L)
        onRecordPlayed(item.id)

        exoPlayer.stop()
        exoPlayer.clearMediaItems()

        if (item.mediaType != LocalMediaType.PHOTO) {
            val builder = MediaItem.Builder().setUri(Uri.parse(item.uriString))
            val subUri = externalSubtitleUri
            if (subUri != null) {
                val mime = if (externalSubtitleName.orEmpty().endsWith(".vtt", true)) {
                    MimeTypes.TEXT_VTT
                } else {
                    MimeTypes.APPLICATION_SUBRIP
                }
                val subConfig = MediaItem.SubtitleConfiguration.Builder(subUri)
                    .setMimeType(mime)
                    .setLanguage("ta")
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
                builder.setSubtitleConfigurations(listOf(subConfig))
            }

            exoPlayer.setMediaItem(builder.build())
            exoPlayer.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
            exoPlayer.volume = if (isMuted) 0f else volume
            exoPlayer.playWhenReady = true
            exoPlayer.prepare()
            if (savedPos > 0L) {
                exoPlayer.seekTo(savedPos)
            }
        }
    }

    LaunchedEffect(repeatOne) {
        exoPlayer.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    LaunchedEffect(playbackSpeed) {
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
    }

    LaunchedEffect(volume, isMuted) {
        exoPlayer.volume = if (isMuted) 0f else volume
        if (!isMuted && audioManager != null) {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = (volume * max).toInt().coerceIn(0, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    // Smooth playback position ticker & A-B Repeat Loop Check
    LaunchedEffect(exoPlayer, currentItem?.id, isPhoto, pointAMs, pointBMs) {
        if (isPhoto) return@LaunchedEffect
        while (true) {
            if (!isSeeking) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                currentPositionMs = pos
                val playerDur = exoPlayer.duration
                if (playerDur > 0L) {
                    durationMs = playerDur
                }
                val a = pointAMs
                val b = pointBMs
                if (a != null && b != null && b > a && pos >= b) {
                    exoPlayer.seekTo(a)
                }
            }
            delay(350)
        }
    }

    // Sleep Timer Countdown
    LaunchedEffect(sleepTimerMinutes) {
        if (sleepTimerMinutes > 0) {
            delay(sleepTimerMinutes * 60_000L)
            exoPlayer.pause()
            sleepTimerMinutes = 0
            showProBanner("Sleep timer ended • Playback paused")
        }
    }

    // Auto-hide Unlock pill after 3 seconds when locked
    LaunchedEffect(showUnlockButton, isLocked) {
        if (isLocked && showUnlockButton) {
            delay(3000)
            showUnlockButton = false
        }
    }

    // Auto-hide video HUD controls
    LaunchedEffect(controlsVisible, isPlaying, isAudio, isPhoto, isLocked) {
        if (!isLocked && !isAudio && !isPhoto && controlsVisible && isPlaying && playbackError == null) {
            delay(4500)
            controlsVisible = false
        }
    }

    // Lifecycle pause/resume for video (don't pause when entering system PiP)
    DisposableEffect(lifecycleOwner, exoPlayer, isAudio, isPhoto) {
        var wasPlaying = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    val inPip = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                        activity?.isInPictureInPictureMode == true
                    } else {
                        false
                    }
                    if (!inPip) {
                        wasPlaying = exoPlayer.playWhenReady
                        if (!isAudio && !isPhoto) exoPlayer.pause()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (wasPlaying && !isAudio && !isPhoto && playbackError == null) {
                        exoPlayer.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(activity, isFullScreenVideo) {
        val window = activity?.window
        if (!isAudio && !isPhoto) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullScreenVideo) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null) {
                val lp = window.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = lp
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(activity) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun toggleVideoFullscreen() {
        if (isFullScreenVideo) {
            isFullscreenForced = false
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            isFullscreenForced = true
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    fun handleBack() {
        if (isLocked) {
            showUnlockButton = true
            showProBanner("Screen is locked. Tap Unlock first.")
            return
        }
        if (isPopupMode) {
            isPopupMode = false
            return
        }
        if (isFullScreenVideo) {
            isFullscreenForced = false
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            onBack()
        }
    }

    BackHandler { handleBack() }

    if (currentItem == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Media file not found",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(onClick = onBack) {
                    Text(stringResource(R.string.cd_back))
                }
            }
        }
        return
    }

    if (isPhoto) {
        val canMoveToPrivate = onMoveToPrivateFolder != null && !currentItem.subtitle.startsWith("Private Folder")
        PhotoViewerStage(
            item = currentItem,
            hasMultiplePhotos = sameTypeQueue.size > 1,
            currentPhotoIndex = currentIndexInType + 1,
            totalPhotosCount = sameTypeQueue.size,
            onPrevPhoto = { switchRelative(-1) },
            onNextPhoto = { switchRelative(1) },
            onMoveToPrivateFolder = if (canMoveToPrivate) {
                {
                    val targetItem = currentItem
                    if (sameTypeQueue.size > 1) {
                        switchRelative(1)
                    } else {
                        onBack()
                    }
                    onMoveToPrivateFolder?.invoke(targetItem)
                }
            } else {
                null
            },
            onBack = { handleBack() }
        )
        return
    }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val sliderFraction = (currentPositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val abRepeatLabel = remember(pointAMs, pointBMs) {
        when {
            pointAMs != null && pointBMs != null -> "A-B Loop ON"
            pointAMs != null -> "Set Point B"
            else -> null
        }
    }

    // Pro Settings Dialogs
    if (showSubtitlesDialog) {
        ProSubtitlesSettingsDialog(
            subtitleTracks = subtitleTracks,
            subtitlesEnabled = subtitlesEnabled,
            externalSubtitleName = externalSubtitleName,
            sizePreset = subtitleSizePreset,
            colorPreset = subtitleColorPreset,
            onToggleEnabled = { enabled ->
                subtitlesEnabled = enabled
                if (!enabled) {
                    selectSubtitleTrack(exoPlayer, null)
                }
            },
            onSelectTrack = { track ->
                selectSubtitleTrack(exoPlayer, track)
                subtitleTracks = extractSubtitleTracks(exoPlayer.currentTracks)
            },
            onLoadExternalSubtitle = {
                subtitleFilePicker.launch(arrayOf("*/*"))
            },
            onSelectSize = { subtitleSizePreset = it },
            onSelectColor = { subtitleColorPreset = it },
            onDismiss = { showSubtitlesDialog = false }
        )
    }

    if (showAudioLanguageDialog) {
        ProAudioLanguageDialog(
            audioTracks = audioTracks,
            audioBoost = audioBoost,
            onSelectAudioTrack = { track ->
                selectAudioTrack(exoPlayer, track)
                audioTracks = extractAudioTracks(exoPlayer.currentTracks)
                showProBanner("Audio Track: ${track.label}")
            },
            onSelectAudioBoost = { preset ->
                audioBoost = preset
                showProBanner("Audio Boost: ${preset.label}")
            },
            onDismiss = { showAudioLanguageDialog = false }
        )
    }

    if (showSpeedDialog) {
        ProPlaybackSpeedDialog(
            currentSpeed = playbackSpeed,
            onSelectSpeed = { spd ->
                playbackSpeed = spd
                showProBanner("Playback Speed: ${spd}x")
            },
            onDismiss = { showSpeedDialog = false }
        )
    }

    if (showDecoderInfoDialog) {
        ProStreamDecoderInfoDialog(
            title = currentItem.title,
            exoPlayer = exoPlayer,
            audioBoost = audioBoost,
            onDismiss = { showDecoderInfoDialog = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isAudio) MaterialTheme.colorScheme.background else Color.Black)
            .let { mod ->
                if (!isFullScreenVideo) mod.statusBarsPadding().navigationBarsPadding() else mod
            }
            .testTag("local_media_player_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isAudio) {
                // MP3 Neon Audio Stage
                Mp3AudioStage(
                    item = currentItem,
                    isPlaying = isPlaying,
                    playbackError = playbackError,
                    currentPositionMs = currentPositionMs,
                    durationMs = durationMs,
                    sliderFraction = sliderFraction,
                    repeatOne = repeatOne,
                    volume = volume,
                    isMuted = isMuted,
                    hasMultiple = sameTypeQueue.size > 1,
                    onBack = { handleBack() },
                    onSeekStart = { isSeeking = true },
                    onSeekChange = { frac ->
                        isSeeking = true
                        currentPositionMs = (frac * safeDuration).toLong()
                    },
                    onSeekFinish = {
                        exoPlayer.seekTo(currentPositionMs)
                        isSeeking = false
                    },
                    onRewind10 = {
                        exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                    },
                    onForward10 = {
                        exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(safeDuration))
                    },
                    onTogglePlayPause = {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    },
                    onPrev = { switchRelative(-1) },
                    onNext = { switchRelative(1) },
                    onToggleRepeat = { repeatOne = !repeatOne },
                    onToggleMute = { isMuted = !isMuted },
                    onVolumeChange = { newVol ->
                        volume = newVol
                        if (newVol > 0f && isMuted) isMuted = false
                    }
                )
            } else if (!isPopupMode) {
                // MP4 Pro Video Stage (MX Player / VLC features)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isFullScreenVideo) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier.aspectRatio(16f / 9f)
                            }
                        )
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                keepScreenOn = true
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                player = exoPlayer
                                applySubtitleStylingToPlayerView(
                                    playerView = this,
                                    enabled = subtitlesEnabled,
                                    sizePreset = subtitleSizePreset,
                                    colorPreset = subtitleColorPreset
                                )
                            }
                        },
                        update = { view ->
                            view.player = exoPlayer
                            view.resizeMode = aspectMode.resizeMode
                            applySubtitleStylingToPlayerView(
                                playerView = view,
                                enabled = subtitlesEnabled,
                                sizePreset = subtitleSizePreset,
                                colorPreset = subtitleColorPreset
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Left Side Touch = -10s, Right Side Touch = +10s, Center Touch = Toggle HUD,
                    // Left Vertical Swipe = Brightness, Right Vertical Swipe = Volume
                    ProVideoGestureSurface(
                        isLocked = isLocked,
                        activity = activity,
                        volume = volume,
                        isMuted = isMuted,
                        onVolumeChange = { newVol ->
                            volume = newVol
                            if (newVol > 0f && isMuted) isMuted = false
                        },
                        onSeekDeltaMs = { delta ->
                            seekByDelta(delta)
                        },
                        onToggleControls = {
                            controlsVisible = !controlsVisible
                        },
                        onLockedTap = {
                            showUnlockButton = !showUnlockButton
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (playbackError != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xEE080B14))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = playbackError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Screen Lock Floating Unlock Pill
                    ProScreenLockOverlay(
                        visible = isLocked && showUnlockButton,
                        onUnlock = {
                            isLocked = false
                            showUnlockButton = false
                            controlsVisible = true
                            showProBanner("Screen Unlocked")
                        },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 18.dp)
                    )

                    // Pro Status Banner
                    androidx.compose.animation.AnimatedVisibility(
                        visible = proBannerText != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 56.dp)
                    ) {
                        Surface(
                            color = Color(0xE6080B14),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, kalam.neonCyan)
                        ) {
                            Text(
                                text = proBannerText.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isLocked && controlsVisible && playbackError == null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xDD080B14),
                                            Color(0x22080B14),
                                            Color(0xE6080B14)
                                        )
                                    )
                                )
                                .padding(horizontal = if (isFullScreenVideo) 16.dp else 6.dp, vertical = 6.dp)
                        ) {
                            // Top Bar + MX/VLC Quick Action Ribbon
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { handleBack() },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("local_player_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = stringResource(R.string.cd_back),
                                            tint = Color.White
                                        )
                                    }
                                    Text(
                                        text = currentItem.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            isPopupMode = true
                                            if (isFullScreenVideo) {
                                                isFullscreenForced = false
                                                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                            }
                                            showProBanner("Pop-up Player Active • Drag window anywhere")
                                        },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PictureInPictureAlt,
                                            contentDescription = "Pop-up Player",
                                            tint = kalam.neonCyan
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            isLocked = true
                                            controlsVisible = false
                                            showUnlockButton = true
                                        },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = "Lock Screen",
                                            tint = Color.White
                                        )
                                    }
                                }

                                // Scrollable MX Player / VLC Pro Options Ribbon
                                ProPlayerQuickToolbar(
                                    playbackSpeed = playbackSpeed,
                                    aspectMode = aspectMode,
                                    audioBoost = audioBoost,
                                    subtitlesEnabled = subtitlesEnabled && (subtitleTracks.isNotEmpty() || externalSubtitleUri != null),
                                    sleepTimerMinutes = sleepTimerMinutes,
                                    abRepeatLabel = abRepeatLabel,
                                    onLockClick = {
                                        isLocked = true
                                        controlsVisible = false
                                        showUnlockButton = true
                                    },
                                    onPopupClick = {
                                        isPopupMode = true
                                        if (isFullScreenVideo) {
                                            isFullscreenForced = false
                                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                        }
                                        showProBanner("Pop-up Player Active")
                                    },
                                    onSystemPipClick = {
                                        val entered = enterSystemPictureInPicture(activity)
                                        if (!entered) {
                                            isPopupMode = true
                                            showProBanner("Pop-up Player Active")
                                        }
                                    },
                                    onSpeedClick = { showSpeedDialog = true },
                                    onSubtitlesClick = { showSubtitlesDialog = true },
                                    onAudioLanguageClick = { showAudioLanguageDialog = true },
                                    onAspectClick = {
                                        val entries = ProAspectRatioMode.entries
                                        val next = entries[(entries.indexOf(aspectMode) + 1) % entries.size]
                                        aspectMode = next
                                        showProBanner("Aspect Ratio: ${next.label}")
                                    },
                                    onRotateClick = { toggleVideoFullscreen() },
                                    onAbRepeatClick = {
                                        when {
                                            pointAMs == null -> {
                                                pointAMs = currentPositionMs
                                                showProBanner("Loop Point A set (${formatMediaDuration(currentPositionMs)})")
                                            }
                                            pointBMs == null -> {
                                                if (currentPositionMs > (pointAMs ?: 0L) + 1000L) {
                                                    pointBMs = currentPositionMs
                                                    showProBanner("A-B Loop Active")
                                                } else {
                                                    pointAMs = null
                                                    showProBanner("A-B Loop Cleared")
                                                }
                                            }
                                            else -> {
                                                pointAMs = null
                                                pointBMs = null
                                                showProBanner("A-B Loop Cleared")
                                            }
                                        }
                                    },
                                    onSleepTimerClick = {
                                        val cycle = listOf(0, 15, 30, 60)
                                        val next = cycle[(cycle.indexOf(sleepTimerMinutes) + 1) % cycle.size]
                                        sleepTimerMinutes = next
                                        showProBanner(
                                            if (next > 0) "Sleep Timer: $next minutes" else "Sleep Timer: Off"
                                        )
                                    },
                                    onDecoderInfoClick = { showDecoderInfoDialog = true }
                                )
                            }

                            // Center Controls: Previous Video / Play-Pause / Next Video (No -10/+10 buttons; touching left/right side seeks 10s!)
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                IconButton(
                                    onClick = { switchRelative(-1) },
                                    enabled = sameTypeQueue.size > 1,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipPrevious,
                                        contentDescription = "Previous video",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(kalam.neonPurple, kalam.neonCyan)
                                            )
                                        )
                                        .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                        .clickable {
                                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                            controlsVisible = true
                                        }
                                        .testTag("local_video_play_pause"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = stringResource(R.string.cd_play_pause),
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { switchRelative(1) },
                                    enabled = sameTypeQueue.size > 1,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipNext,
                                        contentDescription = "Next video",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            // Bottom Seek Bar + Fullscreen Toggle
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = formatMediaDuration(currentPositionMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                    Slider(
                                        value = sliderFraction,
                                        onValueChange = { frac ->
                                            isSeeking = true
                                            currentPositionMs = (frac * safeDuration).toLong()
                                            controlsVisible = true
                                        },
                                        onValueChangeFinished = {
                                            exoPlayer.seekTo(currentPositionMs)
                                            isSeeking = false
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = kalam.neonCyan,
                                            activeTrackColor = kalam.neonCyan,
                                            inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatMediaDuration(durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                    IconButton(
                                        onClick = { toggleVideoFullscreen() },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isFullScreenVideo) {
                                                Icons.Filled.FullscreenExit
                                            } else {
                                                Icons.Filled.Fullscreen
                                            },
                                            contentDescription = stringResource(R.string.cd_fullscreen),
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Companion Queue List below (for Portrait MP4, Pop-up Mode, and MP3 Audio)
            if (!isFullScreenVideo || isPopupMode) {
                val queueItems = remember(sameTypeQueue, currentItem.id) {
                    sameTypeQueue.filter { it.id != currentItem.id }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    if (!isAudio) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, kalam.cardBorder.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentItem.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${currentItem.mediaType.badgeLabel} • ${currentItem.subtitle} • ${formatMediaDuration(durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = kalam.neonCyan
                                    )
                                }
                                IconButton(
                                    onClick = { isPopupMode = !isPopupMode },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PictureInPictureAlt,
                                        contentDescription = "Pop-up Player",
                                        tint = if (isPopupMode) kalam.neonCyan else kalam.subtleText
                                    )
                                }
                                IconButton(
                                    onClick = { isMuted = !isMuted },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) {
                                            Icons.AutoMirrored.Filled.VolumeOff
                                        } else {
                                            Icons.AutoMirrored.Filled.VolumeUp
                                        },
                                        contentDescription = stringResource(R.string.cd_mute),
                                        tint = kalam.neonCyan
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        isPopupMode = false
                                        toggleVideoFullscreen()
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Fullscreen,
                                        contentDescription = stringResource(R.string.cd_fullscreen),
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (queueItems.isNotEmpty()) {
                            item(key = "phone_queue_header") {
                                Text(
                                    text = stringResource(R.string.local_media_queue),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            items(queueItems, key = { "q_${it.id}" }) { nextItem ->
                                LocalMediaRowCard(
                                    item = nextItem,
                                    isPlaying = false,
                                    onClick = {
                                        currentMediaId = nextItem.id
                                        controlsVisible = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Draggable Floating Pop-up Mini Player Window
        if (isPopupMode && !isAudio) {
            DraggablePopupVideoOverlay(
                exoPlayer = exoPlayer,
                title = currentItem.title,
                isPlaying = isPlaying,
                onTogglePlayPause = {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                },
                onExpand = { isPopupMode = false },
                onClose = {
                    isPopupMode = false
                    onBack()
                }
            )
        }
    }
}

@Composable
private fun PhotoViewerStage(
    item: LocalMediaItem,
    hasMultiplePhotos: Boolean,
    currentPhotoIndex: Int,
    totalPhotosCount: Int,
    onPrevPhoto: () -> Unit,
    onNextPhoto: () -> Unit,
    onMoveToPrivateFolder: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val kalam = LocalKalamColors.current
    var scale by remember(item.id) { mutableFloatStateOf(1f) }
    var offset by remember(item.id) { mutableStateOf(Offset.Zero) }
    var chromeVisible by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(item.id) {
                detectTapGestures(
                    onTap = { chromeVisible = !chromeVisible },
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(item.id) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                    scale = newScale
                    offset = if (newScale > 1f) {
                        Offset(
                            x = offset.x + pan.x,
                            y = offset.y + pan.y
                        )
                    } else {
                        Offset.Zero
                    }
                }
            }
            .testTag("photo_viewer_stage")
    ) {
        AsyncImage(
            model = Uri.parse(item.uriString),
            contentDescription = item.title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
        )

        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xDD080B14), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("local_player_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(item.subtitle)
                                if (item.sizeBytes > 0L) {
                                    append(" • ")
                                    append(formatFileSize(item.sizeBytes))
                                }
                                if (totalPhotosCount > 1) {
                                    append(" • $currentPhotoIndex / $totalPhotosCount")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = kalam.neonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (onMoveToPrivateFolder != null) {
                        Button(
                            onClick = onMoveToPrivateFolder,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = kalam.neonPurple,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .testTag("photo_viewer_move_to_folder_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Move to Folder",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    if (scale > 1.05f) {
                        IconButton(
                            onClick = {
                                scale = 1f
                                offset = Offset.Zero
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ZoomOutMap,
                                contentDescription = "Reset zoom",
                                tint = kalam.neonCyan
                            )
                        }
                    }
                }

                // Bottom Previous / Next Photo Controls
                if (hasMultiplePhotos) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0xDD080B14))
                                )
                            )
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPrevPhoto,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, kalam.neonCyan.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "Previous photo",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Text(
                            text = "Double-tap or pinch to zoom",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )

                        IconButton(
                            onClick = onNextPhoto,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, kalam.neonCyan.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Next photo",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Mp3AudioStage(
    item: LocalMediaItem,
    isPlaying: Boolean,
    playbackError: String?,
    currentPositionMs: Long,
    durationMs: Long,
    sliderFraction: Float,
    repeatOne: Boolean,
    volume: Float,
    isMuted: Boolean,
    hasMultiple: Boolean,
    onBack: () -> Unit,
    onSeekStart: () -> Unit,
    onSeekChange: (Float) -> Unit,
    onSeekFinish: () -> Unit,
    onRewind10: () -> Unit,
    onForward10: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    val kalam = LocalKalamColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "mp3_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mp3_ring"
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        border = BorderStroke(1.dp, kalam.cardBorder.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("local_player_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "MP3 AUDIO PLAYER",
                    style = MaterialTheme.typography.labelMedium,
                    color = kalam.neonCyan
                )

                IconButton(
                    onClick = onToggleRepeat,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mp3_repeat_button")
                ) {
                    Icon(
                        imageVector = if (repeatOne) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        contentDescription = stringResource(R.string.cd_repeat_toggle),
                        tint = if (repeatOne) kalam.neonCyan else kalam.subtleText
                    )
                }
            }

            // Neon Pulse Visualizer Emblem
            Box(
                modifier = Modifier.size(152.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f
                    if (isPlaying) {
                        val r1 = maxR * (0.45f + 0.52f * pulse)
                        drawCircle(
                            color = kalam.neonCyan.copy(alpha = (1f - pulse) * 0.55f),
                            radius = r1,
                            center = center,
                            style = Stroke(width = 3f)
                        )
                        val p2 = (pulse + 0.5f) % 1f
                        val r2 = maxR * (0.45f + 0.52f * p2)
                        drawCircle(
                            color = kalam.neonPurple.copy(alpha = (1f - p2) * 0.55f),
                            radius = r2,
                            center = center,
                            style = Stroke(width = 3f)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(kalam.neonPurple, kalam.neonCyan)
                            )
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = playbackError ?: item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (playbackError != null) MaterialTheme.colorScheme.error else kalam.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Seek Slider
            Slider(
                value = sliderFraction,
                onValueChange = { frac ->
                    onSeekStart()
                    onSeekChange(frac)
                },
                onValueChangeFinished = onSeekFinish,
                colors = SliderDefaults.colors(
                    thumbColor = kalam.neonCyan,
                    activeTrackColor = kalam.neonCyan,
                    inactiveTrackColor = kalam.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mp3_seek_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatMediaDuration(currentPositionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = kalam.subtleText
                )
                Text(
                    text = formatMediaDuration(durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = kalam.subtleText
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Transport Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrev,
                    enabled = hasMultiple,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = stringResource(R.string.player_prev_channel),
                        tint = if (hasMultiple) Color.White else kalam.subtleText.copy(alpha = 0.4f)
                    )
                }

                IconButton(
                    onClick = onRewind10,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay10,
                        contentDescription = stringResource(R.string.cd_rewind_10),
                        tint = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(kalam.neonPurple, kalam.neonCyan)
                            )
                        )
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("mp3_play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }

                IconButton(
                    onClick = onForward10,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Forward10,
                        contentDescription = stringResource(R.string.cd_forward_10),
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = onNext,
                    enabled = hasMultiple,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.player_next_channel),
                        tint = if (hasMultiple) Color.White else kalam.subtleText.copy(alpha = 0.4f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Volume Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (isMuted || volume == 0f) {
                            Icons.AutoMirrored.Filled.VolumeOff
                        } else {
                            Icons.AutoMirrored.Filled.VolumeUp
                        },
                        contentDescription = stringResource(R.string.cd_mute),
                        tint = kalam.neonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Slider(
                    value = if (isMuted) 0f else volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = kalam.neonPurple,
                        activeTrackColor = kalam.neonPurple,
                        inactiveTrackColor = kalam.cardBorder
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun Context.findLocalActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
