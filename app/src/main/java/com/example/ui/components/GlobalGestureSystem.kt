package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.KitchenTask
import com.example.model.Recipe
import com.example.model.ShoppingItem
import com.example.ui.theme.RicetteBlueFab
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.theme.RicetteTextSecondary
import com.example.ui.viewmodel.MainNavigationTab
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

val RicetteDangerRed = Color(0xFFEF4444)

sealed interface DragPayload {
    val label: String
    val itemId: String

    data class TaskDrag(val task: KitchenTask) : DragPayload {
        override val label: String get() = task.title
        override val itemId: String get() = task.id
    }

    data class RecipeDrag(val recipe: Recipe) : DragPayload {
        override val label: String get() = recipe.title
        override val itemId: String get() = recipe.id
    }

    data class ShoppingDrag(val item: ShoppingItem) : DragPayload {
        override val label: String get() = item.name
        override val itemId: String get() = item.id
    }

    data class IngredientDrag(
        val name: String,
        val amount: Double,
        val unit: String,
        val note: String?,
        val sourceRecipeTitle: String
    ) : DragPayload {
        override val label: String get() = name
        override val itemId: String get() = "$sourceRecipeTitle:$name"
    }
}

fun isValidDropTab(payload: DragPayload?, tab: MainNavigationTab): Boolean {
    return when (payload) {
        is DragPayload.TaskDrag -> tab == MainNavigationTab.SHOPPING || tab == MainNavigationTab.RECIPES
        is DragPayload.RecipeDrag -> tab == MainNavigationTab.SHOPPING || tab == MainNavigationTab.PLANNER
        is DragPayload.ShoppingDrag -> tab == MainNavigationTab.PLANNER
        is DragPayload.IngredientDrag -> tab == MainNavigationTab.SHOPPING
        null -> false
    }
}

fun dropHintForTab(payload: DragPayload?, tab: MainNavigationTab): String? {
    return when (payload) {
        is DragPayload.TaskDrag -> when (tab) {
            MainNavigationTab.SHOPPING -> "+ Spesa"
            MainNavigationTab.RECIPES -> "+ Ricetta"
            else -> null
        }
        is DragPayload.RecipeDrag -> when (tab) {
            MainNavigationTab.SHOPPING -> "+ Ingredienti"
            MainNavigationTab.PLANNER -> "+ To-Do"
            else -> null
        }
        is DragPayload.ShoppingDrag -> when (tab) {
            MainNavigationTab.PLANNER -> "+ To-Do"
            else -> null
        }
        is DragPayload.IngredientDrag -> when (tab) {
            MainNavigationTab.SHOPPING -> "+ Spesa"
            else -> null
        }
        null -> null
    }
}

@Stable
class GlobalDragController {
    var activePayload by mutableStateOf<DragPayload?>(null)
        private set
    var pointerRoot by mutableStateOf(Offset.Zero)
        private set
    var rootOrigin by mutableStateOf(Offset.Zero)

    val tabBounds = mutableStateMapOf<MainNavigationTab, Rect>()
    var hoveredTab by mutableStateOf<MainNavigationTab?>(null)
        private set

    var onCrossTabDrop: ((MainNavigationTab, DragPayload) -> Unit)? = null
    var onHapticTick: (() -> Unit)? = null

    fun start(payload: DragPayload, startRoot: Offset) {
        activePayload = payload
        pointerRoot = startRoot
        hoveredTab = findTabAt(startRoot, payload)
        onHapticTick?.invoke()
    }

    fun move(newRoot: Offset) {
        pointerRoot = newRoot
        val prev = hoveredTab
        val next = findTabAt(newRoot, activePayload)
        hoveredTab = next
        if (next != null && next != prev) {
            onHapticTick?.invoke()
        }
    }

    /**
     * Ends global drag. Returns true if the drop was handled by a bottom navigation tab.
     */
    fun end(): Boolean {
        val payload = activePayload
        val tab = hoveredTab
        activePayload = null
        hoveredTab = null
        if (payload != null && tab != null && isValidDropTab(payload, tab)) {
            onCrossTabDrop?.invoke(tab, payload)
            return true
        }
        return false
    }

