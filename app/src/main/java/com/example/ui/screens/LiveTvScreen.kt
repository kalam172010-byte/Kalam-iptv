package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.ui.components.ChannelGridCard
import com.example.ui.components.ChannelRowCard
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.PlaylistErrorView
import com.example.ui.components.PlaylistLoadingView
import com.example.ui.theme.LocalKalamColors
import com.example.ui.viewmodel.PlaylistLoadState

@Composable
fun LiveTvScreen(
    playlistState: PlaylistLoadState,
    channels: List<Channel>,
    searchQuery: String,
    selectedCategory: ChannelCategory?,
    isRefreshing: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (ChannelCategory?) -> Unit,
    onChannelClick: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current

    LiquidGlassBackground(
        modifier = modifier
            .fillMaxSize()
            .testTag("live_tv_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Screen Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.live_tv_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (channels.isNotEmpty()) {
                        LivePulseBadge(label = "${channels.size} LIVE")
                    }
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("live_tv_refresh_button")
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

            // Liquid Glass Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_placeholder),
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
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.testTag("search_clear_button")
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
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.08f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                    focusedBorderColor = kalam.neonCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = kalam.neonCyan
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("live_tv_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Category Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "filter_all") {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text(stringResource(R.string.filter_all)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = kalam.neonPurple.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.06f),
                            labelColor = kalam.subtleText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCategory == null,
                            borderColor = Color.White.copy(alpha = 0.2f),
                            selectedBorderColor = kalam.neonPurple
                        ),
                        modifier = Modifier.testTag("filter_chip_all")
                    )
                }
                items(ChannelCategory.entries, key = { "filter_${it.key}" }) { category ->
                    val isSelected = selectedCategory == category
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectCategory(category) },
                        label = { Text(category.displayLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = kalam.neonCyan.copy(alpha = 0.24f),
                            selectedLabelColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.06f),
                            labelColor = kalam.subtleText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = Color.White.copy(alpha = 0.2f),
                            selectedBorderColor = kalam.neonCyan
                        ),
                        modifier = Modifier.testTag("filter_chip_${category.key}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

        when (playlistState) {
            is PlaylistLoadState.Loading -> {
                if (channels.isEmpty()) {
                    PlaylistLoadingView()
                    return@LiquidGlassBackground
                }
            }

            is PlaylistLoadState.Error -> {
                if (channels.isEmpty()) {
                    PlaylistErrorView(message = playlistState.message, onRetry = onRefresh)
                    return@LiquidGlassBackground
                }
            }

            is PlaylistLoadState.Ready -> Unit
        }

        if (channels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.LiveTv,
                        contentDescription = null,
                        tint = kalam.subtleText,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.no_channels_found),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.no_channels_found_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = kalam.subtleText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useGrid = maxWidth >= 600.dp
                if (useGrid) {
                    val cols = if (maxWidth >= 840.dp) 4 else 3
                    val chunked = channels.chunked(cols)
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(chunked, key = { row -> row.joinToString("_") { it.id } }) { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                row.forEach { channel ->
                                    ChannelGridCard(
                                        channel = channel,
                                        onClick = { onChannelClick(channel) },
                                        onToggleFavorite = { onToggleFavorite(channel.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(cols - row.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 6.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(channels, key = { it.id }) { channel ->
                            ChannelRowCard(
                                channel = channel,
                                onClick = { onChannelClick(channel) },
                                onToggleFavorite = { onToggleFavorite(channel.id) }
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
