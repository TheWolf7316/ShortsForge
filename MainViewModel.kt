package com.shortsforge.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shortsforge.app.data.AppPreferences
import com.shortsforge.app.model.AppSettings
import com.shortsforge.app.model.MainUiState
import com.shortsforge.app.model.PublishStatus
import com.shortsforge.app.model.ShortClip
import com.shortsforge.app.model.VideoSourceInfo
import com.shortsforge.app.model.YouTubeHandle
import com.shortsforge.app.service.RetentionAiService
import com.shortsforge.app.service.ShortExporter
import com.shortsforge.app.service.VideoMetadataHelper
import com.shortsforge.app.service.YouTubeAuthManager
import com.shortsforge.app.service.YouTubeUploader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val aiService = RetentionAiService()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            prefs.handlesFlow.collect { handles ->
                _uiState.update { it.copy(handles = handles) }
            }
        }
    }

    fun onVideoSelected(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorBanner = null, statusBanner = "Inspecting video duration...") }
            val result = VideoMetadataHelper.inspectVideo(getApplication(), uri)
            result.onSuccess { info ->
                if (info.isEligibleLongVideo) {
                    _uiState.update {
                        it.copy(
                            selectedVideo = info,
                            clips = emptyList(),
                            statusBanner = "Loaded ${info.displayName} (${info.formattedDuration}). Ready to forge Shorts!",
                            errorBanner = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            selectedVideo = info,
                            clips = emptyList(),
                            statusBanner = null,
                            errorBanner = "Video is ${info.formattedDuration}. Please select a video that is at least 15:00 long."
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        statusBanner = null,
                        errorBanner = "Could not read video metadata: ${err.message}"
                    )
                }
            }
        }
    }

    fun updateTopicPrompt(text: String) {
        _uiState.update { it.copy(topicPrompt = text) }
    }

    fun clearBanners() {
        _uiState.update { it.copy(statusBanner = null, errorBanner = null) }
    }

    fun generateShortsPlan() {
        val state = _uiState.value
        val video = state.selectedVideo ?: run {
            _uiState.update { it.copy(errorBanner = "Pick a long video (15+ minutes) first.") }
            return
        }
        if (!video.isEligibleLongVideo) {
            _uiState.update {
                it.copy(errorBanner = "Source video must be at least 15 minutes (${VideoSourceInfo.MIN_LONG_VIDEO_MS / 60000} min).")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGenerating = true,
                    errorBanner = null,
                    statusBanner = "Generating high-retention titles, trending hashtags & clip windows..."
                )
            }
            val (clips, note) = aiService.generateClips(
                video = video,
                topicPrompt = state.topicPrompt,
                nicheHint = state.settings.nicheHint,
                clipCount = state.settings.defaultClipCount,
                clipDurationSeconds = state.settings.defaultClipSeconds,
                geminiApiKey = state.settings.geminiApiKey
            )
            _uiState.update {
                it.copy(
                    isGenerating = false,
                    clips = clips,
                    statusBanner = note
                )
            }
        }
    }

    fun updateClip(updated: ShortClip) {
        _uiState.update { state ->
            state.copy(clips = state.clips.map { if (it.id == updated.id) updated else it })
        }
    }

    fun removeClip(clipId: String) {
        _uiState.update { state ->
            state.copy(clips = state.clips.filterNot { it.id == clipId })
        }
    }

    fun exportClip(clipId: String) {
        val state = _uiState.value
        val video = state.selectedVideo ?: return
        val clip = state.clips.firstOrNull { it.id == clipId } ?: return

        viewModelScope.launch {
            setClipStatus(clipId, PublishStatus.EXPORTING, null)
            val result = ShortExporter.exportVerticalShort(
                context = getApplication(),
                sourceUri = Uri.parse(video.uriString),
                clip = clip
            )
            result.onSuccess { path ->
                _uiState.update { s ->
                    s.copy(
                        clips = s.clips.map {
                            if (it.id == clipId) {
                                it.copy(
                                    exportedPath = path,
                                    status = PublishStatus.EXPORTED,
                                    errorMessage = null
                                )
                            } else it
                        },
                        statusBanner = "Exported Short #${clip.index} in 9:16 HD."
                    )
                }
            }.onFailure { err ->
                setClipStatus(clipId, PublishStatus.FAILED, err.message ?: "Export failed")
            }
        }
    }

    fun exportAndPostClipToEnabledHandles(clipId: String) {
        val state = _uiState.value
        val video = state.selectedVideo ?: return
        val targetHandles = state.handles.filter { it.enabled && it.isAuthorized }
        if (targetHandles.isEmpty()) {
            _uiState.update {
                it.copy(errorBanner = "Add & enable at least one YouTube handle with an OAuth access token in the Handles tab.")
            }
            return
        }

        viewModelScope.launch {
            val currentClip = _uiState.value.clips.firstOrNull { it.id == clipId } ?: return@launch
            var exportedPath = currentClip.exportedPath

            if (exportedPath.isNullOrBlank()) {
                setClipStatus(clipId, PublishStatus.EXPORTING, null)
                val exportRes = ShortExporter.exportVerticalShort(
                    context = getApplication(),
                    sourceUri = Uri.parse(video.uriString),
                    clip = currentClip
                )
                exportedPath = exportRes.getOrElse { err ->
                    setClipStatus(clipId, PublishStatus.FAILED, err.message ?: "Export failed")
                    return@launch
                }
            }

            setClipStatus(clipId, PublishStatus.UPLOADING, null)
            val uploaded = currentClip.uploadedVideoIds.toMutableMap()
            var lastError: String? = null

            for (handle in targetHandles) {
                val uploadRes = YouTubeUploader.uploadShort(
                    handle = handle,
                    clip = currentClip,
                    videoFilePath = exportedPath,
                    privacyStatus = _uiState.value.settings.privacyStatus,
                    categoryId = _uiState.value.settings.categoryId
                )
                uploadRes.onSuccess { videoId ->
                    uploaded[handle.normalizedHandle] = videoId
                }.onFailure { err ->
                    lastError = "${handle.normalizedHandle}: ${err.message}"
                }
            }

            _uiState.update { s ->
                s.copy(
                    clips = s.clips.map {
                        if (it.id == clipId) {
                            it.copy(
                                exportedPath = exportedPath,
                                uploadedVideoIds = uploaded,
                                status = if (lastError == null) PublishStatus.PUBLISHED else PublishStatus.FAILED,
                                errorMessage = lastError
                            )
                        } else it
                    },
                    statusBanner = if (lastError == null) {
                        "Short #${currentClip.index} posted to ${targetHandles.size} handle(s)!"
                    } else null,
                    errorBanner = lastError
                )
            }
        }
    }

    fun exportAndPostAllClips() {
        val state = _uiState.value
        if (state.clips.isEmpty()) return
        val targets = state.handles.filter { it.enabled && it.isAuthorized }
        if (targets.isEmpty()) {
            _uiState.update {
                it.copy(errorBanner = "Enable at least one authorized YouTube handle in the Handles tab before posting.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingQueue = true, errorBanner = null) }
            val video = _uiState.value.selectedVideo ?: return@launch
            for (clip in _uiState.value.clips) {
                if (clip.status == PublishStatus.PUBLISHED) continue
                var path = clip.exportedPath
                if (path.isNullOrBlank()) {
                    setClipStatus(clip.id, PublishStatus.EXPORTING, null)
                    path = ShortExporter.exportVerticalShort(
                        context = getApplication(),
                        sourceUri = Uri.parse(video.uriString),
                        clip = clip
                    ).getOrElse { err ->
                        setClipStatus(clip.id, PublishStatus.FAILED, err.message)
                        continue
                    }
                }
                setClipStatus(clip.id, PublishStatus.UPLOADING, null)
                val uploaded = clip.uploadedVideoIds.toMutableMap()
                var error: String? = null
                for (handle in targets) {
                    YouTubeUploader.uploadShort(
                        handle = handle,
                        clip = clip,
                        videoFilePath = path,
                        privacyStatus = _uiState.value.settings.privacyStatus,
                        categoryId = _uiState.value.settings.categoryId
                    ).onSuccess { id ->
                        uploaded[handle.normalizedHandle] = id
                    }.onFailure { err ->
                        error = "${handle.normalizedHandle}: ${err.message}"
                    }
                }
                _uiState.update { s ->
                    s.copy(
                        clips = s.clips.map {
                            if (it.id == clip.id) {
                                it.copy(
                                    exportedPath = path,
                                    uploadedVideoIds = uploaded,
                                    status = if (error == null) PublishStatus.PUBLISHED else PublishStatus.FAILED,
                                    errorMessage = error
                                )
                            } else it
                        }
                    )
                }
            }
            _uiState.update {
                it.copy(
                    isProcessingQueue = false,
                    statusBanner = "Finished processing Shorts queue."
                )
            }
        }
    }


    fun connectChannelWithToken(accessToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusBanner = "Connecting YouTube channel...", errorBanner = null) }
            val result = YouTubeAuthManager.fetchMyChannel(accessToken)
            result.onSuccess { channel ->
                val existing = _uiState.value.handles.filterNot {
                    it.channelId.isNotBlank() && it.channelId == channel.channelId ||
                        it.normalizedHandle.equals(channel.handle, ignoreCase = true)
                }
                val saved = YouTubeHandle(
                    handle = channel.handle,
                    displayLabel = channel.title,
                    accessToken = channel.accessToken,
                    channelId = channel.channelId,
                    enabled = true
                )
                prefs.saveHandles(existing + saved)
                _uiState.update {
                    it.copy(
                        statusBanner = "Connected ${channel.handle} (${channel.title})!",
                        errorBanner = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        statusBanner = null,
                        errorBanner = err.message ?: "Failed to load YouTube channel."
                    )
                }
            }
        }
    }

    fun showAuthError(message: String) {
        _uiState.update { it.copy(statusBanner = null, errorBanner = message) }
    }

    fun addHandle(handle: String, label: String, accessToken: String) {
        if (handle.isBlank()) return
        val newHandle = YouTubeHandle(
            handle = handle.trim(),
            displayLabel = label.trim().ifBlank { handle.trim() },
            accessToken = accessToken.trim(),
            enabled = true
        )
        val updated = _uiState.value.handles + newHandle
        viewModelScope.launch {
            prefs.saveHandles(updated)
            _uiState.update { it.copy(statusBanner = "Saved handle ${newHandle.normalizedHandle}.") }
        }
    }

    fun toggleHandleEnabled(handleId: String) {
        val updated = _uiState.value.handles.map {
            if (it.id == handleId) it.copy(enabled = !it.enabled) else it
        }
        viewModelScope.launch { prefs.saveHandles(updated) }
    }

    fun removeHandle(handleId: String) {
        val updated = _uiState.value.handles.filterNot { it.id == handleId }
        viewModelScope.launch { prefs.saveHandles(updated) }
    }


    fun selectTextStyle(styleId: String) {
        val current = _uiState.value.settings
        val updated = current.copy(selectedTextStyleId = styleId)
        viewModelScope.launch {
            prefs.saveSettings(updated)
            _uiState.update { it.copy(statusBanner = "Caption text style updated.") }
        }
    }

    fun selectShortStyle(styleId: String) {
        val current = _uiState.value.settings
        val updated = current.copy(selectedShortStyleId = styleId)
        viewModelScope.launch {
            prefs.saveSettings(updated)
            _uiState.update { it.copy(statusBanner = "Shorts visual style updated.") }
        }
    }

    fun setProUnlocked(unlocked: Boolean) {
        val current = _uiState.value.settings
        val updated = current.copy(isProUnlocked = unlocked)
        viewModelScope.launch {
            prefs.saveSettings(updated)
            _uiState.update {
                it.copy(
                    statusBanner = if (unlocked) {
                        "ShortsForge Pro ($10/mo) active — all 20 text styles & 30 Shorts styles unlocked!"
                    } else {
                        "Switched to Free plan (10 text styles & 10 Shorts styles)."
                    }
                )
            }
        }
    }

    fun toggleAutoSyncCaptions(enabled: Boolean) {
        val current = _uiState.value.settings
        val updated = current.copy(autoSyncCaptions = enabled)
        viewModelScope.launch {
            prefs.saveSettings(updated)
            _uiState.update {
                it.copy(
                    statusBanner = if (enabled) {
                        "Auto-sync ON: animated fonts will sync word-by-word with speakers."
                    } else {
                        "Auto-sync OFF: using static caption timing."
                    }
                )
            }
        }
    }

    fun saveSettings(settings: AppSettings) {
        viewModelScope.launch {
            prefs.saveSettings(settings)
            _uiState.update { it.copy(statusBanner = "Settings saved.") }
        }
    }

    private fun setClipStatus(clipId: String, status: PublishStatus, error: String?) {
        _uiState.update { s ->
            s.copy(
                clips = s.clips.map {
                    if (it.id == clipId) it.copy(status = status, errorMessage = error) else it
                }
            )
        }
    }
}
