package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.ui.components.ChannelGridCard
import com.example.ui.components.ChannelLogoBox
import com.example.ui.components.KalamBrandWordmark
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.PlaylistErrorView
import com.example.ui.components.PlaylistLoadingView
import com.example.ui.components.categoryAccentColor
import com.example.ui.components.categoryIcon
import com.example.ui.theme.LocalKalamColors
import com.example.ui.viewmodel.PlaylistLoadState

@Composable
fun HomeScreen(
    playlistState: PlaylistLoadState,
    totalChannelsCount: Int,
    localMediaCount: Int,
    featuredChannels: List<Channel>,
    recentlyWatched: List<Channel>,
    categoryCounts: Map<ChannelCategory, Int>,
    isRefreshing: Boolean,
    onChannelClick: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCategoryClick: (ChannelCategory) -> Unit,
    onOpenAllCategories: () -> Unit,
    onOpenLocalMedia: () -> Unit,
    onOpenDownloader: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenLiveTv: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("home_screen")
    ) {
        // Brand Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            KalamBrandWordmark()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onOpenFavorites,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_favorites_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FavoriteBorder,
                        contentDescription = stringResource(R.string.nav_favorites),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                IconButton(
                    onClick = onOpenLiveTv,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = stringResource(R.string.search_placeholder),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_refresh_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = kalam.neonCyan
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.settings_refresh_playlist),
                            tint = kalam.neonCyan
                        )
                    }
                }
            }
        }

        when (playlistState) {
            is PlaylistLoadState.Loading -> {
                if (featuredChannels.isEmpty()) {
                    PlaylistLoadingView()
                    return
                }
            }

            is PlaylistLoadState.Error -> {
                if (featuredChannels.isEmpty()) {
                    PlaylistErrorView(message = playlistState.message, onRetry = onRefresh)
                    return
                }
            }

            is PlaylistLoadState.Ready -> Unit
        }

        val heroChannel = recentlyWatched.firstOrNull() ?: featuredChannels.firstOrNull()

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val gridColumns = if (maxWidth >= 700.dp) 4 else if (maxWidth >= 520.dp) 3 else 2

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Hero Broadcast Banner
                item(key = "hero_banner") {
                    HeroBroadcastCard(
                        heroChannel = heroChannel,
                        totalChannelsCount = totalChannelsCount,
                        onWatchNow = {
                            if (heroChannel != null) {
                                onChannelClick(heroChannel)
                            } else {
                                onOpenLiveTv()
                            }
                        },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                // 1.2 Quick-Access Instagram Reels Downloader & Private Folder Card
                item(key = "reels_downloader_quick_card") {
                    ReelsDownloaderQuickCard(
                        onClick = onOpenDownloader,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                // 1.5 Quick-Access Phone MP3 / MP4 Player Card
                item(key = "local_media_quick_card") {
                    PhoneMediaQuickCard(
                        mediaCount = localMediaCount,
                        onClick = onOpenLocalMedia,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                // 2. Recently Watched Section (if available)
                if (recentlyWatched.isNotEmpty()) {
                    item(key = "recently_watched_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                title = stringResource(R.string.home_recently_watched),
                                actionLabel = null,
                                onActionClick = null,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(recentlyWatched, key = { "recent_${it.id}" }) { channel ->
                                    RecentChannelCard(
                                        channel = channel,
                                        onClick = { onChannelClick(channel) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Categories Strip (News, Movies, Music, Entertainment)
                item(key = "categories_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = stringResource(R.string.home_browse_categories),
                            actionLabel = stringResource(R.string.home_see_all),
                            onActionClick = onOpenAllCategories,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(ChannelCategory.primaryCategories, key = { "cat_${it.key}" }) { category ->
                                HomeCategoryCard(
                                    category = category,
                                    count = categoryCounts[category] ?: 0,
                                    onClick = { onCategoryClick(category) }
                                )
                            }
                        }
                    }
                }

                // 4. Featured Tamil Channels Grid
                item(key = "featured_header") {
                    SectionHeader(
                        title = stringResource(R.string.home_featured_channels),
                        actionLabel = stringResource(R.string.home_see_all),
                        onActionClick = onOpenLiveTv,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                val chunkedFeatured = featuredChannels.chunked(gridColumns)
                items(
                    items = chunkedFeatured,
                    key = { row -> row.joinToString("_") { it.id } }
                ) { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { channel ->
                            ChannelGridCard(
                                channel = channel,
                                onClick = { onChannelClick(channel) },
                                onToggleFavorite = { onToggleFavorite(channel.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(gridColumns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBroadcastCard(
    heroChannel: Channel?,
    totalChannelsCount: Int,
    onWatchNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onWatchNow)
            .testTag("hero_broadcast_card"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    kalam.neonPurple.copy(alpha = 0.65f),
                    kalam.neonCyan.copy(alpha = 0.65f)
                )
            )
        ),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_broadcast_1795522298051),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Scrim for crisp high-contrast typography
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEE080B14),
                                Color(0xB8080B14),
                                Color(0x40080B14)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LivePulseBadge(label = stringResource(R.string.home_live_badge))
                    if (totalChannelsCount > 0) {
                        Text(
                            text = stringResource(R.string.home_channels_count, totalChannelsCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = kalam.neonCyan
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = heroChannel?.name ?: stringResource(R.string.brand_display_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = heroChannel?.let {
                            "${it.category.displayLabel} • ${stringResource(R.string.brand_tagline)}"
                        } ?: stringResource(R.string.home_featured_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onWatchNow,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = kalam.neonPurple,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hero_watch_live_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.home_watch_now),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentChannelCard(
    channel: Channel,
    onClick: () -> Unit
) {
    val kalam = LocalKalamColors.current
    Surface(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("recent_channel_${channel.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, kalam.neonCyan.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelLogoBox(
                    name = channel.name,
                    logoUrl = channel.logoUrl,
                    category = channel.category,
                    size = 44.dp,
                    cornerRadius = 12.dp
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(kalam.neonCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = kalam.neonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = channel.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = channel.category.displayLabel,
                style = MaterialTheme.typography.labelSmall,
                color = kalam.subtleText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HomeCategoryCard(
    category: ChannelCategory,
    count: Int,
    onClick: () -> Unit
) {
    val accent = categoryAccentColor(category)
    Surface(
        modifier = Modifier
            .width(138.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("home_category_${category.key}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = category.displayLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = stringResource(R.string.home_channels_count, count),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalKalamColors.current.subtleText
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String?,
    onActionClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                modifier = Modifier.testTag("section_see_all")
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = kalam.neonCyan
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = kalam.neonCyan,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun PhoneMediaQuickCard(
    mediaCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("home_phone_media_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    kalam.neonCyan.copy(alpha = 0.55f),
                    kalam.neonPurple.copy(alpha = 0.55f)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            kalam.neonCyan.copy(alpha = 0.14f),
                            kalam.neonPurple.copy(alpha = 0.10f)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(kalam.neonPurple, kalam.neonCyan)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PermMedia,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.local_media_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (mediaCount > 0) {
                        "$mediaCount phone files (MP3, MP4 & Photos) ready to open"
                    } else {
                        stringResource(R.string.local_media_subtitle)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = kalam.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = kalam.neonCyan,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ReelsDownloaderQuickCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("home_reels_downloader_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFEC4899).copy(alpha = 0.70f),
                    kalam.neonPurple.copy(alpha = 0.65f),
                    kalam.neonCyan.copy(alpha = 0.65f)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFEC4899).copy(alpha = 0.16f),
                            kalam.neonPurple.copy(alpha = 0.14f)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFEC4899), kalam.neonPurple)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.downloader_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = kalam.neonCyan,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.downloader_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = kalam.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color(0xFFEC4899),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

