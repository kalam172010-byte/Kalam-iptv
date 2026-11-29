package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.LocalMediaItem
import com.example.data.model.LocalMediaType
import com.example.data.repository.LocalMediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LocalMediaViewModel(
    private val repository: LocalMediaRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedType = MutableStateFlow<LocalMediaType?>(null)
    val selectedType: StateFlow<LocalMediaType?> = _selectedType.asStateFlow()

    private val _hasPermission = MutableStateFlow(repository.hasPermission())
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val allLocalMedia: StateFlow<List<LocalMediaItem>> = repository.allLocalMedia
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredLocalMedia: StateFlow<List<LocalMediaItem>> = combine(
        allLocalMedia,
        _searchQuery,
        _selectedType
    ) { items, query, filterType ->
        val trimmed = query.trim()
        items.filter { item ->
            val matchesType = filterType == null || item.mediaType == filterType
            val matchesQuery = trimmed.isEmpty() ||
                item.title.contains(trimmed, ignoreCase = true) ||
                item.subtitle.contains(trimmed, ignoreCase = true)
            matchesType && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        checkAndScanIfPermitted()
    }

    fun checkAndScanIfPermitted() {
        val permitted = repository.hasPermission()
        _hasPermission.value = permitted
        if (permitted) {
            refreshDeviceMedia(showFeedback = false)
        }
    }

    fun onPermissionResult() {
        val permitted = repository.hasPermission()
        _hasPermission.value = permitted
        if (permitted) {
            refreshDeviceMedia(showFeedback = false)
        }
    }

    fun refreshDeviceMedia(showFeedback: Boolean = false) {
        val permitted = repository.hasPermission()
        _hasPermission.value = permitted
        if (!permitted || _isScanning.value) return

        viewModelScope.launch {
            _isScanning.value = true
            val found = repository.scanDeviceMedia()
            _isScanning.value = false
            if (showFeedback) {
                _statusMessage.value = "Found ${found.size} files on your phone"
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectMediaType(type: LocalMediaType?) {
        _selectedType.value = type
    }

    fun recordPlayed(id: String) {
        viewModelScope.launch {
            repository.recordPlayed(id)
        }
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }
}

class LocalMediaViewModelFactory(
    private val repository: LocalMediaRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LocalMediaViewModel::class.java)) {
            return LocalMediaViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
