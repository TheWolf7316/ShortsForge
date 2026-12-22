package com.shortsforge.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.shortsforge.app.model.AppSettings
import com.shortsforge.app.model.MainUiState
import com.shortsforge.app.model.PublishStatus
import com.shortsforge.app.model.ShortClip
import com.shortsforge.app.model.YouTubeHandle
import android.app.Activity
import androidx.activity.result.IntentSenderRequest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import com.shortsforge.app.service.YouTubeAuthManager
import com.shortsforge.app.service.YouTubeAuthOutcome
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortsForgeScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    var activeTab by remember { mutableIntStateOf(0) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onVideoSelected(uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Movie,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("ShortsForge", fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Default.VideoFile, contentDescription = "Studio") },
                    label = { Text("Studio") }
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Default.Queue, contentDescription = "Queue") },
                    label = { Text("Queue (${state.clips.size})") }
                )
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    icon = { Icon(Icons.Default.Palette, contentDescription = "Styles") },
                    label = { Text("Styles") }
                )
                NavigationBarItem(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    icon = { Icon(Icons.Default.People, contentDescription = "Handles") },
                    label = { Text("Handles") }
                )
                NavigationBarItem(
                    selected = activeTab == 4,
                    onClick = { activeTab = 4 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            state.statusBanner?.let { msg ->
                BannerCard(text = msg, isError = false)
                Spacer(Modifier.height(8.dp))
            }
            state.errorBanner?.let { msg ->
                BannerCard(text = msg, isError = true)
                Spacer(Modifier.height(8.dp))
            }

            when (activeTab) {
                0 -> StudioTab(
                    state = state,
                    onPickVideo = { videoPicker.launch(arrayOf("video/*")) },
                    onTopicChange = viewModel::updateTopicPrompt,
                    onGenerate = {
                        viewModel.generateShortsPlan()
                        activeTab = 1
                    }
                )
                1 -> QueueTab(
                    state = state,
                    onUpdateClip = viewModel::updateClip,
                    onRemoveClip = viewModel::removeClip,
                    onExportClip = viewModel::exportClip,
                    onPostClip = viewModel::exportAndPostClipToEnabledHandles,
                    onPostAll = viewModel::exportAndPostAllClips
                )
                2 -> StylesTab(
                    settings = state.settings,
                    onSelectTextStyle = viewModel::selectTextStyle,
                    onSelectShortStyle = viewModel::selectShortStyle,
                    onSetProUnlocked = viewModel::setProUnlocked,
                    onToggleAutoSync = viewModel::toggleAutoSyncCaptions
                )
                3 -> HandlesTab(
                    handles = state.handles,
                    onAddHandle = viewModel::addHandle,
                    onConnectToken = viewModel::connectChannelWithToken,
                    onAuthError = viewModel::showAuthError,
                    onToggle = viewModel::toggleHandleEnabled,
                    onRemove = viewModel::removeHandle
                )
                4 -> SettingsTab(
                    settings = state.settings,
                    onSave = viewModel::saveSettings
                )
            }
        }
    }
}

