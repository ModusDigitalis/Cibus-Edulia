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
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    pendingShoppingCount: Int = 0,
    applyNavigationBarsPadding: Boolean = true,
    dragController: GlobalDragController? = null,
    modifier: Modifier = Modifier
) {
    val activeDrag = dragController?.activePayload
    val hoveredTab = dragController?.hoveredTab

    val items = listOf(
        NavItem(
            tab = MainNavigationTab.PLANNER,
            title = "To-Do",
            testTagSuffix = "to-do linea",
            activeIcon = Icons.Filled.CalendarMonth,
            inactiveIcon = Icons.Outlined.CalendarMonth
        ),
        NavItem(
            tab = MainNavigationTab.RECIPES,
            title = "Ricettario",
            testTagSuffix = "ricettario",
            activeIcon = Icons.AutoMirrored.Filled.MenuBook,
            inactiveIcon = Icons.AutoMirrored.Outlined.MenuBook
        ),
        NavItem(
            tab = MainNavigationTab.SHOPPING,
            title = "Lista spesa",
            testTagSuffix = "lista spesa",
            activeIcon = Icons.Filled.ShoppingCart,
            inactiveIcon = Icons.Outlined.ShoppingCart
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
                    width = if (activeDrag != null) 1.5.dp else 1.dp,
                    color = if (activeDrag != null) RicetteGreenPrimary.copy(alpha = 0.55f) else RicetteCardBorder,
                    shape = RoundedCornerShape(26.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = item.tab == currentTab
                    val isValidTarget = activeDrag != null && isValidDropTab(activeDrag, item.tab)
                    val isHoveredTarget = hoveredTab == item.tab && isValidTarget
                    val dropHint = if (isValidTarget) dropHintForTab(activeDrag, item.tab) else null
                    val interactionSource = remember { MutableInteractionSource() }
                    val pillColor by animateColorAsState(
                        targetValue = when {
                            isHoveredTarget -> RicetteGreenPrimary.copy(alpha = 0.34f)
                            isValidTarget -> RicetteGreenTint
                            isSelected -> RicetteGreenTint
                            else -> Color.Transparent
                        },
                        label = "navPill"
                    )
                    val iconColor by animateColorAsState(
                        targetValue = if (isSelected || isValidTarget) RicetteGreenPrimary else RicetteTextMuted,
                        label = "navIcon"
                    )
                    val navScale by animateFloatAsState(
                        targetValue = when {
                            isHoveredTarget -> 1.1f
                            isValidTarget -> 1.04f
                            isSelected -> 1.05f
                            else -> 1.0f
                        },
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
                            .onGloballyPositioned { coords ->
                                dragController?.tabBounds?.put(item.tab, coords.boundsInRoot())
                            }
                            .alpha(if (activeDrag != null && !isValidTarget) 0.38f else 1f)
                            .graphicsLayer {
                                scaleX = navScale
                                scaleY = navScale
                            }
                            .clip(RoundedCornerShape(20.dp))
                            .background(pillColor)
                            .then(
                                if (isHoveredTarget) {
                                    Modifier.border(
                                        2.dp,
                                        RicetteGreenPrimary,
                                        RoundedCornerShape(20.dp)
                                    )
                                } else if (isValidTarget) {
                                    Modifier.border(
                                        1.2.dp,
                                        RicetteGreenPrimary.copy(alpha = 0.7f),
                                        RoundedCornerShape(20.dp)
                                    )
                                } else if (isSelected) {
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
                                    imageVector = if (isSelected || isHoveredTarget) item.activeIcon else item.inactiveIcon,
                                    contentDescription = item.title,
                                    tint = iconColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (item.badgeCount > 0 && !isValidTarget) {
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
                                text = dropHint ?: item.title,
                                fontFamily = PlusJakartaSans,
                                color = when {
                                    isHoveredTarget || isValidTarget -> RicetteGreenPrimary
                                    isSelected -> RicetteTextPrimary
                                    else -> RicetteTextMuted
                                },
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSelected || isValidTarget) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
