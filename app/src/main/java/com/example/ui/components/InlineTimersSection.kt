package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Timer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.NamedKitchenTimer
import com.example.model.TimerPreset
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
import java.util.Locale

private fun formatTimerClock(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

@Composable
fun InlineTimersSection(
    timers: List<NamedKitchenTimer>,
    presets: List<TimerPreset>,
    onAddTimer: (label: String, minutes: Int) -> Unit,
    onToggleTimer: (id: String) -> Unit,
    onRenameTimer: (id: String, newLabel: String) -> Unit,
    onAdjustTimerSeconds: (id: String, deltaSeconds: Int) -> Unit,
    onResetTimer: (id: String) -> Unit,
    onDeleteTimer: (id: String) -> Unit,
    onAddPreset: (label: String, minutes: Int) -> Unit,
    onUpdatePreset: (TimerPreset) -> Unit,
    onDeletePreset: (id: String) -> Unit,
    onResetPresets: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showNewTimerDialog by remember { mutableStateOf(false) }
    var showEditPresetsDialog by remember { mutableStateOf(false) }
    var timerToRename by remember { mutableStateOf<NamedKitchenTimer?>(null) }

    val amberColor = Color(0xFFF59E0B)
    val dangerColor = Color(0xFFEF4444)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(RicetteCardBg)
            .border(1.dp, RicetteCardBorder, RoundedCornerShape(20.dp))
            .padding(vertical = 12.dp)
    ) {
        // Section header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Timer,
                    contentDescription = "Timer cucina",
                    tint = RicetteGreenPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Timer Rapidi",
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (timers.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(RicetteGreenTint)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${timers.size}",
                            fontFamily = JetBrainsMono,
                            color = RicetteGreenPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { showEditPresetsDialog = true },
                    modifier = Modifier.testTag("edit_timer_presets_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Personalizza minutaggi rapidi",
                        tint = RicetteTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(RicetteGreenTint)
                        .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable { showNewTimerDialog = true }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("add_named_timer_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Nuovo timer con nome",
                        tint = RicetteGreenPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Timer",
                        fontFamily = PlusJakartaSans,
                        color = RicetteGreenPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Customizable quick-minute preset buttons
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(presets, key = { it.id }) { preset ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(RicetteSurfaceHighlight)
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(12.dp))
                        .clickable { onAddTimer(preset.label.ifBlank { "${preset.minutes}m" }, preset.minutes) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("timer_preset_${preset.minutes}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = preset.label,
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!preset.label.contains("${preset.minutes}")) {
                            Text(
                                text = "${preset.minutes}m",
                                fontFamily = JetBrainsMono,
                                color = RicetteGreenPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // Active / paused / finished named timers
        if (timers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                timers.forEach { timer ->
                    val progress = if (timer.totalSeconds > 0) {
                        (timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val accent = when {
                        timer.isFinished -> dangerColor
                        timer.isRunning && timer.remainingSeconds <= 30 -> amberColor
                        timer.isRunning -> RicetteGreenPrimary
                        else -> RicetteTextSecondary
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (timer.isFinished) dangerColor.copy(alpha = 0.14f) else RicetteSurfaceHighlight
                            )
                            .border(
                                width = 1.dp,
                                color = if (timer.isFinished || timer.isRunning) accent.copy(alpha = 0.6f) else RicetteCardBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clickable { timerToRename = timer },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = timer.label,
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteTextPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Rinomina timer",
                                    tint = RicetteTextMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                            }

                            Text(
                                text = if (timer.isFinished) "FINE!" else formatTimerClock(timer.remainingSeconds),
                                fontFamily = JetBrainsMono,
                                color = accent,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(RicetteCardBg)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (timer.isFinished) 1f else progress)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(RicetteCardBg)
                                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                                        .clickable { onAdjustTimerSeconds(timer.id, -60) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("-1m", fontFamily = JetBrainsMono, color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(RicetteCardBg)
                                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                                        .clickable { onAdjustTimerSeconds(timer.id, 60) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("+1m", fontFamily = JetBrainsMono, color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onToggleTimer(timer.id) }) {
                                    Icon(
                                        imageVector = if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (timer.isRunning) "Pausa" else "Avvia",
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(onClick = { onResetTimer(timer.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Azzera timer",
                                        tint = RicetteTextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onDeleteTimer(timer.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Elimina timer",
                                        tint = dangerColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Tocca un minutaggio rapido o + Timer per avviare un timer con nome.",
                fontFamily = PlusJakartaSans,
                color = RicetteTextMuted,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
            )
        }
    }

    // Dialog: Create new named timer
    if (showNewTimerDialog) {
        var label by remember { mutableStateOf("") }
        var minutesStr by remember { mutableStateOf("10") }
        Dialog(onDismissRequest = { showNewTimerDialog = false }) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Nuovo Timer",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        IconButton(onClick = { showNewTimerDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = RicetteTextMuted)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Nome (es. Forno, Pasta, Lievitazione)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RicetteSurfaceHighlight,
                            unfocusedContainerColor = RicetteSurfaceHighlight,
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_timer_label_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = minutesStr,
                        onValueChange = { minutesStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Minuti") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RicetteSurfaceHighlight,
                            unfocusedContainerColor = RicetteSurfaceHighlight,
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_timer_minutes_input")
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { showNewTimerDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Annulla", color = RicetteTextSecondary, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val mins = minutesStr.toIntOrNull()?.coerceAtLeast(1) ?: 10
                                onAddTimer(label.ifBlank { "Timer ${mins}m" }, mins)
                                showNewTimerDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("confirm_add_timer_button")
                        ) {
                            Text("Avvia", color = RicetteOnPrimary, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }

    // Dialog: Rename existing timer
    timerToRename?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.label) }
        Dialog(onDismissRequest = { timerToRename = null }) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Rinomina Timer",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RicetteSurfaceHighlight,
                            unfocusedContainerColor = RicetteSurfaceHighlight,
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { timerToRename = null },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Annulla", color = RicetteTextSecondary, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                if (newName.isNotBlank()) onRenameTimer(target.id, newName.trim())
                                timerToRename = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text("Salva", color = RicetteOnPrimary, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }

    // Dialog: Customize quick-minute presets
    if (showEditPresetsDialog) {
        var newLabel by remember { mutableStateOf("") }
        var newMins by remember { mutableStateOf("") }
        var editingPreset by remember { mutableStateOf<TimerPreset?>(null) }

        Dialog(onDismissRequest = { showEditPresetsDialog = false }) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tasti Veloci Minutaggio",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        IconButton(onClick = { showEditPresetsDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = RicetteTextMuted)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    presets.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RicetteSurfaceHighlight)
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.label,
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${preset.minutes} min",
                                    fontFamily = JetBrainsMono,
                                    color = RicetteGreenPrimary,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingPreset = preset
                                    newLabel = preset.label
                                    newMins = preset.minutes.toString()
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Modifica tasto", tint = RicetteTextSecondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeletePreset(preset.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Elimina tasto", tint = dangerColor, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (editingPreset != null) "MODIFICA TASTO" else "AGGIUNGI TASTO VELOCE",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = newLabel,
                            onValueChange = { newLabel = it },
                            placeholder = { Text("Nome (es. Pasta)", color = RicetteTextMuted, fontSize = 12.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = RicetteSurfaceHighlight,
                                unfocusedContainerColor = RicetteSurfaceHighlight,
                                focusedBorderColor = RicetteGreenPrimary,
                                unfocusedBorderColor = RicetteCardBorder,
                                focusedTextColor = RicetteTextPrimary,
                                unfocusedTextColor = RicetteTextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = newMins,
                            onValueChange = { newMins = it.filter { ch -> ch.isDigit() } },
                            placeholder = { Text("Min", color = RicetteTextMuted, fontSize = 12.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = RicetteSurfaceHighlight,
                                unfocusedContainerColor = RicetteSurfaceHighlight,
                                focusedBorderColor = RicetteGreenPrimary,
                                unfocusedBorderColor = RicetteCardBorder,
                                focusedTextColor = RicetteTextPrimary,
                                unfocusedTextColor = RicetteTextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onResetPresets()
                                editingPreset = null
                                newLabel = ""
                                newMins = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Predefiniti", color = RicetteTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val m = newMins.toIntOrNull() ?: return@Button
                                if (m > 0) {
                                    val target = editingPreset
                                    if (target != null) {
                                        onUpdatePreset(target.copy(label = newLabel.ifBlank { "${m}m" }, minutes = m))
                                        editingPreset = null
                                    } else {
                                        onAddPreset(newLabel.ifBlank { "${m}m" }, m)
                                    }
                                    newLabel = ""
                                    newMins = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text(if (editingPreset != null) "Aggiorna" else "Aggiungi", color = RicetteOnPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
