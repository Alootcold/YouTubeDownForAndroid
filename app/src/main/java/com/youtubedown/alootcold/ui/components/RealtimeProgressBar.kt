package com.youtubedown.alootcold.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youtubedown.alootcold.ui.theme.YouTubeDownTheme
import java.text.DecimalFormat

@Composable
fun RealtimeProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    showPercentage: Boolean = true,
    speed: Long? = null
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300),
        label = "progressAnimation"
    )
    val density = LocalDensity.current
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            val progressBarHeight = with(density) { 8.dp.toPx() }
            Canvas(modifier = Modifier.matchParentSize()) {
                val canvasWidth = size.width
                val canvasHeight = progressBarHeight

                drawRoundRect(
                    color = surfaceVariantColor,
                    cornerRadius = CornerRadius(canvasHeight / 2),
                    size = Size(canvasWidth, canvasHeight)
                )

                if (animatedProgress > 0) {
                    drawRoundRect(
                        color = primaryColor,
                        cornerRadius = CornerRadius(canvasHeight / 2),
                        size = Size(canvasWidth * animatedProgress, canvasHeight),
                        topLeft = Offset(0f, 0f)
                    )
                }
            }
        }

        if (showPercentage) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${(animatedProgress * 100).toInt()}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        speed?.let { bytesPerSecond ->
            Row(
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Text(
                    text = formatSpeed(bytesPerSecond),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatSpeed(bytesPerSecond: Long): String {
    return when {
        bytesPerSecond >= 1024 * 1024 -> {
            DecimalFormat("#.#").format(bytesPerSecond.toDouble() / (1024 * 1024)) + " MB/s"
        }
        bytesPerSecond >= 1024 -> {
            DecimalFormat("#.#").format(bytesPerSecond.toDouble() / 1024) + " KB/s"
        }
        else -> "$bytesPerSecond B/s"
    }
}

@Preview(name = "Progress 0%")
@Composable
fun RealtimeProgressBarZeroPreview() {
    YouTubeDownTheme {
        RealtimeProgressBar(progress = 0f)
    }
}

@Preview(name = "Progress 50%")
@Composable
fun RealtimeProgressBarHalfPreview() {
    YouTubeDownTheme {
        RealtimeProgressBar(progress = 0.5f)
    }
}

@Preview(name = "Progress 75% with Speed")
@Composable
fun RealtimeProgressBarWithSpeedPreview() {
    YouTubeDownTheme {
        RealtimeProgressBar(
            progress = 0.75f,
            speed = 5_242_880L
        )
    }
}

@Preview(name = "Complete with Speed - Dark Mode")
@Composable
fun RealtimeProgressBarDarkPreview() {
    YouTubeDownTheme(darkTheme = true) {
        RealtimeProgressBar(
            progress = 1.0f,
            speed = 10_485_760L
        )
    }
}
