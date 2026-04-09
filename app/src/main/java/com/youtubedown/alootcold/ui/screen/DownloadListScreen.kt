package com.youtubedown.alootcold.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.youtubedown.alootcold.data.repository.DownloadRepository
import com.youtubedown.alootcold.model.DownloadStatus
import com.youtubedown.alootcold.model.DownloadTask
import com.youtubedown.alootcold.ui.components.EmptyStateView
import com.youtubedown.alootcold.ui.components.EmptyType
import com.youtubedown.alootcold.R
import com.youtubedown.alootcold.ui.components.RealtimeProgressBar
import com.youtubedown.alootcold.ui.theme.YouTubeDownTheme
import kotlinx.coroutines.launch

@Composable
fun DownloadListScreen(
    downloadRepository: DownloadRepository,
    onNavigateBack: () -> Unit = {},
    onNavigateToHome: () -> Unit = {},
    onNavigateToMerge: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showCancelDialog by remember { mutableStateOf<DownloadTask?>(null) }

    LaunchedEffect(Unit) {
        downloadRepository.downloadEvents.collect { event ->
            event?.let {
                when (it) {
                    is DownloadRepository.DownloadEvent.Completed -> {
                        snackbarHostState.showSnackbar(
                            message = context.getString(R.string.download_completed_format, it.videoTitle),
                            duration = SnackbarDuration.Short
                        )
                    }
                    is DownloadRepository.DownloadEvent.Failed -> {
                        snackbarHostState.showSnackbar(
                            message = context.getString(R.string.download_failed_format, it.videoTitle, it.error),
                            duration = SnackbarDuration.Long
                        )
                    }
                    is DownloadRepository.DownloadEvent.Timeout -> {
                        snackbarHostState.showSnackbar(
                            message = context.getString(R.string.download_timeout_format, it.videoTitle),
                            duration = SnackbarDuration.Long
                        )
                    }
                    else -> {}
                }
                downloadRepository.clearDownloadEvent()
            }
        }
    }

    val activeDownloads by downloadRepository.getActiveDownloads()
        .collectAsState(initial = emptyList())

    Box(modifier = modifier.fillMaxSize()) {
        when {
            activeDownloads.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(bottom = 80.dp)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = stringResource(R.string.no_downloads),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.no_downloads_desc),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onNavigateToHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.add_download),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(bottom = 80.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = activeDownloads,
                        key = { it.id }
                    ) { task ->
                        DownloadItemCard(
                            task = task,
                            onPause = {
                                coroutineScope.launch {
                                    handlePause(context, downloadRepository, task, snackbarHostState)
                                }
                            },
                            onResume = {
                                coroutineScope.launch {
                                    handleResume(context, downloadRepository, task, snackbarHostState)
                                }
                            },
                            onCancel = {
                                showCancelDialog = task
                            }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-80).dp)
        )
    }

    showCancelDialog?.let { task ->
        CancelConfirmDialog(
            videoTitle = task.videoTitle,
            onConfirm = {
                showCancelDialog = null
                coroutineScope.launch {
                    handleCancel(context, downloadRepository, task, snackbarHostState)
                }
            },
            onDismiss = { showCancelDialog = null }
        )
    }
}

@Composable
private fun DownloadItemCard(
    task: DownloadTask,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = task.thumbnailUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(width = 96.dp, height = 54.dp)
                        .clip(MaterialTheme.shapes.medium)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.videoTitle,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (task.fileSize > 0) {
                            "${formatFileSize(task.downloadedBytes)} / ${formatFileSize(task.fileSize)}"
                        } else {
                            formatFileSize(task.downloadedBytes)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            RealtimeProgressBar(
                progress = task.progress.coerceIn(0f, 1f),
                showPercentage = true,
                speed = if (task.status == DownloadStatus.DOWNLOADING) task.speed else null
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = getStatusText(task.status),
                    style = MaterialTheme.typography.labelSmall,
                    color = getStatusColor(task.status),
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    when (task.status) {
                        DownloadStatus.DOWNLOADING -> {
                            IconButton(onClick = onPause) {
                                Icon(
                                    imageVector = Icons.Default.Pause,
                                    contentDescription = stringResource(R.string.pause)
                                )
                            }
                        }
                        DownloadStatus.PAUSED -> {
                            IconButton(onClick = onResume) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = stringResource(R.string.resume)
                                )
                            }
                        }
                        DownloadStatus.PENDING -> {}
                        else -> {}
                    }

                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cancel),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CancelConfirmDialog(
    videoTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.cancel_confirm_title))
        },
        text = {
            Text(text = stringResource(R.string.cancel_confirm_message))
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.confirm),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.resume))
            }
        },
        shape = MaterialTheme.shapes.large
    )
}

private suspend fun handlePause(
    context: android.content.Context,
    downloadRepository: DownloadRepository,
    task: DownloadTask,
    snackbarHostState: SnackbarHostState
) {
    val result = downloadRepository.pauseDownload(task.id)
    result.fold(
        onSuccess = {
            snackbarHostState.showSnackbar(
                message = context.getString(R.string.paused_message, task.videoTitle),
                duration = SnackbarDuration.Short
            )
        },
        onFailure = { error ->
            snackbarHostState.showSnackbar(
                message = context.getString(R.string.pause_failed, error.message ?: "Unknown error"),
                duration = SnackbarDuration.Long
            )
        }
    )
}

