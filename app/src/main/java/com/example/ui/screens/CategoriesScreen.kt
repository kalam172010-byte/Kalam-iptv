package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.ui.components.ChannelRowCard
import com.example.ui.components.PlaylistErrorView
import com.example.ui.components.PlaylistLoadingView
import com.example.ui.components.categoryAccentColor
import com.example.ui.components.categoryIcon
import com.example.ui.theme.LocalKalamColors
import com.example.ui.viewmodel.PlaylistLoadState

@Composable
fun CategoriesScreen(
    playlistState: PlaylistLoadState,
    allChannels: List<Channel>,
    selectedCategory: ChannelCategory,
    categoryCounts: Map<ChannelCategory, Int>,
    onSelectCategory: (ChannelCategory) -> Unit,
    onChannelClick: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRetry: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val kalam = LocalKalamColors.current
    val categoryChannels = remember(allChannels, selectedCategory) {
        allChannels.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("categories_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (onBack != null) 8.dp else 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("categories_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            Text(
                text = stringResource(R.string.categories_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        when (playlistState) {
            is PlaylistLoadState.Loading -> {
                if (allChannels.isEmpty()) {
                    PlaylistLoadingView()
                    return
                }
            }

            is PlaylistLoadState.Error -> {
                if (allChannels.isEmpty()) {
                    PlaylistErrorView(message = playlistState.message, onRetry = onRetry)
                    return
                }
            }

            is PlaylistLoadState.Ready -> Unit
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 2x2 Primary Category Cards Grid (News, Movies, Music, Entertainment)
            item(key = "primary_category_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val primaryRows = ChannelCategory.primaryCategories.chunked(2)
                    primaryRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            row.forEach { category ->
                                CategoryTile(
                                    category = category,
                                    count = categoryCounts[category] ?: 0,
                                    isSelected = selectedCategory == category,
                                    onClick = { onSelectCategory(category) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Full-width tile for Devotional & General if channels exist
                    val otherCount = categoryCounts[ChannelCategory.OTHER] ?: 0
                    if (otherCount > 0) {
                        CategoryTile(
                            category = ChannelCategory.OTHER,
                            count = otherCount,
                            isSelected = selectedCategory == ChannelCategory.OTHER,
                            onClick = { onSelectCategory(ChannelCategory.OTHER) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item(key = "selected_category_header") {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedCategory.displayLabel,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.home_channels_count, categoryChannels.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = categoryAccentColor(selectedCategory)
                    )
                }
            }

            if (categoryChannels.isEmpty()) {
                item(key = "empty_category") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, kalam.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.no_channels_found),
                            style = MaterialTheme.typography.bodyMedium,
                            color = kalam.subtleText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(categoryChannels, key = { "cat_ch_${it.id}" }) { channel ->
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

@Composable
private fun CategoryTile(
    category: ChannelCategory,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = categoryAccentColor(category)
    val kalam = LocalKalamColors.current
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accent else kalam.cardBorder.copy(alpha = 0.7f),
        label = "cat_border"
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("category_tile_${category.key}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(if (isSelected) 1.75.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isSelected) 0.26f else 0.12f),
                            Color.Transparent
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
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.displayLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.home_channels_count, count),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) accent else kalam.subtleText
                )
            }
        }
    }
}
