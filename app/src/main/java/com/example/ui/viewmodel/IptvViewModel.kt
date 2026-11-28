package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.data.repository.IptvRepository
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PlaylistLoadState {
    data object Loading : PlaylistLoadState
    data object Ready : PlaylistLoadState
    data class Error(val message: String) : PlaylistLoadState
}

class IptvViewModel(
    private val repository: IptvRepository
) : ViewModel() {

    private val _playlistState = MutableStateFlow<PlaylistLoadState>(PlaylistLoadState.Loading)
    val playlistState: StateFlow<PlaylistLoadState> = _playlistState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedLiveCategory = MutableStateFlow<ChannelCategory?>(null)
    val selectedLiveCategory: StateFlow<ChannelCategory?> = _selectedLiveCategory.asStateFlow()

    private val _selectedCategoryTab = MutableStateFlow(ChannelCategory.NEWS)
    val selectedCategoryTab: StateFlow<ChannelCategory> = _selectedCategoryTab.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val allChannels: StateFlow<List<Channel>> = repository.allChannels
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val favoriteChannels: StateFlow<List<Channel>> = repository.favoriteChannels
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val recentlyWatched: StateFlow<List<Channel>> = repository.recentlyWatchedChannels
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val themeMode: StateFlow<AppThemeMode> = repository.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppThemeMode.OBSIDIAN_NEON
        )

    val lastSyncedAt: StateFlow<Long> = repository.lastSyncedAt
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0L
        )

    val activeStreamingUrl: StateFlow<String> = repository.activeStreamingUrl
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = IptvRepository.TAMIL_M3U_URL
        )

    val customStreamTitle: StateFlow<String> = repository.customStreamTitle
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ""
        )

    val filteredLiveChannels: StateFlow<List<Channel>> = combine(
        allChannels,
        _searchQuery,
        _selectedLiveCategory
    ) { channels, query, category ->
        val trimmed = query.trim()
        channels.filter { channel ->
            val matchesCategory = category == null || channel.category == category
            val matchesQuery = trimmed.isEmpty() ||
                channel.name.contains(trimmed, ignoreCase = true) ||
                channel.rawGroup.contains(trimmed, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val featuredChannels: StateFlow<List<Channel>> = allChannels
        .combine(favoriteChannels) { channels, _ ->
            val withLogos = channels.filter { !it.logoUrl.isNullOrBlank() }
            val prioritized = (withLogos + channels.filter { it.logoUrl.isNullOrBlank() })
            prioritized.take(12)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val categoryCounts: StateFlow<Map<ChannelCategory, Int>> = allChannels
        .combine(_selectedCategoryTab) { channels, _ ->
            ChannelCategory.entries.associateWith { cat ->
                channels.count { it.category == cat }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    init {
        initializePlaylist()
    }

    private fun initializePlaylist() {
        viewModelScope.launch {
            val hasCache = repository.hasCachedChannels()
            if (hasCache) {
                _playlistState.value = PlaylistLoadState.Ready
            } else {
                _playlistState.value = PlaylistLoadState.Loading
            }

            val result = repository.refreshPlaylist()
            result.fold(
                onSuccess = {
                    _playlistState.value = PlaylistLoadState.Ready
                },
                onFailure = { error ->
                    if (!hasCache) {
                        _playlistState.value = PlaylistLoadState.Error(
                            error.message ?: "Unable to connect to IPTV streaming link."
                        )
                    }
                }
            )
        }
    }

    fun updateStreamingLink(
        url: String,
        customTitle: String = "",
        onLoadedSuccess: (() -> Unit)? = null
    ) {
        if (_isRefreshing.value) return
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            _snackbarMessage.value = "Please enter a streaming link"
            return
        }

        viewModelScope.launch {
            _isRefreshing.value = true
            val result = repository.updateStreamingLinkAndLoad(
                rawUrl = trimmed,
                customTitle = customTitle
            )
            result.fold(
                onSuccess = { count ->
                    _playlistState.value = PlaylistLoadState.Ready
                    _selectedLiveCategory.value = null
                    _searchQuery.value = ""
                    _snackbarMessage.value = if (count == 1) {
                        "Default streaming link saved (1 live channel ready)"
                    } else {
                        "Default streaming link saved ($count channels loaded)"
                    }
                    onLoadedSuccess?.invoke()
                },
                onFailure = { error ->
                    _snackbarMessage.value = error.message ?: "Unable to load channels from this link"
                }
            )
            _isRefreshing.value = false
        }
    }

    fun resetToDefaultTamilPlaylist(onLoadedSuccess: (() -> Unit)? = null) {
        updateStreamingLink(
            url = IptvRepository.TAMIL_M3U_URL,
            customTitle = "",
            onLoadedSuccess = onLoadedSuccess
        )
    }

    fun refreshPlaylist(showFeedback: Boolean = true) {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            val hasCache = repository.hasCachedChannels()
            if (!hasCache) {
                _playlistState.value = PlaylistLoadState.Loading
            }

            val result = repository.refreshPlaylist()
            result.fold(
                onSuccess = { count ->
                    _playlistState.value = PlaylistLoadState.Ready
                    if (showFeedback) {
                        _snackbarMessage.value = "Loaded $count channels"
                    }
                },
                onFailure = { error ->
                    val message = error.message ?: "Failed to refresh streaming link"
                    if (!hasCache) {
                        _playlistState.value = PlaylistLoadState.Error(message)
                    } else if (showFeedback) {
                        _snackbarMessage.value = message
                    }
                }
            )
            _isRefreshing.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectLiveCategory(category: ChannelCategory?) {
        _selectedLiveCategory.value = category
    }

    fun selectCategoryTab(category: ChannelCategory) {
        _selectedCategoryTab.value = category
    }

    fun toggleFavorite(channelId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(channelId)
        }
    }

    fun recordChannelWatched(channelId: String) {
        viewModelScope.launch {
            repository.recordWatched(channelId)
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearWatchHistory()
            _snackbarMessage.value = "Watch history cleared"
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun consumeSnackbarMessage() {
        _snackbarMessage.value = null
    }

    fun findChannelById(channelId: String): Channel? {
        return allChannels.value.firstOrNull { it.id == channelId }
    }
}

class IptvViewModelFactory(
    private val repository: IptvRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(IptvViewModel::class.java)) {
            return IptvViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
