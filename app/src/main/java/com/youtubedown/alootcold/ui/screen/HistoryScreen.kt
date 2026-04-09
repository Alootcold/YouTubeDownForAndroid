package com.youtubedown.alootcold.ui.screen

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.youtubedown.alootcold.data.database.DownloadHistoryDao
import com.youtubedown.alootcold.model.DownloadHistory
import androidx.activity.compose.BackHandler
import com.youtubedown.alootcold.ui.components.EmptyStateView
import com.youtubedown.alootcold.ui.components.EmptyType
import com.youtubedown.alootcold.R
import com.youtubedown.alootcold.ui.theme.YouTubeDownTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(
    downloadHistoryDao: DownloadHistoryDao,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val historyList by downloadHistoryDao.getAllHistory()
        .collectAsState(initial = emptyList())

    var isMultiSelectMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Long>() }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteTargetId by remember { mutableStateOf<Long?>(null) }
    var isBatchDelete by remember { mutableStateOf(false) }
    var pendingDeletedItems by remember { mutableStateOf<List<DownloadHistory>>(emptyList()) }

    BackHandler(
        enabled = isMultiSelectMode,
        onBack = {
            isMultiSelectMode = false
            selectedIds.clear()
        }
    )

    if (showDeleteDialog) {
        val targetCount = if (isBatchDelete) selectedIds.size else 1
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                deleteTargetId = null
                isBatchDelete = false
            },
            title = { Text(text = stringResource(R.string.delete_confirm_title)) },
            text = {
                Text(
                    text = if (isBatchDelete)
                        context.getString(R.string.delete_multi_message, targetCount)
                    else
                        context.getString(R.string.delete_single_message)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        if (isBatchDelete) {
                            pendingDeletedItems = historyList.filter { item -> item.id in selectedIds }
                            val idsToDelete = selectedIds.toList()
                            scope.launch {
                                idsToDelete.forEach { id ->
                                    downloadHistoryDao.deleteHistory(id)
                                }
                            }
                            selectedIds.clear()
                            isMultiSelectMode = false
                            isBatchDelete = false
                        } else {
                            deleteTargetId?.let { id ->
                                val item = historyList.find { item -> item.id == id }
                                if (item != null) {
                                    pendingDeletedItems = listOf(item)
                                }
                                scope.launch {
                                    downloadHistoryDao.deleteHistory(id)
                                }
                            }
                            deleteTargetId = null
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        deleteTargetId = null
                        isBatchDelete = false
                    }
                ) {
                    Text(text = stringResource(R.string.cancel_text))
                }
            }
        )
    }

    LaunchedEffect(pendingDeletedItems) {
        if (pendingDeletedItems.isNotEmpty()) {
            val result = snackbarHostState.showSnackbar(
                message = context.getString(R.string.deleted_message, pendingDeletedItems.size),
                actionLabel = context.getString(R.string.undo),
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                val itemsToRestore = pendingDeletedItems.toList()
                scope.launch {
                    itemsToRestore.forEach { item ->
                        downloadHistoryDao.insertHistory(item)
                    }
                }
            }
            pendingDeletedItems = emptyList()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            if (isMultiSelectMode) {
                MultiSelectTopBar(
                    selectedCount = selectedIds.size,
                    totalCount = historyList.size,
                    onSelectAll = {
                        if (selectedIds.size == historyList.size) {
                            selectedIds.clear()
                        } else {
                            selectedIds.clear()
                            selectedIds.addAll(historyList.map { item -> item.id })
                        }
                    },
                    onBatchDelete = {
                        isBatchDelete = true
                        showDeleteDialog = true
                    }
                )
            } else {
                NormalTopBar(
                    hasItems = historyList.isNotEmpty()
                )
            }

                if (historyList.isEmpty()) {
                    EmptyStateView(
                        emptyType = EmptyType.NO_HISTORY,
                        title = stringResource(R.string.no_history),
                        description = stringResource(R.string.no_history_desc),
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                            .navigationBarsPadding()
                            .padding(bottom = 80.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(bottom = 80.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = historyList,
                            key = { history -> history.id }
                        ) { history ->
                            val isSelected = history.id in selectedIds
                            HistoryItemCard(
                                history = history,
                                isSelected = isSelected,
                                isInMultiSelectMode = isMultiSelectMode,
                                onClick = {
                                    if (!isMultiSelectMode) {
                                        openVideoFile(context, history.filePath, history.videoTitle)
                                    }
                                },
                                onLongClick = {
                                    if (!isMultiSelectMode) {
                                        isMultiSelectMode = true
                                        selectedIds.add(history.id)
                                    }
                                },
                                onSelectChange = { checked ->
                                    if (checked) {
                                        if (history.id !in selectedIds) {
                                            selectedIds.add(history.id)
                                        }
                                    } else {
                                        selectedIds.remove(history.id)
                                    }
                                },
                                onDelete = {
                                    deleteTargetId = history.id
                                    isBatchDelete = false
                                    showDeleteDialog = true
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
    }

@Composable
private fun NormalTopBar(
    hasItems: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .statusBarsPadding(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.width(16.dp))

        Spacer(modifier = Modifier.weight(1f))

        if (hasItems) {
            IconButton(onClick = {}) {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = stringResource(R.string.clear_history),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun MultiSelectTopBar(
    selectedCount: Int,
    totalCount: Int,
    onSelectAll: () -> Unit,
    onBatchDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .statusBarsPadding(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = stringResource(R.string.selected_count, selectedCount),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )

            IconButton(onClick = onSelectAll) {
                Icon(
                    imageVector = Icons.Default.SelectAll,
                    contentDescription = if (selectedCount == totalCount) stringResource(R.string.deselect_all) else stringResource(R.string.select_all)
                )
            }
        }

        if (selectedCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onBatchDelete,
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${stringResource(R.string.delete)} (${selectedCount})",
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryItemCard(
    history: DownloadHistory,
    isSelected: Boolean,
    isInMultiSelectMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSelectChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedContainerColor by animateColorAsState(
        targetValue = if (isSelected)
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        else
            MaterialTheme.colorScheme.surface,
        label = "HistoryItemCardColor"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = animatedContainerColor)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isInMultiSelectMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = onSelectChange
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            AsyncImage(
                model = history.thumbnailUrl,
                contentDescription = history.videoTitle,
                modifier = Modifier
                    .size(width = 96.dp, height = 54.dp)
                    .clip(MaterialTheme.shapes.small)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = history.videoTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = formatDate(history.completedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = formatFileSize(history.fileSize),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.more_options)
                )
            }
        }
    }
}

private fun openVideoFile(context: android.content.Context, filePath: String, title: String) {
    try {
        val file = java.io.File(filePath)
        if (!file.exists()) {
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.file_not_exist),
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        val uri = Uri.fromFile(file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        } else {
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.no_app_to_play_video),
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    } catch (e: Exception) {
        android.widget.Toast.makeText(
            context,
            context.getString(R.string.open_file_failed, e.message),
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }
}

private fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
    val index = digitGroups.coerceIn(0, units.lastIndex)
    return String.format(
        Locale.getDefault(),
        "%.1f %s",
        bytes / Math.pow(1024.0, index.toDouble()),
        units[index]
    )
}

@Preview(name = "History With Items - Light")
@Composable
fun HistoryScreenWithItemsPreview() {
    YouTubeDownTheme(darkTheme = false) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                NormalTopBar(hasItems = true)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(bottom = 80.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(sampleHistoryList, key = { history -> history.id }) { history ->
                        HistoryItemCard(
                            history = history,
                            isSelected = false,
                            isInMultiSelectMode = false,
                            onClick = {},
                            onLongClick = {},
                            onSelectChange = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "History Multi-Select Mode - Dark")
@Composable
fun HistoryScreenMultiSelectPreview() {
    YouTubeDownTheme(darkTheme = true) {
        val selectedIds = setOf(1L, 3L)
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                MultiSelectTopBar(
                    selectedCount = 2,
                    totalCount = sampleHistoryList.size,
                    onSelectAll = {},
                    onBatchDelete = {}
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(bottom = 80.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(sampleHistoryList, key = { history -> history.id }) { history ->
                        HistoryItemCard(
                            history = history,
                            isSelected = history.id in selectedIds,
                            isInMultiSelectMode = true,
                            onClick = {},
                            onLongClick = {},
                            onSelectChange = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "History Empty State")
@Composable
fun HistoryScreenEmptyPreview() {
    YouTubeDownTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                NormalTopBar(hasItems = false)
                EmptyStateView(
                    emptyType = EmptyType.NO_HISTORY,
                    title = stringResource(R.string.no_history),
                    description = stringResource(R.string.no_history_desc),
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .navigationBarsPadding()
                        .padding(bottom = 80.dp)
                )
            }
        }
    }
}

private val sampleHistoryList = listOf(
    DownloadHistory(
        id = 1,
        videoId = "abc123",
        videoTitle = "Compose Modern Android Development Tutorial 2024",
        thumbnailUrl = "",
        filePath = "/storage/emulated/0/Download/video1.mp4",
        fileSize = 125_600_000L,
        completedAt = System.currentTimeMillis() - 86_400_000L
    ),
    DownloadHistory(
        id = 2,
        videoId = "def456",
        videoTitle = "Kotlin Coroutines Deep Dive",
        thumbnailUrl = "",
        filePath = "/storage/emulated/0/Download/video2.mp4",
        fileSize = 89_200_000L,
        completedAt = System.currentTimeMillis() - 172_800_000L
    ),
    DownloadHistory(
        id = 3,
        videoId = "ghi789",
        videoTitle = "Jetpack Compose Animation Guide Complete Course",
        thumbnailUrl = "",
        filePath = "/storage/emulated/0/Download/video3.mp4",
        fileSize = 256_000_000L,
        completedAt = System.currentTimeMillis() - 259_200_000L
    )
)
