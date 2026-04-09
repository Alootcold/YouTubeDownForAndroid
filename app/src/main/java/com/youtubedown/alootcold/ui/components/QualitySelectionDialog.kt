package com.youtubedown.alootcold.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.youtubedown.alootcold.R
import com.youtubedown.alootcold.model.VideoFormat

@Composable
fun QualitySelectionDialog(
    formats: List<VideoFormat>,
    onQualitySelected: (VideoFormat) -> Unit,
    onDismiss: () -> Unit
) {
    if (formats.isEmpty()) {
        onQualitySelected(VideoFormat(formatId = "best", formatName = "", ext = "mp4"))
        return
    }

    val allFormats = formats.filter {
        !it.formatId.isNullOrEmpty() &&
        it.ext.lowercase() == "mp4"
    }
    val sortedFormats = allFormats.sortedByDescending { format: VideoFormat ->
        extractHeight(format.resolution ?: "").toLong()
    }
    val qualityOptions = sortedFormats
        .distinctBy { extractHeight(it.resolution ?: "") }
        .filter { extractHeight(it.resolution ?: "") <= 1080 }

    var selectedFormat by remember { mutableStateOf(qualityOptions.firstOrNull()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "选择视频画质",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            if (qualityOptions.isEmpty()) {
                Text(
                    text = "无可用画质选项",
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn {
                    items(qualityOptions) { format ->
                        QualityOptionItem(
                            format = format,
                            isSelected = selectedFormat?.formatId == format.formatId,
                            onSelect = { selectedFormat = format }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { selectedFormat?.let { onQualitySelected(it) } }
            ) {
                Text(stringResource(R.string.download))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun QualityOptionItem(
    format: VideoFormat,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onSelect
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = format.resolution ?: "最高画质",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = buildString {
                    append(format.ext.uppercase())
                    if (!format.formatName.isNullOrEmpty() && format.formatName != format.ext && !format.formatName.contains("p")) {
                        append(" - ")
                        append(format.formatName)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = format.fileSize?.let { if (it > 0) formatFileSize(it) else "" } ?: "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 * 1024 -> "%.1f GB".format(bytes.toDouble() / (1024 * 1024 * 1024))
        bytes >= 1024 * 1024 -> "%.1f MB".format(bytes.toDouble() / (1024 * 1024))
        bytes >= 1024 -> "%.1f KB".format(bytes.toDouble() / 1024)
        else -> "$bytes B"
    }
}

private fun extractHeight(resolution: String): Int {
    return when {
        resolution.contains("x") -> {
            resolution.split("x").getOrNull(1)?.toIntOrNull() ?: 0
        }
        resolution.endsWith("p") -> {
            resolution.removeSuffix("p").toIntOrNull() ?: 0
        }
        else -> 0
    }
}