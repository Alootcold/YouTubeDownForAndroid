package com.youtubedown.alootcold.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.youtubedown.alootcold.ui.theme.YouTubeDownTheme

enum class ErrorType(val icon: ImageVector) {
    ERROR(Icons.Filled.Error),
    WARNING(Icons.Filled.Warning),
    SUCCESS(Icons.Filled.CheckCircle)
}

@Composable
fun ErrorDialog(
    errorType: ErrorType = ErrorType.ERROR,
    title: String = "错误",
    message: String = "发生了一个错误",
    showRetryButton: Boolean = true,
    onDismiss: () -> Unit = {},
    onRetry: () -> Unit = {},
    onCancel: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        ),
        icon = {
            Icon(
                imageVector = errorType.icon,
                contentDescription = null,
                tint = when (errorType) {
                    ErrorType.ERROR -> MaterialTheme.colorScheme.error
                    ErrorType.WARNING -> MaterialTheme.colorScheme.tertiary
                    ErrorType.SUCCESS -> MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.padding(top = 8.dp)
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 24.sp
            )
        },
        confirmButton = {
            if (showRetryButton) {
                TextButton(onClick = {
                    onRetry()
                    onDismiss()
                }) {
                    Text(
                        text = "重试",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "确定",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        dismissButton = {
            if (showRetryButton && onCancel != null) {
                TextButton(onClick = {
                    onCancel()
                    onDismiss()
                }) {
                    Text(
                        text = "取消",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (showRetryButton) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "取消",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
    )
}

@Preview(name = "Error Dialog")
@Composable
fun ErrorDialogPreview() {
    YouTubeDownTheme {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            ErrorDialog(
                errorType = ErrorType.ERROR,
                title = "下载失败",
                message = "无法连接到服务器，请检查网络连接后重试！",
                onDismiss = {},
                onRetry = {}
            )
        }
    }
}

@Preview(name = "Warning Dialog")
@Composable
fun WarningDialogPreview() {
    YouTubeDownTheme {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            ErrorDialog(
                errorType = ErrorType.WARNING,
                title = "警告",
                message = "存储空间不足，可能影响下载功能正常使用！",
                showRetryButton = false,
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "Success Dialog")
@Composable
fun SuccessDialogPreview() {
    YouTubeDownTheme {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            ErrorDialog(
                errorType = ErrorType.SUCCESS,
                title = "下载完成",
                message = "视频已成功保存到您的设备中！",
                showRetryButton = false,
                onDismiss = {}
            )
        }
    }
}
