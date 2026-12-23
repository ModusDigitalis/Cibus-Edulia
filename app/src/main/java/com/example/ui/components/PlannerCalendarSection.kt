package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.CalendarDayEntry
import com.example.model.KitchenDayOfWeek
import com.example.model.KitchenTask
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicetteOnPrimary
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextMuted
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.theme.RicetteTextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class CalendarDaySlot(
    val dateIso: String,
    val dayNumber: Int,
    val monthZeroBased: Int,
    val year: Int,
    val dayOfWeek: KitchenDayOfWeek,
    val isCurrentMonth: Boolean = true
)

private val isoFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
private val monthLabelFormatter = SimpleDateFormat("MMMM yyyy", Locale.ITALY)
private val fullDateFormatter = SimpleDateFormat("EEE d MMM", Locale.ITALY)

fun calendarTodayIso(): String = isoFormatter.format(Calendar.getInstance().time)

fun parseIsoToCalendar(dateIso: String): Calendar {
    val cal = Calendar.getInstance()
    try {
        val parsed = isoFormatter.parse(dateIso)
        if (parsed != null) cal.time = parsed
    } catch (_: Exception) {
    }
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal
}

fun calendarToKitchenDay(cal: Calendar): KitchenDayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
    Calendar.MONDAY -> KitchenDayOfWeek.LUN
    Calendar.TUESDAY -> KitchenDayOfWeek.MAR
    Calendar.WEDNESDAY -> KitchenDayOfWeek.MER
    Calendar.THURSDAY -> KitchenDayOfWeek.GIO
    Calendar.FRIDAY -> KitchenDayOfWeek.VEN
    Calendar.SATURDAY -> KitchenDayOfWeek.SAB
    Calendar.SUNDAY -> KitchenDayOfWeek.DOM
    else -> KitchenDayOfWeek.LUN
}

fun isoToKitchenDay(dateIso: String): KitchenDayOfWeek = calendarToKitchenDay(parseIsoToCalendar(dateIso))

fun buildDateIsoForOffset(baseIso: String, offsetDays: Int): String {
    val cal = parseIsoToCalendar(baseIso)
    cal.add(Calendar.DAY_OF_MONTH, offsetDays)
    return isoFormatter.format(cal.time)
}

fun buildScrollableDays(selectedIso: String): List<CalendarDaySlot> {
    val today = parseIsoToCalendar(calendarTodayIso())
    val base = parseIsoToCalendar(selectedIso)
    val start = if (Math.abs((base.timeInMillis - today.timeInMillis) / 86_400_000L) > 15) {
        (base.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -14) }
    } else {
        (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -10) }
    }
    return (0 until 42).map { offset ->
        val c = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
        CalendarDaySlot(
            dateIso = isoFormatter.format(c.time),
            dayNumber = c.get(Calendar.DAY_OF_MONTH),
            monthZeroBased = c.get(Calendar.MONTH),
            year = c.get(Calendar.YEAR),
            dayOfWeek = calendarToKitchenDay(c)
        )
    }
}

fun buildMonthGridSlots(year: Int, monthZeroBased: Int): List<CalendarDaySlot> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val leadingBlanks = (firstDayOfWeek + 5) % 7
    val gridStart = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -leadingBlanks) }
    return (0 until 42).map { idx ->
        val c = (gridStart.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, idx) }
        CalendarDaySlot(
            dateIso = isoFormatter.format(c.time),
            dayNumber = c.get(Calendar.DAY_OF_MONTH),
            monthZeroBased = c.get(Calendar.MONTH),
            year = c.get(Calendar.YEAR),
            dayOfWeek = calendarToKitchenDay(c),
            isCurrentMonth = c.get(Calendar.MONTH) == monthZeroBased
        )
    }
}

