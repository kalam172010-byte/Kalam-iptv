package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.VaultMediaEntity
import com.example.data.model.LocalMediaItem
import com.example.data.repository.AnalyzedMediaLink
import com.example.data.repository.DownloadQualityOption
import com.example.data.repository.MediaDownloaderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DownloaderViewModel(
    private val repository: MediaDownloaderRepository
) : ViewModel() {

    private val _inputUrl = MutableStateFlow("")
    val inputUrl: StateFlow<String> = _inputUrl.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _analyzedMedia = MutableStateFlow<AnalyzedMediaLink?>(null)
    val analyzedMedia: StateFlow<AnalyzedMediaLink?> = _analyzedMedia.asStateFlow()

    // "MP4" or "MP3"
    private val _selectedFormatType = MutableStateFlow("MP4")
    val selectedFormatType: StateFlow<String> = _selectedFormatType.asStateFlow()

    private val _selectedQuality = MutableStateFlow<DownloadQualityOption>(
        MediaDownloaderRepository.defaultVideoQualities().first()
    )
    val selectedQuality: StateFlow<DownloadQualityOption> = _selectedQuality.asStateFlow()

    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading.asStateFlow()

    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress.asStateFlow()

    private val _lastSavedGalleryItem = MutableStateFlow<VaultMediaEntity?>(null)
    val lastSavedGalleryItem: StateFlow<VaultMediaEntity?> = _lastSavedGalleryItem.asStateFlow()

    private val _isPrivateVaultUnlocked = MutableStateFlow(false)
    val isPrivateVaultUnlocked: StateFlow<Boolean> = _isPrivateVaultUnlocked.asStateFlow()

    private val _vaultError = MutableStateFlow<String?>(null)
    val vaultError: StateFlow<String?> = _vaultError.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val publicDownloads: StateFlow<List<VaultMediaEntity>> = repository.publicDownloads
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val privateVaultItems: StateFlow<List<VaultMediaEntity>> = repository.privateVaultItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * Set of original phone URIs that have been moved into the Private Folder,
     * so they are hidden from the public Phone Media / Photos list outside!
     */
    val privateHiddenUris: StateFlow<Set<String>> = repository.privateVaultItems
        .map { items ->
            buildSet {
                items.forEach { entity ->
                    if (entity.sourceUrl.isNotBlank()) add(entity.sourceUrl)
                    if (entity.uriString.isNotBlank()) add(entity.uriString)
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    val allVaultPlayableItems: StateFlow<List<LocalMediaItem>> = repository.allVaultMedia
        .map { list -> list.map { it.toLocalMediaItem() } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val isPrivatePasswordSet: StateFlow<Boolean> = repository.privateVaultPasswordHash
        .map { it.isNotBlank() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    val privateVaultHint: StateFlow<String> = repository.privateVaultHint
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ""
        )

    fun updateInputUrl(text: String) {
        _inputUrl.value = text
        if (text.isBlank()) {
            _analyzedMedia.value = null
            _selectedQuality.value = if (_selectedFormatType.value == "MP3") {
                MediaDownloaderRepository.defaultAudioQualities().first()
            } else {
                MediaDownloaderRepository.defaultVideoQualities().first()
            }
        }
    }

    /**
     * Called automatically when the user taps Share -> Kalam IPTV inside Instagram Reels or YouTube.
     * Immediately analyzes the shared link (probing exact MB per resolution) and starts downloading straight to the Phone Gallery!
     */
    fun handleIncomingShareText(
        sharedText: String,
        onGallerySaved: (() -> Unit)? = null
    ) {
        val extracted = MediaDownloaderRepository.extractFirstUrl(sharedText)
        if (extracted.isBlank()) return
        _inputUrl.value = extracted
        _analyzedMedia.value = null

        viewModelScope.launch {
            _isAnalyzing.value = true
            val result = repository.analyzeSharedLink(extracted)
            _isAnalyzing.value = false
            result.fold(
                onSuccess = { analyzed ->
                    _analyzedMedia.value = analyzed
                    val quality = if (_selectedFormatType.value == "MP3") {
                        analyzed.audioQualities.first()
                    } else {
                        analyzed.videoQualities.first()
                    }
                    _selectedQuality.value = quality
                    // Immediately download to Phone Gallery when shared from Instagram!
                    performDownload(
                        targetAnalyzed = analyzed,
                        quality = quality,
                        onGallerySaved = onGallerySaved
                    )
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "Could not analyze shared link"
                }
            )
        }
    }

    fun analyzeCurrentLink() {
        val raw = _inputUrl.value.trim()
        if (raw.isEmpty()) {
            _statusMessage.value = "Paste an Instagram Reel or video link first"
            return
        }
        if (_isAnalyzing.value) return

        viewModelScope.launch {
            _isAnalyzing.value = true
            val result = repository.analyzeSharedLink(raw)
            _isAnalyzing.value = false
            result.fold(
                onSuccess = { analyzed ->
                    _analyzedMedia.value = analyzed
                    val currentId = _selectedQuality.value.id
                    val options = if (_selectedFormatType.value == "MP3") {
                        analyzed.audioQualities
                    } else {
                        analyzed.videoQualities
                    }
                    _selectedQuality.value = options.firstOrNull { it.id == currentId } ?: options.first()
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "Could not analyze link"
                }
            )
        }
    }

    fun selectFormatType(format: String) {
        _selectedFormatType.value = format
        val currentAnalyzed = _analyzedMedia.value
        val options = if (format == "MP3") {
            currentAnalyzed?.audioQualities ?: MediaDownloaderRepository.defaultAudioQualities()
        } else {
            currentAnalyzed?.videoQualities ?: MediaDownloaderRepository.defaultVideoQualities()
        }
        _selectedQuality.value = options.first()
    }

    fun selectQualityOption(option: DownloadQualityOption) {
        _selectedFormatType.value = option.formatType
        _selectedQuality.value = option
    }

    fun startDownload(
        onGallerySaved: (() -> Unit)? = null,
        onReadyToPlay: ((String) -> Unit)? = null
    ) {
        if (_isDownloading.value) return
        val currentAnalyzed = _analyzedMedia.value
        val rawUrl = _inputUrl.value.trim()

        viewModelScope.launch {
            val targetAnalyzed = if (currentAnalyzed != null && currentAnalyzed.originalUrl == MediaDownloaderRepository.extractFirstUrl(rawUrl)) {
                currentAnalyzed
            } else {
                if (rawUrl.isEmpty()) {
                    _statusMessage.value = "Paste or share an Instagram Reel link first"
                    return@launch
                }
                _isAnalyzing.value = true
                val res = repository.analyzeSharedLink(rawUrl)
                _isAnalyzing.value = false
                val analyzed = res.getOrElse { err ->
                    _statusMessage.value = err.message ?: "Invalid link"
                    return@launch
                }
                _analyzedMedia.value = analyzed
                val currentId = _selectedQuality.value.id
                val matching = (analyzed.videoQualities + analyzed.audioQualities).firstOrNull { it.id == currentId }
                if (matching != null) {
                    _selectedQuality.value = matching
                }
                analyzed
            }

            performDownload(
                targetAnalyzed = targetAnalyzed,
                quality = _selectedQuality.value,
                onGallerySaved = onGallerySaved,
                onReadyToPlay = onReadyToPlay
            )
        }
    }

    private suspend fun performDownload(
        targetAnalyzed: AnalyzedMediaLink,
        quality: DownloadQualityOption,
        onGallerySaved: (() -> Unit)? = null,
        onReadyToPlay: ((String) -> Unit)? = null
    ) {
        _isDownloading.value = true
        _downloadProgress.value = 0.05f

        val result = repository.downloadMedia(
            analyzed = targetAnalyzed,
            quality = quality,
            onProgress = { progress ->
                _downloadProgress.value = progress
            }
        )
        _isDownloading.value = false
        _downloadProgress.value = 0f

        result.fold(
            onSuccess = { saved ->
                _lastSavedGalleryItem.value = saved
                val sizeStr = MediaDownloaderRepository.formatExactSizeLabel(saved.sizeBytes)
                _statusMessage.value = "Saved ${quality.formatType} (${quality.resolutionLabel} • $sizeStr) to Phone Gallery!"
                onGallerySaved?.invoke()
                onReadyToPlay?.invoke(saved.id)
            },
            onFailure = { err ->
                _statusMessage.value = err.message ?: "Download failed"
            }
        )
    }

    /**
     * Moves a photo or media file viewed outside in Phone Files into the Password-Protected Private Folder
     * (accessible via Settings -> Private Folder).
     */
    fun moveLocalMediaToPrivateFolder(item: LocalMediaItem) {
        viewModelScope.launch {
            val result = repository.moveLocalMediaItemToPrivateVault(item)
            result.fold(
                onSuccess = {
                    _statusMessage.value = "Moved \"${item.title}\" to Private Folder (View in Settings -> Private Folder)"
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "Could not move to Private Folder"
                }
            )
        }
    }

    fun setupPrivateVaultPassword(password: String, confirmPassword: String, hint: String) {
        val cleanPass = password.trim()
        val cleanConfirm = confirmPassword.trim()
        when {
            cleanPass.length < 4 -> {
                _vaultError.value = "Password must be at least 4 characters"
            }
            cleanPass != cleanConfirm -> {
                _vaultError.value = "Passwords do not match"
            }
            else -> {
                viewModelScope.launch {
                    repository.setPrivateVaultPassword(cleanPass, hint.trim())
                    _vaultError.value = null
                    _isPrivateVaultUnlocked.value = true
                    _statusMessage.value = "Private Folder created & unlocked"
                }
            }
        }
    }

    fun unlockPrivateVault(password: String) {
        val cleanPass = password.trim()
        if (cleanPass.isEmpty()) {
            _vaultError.value = "Enter your Private Folder password"
            return
        }
        viewModelScope.launch {
            val verified = repository.verifyPrivateVaultPassword(cleanPass)
            if (verified) {
                _vaultError.value = null
                _isPrivateVaultUnlocked.value = true
            } else {
                _vaultError.value = "Incorrect password. Try again."
            }
        }
    }

    fun lockPrivateVault() {
        _isPrivateVaultUnlocked.value = false
        _vaultError.value = null
        _statusMessage.value = "Private Folder locked"
    }

    fun changePrivateVaultPassword(currentPassword: String, newPassword: String, hint: String) {
        if (newPassword.trim().length < 4) {
            _vaultError.value = "New password must be at least 4 characters"
            return
        }
        viewModelScope.launch {
            val verified = repository.verifyPrivateVaultPassword(currentPassword.trim())
            if (!verified) {
                _vaultError.value = "Current password is incorrect"
            } else {
                repository.setPrivateVaultPassword(newPassword.trim(), hint.trim())
                _vaultError.value = null
                _statusMessage.value = "Private Folder password updated"
            }
        }
    }

    fun importPhoneFilesToPrivateVault(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val count = repository.importPhoneFilesToPrivateVault(uris)
            if (count > 0) {
                _statusMessage.value = "Uploaded $count photo(s)/file(s) into Private Folder"
            }
        }
    }

    fun restoreFromPrivateFolder(item: VaultMediaEntity) {
        viewModelScope.launch {
            repository.togglePrivateStatus(item)
            _statusMessage.value = "Restored \"${item.title}\" out of Private Folder"
        }
    }

    fun deleteItem(item: VaultMediaEntity) {
        viewModelScope.launch {
            repository.deleteVaultItem(item)
            _statusMessage.value = "Deleted ${item.title}"
        }
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }
}

class DownloaderViewModelFactory(
    private val repository: MediaDownloaderRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DownloaderViewModel::class.java)) {
            return DownloaderViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
