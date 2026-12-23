package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.CalendarDayEntry
import com.example.model.DefaultToDoColors
import com.example.model.KitchenDayOfWeek
import com.example.model.KitchenTask
import com.example.model.ToDoColorSlot
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DragPayload
import com.example.ui.components.GmailSwipeContainer
import com.example.ui.components.LocalGlobalDragController
import com.example.ui.components.MinimalCalendarStrip
import com.example.ui.components.calendarTodayIso
import com.example.ui.components.isoToKitchenDay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteAmbientHeaderBrush
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteDarkBg
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteOnPrimary
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextMuted
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.theme.RicetteTextSecondary
import java.util.UUID

@Composable
fun WeeklyPlannerScreen(
    tasks: List<KitchenTask>,
    calendarDays: Map<String, CalendarDayEntry> = emptyMap(),
    todoColors: List<ToDoColorSlot> = DefaultToDoColors.DEFAULT_SLOTS,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddTask: (KitchenTask) -> Unit,
    onUpdateTask: (KitchenTask) -> Unit,
    onRescheduleTask: (String, String, KitchenDayOfWeek) -> Unit,
    onReorderTasks: (String, String) -> Unit = { _, _ -> },
    onSelectedDateChanged: (String) -> Unit = {},
    onToggleWorkDay: (String) -> Unit,
    onSetDayEvent: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dragController = LocalGlobalDragController.current
    val resolvedColors = remember(todoColors) { DefaultToDoColors.normalized(todoColors) }

    var selectedDateIso by remember { mutableStateOf(calendarTodayIso()) }
    val selectedDay = remember(selectedDateIso) { isoToKitchenDay(selectedDateIso) }

    LaunchedEffect(selectedDateIso) {
        onSelectedDateChanged(selectedDateIso)
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<KitchenTask?>(null) }
    var pendingDeleteTask by remember { mutableStateOf<KitchenTask?>(null) }

    val dayBounds = remember { mutableStateMapOf<String, Rect>() }
    val taskBounds = remember { mutableStateMapOf<String, Rect>() }
    var hoveredDropDateIso by remember { mutableStateOf<String?>(null) }
    var hoveredDropTaskId by remember { mutableStateOf<String?>(null) }

    val activeTaskDragId = (dragController.activePayload as? DragPayload.TaskDrag)?.task?.id

    val dayTasks = remember(tasks, selectedDateIso, selectedDay) {
        tasks.filter { it.matchesDate(selectedDateIso, selectedDay) }
            .sortedBy { it.isCompleted }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RicetteDarkBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(RicetteAmbientHeaderBrush)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Ultra-minimal header: ONLY "To-Do" (left) and "+" (right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "To-Do",
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { showAddDialog = true }
                        .testTag("todo_add_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RicetteGreenPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Aggiungi",
                            tint = RicetteOnPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            MinimalCalendarStrip(
                selectedDateIso = selectedDateIso,
                calendarDays = calendarDays,
                tasks = tasks,
                todoColors = resolvedColors,
                hoveredDropDateIso = hoveredDropDateIso,
                onDayBoundsChanged = { iso, rect -> dayBounds[iso] = rect },
                onSelectDate = { selectedDateIso = it },
                onToggleWorkDay = onToggleWorkDay,
                onSetDayEvent = onSetDayEvent
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (dayTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nessuna voce",
                        color = RicetteTextMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(dayTasks, key = { it.id }) { task ->
                        var rowRootOrigin by remember(task.id) { mutableStateOf(Offset.Zero) }
                        var pointerInRow by remember(task.id) { mutableStateOf(Offset.Zero) }
                        val isDragged = activeTaskDragId == task.id
                        val isDropTarget = hoveredDropTaskId == task.id && activeTaskDragId != null && activeTaskDragId != task.id

                        GmailSwipeContainer(
                            itemKey = task.id,
                            cornerRadius = 16.dp,
                            onSwipeEdit = { editingTask = task },
                            onSwipeDeleteRequest = { pendingDeleteTask = task },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                rowRootOrigin = coords.positionInRoot()
                                taskBounds[task.id] = coords.boundsInRoot()
                            }
                        ) { swipeMod ->
                            Row(
                                modifier = swipeMod
                                    .fillMaxWidth()
                                    .alpha(if (isDragged) 0.32f else if (task.isCompleted) 0.55f else 1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(RicetteCardBg)
                                    .border(
                                        width = if (isDropTarget) 2.dp else 1.dp,
                                        color = if (isDropTarget) RicetteGreenPrimary else RicetteCardBorder,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .pointerInput(task.id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { startOffset ->
                                                pointerInRow = startOffset
                                                val rootPt = rowRootOrigin + startOffset
                                                dragController.start(DragPayload.TaskDrag(task), rootPt)
                                                hoveredDropDateIso = null
                                                hoveredDropTaskId = null
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                pointerInRow += dragAmount
                                                val rootPt = rowRootOrigin + pointerInRow
                                                dragController.move(rootPt)
                                                if (dragController.hoveredTab != null) {
                                                    hoveredDropDateIso = null
                                                    hoveredDropTaskId = null
                                                } else {
                                                    val calHit = dayBounds.entries.firstOrNull { (_, rect) ->
                                                        rect.contains(rootPt)
                                                    }?.key
                                                    hoveredDropDateIso = calHit
                                                    hoveredDropTaskId = if (calHit == null) {
                                                        taskBounds.entries.firstOrNull { (id, rect) ->
                                                            id != task.id && rect.contains(rootPt)
                                                        }?.key
                                                    } else null
                                                }
                                            },
                                            onDragEnd = {
                                                val calTarget = hoveredDropDateIso
                                                val taskTarget = hoveredDropTaskId
                                                val handledByTab = dragController.end()
                                                if (!handledByTab) {
                                                    when {
                                                        calTarget != null -> onRescheduleTask(task.id, calTarget, isoToKitchenDay(calTarget))
                                                        taskTarget != null -> onReorderTasks(task.id, taskTarget)
                                                    }
                                                }
                                                hoveredDropDateIso = null
                                                hoveredDropTaskId = null
                                            },
                                            onDragCancel = {
                                                dragController.cancel()
                                                hoveredDropDateIso = null
                                                hoveredDropTaskId = null
                                            }
                                        )
                                    }
                                    .clickable { onToggleTask(task.id) }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val taskAccent = Color(resolvedColors[task.colorIndex.coerceIn(0, 4)].colorHex)
                                val checkIconTint = if (taskAccent.luminance() > 0.52f) Color(0xFF0A0F14) else Color.White
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (task.isCompleted) taskAccent else Color.Transparent)
                                            .border(
                                                width = 2.dp,
                                                color = taskAccent,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (task.isCompleted) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Completato",
                                                tint = checkIconTint,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = task.title,
                                    fontFamily = PlusJakartaSans,
                                    color = if (task.isCompleted) RicetteTextMuted else RicetteTextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 14.dp, top = 8.dp, bottom = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        MinimalTaskDialog(
            titleHeader = "Nuova voce",
            initialTitle = "",
            initialRepeat = emptySet(),
            initialColorIndex = 0,
            todoColors = resolvedColors,
            onDismiss = { showAddDialog = false },
            onSave = { title, repeatDays, colorIndex ->
                onAddTask(
                    KitchenTask(
                        id = UUID.randomUUID().toString(),
                        title = title,
                        dayOfWeek = repeatDays.firstOrNull() ?: selectedDay,
                        dateIso = if (repeatDays.isNotEmpty()) null else selectedDateIso,
                        repeatDays = repeatDays,
                        colorIndex = colorIndex.coerceIn(0, 4)
                    )
                )
                showAddDialog = false
            }
        )
    }

    editingTask?.let { task ->
        MinimalTaskDialog(
            titleHeader = "Modifica",
            initialTitle = task.title,
            initialRepeat = task.repeatDays,
            initialColorIndex = task.colorIndex.coerceIn(0, 4),
            todoColors = resolvedColors,
            onDismiss = { editingTask = null },
            onSave = { title, repeatDays, colorIndex ->
                onUpdateTask(
                    task.copy(
                        title = title,
                        dayOfWeek = repeatDays.firstOrNull() ?: task.dayOfWeek,
                        dateIso = if (repeatDays.isNotEmpty()) null else (task.dateIso ?: selectedDateIso),
                        repeatDays = repeatDays,
                        colorIndex = colorIndex.coerceIn(0, 4)
                    )
                )
                editingTask = null
            }
        )
    }

    pendingDeleteTask?.let { task ->
        ConfirmDeleteDialog(
            title = "Eliminare?",
            message = "Eliminare \"${task.title}\"?",
            onDismiss = { pendingDeleteTask = null },
            onConfirm = {
                onDeleteTask(task.id)
                pendingDeleteTask = null
            }
        )
    }
}

@Composable
private fun MinimalTaskDialog(
    titleHeader: String,
    initialTitle: String,
    initialRepeat: Set<KitchenDayOfWeek>,
    initialColorIndex: Int,
    todoColors: List<ToDoColorSlot>,
    onDismiss: () -> Unit,
    onSave: (String, Set<KitchenDayOfWeek>, Int) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var repeatDays by remember { mutableStateOf(initialRepeat) }
    var selectedColorIndex by remember { mutableStateOf(initialColorIndex.coerceIn(0, 4)) }
    val activeSlot = todoColors.getOrNull(selectedColorIndex) ?: DefaultToDoColors.DEFAULT_SLOTS.first()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, RicetteCardBorder, RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(titleHeader, color = RicetteTextPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = RicetteTextSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Scrivi...", color = RicetteTextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    todoColors.forEach { slot ->
                        val isSel = slot.index == selectedColorIndex
                        val swatchColor = Color(slot.colorHex)
                        val iconTint = if (swatchColor.luminance() > 0.52f) Color(0xFF0A0F14) else Color.White
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedColorIndex = slot.index }
                                .testTag("todo_color_pick_${slot.index}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSel) 34.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isSel) 2.5.dp else 1.dp,
                                        color = if (isSel) Color.White else Color.White.copy(alpha = 0.28f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSel) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = slot.label,
                                        tint = iconTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = activeSlot.label,
                    color = Color(activeSlot.colorHex),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 2.dp, bottom = 10.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    KitchenDayOfWeek.values().forEach { day ->
                        val isSel = day in repeatDays
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) RicetteGreenPrimary else RicetteSurfaceHighlight)
                                .border(1.dp, if (isSel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    repeatDays = if (isSel) repeatDays - day else repeatDays + day
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.initial,
                                color = if (isSel) RicetteOnPrimary else RicetteTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Annulla", color = RicetteTextPrimary)
                    }
                    Button(
                        onClick = {
                            val clean = title.trim()
                            if (clean.isNotEmpty()) onSave(clean, repeatDays, selectedColorIndex)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Salva", color = RicetteOnPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
