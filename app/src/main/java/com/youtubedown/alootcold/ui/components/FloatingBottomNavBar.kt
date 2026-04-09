package com.youtubedown.alootcold.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download as FilledDownload
import androidx.compose.material.icons.filled.Home as FilledHome
import androidx.compose.material.icons.filled.History as FilledHistory
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youtubedown.alootcold.R
import com.youtubedown.alootcold.ui.theme.YouTubeDownTheme

data class NavItem(
    val title: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector? = null
)

@Composable
private fun getNavItems(): List<NavItem> = listOf(
    NavItem(
        title = stringResource(R.string.tab_home),
        icon = Icons.Outlined.Home,
        selectedIcon = Icons.Filled.FilledHome
    ),
    NavItem(
        title = stringResource(R.string.tab_downloads),
        icon = Icons.Outlined.Download,
        selectedIcon = Icons.Filled.FilledDownload
    ),
    NavItem(
        title = stringResource(R.string.tab_history),
        icon = Icons.Outlined.History,
        selectedIcon = Icons.Filled.FilledHistory
    )
)

@Composable
fun FloatingBottomNavBar(
    selectedItemIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val navItems = getNavItems()

    Column(
        modifier = modifier.background(MaterialTheme.colorScheme.surface)
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = Color.LightGray.copy(alpha = 0.5f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.Top
        ) {
            navItems.forEachIndexed { index, item ->
                NavBarItem(
                    item = item,
                    isSelected = index == selectedItemIndex,
                    onClick = { onItemClick(index) }
                )
            }
        }
    }
}

@Composable
private fun NavBarItem(
    item: NavItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val animatedColor = animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "color"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(64.dp)
            .offset(y = (12).dp)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = if (isSelected && item.selectedIcon != null) item.selectedIcon else item.icon,
            contentDescription = item.title,
            tint = animatedColor.value,
            modifier = Modifier.size(26.dp)
        )
        Text(
            text = item.title,
            color = animatedColor.value,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Preview(name = "Light Mode")
@Composable
fun FloatingBottomNavBarLightPreview() {
    YouTubeDownTheme(darkTheme = false) {
        FloatingBottomNavBar(
            selectedItemIndex = 0,
            onItemClick = {}
        )
    }
}

@Preview(name = "Dark Mode")
@Composable
fun FloatingBottomNavBarDarkPreview() {
    YouTubeDownTheme(darkTheme = true) {
        FloatingBottomNavBar(
            selectedItemIndex = 1,
            onItemClick = {}
        )
    }
}

@Composable
@Preview(name = "All Tabs Preview")
fun FloatingBottomNavBarAllTabsPreview() {
    YouTubeDownTheme {
        Column {
            FloatingBottomNavBar(selectedItemIndex = 0, onItemClick = {})
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}
