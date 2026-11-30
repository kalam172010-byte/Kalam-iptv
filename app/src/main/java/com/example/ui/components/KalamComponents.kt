package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.ui.theme.LocalKalamColors

/**
 * Ambient Liquid Glass mesh background with soft luminous orbs that refract through
 * translucent frosted glass cards across the application.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val kalam = LocalKalamColors.current
    val baseBg = MaterialTheme.colorScheme.background
    val orbPurple = kalam.neonPurple
    val orbCyan = kalam.neonCyan
    val orbRose = Color(0xFFEC4899)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawBehind {
                // Top-left electric violet liquid orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            orbPurple.copy(alpha = 0.24f),
                            orbPurple.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.14f, size.height * 0.10f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.14f, size.height * 0.10f)
                )
                // Top-right iridescent cyan liquid orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            orbCyan.copy(alpha = 0.22f),
                            orbCyan.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.24f),
                        radius = size.width * 0.68f
                    ),
                    radius = size.width * 0.68f,
                    center = Offset(size.width * 0.88f, size.height * 0.24f)
                )
                // Mid-bottom rose-magenta refraction glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            orbRose.copy(alpha = 0.15f),
                            orbPurple.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.25f, size.height * 0.74f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.25f, size.height * 0.74f)
                )
            },
        content = content
    )
}

/**
 * Translucent Frosted Liquid Glass Surface with a specular top-left rim highlight,
 * inner glass refraction sheen, and smooth touch response.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentColor: Color = Color.Unspecified,
    isHighlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val kalam = LocalKalamColors.current
    val resolvedAccent = if (accentColor == Color.Unspecified) kalam.neonCyan else accentColor
    val shape = RoundedCornerShape(cornerRadius)

    val borderBrush = Brush.linearGradient(
        colors = if (isHighlighted) {
            listOf(
                Color.White.copy(alpha = 0.65f),
                resolvedAccent.copy(alpha = 0.85f),
                kalam.neonPurple.copy(alpha = 0.55f),
                Color.White.copy(alpha = 0.22f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.36f),
                resolvedAccent.copy(alpha = 0.38f),
                Color.White.copy(alpha = 0.08f)
            )
        }
    )

    val glassFillBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isHighlighted) 0.16f else 0.11f),
            resolvedAccent.copy(alpha = if (isHighlighted) 0.16f else 0.07f),
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.68f),
            Color.White.copy(alpha = 0.04f)
        )
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .clip(shape)
            .then(clickMod),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(if (isHighlighted) 1.5.dp else 1.1.dp, borderBrush)
    ) {
        Box(
            modifier = Modifier
                .background(glassFillBrush)
                .drawWithContent {
                    drawContent()
                    // Specular top liquid glass reflection band
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.11f),
                                Color.White.copy(alpha = 0.02f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.38f
                        ),
                        size = Size(size.width, size.height * 0.38f)
                    )
                },
            content = content
        )
    }
}

fun categoryIcon(category: ChannelCategory): ImageVector = when (category) {
    ChannelCategory.NEWS -> Icons.Filled.Newspaper
    ChannelCategory.MOVIES -> Icons.Filled.Movie
    ChannelCategory.MUSIC -> Icons.Filled.MusicNote
    ChannelCategory.ENTERTAINMENT -> Icons.Filled.Tv
    ChannelCategory.OTHER -> Icons.Filled.LiveTv
}

@Composable
fun categoryAccentColor(category: ChannelCategory): Color {
    val kalam = LocalKalamColors.current
    return when (category) {
        ChannelCategory.NEWS -> kalam.neonCyan
        ChannelCategory.MOVIES -> kalam.neonPurple
        ChannelCategory.MUSIC -> Color(0xFFEC4899)
        ChannelCategory.ENTERTAINMENT -> Color(0xFF6366F1)
        ChannelCategory.OTHER -> Color(0xFF14B8A6)
    }
}

@Composable
fun KalamBrandWordmark(modifier: Modifier = Modifier) {
    val kalam = LocalKalamColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.32f),
                            kalam.neonPurple,
                            kalam.neonCyan
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.65f), kalam.neonCyan.copy(alpha = 0.4f))
                    ),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "KALAM",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.14f),
                                kalam.neonCyan.copy(alpha = 0.22f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.5f), kalam.neonCyan.copy(alpha = 0.65f))
                        ),
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 8.dp, vertical = 2.5.dp)
            ) {
                Text(
                    text = "IPTV",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = kalam.neonCyan
                )
            }
        }
    }
}

@Composable
fun LivePulseBadge(
    label: String = stringResource(R.string.player_live),
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        kalam.liveBadge.copy(alpha = 0.24f)
                    )
                )
            )
            .border(
                1.dp,
                Brush.horizontalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.45f), kalam.liveBadge.copy(alpha = 0.65f))
                ),
                RoundedCornerShape(50)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .alpha(pulseAlpha)
                .clip(CircleShape)
                .background(kalam.liveBadge)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
    }
}

@Composable
fun ChannelLogoBox(
    name: String,
    logoUrl: String?,
    category: ChannelCategory,
    size: Dp = 52.dp,
    cornerRadius: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val accent = categoryAccentColor(category)
    val initials = name
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "TV" }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        accent.copy(alpha = 0.22f),
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f)
                    )
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.45f),
                        accent.copy(alpha = 0.40f)
                    )
                ),
                shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!logoUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(logoUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.cd_channel_logo),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                loading = {
                    MonogramFallback(initials = initials, accent = accent)
                },
                error = {
                    MonogramFallback(initials = initials, accent = accent)
                }
            )
        } else {
            MonogramFallback(initials = initials, accent = accent)
        }
    }
}

@Composable
private fun MonogramFallback(initials: String, accent: Color) {
    Text(
        text = initials,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = accent,
        maxLines = 1
    )
}

@Composable
fun ChannelGridCard(
    channel: Channel,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    val accent = categoryAccentColor(channel.category)
    val heartScale by animateFloatAsState(
        targetValue = if (channel.isFavorite) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 400f),
        label = "favorite_scale"
    )

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("channel_card_${channel.id}"),
        cornerRadius = 22.dp,
        accentColor = accent,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                ChannelLogoBox(
                    name = channel.name,
                    logoUrl = channel.logoUrl,
                    category = channel.category,
                    size = 54.dp,
                    cornerRadius = 16.dp
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("favorite_btn_${channel.id}")
                ) {
                    Icon(
                        imageVector = if (channel.isFavorite) {
                            Icons.Filled.Favorite
                        } else {
                            Icons.Outlined.FavoriteBorder
                        },
                        contentDescription = stringResource(R.string.cd_toggle_favorite),
                        tint = if (channel.isFavorite) kalam.liveBadge else kalam.subtleText,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(heartScale)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = channel.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = channel.category.displayLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.16f))
                        .border(0.8.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(kalam.liveBadge)
                )
            }
        }
    }
}

@Composable
fun ChannelRowCard(
    channel: Channel,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    val accent = categoryAccentColor(channel.category)

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("channel_row_${channel.id}"),
        cornerRadius = 20.dp,
        accentColor = if (isPlaying) kalam.neonCyan else accent,
        isHighlighted = isPlaying,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChannelLogoBox(
                name = channel.name,
                logoUrl = channel.logoUrl,
                category = channel.category,
                size = 52.dp,
                cornerRadius = 15.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
                        text = channel.category.displayLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent.copy(alpha = 0.16f))
                            .border(0.8.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.5.dp)
                    )
                    if (isPlaying) {
                        LivePulseBadge()
                    }
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("row_favorite_btn_${channel.id}")
            ) {
                Icon(
                    imageVector = if (channel.isFavorite) {
                        Icons.Filled.Favorite
                    } else {
                        Icons.Outlined.FavoriteBorder
                    },
                    contentDescription = stringResource(R.string.cd_toggle_favorite),
                    tint = if (channel.isFavorite) kalam.liveBadge else kalam.subtleText
                )
            }
        }
    }
}

@Composable
fun PlaylistLoadingView(modifier: Modifier = Modifier) {
    val kalam = LocalKalamColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = kalam.neonCyan,
            trackColor = kalam.neonPurple.copy(alpha = 0.25f),
            strokeWidth = 3.5.dp,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.loading_playlist),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun PlaylistErrorView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f))
                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.WifiOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.playlist_error_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = kalam.subtleText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = kalam.neonPurple,
                contentColor = Color.White
            ),
            modifier = Modifier
                .height(50.dp)
                .testTag("retry_playlist_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.retry))
        }
    }
}
