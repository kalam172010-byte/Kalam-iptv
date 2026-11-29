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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.Channel
import com.example.ui.components.AudioBoostPreset
import com.example.ui.components.AudioTrackOption
import com.example.ui.components.ChannelLogoBox
import com.example.ui.components.ChannelRowCard
import com.example.ui.components.DraggablePopupVideoOverlay
import com.example.ui.components.LivePulseBadge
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
fun VideoPlayerScreen(
    initialChannelId: String,
    allChannels: List<Channel>,
    onToggleFavorite: (String) -> Unit,
    onRecordWatched: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalConfiguration.current
    val kalam = LocalKalamColors.current

    var currentChannelId by remember(initialChannelId) { mutableStateOf(initialChannelId) }
    val currentIndex = remember(allChannels, currentChannelId) {
        allChannels.indexOfFirst { it.id == currentChannelId }.coerceAtLeast(0)
    }
    val currentChannel = allChannels.getOrNull(currentIndex)

    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var isFullscreenForced by remember { mutableStateOf(false) }
    val isFullScreenMode = isLandscape || isFullscreenForced

    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var streamError by remember { mutableStateOf<String?>(null) }
    var retryCounter by remember { mutableIntStateOf(0) }

    // MX Player / VLC Pro States
    var isLocked by remember { mutableStateOf(false) }
    var showUnlockButton by remember { mutableStateOf(false) }
    var isPopupMode by remember { mutableStateOf(false) }
    var aspectMode by remember { mutableStateOf(ProAspectRatioMode.FIT) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var audioBoost by remember { mutableStateOf(AudioBoostPreset.NORMAL) }
    var subtitlesEnabled by remember { mutableStateOf(true) }
    var subtitleSizePreset by remember { mutableStateOf(SubtitleSizePreset.NORMAL) }
    var subtitleColorPreset by remember { mutableStateOf(SubtitleColorPreset.MX_YELLOW) }
    var externalSubtitleUri by remember(currentChannelId) { mutableStateOf<Uri?>(null) }
    var externalSubtitleName by remember(currentChannelId) { mutableStateOf<String?>(null) }

    var audioTracks by remember { mutableStateOf<List<AudioTrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<SubtitleTrackOption>>(emptyList()) }

    var showSubtitlesDialog by remember { mutableStateOf(false) }
    var showAudioLanguageDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showDecoderInfoDialog by remember { mutableStateOf(false) }

    // Sleep Timer & A-B Repeat Loop
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var pointAMs by remember(currentChannelId) { mutableStateOf<Long?>(null) }
    var pointBMs by remember(currentChannelId) { mutableStateOf<Long?>(null) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }

    // Status Toast Banner inside Video Stage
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
            1f
        }
    }
    var volume by remember { mutableFloatStateOf(if (initialVolume > 0f) initialVolume else 0.8f) }
    var isMuted by remember { mutableStateOf(false) }

    val httpDataSourceFactory = remember {
        DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(20_000)
            .setReadTimeoutMs(20_000)
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36")
    }

    val exoPlayer = remember(context) {
        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(httpDataSourceFactory)

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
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

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    streamError = null
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    audioTracks = extractAudioTracks(exoPlayer.currentTracks)
                    subtitleTracks = extractSubtitleTracks(exoPlayer.currentTracks)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                audioTracks = extractAudioTracks(tracks)
                subtitleTracks = extractSubtitleTracks(tracks)
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                isPlaying = false
                streamError = friendlyPlaybackError(error)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Load or reload stream whenever channel, external subtitle, or retry counter changes
    LaunchedEffect(currentChannel?.streamUrl, externalSubtitleUri, retryCounter) {
        val channel = currentChannel ?: return@LaunchedEffect
        streamError = null
        isBuffering = true
        onRecordWatched(channel.id)

        val defaultUa = channel.userAgent?.takeIf { it.isNotBlank() }
            ?: "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
        httpDataSourceFactory.setUserAgent(defaultUa)
        val headers = buildMap {
            channel.referrer?.takeIf { it.isNotBlank() }?.let { put("Referer", it) }
        }
        httpDataSourceFactory.setDefaultRequestProperties(headers)

        val itemBuilder = MediaItem.Builder().setUri(channel.streamUrl)
        if (channel.streamUrl.contains(".m3u8", ignoreCase = true)) {
            itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }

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
            itemBuilder.setSubtitleConfigurations(listOf(subConfig))
        }

        val savedPos = exoPlayer.currentPosition.coerceAtLeast(0L)
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        exoPlayer.setMediaItem(itemBuilder.build())
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
        exoPlayer.volume = if (isMuted) 0f else volume
        exoPlayer.playWhenReady = true
        exoPlayer.prepare()
        if (subUri != null && savedPos > 0L) {
            exoPlayer.seekTo(savedPos)
        }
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

    // Position ticker & A-B Repeat Loop Check
    LaunchedEffect(exoPlayer, currentChannel?.id, pointAMs, pointBMs) {
        while (true) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            currentPosMs = pos
            val dur = exoPlayer.duration
            if (dur > 0L) durationMs = dur

            val a = pointAMs
            val b = pointBMs
            if (a != null && b != null && b > a && pos >= b) {
                exoPlayer.seekTo(a)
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

    DisposableEffect(lifecycleOwner, exoPlayer) {
        var wasPlayingBeforePause = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    val inPip = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                        activity?.isInPictureInPictureMode == true
                    } else {
                        false
                    }
                    if (!inPip) {
                        wasPlayingBeforePause = exoPlayer.playWhenReady
                        exoPlayer.pause()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (wasPlayingBeforePause && streamError == null) {
                        exoPlayer.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(activity, isFullScreenMode) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullScreenMode) {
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

    LaunchedEffect(controlsVisible, isPlaying, streamError, isLocked) {
        if (!isLocked && controlsVisible && isPlaying && streamError == null) {
            delay(4500)
            controlsVisible = false
        }
    }

    fun toggleLandscapeFullscreen() {
        if (isFullScreenMode) {
            isFullscreenForced = false
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            isFullscreenForced = true
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    fun handleBackAction() {
        if (isLocked) {
            showUnlockButton = true
            showProBanner("Screen is locked. Tap Unlock first.")
            return
        }
        if (isPopupMode) {
            isPopupMode = false
            return
        }
        if (isFullscreenForced || isLandscape) {
            isFullscreenForced = false
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            onBack()
        }
    }

    BackHandler { handleBackAction() }

    fun switchToRelativeChannel(delta: Int) {
        if (allChannels.size <= 1) return
        val nextIndex = (currentIndex + delta + allChannels.size) % allChannels.size
        currentChannelId = allChannels[nextIndex].id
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
        currentPosMs = target
    }

    if (currentChannel == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.player_unavailable_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onBack) {
                    Text(stringResource(R.string.cd_back))
                }
            }
        }
        return
    }

    val relatedChannels = remember(allChannels, currentChannel.id, currentChannel.category) {
        val sameCat = allChannels.filter {
            it.category == currentChannel.category && it.id != currentChannel.id
        }
        val others = allChannels.filter {
            it.category != currentChannel.category && it.id != currentChannel.id
        }
        (sameCat + others).take(35)
    }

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
                showProBanner("Audio Language: ${track.label}")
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
            title = currentChannel.name,
            exoPlayer = exoPlayer,
            audioBoost = audioBoost,
            onDismiss = { showDecoderInfoDialog = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .let { mod ->
                if (!isFullScreenMode) mod.statusBarsPadding().navigationBarsPadding() else mod
            }
            .testTag("video_player_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Main Video Stage (hidden when in In-App Floating Pop-up Mode so user can browse full screen list!)
            if (!isPopupMode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isFullScreenMode) {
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

                    // Gesture Surface: Left Touch = -10s, Right Touch = +10s, Center Touch = Toggle HUD,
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
                            if (streamError == null) {
                                controlsVisible = !controlsVisible
                            }
                        },
                        onLockedTap = {
                            showUnlockButton = !showUnlockButton
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Buffering Overlay
                    if (isBuffering && streamError == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = kalam.neonCyan,
                                    trackColor = kalam.neonPurple.copy(alpha = 0.3f),
                                    strokeWidth = 3.5.dp,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.player_buffering),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Stream Unavailable Graceful Error Overlay
                    if (streamError != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xEE080B14))
                                .padding(horizontal = if (isFullScreenMode) 20.dp else 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { handleBackAction() },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("player_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.cd_back),
                                        tint = Color.White
                                    )
                                }
                                Text(
                                    text = currentChannel.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onToggleFavorite(currentChannel.id) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("player_favorite_button")
                                ) {
                                    Icon(
                                        imageVector = if (currentChannel.isFavorite) {
                                            Icons.Filled.Favorite
                                        } else {
                                            Icons.Outlined.FavoriteBorder
                                        },
                                        contentDescription = stringResource(R.string.cd_toggle_favorite),
                                        tint = if (currentChannel.isFavorite) kalam.liveBadge else Color.White
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.player_unavailable_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = streamError ?: stringResource(R.string.player_unavailable_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { retryCounter++ },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = kalam.neonPurple,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(42.dp)
                                            .testTag("player_reconnect_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.player_try_again),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                    if (allChannels.size > 1) {
                                        OutlinedButton(
                                            onClick = { switchToRelativeChannel(1) },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, kalam.neonCyan),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = kalam.neonCyan
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .height(42.dp)
                                                .testTag("player_error_next_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.player_next_channel),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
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

                    // Status Toast Banner (e.g. Aspect Ratio, Audio Boost, Speed, Subtitle)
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

                    // Interactive HUD Controls Overlay (Only shown when unlocked and stream is NOT in error state)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isLocked && controlsVisible && streamError == null,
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
                                .padding(horizontal = if (isFullScreenMode) 16.dp else 6.dp, vertical = 6.dp)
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
                                        onClick = { handleBackAction() },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("player_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = stringResource(R.string.cd_back),
                                            tint = Color.White
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = currentChannel.name,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            LivePulseBadge()
                                            Text(
                                                text = "HW+ • ${currentChannel.category.displayLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = kalam.neonCyan,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    // Direct Pop-up Window Button in Top Bar
                                    IconButton(
                                        onClick = {
                                            isPopupMode = true
                                            if (isFullScreenMode) {
                                                isFullscreenForced = false
                                                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                            }
                                            showProBanner("Pop-up Player Active • Drag window anywhere")
                                        },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("player_popup_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PictureInPictureAlt,
                                            contentDescription = "Pop-up Player",
                                            tint = kalam.neonCyan
                                        )
                                    }

                                    // Direct Lock Screen Button in Top Bar
                                    IconButton(
                                        onClick = {
                                            isLocked = true
                                            controlsVisible = false
                                            showUnlockButton = true
                                        },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("player_lock_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = "Lock Screen",
                                            tint = Color.White
                                        )
                                    }

                                    IconButton(
                                        onClick = { onToggleFavorite(currentChannel.id) },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("player_favorite_button")
                                    ) {
                                        Icon(
                                            imageVector = if (currentChannel.isFavorite) {
                                                Icons.Filled.Favorite
                                            } else {
                                                Icons.Outlined.FavoriteBorder
                                            },
                                            contentDescription = stringResource(R.string.cd_toggle_favorite),
                                            tint = if (currentChannel.isFavorite) kalam.liveBadge else Color.White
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
                                        if (isFullScreenMode) {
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
                                    onRotateClick = { toggleLandscapeFullscreen() },
                                    onAbRepeatClick = {
                                        when {
                                            pointAMs == null -> {
                                                pointAMs = currentPosMs
                                                showProBanner("Loop Point A set (${formatMediaDuration(currentPosMs)})")
                                            }
                                            pointBMs == null -> {
                                                if (currentPosMs > (pointAMs ?: 0L) + 1000L) {
                                                    pointBMs = currentPosMs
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

                            // Center Play/Pause + Prev/Next Channel (No -10/+10 buttons; touching left/right side seeks 10s!)
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                IconButton(
                                    onClick = { switchToRelativeChannel(-1) },
                                    enabled = allChannels.size > 1,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                        .testTag("player_prev_channel_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipPrevious,
                                        contentDescription = stringResource(R.string.player_prev_channel),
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
                                            if (exoPlayer.isPlaying) {
                                                exoPlayer.pause()
                                            } else {
                                                exoPlayer.play()
                                            }
                                            controlsVisible = true
                                        }
                                        .testTag("player_play_pause_button"),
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
                                    onClick = { switchToRelativeChannel(1) },
                                    enabled = allChannels.size > 1,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                        .testTag("player_next_channel_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipNext,
                                        contentDescription = stringResource(R.string.player_next_channel),
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            // Bottom Bar: Side-Touch Hint + Mute/Volume + Fullscreen Toggle
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                            ) {
                                Text(
                                    text = "Touch Left Side -10s • Touch Right Side +10s • Swipe Brightness/Volume",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IconButton(
                                        onClick = { isMuted = !isMuted },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("player_mute_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isMuted || volume == 0f) {
                                                Icons.AutoMirrored.Filled.VolumeOff
                                            } else {
                                                Icons.AutoMirrored.Filled.VolumeUp
                                            },
                                            contentDescription = stringResource(R.string.cd_mute),
                                            tint = if (isMuted) MaterialTheme.colorScheme.error else kalam.neonCyan
                                        )
                                    }

                                    Slider(
                                        value = if (isMuted) 0f else volume,
                                        onValueChange = { newVal ->
                                            volume = newVal
                                            if (newVal > 0f && isMuted) isMuted = false
                                            controlsVisible = true
                                        },
                                        valueRange = 0f..1f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = kalam.neonCyan,
                                            activeTrackColor = kalam.neonCyan,
                                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("player_volume_slider")
                                    )

                                    IconButton(
                                        onClick = { toggleLandscapeFullscreen() },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("player_fullscreen_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isFullScreenMode) {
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

            // Portrait Companion Channel Switcher Panel (Also visible full-screen when in Pop-up Mode!)
            if (!isFullScreenMode || isPopupMode) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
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
                            ChannelLogoBox(
                                name = currentChannel.name,
                                logoUrl = currentChannel.logoUrl,
                                category = currentChannel.category,
                                size = 46.dp,
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentChannel.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${currentChannel.category.displayLabel} • HW+ Pro Stream",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = kalam.neonCyan,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = { isPopupMode = !isPopupMode },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureInPictureAlt,
                                    contentDescription = "Toggle Pop-up Player",
                                    tint = if (isPopupMode) kalam.neonCyan else kalam.subtleText
                                )
                            }
                            Button(
                                onClick = {
                                    isPopupMode = false
                                    toggleLandscapeFullscreen()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = kalam.neonCyan.copy(alpha = 0.18f),
                                    contentColor = kalam.neonCyan
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("player_landscape_cta")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Fullscreen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Full",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "up_next_header") {
                            Text(
                                text = "Switch Tamil Channel",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        items(relatedChannels, key = { "rel_${it.id}" }) { channel ->
                            ChannelRowCard(
                                channel = channel,
                                isPlaying = channel.id == currentChannel.id,
                                onClick = {
                                    currentChannelId = channel.id
                                    controlsVisible = true
                                },
                                onToggleFavorite = { onToggleFavorite(channel.id) }
                            )
                        }
                    }
                }
            }
        }

        // Draggable Floating Pop-up Mini Player Window
        if (isPopupMode) {
            DraggablePopupVideoOverlay(
                exoPlayer = exoPlayer,
                title = currentChannel.name,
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

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun friendlyPlaybackError(error: PlaybackException): String {
    return when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
            "Network connection timed out. Check your internet or try another channel."

        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
            "Broadcast server declined playback (offline or geo-restricted)."

        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
            "Stream format is currently unavailable or offline."

        else ->
            "This live stream is temporarily unavailable. Try reconnecting or switching channels."
    }
}