@Composable
fun MinimalCalendarStrip(
    selectedDateIso: String,
    calendarDays: Map<String, CalendarDayEntry>,
    tasks: List<KitchenTask>,
    hoveredDropDateIso: String? = null,
    onDayBoundsChanged: (String, Rect) -> Unit = { _, _ -> },
    onSelectDate: (String) -> Unit,
    onToggleWorkDay: (String) -> Unit,
    onSetDayEvent: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayIso = remember { calendarTodayIso() }
    val selectedCal = remember(selectedDateIso) { parseIsoToCalendar(selectedDateIso) }
    var isMonthExpanded by remember { mutableStateOf(false) }
    var displayYear by remember(selectedDateIso) { mutableIntStateOf(selectedCal.get(Calendar.YEAR)) }
    var displayMonth by remember(selectedDateIso) { mutableIntStateOf(selectedCal.get(Calendar.MONTH)) }
    var showEventDialog by remember { mutableStateOf(false) }

    val scrollableSlots = remember(selectedDateIso) { buildScrollableDays(selectedDateIso) }
    val listState = rememberLazyListState()
    LaunchedEffect(selectedDateIso) {
        val idx = scrollableSlots.indexOfFirst { it.dateIso == selectedDateIso }
        if (idx >= 0) {
            listState.animateScrollToItem((idx - 2).coerceAtLeast(0))
        }
    }

    val selectedEntry = calendarDays[selectedDateIso] ?: CalendarDayEntry(selectedDateIso, isWorkDay = true)
    val monthHeaderCal = remember(displayYear, displayMonth) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val monthLabel = remember(monthHeaderCal) {
        monthLabelFormatter.format(monthHeaderCal.time).replaceFirstChar { it.uppercase() }
    }
    val shortDateLabel = remember(selectedCal) {
        fullDateFormatter.format(selectedCal.time).replaceFirstChar { it.uppercase() }
    }
    val amberAccent = Color(0xFFF59E0B)
    val restAccent = Color(0xFF64748B)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(RicetteCardBg)
            .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
            .padding(vertical = 8.dp)
    ) {
        // Minimal row: Month label (tap to expand) + '+' event button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { isMonthExpanded = !isMonthExpanded }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("calendar_expand_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = monthLabel,
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = if (isMonthExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isMonthExpanded) "Chiudi mese" else "Apri mese",
                    tint = RicetteTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selectedDateIso != todayIso) {
                    Text(
                        text = "Oggi",
                        color = RicetteGreenPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectDate(todayIso) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                IconButton(
                    onClick = { showEventDialog = true },
                    modifier = Modifier.testTag("calendar_add_event_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Evento o stato giorno",
                        tint = RicetteGreenPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Scrollable horizontal date strip (drop targets for dragged tasks)
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(scrollableSlots, key = { it.dateIso }) { slot ->
                val isSelected = slot.dateIso == selectedDateIso
                val isToday = slot.dateIso == todayIso
                val isHovered = slot.dateIso == hoveredDropDateIso
                val entry = calendarDays[slot.dateIso]
                val isWork = entry?.isWorkDay ?: true
                val hasEvent = !entry?.eventTitle.isNullOrBlank()
                val hasPending = tasks.any { !it.isCompleted && it.matchesDate(slot.dateIso, slot.dayOfWeek) }

                Column(
                    modifier = Modifier
                        .width(48.dp)
                        .heightIn(min = 58.dp)
                        .graphicsLayer {
                            val s = if (isHovered) 1.09f else 1f
                            scaleX = s
                            scaleY = s
                        }
                        .onGloballyPositioned { coords ->
                            onDayBoundsChanged(slot.dateIso, coords.boundsInRoot())
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                isHovered -> RicetteGreenPrimary.copy(alpha = 0.28f)
                                isSelected -> RicetteGreenPrimary
                                !isWork -> restAccent.copy(alpha = 0.14f)
                                else -> RicetteSurfaceHighlight
                            }
                        )
                        .border(
                            width = if (isHovered || (isToday && !isSelected)) 1.5.dp else 1.dp,
                            color = when {
                                isHovered -> RicetteGreenPrimary
                                isSelected -> RicetteGreenPrimary
                                isToday -> RicetteGreenPrimary.copy(alpha = 0.7f)
                                hasEvent -> amberAccent.copy(alpha = 0.75f)
                                else -> RicetteCardBorder
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectDate(slot.dateIso) }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .testTag("calendar_day_${slot.dateIso}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = slot.dayOfWeek.shortName,
                        fontFamily = PlusJakartaSans,
                        color = when {
                            isSelected -> RicetteOnPrimary
                            !isWork -> RicetteTextMuted
                            else -> RicetteTextSecondary
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "${slot.dayNumber}",
                        fontFamily = JetBrainsMono,
                        color = when {
                            isSelected -> RicetteOnPrimary
                            !isWork -> RicetteTextMuted
                            else -> RicetteTextPrimary
                        },
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected && hasPending -> RicetteOnPrimary
                                        !isWork -> restAccent
                                        hasPending -> RicetteGreenPrimary
                                        else -> Color.Transparent
                                    }
                                )
                        )
                        if (hasEvent) {
                            Box(
                                modifier = Modifier
                                    .size(4.5.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) RicetteOnPrimary else amberAccent)
                            )
                        }
                    }
                }
            }
        }

        // Single concise event pill ONLY when selected day has an event or is Riposo
        if (selectedEntry.eventTitle.isNotBlank() || !selectedEntry.isWorkDay) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!selectedEntry.isWorkDay) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(restAccent.copy(alpha = 0.2f))
                            .clickable { showEventDialog = true }
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text("Riposo", color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (selectedEntry.eventTitle.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(amberAccent.copy(alpha = 0.16f))
                            .clickable { showEventDialog = true }
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = selectedEntry.eventTitle,
                            color = amberAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Expandable full monthly calendar grid
        AnimatedVisibility(
            visible = isMonthExpanded,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) + shrinkVertically(spring(stiffness = Spring.StiffnessMedium))
        ) {
            val gridSlots = remember(displayYear, displayMonth) { buildMonthGridSlots(displayYear, displayMonth) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (displayMonth == 0) { displayMonth = 11; displayYear-- } else displayMonth--
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mese precedente", tint = RicetteTextPrimary)
                    }
                    Text(monthLabel, color = RicetteTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = {
                        if (displayMonth == 11) { displayMonth = 0; displayYear++ } else displayMonth++
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mese successivo", tint = RicetteTextPrimary)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    KitchenDayOfWeek.values().forEach { d ->
                        Text(
                            text = d.initial,
                            fontFamily = JetBrainsMono,
                            color = RicetteTextMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                gridSlots.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        week.forEach { slot ->
                            val isSelected = slot.dateIso == selectedDateIso
                            val isToday = slot.dateIso == todayIso
                            val isHovered = slot.dateIso == hoveredDropDateIso
                            val entry = calendarDays[slot.dateIso]
                            val isWork = entry?.isWorkDay ?: true
                            val hasEvent = !entry?.eventTitle.isNullOrBlank()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .onGloballyPositioned { coords ->
                                        if (slot.isCurrentMonth) {
                                            onDayBoundsChanged(slot.dateIso, coords.boundsInRoot())
                                        }
                                    }
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isHovered -> RicetteGreenPrimary.copy(alpha = 0.28f)
                                            isSelected -> RicetteGreenPrimary
                                            !isWork && slot.isCurrentMonth -> restAccent.copy(alpha = 0.16f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .then(
                                        if (isToday && !isSelected) Modifier.border(1.dp, RicetteGreenPrimary, RoundedCornerShape(10.dp))
                                        else Modifier
                                    )
                                    .clickable {
                                        onSelectDate(slot.dateIso)
                                        displayYear = slot.year
                                        displayMonth = slot.monthZeroBased
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${slot.dayNumber}",
                                        fontFamily = JetBrainsMono,
                                        color = when {
                                            isSelected -> RicetteOnPrimary
                                            !slot.isCurrentMonth -> RicetteTextMuted.copy(alpha = 0.4f)
                                            !isWork -> RicetteTextMuted
                                            else -> RicetteTextPrimary
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.SemiBold
                                    )
                                    if (hasEvent) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) RicetteOnPrimary else amberAccent)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEventDialog) {
        var eventText by remember(selectedDateIso, selectedEntry.eventTitle) { mutableStateOf(selectedEntry.eventTitle) }
        var isWork by remember(selectedDateIso, selectedEntry.isWorkDay) { mutableStateOf(selectedEntry.isWorkDay) }

        Dialog(onDismissRequest = { showEventDialog = false }) {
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
                        Text(shortDateLabel, color = RicetteTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        IconButton(onClick = { showEventDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = RicetteTextSecondary)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isWork) RicetteGreenTint else RicetteSurfaceHighlight)
                                .border(1.dp, if (isWork) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(12.dp))
                                .clickable { isWork = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Lavoro", color = if (isWork) RicetteGreenPrimary else RicetteTextSecondary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (!isWork) restAccent.copy(alpha = 0.25f) else RicetteSurfaceHighlight)
                                .border(1.dp, if (!isWork) restAccent else RicetteCardBorder, RoundedCornerShape(12.dp))
                                .clickable { isWork = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Riposo", color = if (!isWork) RicetteTextPrimary else RicetteTextSecondary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = eventText,
                        onValueChange = { eventText = it },
                        placeholder = { Text("Evento", color = RicetteTextMuted) },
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (selectedEntry.eventTitle.isNotBlank()) {
                            Button(
                                onClick = {
                                    onSetDayEvent(selectedDateIso, "")
                                    if (isWork != selectedEntry.isWorkDay) onToggleWorkDay(selectedDateIso)
                                    showEventDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Rimuovi", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = {
                                if (isWork != selectedEntry.isWorkDay) onToggleWorkDay(selectedDateIso)
                                onSetDayEvent(selectedDateIso, eventText.trim())
                                showEventDialog = false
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
}