private suspend fun handleResume(
    context: android.content.Context,
    downloadRepository: DownloadRepository,
    task: DownloadTask,
    snackbarHostState: SnackbarHostState
) {
    val result = downloadRepository.resumeDownload(task.id)
    result.fold(
        onSuccess = {
            snackbarHostState.showSnackbar(
                message = context.getString(R.string.resumed_message, task.videoTitle),
                duration = SnackbarDuration.Short
            )
        },
        onFailure = { error ->
            snackbarHostState.showSnackbar(
                message = context.getString(R.string.resume_failed, error.message ?: "Unknown error"),
                duration = SnackbarDuration.Long
            )
        }
    )
}

private suspend fun handleCancel(
    context: android.content.Context,
    downloadRepository: DownloadRepository,
    task: DownloadTask,
    snackbarHostState: SnackbarHostState
) {
    val result = downloadRepository.cancelDownload(task.id)
    result.fold(
        onSuccess = {
            snackbarHostState.showSnackbar(
                message = context.getString(R.string.cancelled_message, task.videoTitle),
                duration = SnackbarDuration.Short
            )
        },
        onFailure = { error ->
            snackbarHostState.showSnackbar(
                message = context.getString(R.string.cancel_failed, error.message ?: "Unknown error"),
                duration = SnackbarDuration.Long
            )
        }
    )
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024 * 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024))
        else -> String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024))
    }
}

@Composable
private fun getStatusText(status: DownloadStatus): String {
    return when (status) {
        DownloadStatus.PENDING -> stringResource(R.string.status_pending)
        DownloadStatus.DOWNLOADING -> stringResource(R.string.status_downloading)
        DownloadStatus.PAUSED -> stringResource(R.string.status_paused)
        DownloadStatus.COMPLETED -> stringResource(R.string.status_completed)
        DownloadStatus.FAILED -> stringResource(R.string.status_failed)
        DownloadStatus.CANCELLED -> stringResource(R.string.status_cancelled)
        DownloadStatus.MERGING -> stringResource(R.string.status_merging)
    }
}

@Composable
private fun getStatusColor(status: DownloadStatus): androidx.compose.ui.graphics.Color {
    return when (status) {
        DownloadStatus.DOWNLOADING -> MaterialTheme.colorScheme.primary
        DownloadStatus.PAUSED -> MaterialTheme.colorScheme.tertiary
        DownloadStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
        DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.primary
        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
        DownloadStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
        DownloadStatus.MERGING -> MaterialTheme.colorScheme.primary
    }
}

@Preview(name = "Download List - With Tasks")
@Composable
fun DownloadListScreenWithTasksPreview() {
    YouTubeDownTheme {
        val sampleTasks = listOf(
            DownloadTask(
                id = 1,
                videoId = "abc123",
                videoTitle = "Compose Modern Android Development Tutorial 2024",
                videoUrl = "https://youtube.com/watch?v=abc123",
                thumbnailUrl = "https://img.youtube.com/vi/abc123/mqdefault.jpg",
                savePath = "/storage/emulated/0/Download",
                format = "best",
                progress = 0.65f,
                status = DownloadStatus.DOWNLOADING,
                fileSize = 125_829_120L,
                downloadedBytes = 81_789_000L,
                speed = 5_242_880L
            ),
            DownloadTask(
                id = 2,
                videoId = "def456",
                videoTitle = "Kotlin Coroutines Deep Dive - Complete Guide for Beginners",
                videoUrl = "https://youtube.com/watch?v=def456",
                thumbnailUrl = "https://img.youtube.com/vi/def456/mqdefault.jpg",
                savePath = "/storage/emulated/0/Download",
                format = "best",
                progress = 0.35f,
                status = DownloadStatus.PAUSED,
                fileSize = 89_128_000L,
                downloadedBytes = 31_194_800L,
                speed = 0L
            ),
            DownloadTask(
                id = 3,
                videoId = "ghi789",
                videoTitle = "Jetpack Compose Animation Masterclass",
                videoUrl = "https://youtube.com/watch?v=ghi789",
                thumbnailUrl = "https://img.youtube.com/vi/ghi789/mqdefault.jpg",
                savePath = "/storage/emulated/0/Download",
                format = "best",
                progress = 0.0f,
                status = DownloadStatus.PENDING,
                fileSize = 0L,
                downloadedBytes = 0L,
                speed = 0L
            )
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(sampleTasks, key = { it.id }) { task ->
                DownloadItemCard(
                    task = task,
                    onPause = {},
                    onResume = {},
                    onCancel = {}
                )
            }
        }
    }
}

@Preview(name = "Download List - Empty State")
@Composable
fun DownloadListScreenEmptyPreview() {
    YouTubeDownTheme {
        EmptyStateView(
            emptyType = EmptyType.NO_DOWNLOADS,
            title = stringResource(R.string.no_downloads),
            description = stringResource(R.string.no_downloads_desc),
            actionButtonText = stringResource(R.string.go_to_home),
            onActionClick = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}
