package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteBottomBarBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicetteOnPrimary
import com.example.ui.theme.RicetteTextMuted
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.viewmodel.MainNavigationTab

data class NavItem(
    val tab: MainNavigationTab,
    val title: String,
    val testTagSuffix: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val badgeCount: Int = 0
)

@Composable
fun RicetteBottomBar(
    currentTab: MainNavigationTab,
    onTabSelected: (MainNavigationTab) -> Unit,
    pendingTasksCount: Int = 0,
    applyNavigationBarsPadding: Boolean = true,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        NavItem(
            tab = MainNavigationTab.RECIPES,
            title = "Ricette",
            testTagSuffix = "ricettario",
            activeIcon = Icons.AutoMirrored.Filled.MenuBook,
            inactiveIcon = Icons.AutoMirrored.Outlined.MenuBook
        ),
        NavItem(
            tab = MainNavigationTab.PLANNER,
            title = "To-Do Linea",
            testTagSuffix = "to-do linea",
            activeIcon = Icons.Filled.CalendarMonth,
            inactiveIcon = Icons.Outlined.CalendarMonth,
            badgeCount = pendingTasksCount
        ),
        NavItem(
            tab = MainNavigationTab.SERVER_TOOLS,
            title = "Impostazioni",
            testTagSuffix = "studio & rete",
            activeIcon = Icons.Filled.Dns,
            inactiveIcon = Icons.Outlined.Dns
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyNavigationBarsPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Surface(
            color = RicetteBottomBarBg.copy(alpha = 0.95f),
            tonalElevation = 12.dp,
            shadowElevation = 22.dp,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = RicetteCardBorder,
                    shape = RoundedCornerShape(26.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = item.tab == currentTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) RicetteGreenTint else Color.Transparent,
                        label = "navPill"
                    )
                    val iconColor by animateColorAsState(
                        targetValue = if (isSelected) RicetteGreenPrimary else RicetteTextMuted,
                        label = "navIcon"
                    )
                    val navScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.05f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "navScale"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .graphicsLayer {
                                scaleX = navScale
                                scaleY = navScale
                            }
                            .clip(RoundedCornerShape(20.dp))
                            .background(pillColor)
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        1.dp,
                                        RicetteGreenPrimary.copy(alpha = 0.4f),
                                        RoundedCornerShape(20.dp)
                                    )
                                } else Modifier
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onTabSelected(item.tab) }
                            )
                            .testTag("nav_tab_${item.testTagSuffix}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSelected) item.activeIcon else item.inactiveIcon,
                                    contentDescription = item.title,
                                    tint = iconColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (item.badgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 12.dp, y = (-4).dp)
                                            .clip(CircleShape)
                                            .background(RicetteGreenPrimary)
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${item.badgeCount}",
                                            fontFamily = PlusJakartaSans,
                                            color = RicetteOnPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.title,
                                fontFamily = PlusJakartaSans,
                                color = if (isSelected) RicetteTextPrimary else RicetteTextMuted,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
