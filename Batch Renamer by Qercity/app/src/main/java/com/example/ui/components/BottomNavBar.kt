package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AppTheme

enum class AppTab(
    val index: Int,
    val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String
) {
    RENAME(
        index = 0,
        labelRes = R.string.tab_rename,
        activeIcon = Icons.Rounded.DriveFileRenameOutline,
        inactiveIcon = Icons.Outlined.DriveFileRenameOutline,
        testTag = "nav_tab_rename"
    ),
    HISTORY(
        index = 1,
        labelRes = R.string.tab_history,
        activeIcon = Icons.Rounded.History,
        inactiveIcon = Icons.Outlined.History,
        testTag = "nav_tab_history"
    ),
    SETTINGS(
        index = 2,
        labelRes = R.string.tab_settings,
        activeIcon = Icons.Rounded.Settings,
        inactiveIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
}

/**
 * Floating translucent bottom navigation bar with a sliding vibrant yellow pill indicator
 * and soft press feedback. Always keeps black ink on the yellow pill.
 */
@Composable
fun FloatingBottomBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AppTheme.palette
    val tabs = remember { AppTab.entries }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        TranslucentPanel(
            cornerRadius = 28.dp,
            elevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(6.dp)
            ) {
                val segmentWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = segmentWidth * selectedTab.index,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "pill_slide"
                )

                // Sliding yellow active pill
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.yellow)
                )

                Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                    tabs.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val pressScale by animateFloatAsState(
                            targetValue = if (pressed) 0.93f else 1f,
                            animationSpec = tween(durationMillis = 120),
                            label = "tab_press_scale"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) palette.onYellow else palette.inkMuted,
                            animationSpec = tween(durationMillis = 200),
                            label = "tab_content_color"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .scale(pressScale)
                                .clip(RoundedCornerShape(22.dp))
                                .testTag(tab.testTag)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onSelectTab(tab) }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = stringResource(tab.labelRes),
                                tint = contentColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