    fun cancel() {
        activePayload = null
        hoveredTab = null
    }

    private fun findTabAt(root: Offset, payload: DragPayload?): MainNavigationTab? {
        if (payload == null) return null
        return tabBounds.entries.firstOrNull { (tab, rect) ->
            isValidDropTab(payload, tab) && rect.inflate(10f).contains(root)
        }?.key
    }
}

val LocalGlobalDragController = compositionLocalOf<GlobalDragController> {
    error("LocalGlobalDragController not provided")
}

@Composable
fun GlobalDragOverlayPill(controller: GlobalDragController) {
    val active = controller.activePayload ?: return
    val targetHint = controller.hoveredTab?.let { dropHintForTab(active, it) }
    val localX = (controller.pointerRoot.x - controller.rootOrigin.x).roundToInt() - 130
    val localY = (controller.pointerRoot.y - controller.rootOrigin.y).roundToInt() - 88
    Row(
        modifier = Modifier
            .offset { IntOffset(localX.coerceAtLeast(8), localY.coerceAtLeast(8)) }
            .shadow(16.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(RicetteSurfaceHighlight)
            .border(
                width = if (targetHint != null) 2.dp else 1.5.dp,
                color = RicetteGreenPrimary,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(RicetteGreenPrimary)
        )
        Text(
            text = active.label,
            color = RicetteTextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (targetHint != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(RicetteGreenPrimary)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = targetHint,
                    color = Color.Black,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

/**
 * Gmail-style horizontal swipe wrapper:
 * - Swipe left -> right (blue pencil): triggers [onSwipeEdit]
 * - Swipe right -> left (red trash): triggers [onSwipeDeleteRequest] (always show confirmation dialog)
 */
@Composable
fun GmailSwipeContainer(
    itemKey: Any,
    cornerRadius: Dp = 16.dp,
    enableEdit: Boolean = true,
    enableDelete: Boolean = true,
    onSwipeEdit: (() -> Unit)? = null,
    onSwipeDeleteRequest: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val thresholdPx = with(density) { 84.dp.toPx() }
    val offsetX = remember(itemKey) { Animatable(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                when {
                    offsetX.value < -12f -> RicetteDangerRed
                    offsetX.value > 12f -> RicetteBlueFab
                    else -> Color.Transparent
                }
            )
    ) {
        if (offsetX.value > 12f && enableEdit && onSwipeEdit != null) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Modifica",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else if (offsetX.value < -12f && enableDelete && onSwipeDeleteRequest != null) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Elimina",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        val foregroundModifier = Modifier
            .offset { IntOffset(offsetX.value.roundToInt(), 0) }
            .pointerInput(itemKey, enableEdit, enableDelete) {
                if (!enableEdit && !enableDelete) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            val current = offsetX.value
                            when {
                                enableDelete && onSwipeDeleteRequest != null && current <= -thresholdPx -> {
                                    offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                    onSwipeDeleteRequest()
                                }
                                enableEdit && onSwipeEdit != null && current >= thresholdPx -> {
                                    offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                    onSwipeEdit()
                                }
                                else -> {
                                    offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        val minX = if (enableDelete && onSwipeDeleteRequest != null) -thresholdPx * 1.55f else 0f
                        val maxX = if (enableEdit && onSwipeEdit != null) thresholdPx * 1.55f else 0f
                        val next = (offsetX.value + dragAmount).coerceIn(minX, maxX)
                        if (abs(next - offsetX.value) > 0.5f || abs(next) > 2f) {
                            change.consume()
                            scope.launch { offsetX.snapTo(next) }
                        }
                    }
                )
            }

        content(foregroundModifier)
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String = "Eliminare?",
    message: String,
    confirmLabel: String = "Elimina",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RicetteCardBg,
        title = { Text(title, color = RicetteTextPrimary, fontWeight = FontWeight.ExtraBold) },
        text = { Text(message, color = RicetteTextSecondary) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = RicetteDangerRed, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annulla", color = RicetteTextSecondary)
            }
        }
    )
}
