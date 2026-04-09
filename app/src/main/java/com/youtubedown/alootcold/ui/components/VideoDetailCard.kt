package com.youtubedown.alootcold.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.youtubedown.alootcold.R
import com.youtubedown.alootcold.model.VideoInfo
import com.youtubedown.alootcold.ui.theme.ThumbnailShape
import com.youtubedown.alootcold.ui.theme.YouTubeDownTheme

@Composable
fun VideoDetailCard(
    videoInfo: VideoInfo,
    modifier: Modifier = Modifier,
    onDownloadClick: (String) -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(ThumbnailShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.BottomEnd
        ) {
            AsyncImage(
                model = videoInfo.thumbnailUrl,
                contentDescription = videoInfo.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
                placeholder = painterResource(id = R.drawable.ic_launcher_background),
                error = painterResource(id = R.drawable.ic_launcher_background)
            )

            if (videoInfo.duration > 0) {
                Text(
                    text = formatDuration(videoInfo.duration / 1000),
                    modifier = Modifier
                        .padding(8.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = videoInfo.title.ifEmpty { "视频标题" },
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = videoInfo.author.ifEmpty { "作者名称" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VideoStatItem(
                iconResId = R.drawable.ic_play_count,
                count = formatCount(videoInfo.viewCount)
            )
            VideoStatItem(
                iconResId = R.drawable.ic_like_count,
                count = formatCount(videoInfo.likeCount)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = { onDownloadClick("best") },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "立即下载",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun VideoStatItem(
    iconResId: Int,
    count: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(id = iconResId),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = count,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatCount(count: Long): String {
    return when {
        count >= 1_000_000_000 -> "${count / 1_000_000_000}亿"
        count >= 10_000 -> "${count / 10_000}万"
        else -> count.toString()
    }
}

private fun formatDuration(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, secs)
    } else {
        "%02d:%02d".format(minutes, secs)
    }
}

@Preview(name = "Light Mode")
@Composable
fun VideoDetailCardLightPreview() {
    YouTubeDownTheme(darkTheme = false) {
        VideoDetailCard(
            videoInfo = VideoInfo(
                id = "preview1",
                title = "这是一个很长的视频标题，用来测试文本溢出效果和布局显示",
                author = "频道名称",
                thumbnailUrl = "",
                duration = 754L,
                viewCount = 125_600L,
                likeCount = 8_900L,
                url = ""
            ),
            onDownloadClick = {}
        )
    }
}

@Preview(name = "Dark Mode")
@Composable
fun VideoDetailCardDarkPreview() {
    YouTubeDownTheme(darkTheme = true) {
        VideoDetailCard(
            videoInfo = VideoInfo(
                id = "preview2",
                title = "视频标题示例",
                author = "频道名称",
                duration = 320L,
                viewCount = 9999L,
                url = ""
            ),
            onDownloadClick = {}
        )
    }
}