@Composable
private fun BannerCard(text: String, isError: Boolean) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isError) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
            } else {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
            }
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun StudioTab(
    state: MainUiState,
    onPickVideo: () -> Unit,
    onTopicChange: (String) -> Unit,
    onGenerate: () -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "1. Select Long Video (15+ min)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "ShortsForge validates that your source video is at least 15 minutes, then crops vertical 9:16 (1080×1920) Shorts on-device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onPickVideo, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.VideoFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (state.selectedVideo == null) "Choose Video" else "Change Video")
                    }
                    state.selectedVideo?.let { video ->
                        Spacer(Modifier.height(10.dp))
                        Text(video.displayName, fontWeight = FontWeight.Medium)
                        Text(
                            "Duration: ${video.formattedDuration} • ${video.width}×${video.height}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (video.isEligibleLongVideo) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "2. Describe Topic for Retention Titles",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.topicPrompt,
                        onValueChange = onTopicChange,
                        label = { Text("What is this video about? (optional)") },
                        placeholder = { Text("e.g. Tech podcast on AI side hustles & mistakes to avoid") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Will generate ${state.settings.defaultClipCount} Shorts × ${state.settings.defaultClipSeconds}s each with trending hashtags.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onGenerate,
                        enabled = state.selectedVideo?.isEligibleLongVideo == true && !state.isGenerating,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Retention Shorts Plan")
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueTab(
    state: MainUiState,
    onUpdateClip: (ShortClip) -> Unit,
    onRemoveClip: (String) -> Unit,
    onExportClip: (String) -> Unit,
    onPostClip: (String) -> Unit,
    onPostAll: () -> Unit
) {
    if (state.clips.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No Shorts generated yet.", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Select a 15+ minute video in Studio to create your Shorts queue.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        val enabledHandles = state.handles.count { it.enabled && it.isAuthorized }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$enabledHandles authorized handle(s) active",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onPostAll,
                enabled = !state.isProcessingQueue
            ) {
                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (state.isProcessingQueue) "Posting..." else "Export & Post All")
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(state.clips, key = { it.id }) { clip ->
                ShortClipCard(
                    clip = clip,
                    onUpdate = onUpdateClip,
                    onRemove = { onRemoveClip(clip.id) },
                    onExport = { onExportClip(clip.id) },
                    onPost = { onPostClip(clip.id) }
                )
            }
        }
    }
}

@Composable
private fun ShortClipCard(
    clip: ShortClip,
    onUpdate: (ShortClip) -> Unit,
    onRemove: () -> Unit,
    onExport: () -> Unit,
    onPost: () -> Unit
) {
    var title by remember(clip.id, clip.title) { mutableStateOf(clip.title) }
    var hashtagsText by remember(clip.id, clip.hashtags) {
        mutableStateOf(clip.hashtags.joinToString(" "))
    }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Short #${clip.index} • ${clip.formattedRange} (${clip.durationSeconds}s)",
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        clip.status.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (clip.status) {
                            PublishStatus.PUBLISHED -> MaterialTheme.colorScheme.secondary
                            PublishStatus.FAILED -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete clip")
                    }
                }
            }

            Text(
                "Hook strategy: ${clip.hookReason}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    onUpdate(clip.copy(title = it))
                },
                label = { Text("High-Retention Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = hashtagsText,
                onValueChange = {
                    hashtagsText = it
                    onUpdate(
                        clip.copy(
                            hashtags = it.split(Regex("\\s+")).filter { t -> t.isNotBlank() }
                        )
                    )
                },
                label = { Text("Trending Hashtags") },
                modifier = Modifier.fillMaxWidth()
            )

            clip.errorMessage?.let { err ->
                Spacer(Modifier.height(6.dp))
                Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            if (clip.uploadedVideoIds.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Posted to: ${clip.uploadedVideoIds.keys.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onExport,
                    enabled = clip.status != PublishStatus.EXPORTING && clip.status != PublishStatus.UPLOADING,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (clip.exportedPath != null) "Re-export 9:16" else "Export 9:16")
                }
                Button(
                    onClick = onPost,
                    enabled = clip.status != PublishStatus.EXPORTING && clip.status != PublishStatus.UPLOADING,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Post to Handles")
                }
            }
        }
    }
}

