package com.youtubedown.alootcold.ui.screen

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import com.youtubedown.alootcold.R
import com.youtubedown.alootcold.data.repository.DownloadRepository
import com.youtubedown.alootcold.data.youtubedl.YoutubeDLManager
import com.youtubedown.alootcold.model.VideoInfo
import com.youtubedown.alootcold.ui.components.EmptyStateView
import com.youtubedown.alootcold.ui.components.ErrorDialog
import com.youtubedown.alootcold.ui.components.QualitySelectionDialog
import com.youtubedown.alootcold.ui.components.VideoDetailCard
import com.youtubedown.alootcold.ui.theme.YouTubeDownTheme
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    navController: NavController,
    youtubeDLManager: YoutubeDLManager,
    downloadRepository: DownloadRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var urlInput by rememberSaveable { mutableStateOf("") }
    var videoInfo by remember { mutableStateOf<VideoInfo?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var selectedVideoInfo by remember { mutableStateOf<VideoInfo?>(null) }
    val downloadErrorMsg = stringResource(R.string.download_start_failed)

    LaunchedEffect(Unit) {
        downloadRepository.downloadEvents.collect { event ->
            event?.let {
                when (it) {
                    is DownloadRepository.DownloadEvent.Started -> {
                        snackbarHostState.showSnackbar(
                            message = context.getString(R.string.download_started_format, it.videoTitle),
                            duration = SnackbarDuration.Short
                        )
                    }
                    else -> {}
                }
                downloadRepository.clearDownloadEvent()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Start
                )

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.more_options)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(stringResource(R.string.settings_title))
                                }
                            },
                            onClick = {
                                showMenu = false
                                navController.navigate("settings")
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(stringResource(R.string.about_title))
                                }
                            },
                            onClick = {
                                showMenu = false
                                navController.navigate("about")
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.url_input_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = clipboard.primaryClip
                                if (clip != null && clip.itemCount > 0) {
                                    val text = clip.getItemAt(0).text?.toString() ?: ""
                                    if (text.isNotEmpty()) {
                                        urlInput = text.trim()
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = stringResource(R.string.paste_button)
                            )
                        }

                        if (urlInput.isNotEmpty()) {
                            IconButton(
                                onClick = { urlInput = "" }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.clear_button)
                                )
                            }
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            )

            Spacer(modifier = Modifier.height(12.dp))

            val fetchErrorMsg = stringResource(R.string.fetch_video_info_failed)
            FilledTonalButton(
                onClick = {
                    if (urlInput.isNotEmpty() && !isLoading) {
                        coroutineScope.launch {
                            isLoading = true
                            videoInfo = null

                            try {
                                val result = youtubeDLManager.getVideoInfo(urlInput)
                                result.fold(
                                    onSuccess = { info ->
                                        videoInfo = info
                                    },
                                    onFailure = { error ->
                                        errorMessage = error.message ?: fetchErrorMsg
                                        showError = true
                                    }
                                )
                            } catch (e: Exception) {
                                errorMessage = e.message ?: fetchErrorMsg
                                showError = true
                            }
                            isLoading = false
                        }
                    }
                },
                enabled = urlInput.isNotEmpty() && !isLoading && !isDownloading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.large
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.fetching),
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.fetch_info_button),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            videoInfo?.let { info ->
                VideoDetailCard(
                    videoInfo = info,
                    modifier = Modifier.fillMaxWidth(),
                    onDownloadClick = {
                        selectedVideoInfo = info
                        if (!isDownloading) {
                            coroutineScope.launch {
                                isDownloading = true
                                val result = downloadRepository.startDownload(info)
                                result.fold(
                                    onSuccess = { _ ->
                                        isDownloading = false
                                    },
                                    onFailure = { error ->
                                        isDownloading = false
                                        errorMessage = error.message ?: downloadErrorMsg
                                        showError = true
                                    }
                                )
                            }
                        }
                    }
                )
            }

            if (videoInfo == null && !isLoading && urlInput.isEmpty()) {
                EmptyStateView(
                    emptyType = com.youtubedown.alootcold.ui.components.EmptyType.NO_DOWNLOADS,
                    title = stringResource(R.string.welcome_title),
                    description = stringResource(R.string.welcome_desc),
                    actionButtonText = stringResource(R.string.learn_more),
                    onActionClick = {
                        navController.navigate("about")
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val retryErrorMsg = stringResource(R.string.fetch_video_info_failed)
        if (showError) {
            ErrorDialog(
                errorType = com.youtubedown.alootcold.ui.components.ErrorType.ERROR,
                title = stringResource(R.string.error_title),
                message = errorMessage,
                showRetryButton = true,
                onRetry = {
                    if (urlInput.isNotEmpty()) {
                        coroutineScope.launch {
                            isLoading = true
                            videoInfo = null

                            try {
                                val result = youtubeDLManager.getVideoInfo(urlInput)
                                result.fold(
                                    onSuccess = { info ->
                                        videoInfo = info
                                    },
                                    onFailure = { error ->
                                        errorMessage = error.message ?: retryErrorMsg
                                        showError = true
                                    }
                                )
                            } catch (e: Exception) {
                                errorMessage = e.message ?: retryErrorMsg
                                showError = true
                            }
                            isLoading = false
                        }
                    }
                },
                onDismiss = { showError = false }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp)
        )
    }
}

@Preview(name = "Home Screen - With Video Info", showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
fun HomeScreenWithVideoPreview() {
    YouTubeDownTheme(darkTheme = false) {
        val previewVideoInfo = VideoInfo(
            id = "dQw4w9WgXcQ",
            title = "Sample Video Title for Testing",
            author = "Channel Name",
            thumbnailUrl = "",
            duration = 754L,
            viewCount = 125_600_000L,
            likeCount = 8_900_000L,
            url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            VideoDetailCard(
                videoInfo = previewVideoInfo,
                onDownloadClick = { _ -> }
            )
        }
    }
}
