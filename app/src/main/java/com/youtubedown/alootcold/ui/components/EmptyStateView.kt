package com.youtubedown.alootcold.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youtubedown.alootcold.ui.theme.YouTubeDownTheme

enum class EmptyType(val icon: ImageVector) {
    NO_DOWNLOADS(Icons.Outlined.Download),
    NO_HISTORY(Icons.Outlined.History),
    NO_SEARCH_RESULTS(Icons.Outlined.Search),
    NO_INTERNET(Icons.Outlined.CloudOff),
    EMPTY_FOLDER(Icons.Outlined.Folder)
}

@Composable
fun EmptyStateView(
    emptyType: EmptyType = EmptyType.NO_DOWNLOADS,
    title: String = "暂无内容",
    description: String = "这里还没有任何内容",
    actionButtonText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    isOutlinedButton: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(
                imageVector = emptyType.icon,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            if (actionButtonText != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(24.dp))

                if (isOutlinedButton) {
                    OutlinedButton(
                        onClick = onActionClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(text = actionButtonText)
                    }
                } else {
                    Button(
                        onClick = onActionClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = actionButtonText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "No Downloads - Light")
@Composable
fun EmptyStateNoDownloadsPreview() {
    YouTubeDownTheme(darkTheme = false) {
        EmptyStateView(
            emptyType = EmptyType.NO_DOWNLOADS,
            title = "暂无下载任务",
            description = "您还没有开始任何视频下载\n粘贴链接开始下载吧！",
            actionButtonText = "添加下载",
            onActionClick = {}
        )
    }
}

@Preview(name = "No History - Dark")
@Composable
fun EmptyStateHistoryDarkPreview() {
    YouTubeDownTheme(darkTheme = true) {
        EmptyStateView(
            emptyType = EmptyType.NO_HISTORY,
            title = "历史记录为空",
            description = "下载完成的视频将显示在这里！"
        )
    }
}

@Preview(name = "No Internet - With Outlined Button")
@Composable
fun EmptyStateInternetPreview() {
    YouTubeDownTheme {
        EmptyStateView(
            emptyType = EmptyType.NO_INTERNET,
            title = "网络连接失败",
            description = "请检查您的网络连接后重试",
            actionButtonText = "重试连接",
            onActionClick = {},
            isOutlinedButton = true
        )
    }
}

@Preview(name = "Simple Empty State")
@Composable
fun EmptyStateSimplePreview() {
    YouTubeDownTheme {
        EmptyStateView(
            emptyType = EmptyType.EMPTY_FOLDER,
            title = "文件夹为空！",
            description = "该目录下没有任何文件"
        )
    }
}