@Composable
private fun HandlesTab(
    handles: List<YouTubeHandle>,
    onAddHandle: (String, String, String) -> Unit,
    onConnectToken: (String) -> Unit,
    onAuthError: (String) -> Unit,
    onToggle: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isConnecting by remember { mutableStateOf(false) }

    val authLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        isConnecting = false
        if (activityResult.resultCode == Activity.RESULT_OK) {
            YouTubeAuthManager.extractTokenFromResolutionIntent(context, activityResult.data)
                .onSuccess { token -> onConnectToken(token) }
                .onFailure { err -> onAuthError(err.message ?: "Sign-in cancelled.") }
        } else {
            onAuthError("YouTube account sign-in was cancelled.")
        }
    }

    var handleInput by remember { mutableStateOf("") }
    var labelInput by remember { mutableStateOf("") }
    var tokenInput by remember { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Connect Your YouTube Account",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Sign in with Google to automatically fetch your YouTube @handle and authorize Shorts uploads.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            isConnecting = true
                            scope.launch {
                                when (val outcome = YouTubeAuthManager.requestYouTubeAuthorization(context)) {
                                    is YouTubeAuthOutcome.Authorized -> {
                                        isConnecting = false
                                        onConnectToken(outcome.accessToken)
                                    }
                                    is YouTubeAuthOutcome.NeedsResolution -> {
                                        val req = IntentSenderRequest.Builder(outcome.pendingIntent.intentSender).build()
                                        authLauncher.launch(req)
                                    }
                                    is YouTubeAuthOutcome.Error -> {
                                        isConnecting = false
                                        onAuthError(outcome.message)
                                    }
                                }
                            }
                        },
                        enabled = !isConnecting,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isConnecting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.People, contentDescription = null)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(if (isConnecting) "Connecting..." else "Connect YouTube Account")
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Or Add Handle Manually (Advanced)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text("Handle (e.g. @mychannel)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        label = { Text("Channel Label (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("OAuth 2.0 Access Token") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onAddHandle(handleInput, labelInput, tokenInput)
                            handleInput = ""
                            labelInput = ""
                            tokenInput = ""
                        },
                        enabled = handleInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save Handle")
                    }
                }
            }
        }

        items(handles, key = { it.id }) { handle ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(handle.normalizedHandle, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (handle.isAuthorized) "${handle.displayLabel} • Token Ready"
                            else "${handle.displayLabel} • Missing OAuth Token",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (handle.isAuthorized) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                    Switch(
                        checked = handle.enabled,
                        onCheckedChange = { onToggle(handle.id) }
                    )
                    IconButton(onClick = { onRemove(handle.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove handle")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    settings: AppSettings,
    onSave: (AppSettings) -> Unit
) {
    var apiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var niche by remember(settings.nicheHint) { mutableStateOf(settings.nicheHint) }
    var privacy by remember(settings.privacyStatus) { mutableStateOf(settings.privacyStatus) }
    var clipCount by remember(settings.defaultClipCount) { mutableStateOf(settings.defaultClipCount.toFloat()) }
    var clipSeconds by remember(settings.defaultClipSeconds) { mutableStateOf(settings.defaultClipSeconds.toFloat()) }
    var categoryId by remember(settings.categoryId) { mutableStateOf(settings.categoryId) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "AI Titles, Trending Hashtags & Defaults",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("Gemini API Key (optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = niche,
                        onValueChange = { niche = it },
                        label = { Text("Content Niche (e.g. Tech, Gaming, Finance)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = categoryId,
                        onValueChange = { categoryId = it },
                        label = { Text("YouTube Category ID (22 = People & Blogs)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Default Shorts per video: ${clipCount.toInt()}")
                    Slider(
                        value = clipCount,
                        onValueChange = { clipCount = it },
                        valueRange = 1f..15f
                    )
                    Text("Default clip duration: ${clipSeconds.toInt()} seconds")
                    Slider(
                        value = clipSeconds,
                        onValueChange = { clipSeconds = it },
                        valueRange = 15f..59f
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Upload Privacy Status", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("private", "unlisted", "public").forEach { mode ->
                            FilterChip(
                                selected = privacy == mode,
                                onClick = { privacy = mode },
                                label = { Text(mode.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSave(
                                AppSettings(
                                    geminiApiKey = apiKey,
                                    privacyStatus = privacy,
                                    defaultClipCount = clipCount.toInt(),
                                    defaultClipSeconds = clipSeconds.toInt(),
                                    nicheHint = niche,
                                    categoryId = categoryId
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Settings")
                    }
                }
            }
        }
    }
}
