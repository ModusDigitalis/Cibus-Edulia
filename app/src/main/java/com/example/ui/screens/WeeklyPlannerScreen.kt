package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.KitchenDayOfWeek
import com.example.model.KitchenShift
import com.example.model.KitchenStation
import com.example.model.KitchenTask
import com.example.model.Recipe
import com.example.model.TaskPriority
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteAmbientHeaderBrush
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteDarkBg
import com.example.ui.theme.RicetteGreenDark
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicetteOnPrimary
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextMuted
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.theme.RicetteTextSecondary
import java.util.Calendar
import java.util.UUID

private fun getCurrentKitchenDay(): KitchenDayOfWeek {
    return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> KitchenDayOfWeek.LUN
        Calendar.TUESDAY -> KitchenDayOfWeek.MAR
        Calendar.WEDNESDAY -> KitchenDayOfWeek.MER
        Calendar.THURSDAY -> KitchenDayOfWeek.GIO
        Calendar.FRIDAY -> KitchenDayOfWeek.VEN
        Calendar.SATURDAY -> KitchenDayOfWeek.SAB
        Calendar.SUNDAY -> KitchenDayOfWeek.DOM
        else -> KitchenDayOfWeek.LUN
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyPlannerScreen(
    tasks: List<KitchenTask>,
    recipes: List<Recipe>,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddTask: (KitchenTask) -> Unit,
    onAddTaskFromRecipe: (Recipe, Int, KitchenDayOfWeek, KitchenShift, String, TaskPriority) -> Unit,
    onExportPlanTxt: () -> String,
    onUpdateTask: (KitchenTask) -> Unit = {},
    onClearCompletedTasks: (KitchenDayOfWeek) -> Unit = {},
    onOpenRecipe: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedDay by remember { mutableStateOf(getCurrentKitchenDay()) }
    var selectedShift by remember { mutableStateOf(KitchenShift.TUTTI) }

    var showRecipePickerModal by remember { mutableStateOf(false) }
    var showCustomTaskModal by remember { mutableStateOf(false) }
    var showShoppingListModal by remember { mutableStateOf(false) }
    var shoppingWholeWeek by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<KitchenTask?>(null) }

    // Dialog state for recipe task (1:1 with iOS taskFromRecipeModal)
    var selectedRecipeForTask by remember(recipes) { mutableStateOf(recipes.firstOrNull()) }
    var recipePortionsStr by remember { mutableStateOf("20") }
    var recipeTaskDay by remember { mutableStateOf(selectedDay) }
    var recipeTaskShift by remember { mutableStateOf(KitchenShift.MISE_EN_PLACE) }
    var recipeAssignedTo by remember { mutableStateOf("Capo Partita") }

    val dayTasks = tasks.filter { it.dayOfWeek == selectedDay }
    val filteredTasks = if (selectedShift == KitchenShift.TUTTI) {
        dayTasks
    } else {
        dayTasks.filter { it.shift == selectedShift }
    }

    val completedCount = dayTasks.count { it.isCompleted }
    val totalCount = dayTasks.size
    val rawProgress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        label = "plannerProgress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RicetteDarkBg)
    ) {
        // Top ambient glow matching iOS body radial-gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(RicetteAmbientHeaderBrush)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 92.dp)
        ) {
            // 1. TOP HEADER (1:1 with iOS #screenPlanner .top-header)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        Text(
                            text = "To-Do Linea",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Mise en place, produzione ricette e turni di brigata",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // iOS "📤 Esporta .TXT" pill button (.btn .btn-tint)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(RicetteGreenTint)
                                .border(
                                    1.dp,
                                    RicetteGreenPrimary.copy(alpha = 0.45f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    val planTxt = onExportPlanTxt()
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, planTxt)
                                        type = "text/plain"
                                    }
                                    context.startActivity(
                                        Intent.createChooser(sendIntent, "Esporta Piano Settimanale .TXT")
                                    )
                                }
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Esporta .TXT",
                                tint = RicetteGreenPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Esporta .TXT",
                                fontFamily = PlusJakartaSans,
                                color = RicetteGreenPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }

                        // Quick Add button (keeps testTag "add_kitchen_task_button")
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(RicetteGreenPrimary)
                                .clickable {
                                    recipeTaskDay = selectedDay
                                    showRecipePickerModal = true
                                }
                                .testTag("add_kitchen_task_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Nuova Attività",
                                tint = RicetteOnPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }

            // 2. PROGRESS CARD (1:1 with iOS .progress-card)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(RicetteCardBg)
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Completamento ${selectedDay.fullName}",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (completedCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(RicetteSurfaceHighlight)
                                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                                        .clickable { onClearCompletedTasks(selectedDay) }
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "🧹 Pulisci svolti",
                                        fontFamily = PlusJakartaSans,
                                        color = RicetteTextSecondary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "$completedCount / $totalCount svolti",
                                fontFamily = PlusJakartaSans,
                                color = RicetteGreenPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Smooth custom iOS progress bar (.progress-bar-bg & .progress-bar-fill)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(CircleShape)
                            .background(RicetteSurfaceHighlight)
                    ) {
                        if (animatedProgress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(RicetteGreenPrimary)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // 3. WEEKLY DAYS BAR (1:1 with iOS #plannerDaysRow .day-tab)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KitchenDayOfWeek.values().forEach { day ->
                        val isSelected = day == selectedDay
                        val count = tasks.count { it.dayOfWeek == day }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) RicetteGreenTint else RicetteCardBg)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) RicetteGreenPrimary else RicetteCardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedDay = day }
                                .padding(vertical = 10.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = day.shortName,
                                fontFamily = PlusJakartaSans,
                                color = if (isSelected) RicetteGreenPrimary else RicetteTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$count comp.",
                                fontFamily = PlusJakartaSans,
                                color = RicetteTextMuted,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // 4. SHIFT FILTER CHIPS (1:1 with iOS #plannerShiftsRow .cat-chip)
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(KitchenShift.values()) { shift ->
                        val isSel = shift == selectedShift
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSel) RicetteGreenPrimary else RicetteCardBg)
                                .border(
                                    width = 1.dp,
                                    color = if (isSel) RicetteGreenPrimary else RicetteCardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedShift = shift }
                                .padding(horizontal = 15.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = if (shift == KitchenShift.TUTTI) "Tutti i Turni" else shift.displayName,
                                fontFamily = PlusJakartaSans,
                                color = if (isSel) RicetteOnPrimary else RicetteTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            // 5. ACTION BUTTONS ROW: "📖 + Da Ricetta", "➕ + Attività", "🛒 Fabbisogno"
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1.1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(RicetteGreenPrimary)
                            .clickable {
                                recipeTaskDay = selectedDay
                                showRecipePickerModal = true
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = RicetteOnPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "+ Da Ricetta",
                            fontFamily = PlusJakartaSans,
                            color = RicetteOnPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1.1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(RicetteSurfaceHighlight)
                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(14.dp))
                            .clickable { showCustomTaskModal = true }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlaylistAddCheck,
                            contentDescription = null,
                            tint = RicetteTextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "+ Attività",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(0.95f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(RicetteGreenTint)
                            .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .clickable { showShoppingListModal = true }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🛒 Fabbisogno",
                            fontFamily = PlusJakartaSans,
                            color = RicetteGreenPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            // 6. TASKS LIST OR EMPTY STATE (1:1 with iOS #plannerTasksList)
            if (filteredTasks.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(RicetteCardBg)
                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                            .padding(horizontal = 20.dp, vertical = 38.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "📋",
                            fontSize = 32.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Nessun compito per ${selectedDay.fullName}",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pianifica la produzione da una ricetta o aggiungi un compito per la brigata.",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(filteredTasks, key = { it.id }) { task ->
                    val prioColor = Color(task.priority.colorHex)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 5.dp)
                            .alpha(if (task.isCompleted) 0.78f else 1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(RicetteCardBg)
                            .border(
                                width = 1.dp,
                                color = if (task.isCompleted) {
                                    RicetteGreenPrimary.copy(alpha = 0.4f)
                                } else {
                                    RicetteCardBorder
                                },
                                shape = RoundedCornerShape(18.dp)
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Custom iOS .task-check rounded square checkbox
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (task.isCompleted) RicetteGreenPrimary else Color.Transparent
                                )
                                .border(
                                    width = 2.dp,
                                    color = if (task.isCompleted) RicetteGreenPrimary else RicetteTextMuted,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onToggleTask(task.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (task.isCompleted) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Completato",
                                    tint = RicetteOnPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Task Content Column (with FlowRow for badges and single AnnotatedString for metadata so nothing ever clips or squishes)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { taskToEdit = task }
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Station badge (.cat-badge)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(RicetteGreenTint)
                                        .border(
                                            1.dp,
                                            RicetteGreenPrimary.copy(alpha = 0.4f),
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = task.station.displayName.uppercase(),
                                        fontFamily = PlusJakartaSans,
                                        color = RicetteGreenPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }

                                // Priority badge
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(prioColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = task.priority.displayName,
                                        fontFamily = PlusJakartaSans,
                                        color = prioColor,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }

                                if (task.portions > 0) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${task.portions} porz.",
                                            fontFamily = PlusJakartaSans,
                                            color = RicetteTextSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }

                                if (!task.recipeId.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(RicetteSurfaceHighlight)
                                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(6.dp))
                                            .clickable { onOpenRecipe(task.recipeId) }
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "📖 Apri Scheda",
                                            fontFamily = PlusJakartaSans,
                                            color = RicetteGreenPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(
                                text = task.title,
                                fontFamily = PlusJakartaSans,
                                color = if (task.isCompleted) RicetteTextMuted else RicetteTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(3.dp))

                            Text(
                                text = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            color = RicetteGreenPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append(task.shift.displayName)
                                    }
                                    append(" • Resp: ${task.assignedTo} • ${task.estimatedMinutes}m")
                                },
                                fontFamily = PlusJakartaSans,
                                color = RicetteTextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )

                            if (task.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Nota: ${task.notes}",
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteTextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Right Actions: iOS .edit-task-pill + Delete icon
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RicetteGreenTint)
                                    .border(
                                        1.dp,
                                        RicetteGreenPrimary.copy(alpha = 0.4f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { taskToEdit = task }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("edit_task_${task.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Modifica compito",
                                        tint = RicetteGreenPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Modifica",
                                        fontFamily = PlusJakartaSans,
                                        color = RicetteGreenPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onDeleteTask(task.id) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Elimina",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Modal 0: Aggregated Shopping & Mise en Place List (Fabbisogno Linea)
        if (showShoppingListModal) {
            val targetTasks = if (shoppingWholeWeek) tasks else dayTasks
            val aggregated = remember(targetTasks, recipes, shoppingWholeWeek) {
                val map = linkedMapOf<String, Triple<String, Double, String>>()
                targetTasks.filter { !it.isCompleted }.forEach { t ->
                    val r = recipes.find {
                        it.id == t.recipeId ||
                            it.title.equals(t.title, ignoreCase = true) ||
                            (it.title.length >= 4 && t.title.contains(it.title, ignoreCase = true))
                    }
                    if (r != null) {
                        val base = if (r.servings > 0) r.servings else 1
                        val mult = (if (t.portions > 0) t.portions else base).toDouble() / base
                        r.ingredients.forEach { ing ->
                            val key = "${ing.name.trim().lowercase()}|${ing.unit.trim().lowercase()}"
                            val prev = map[key]
                            val scaled = ing.amount * mult
                            if (prev != null) {
                                map[key] = Triple(prev.first, prev.second + scaled, prev.third)
                            } else {
                                map[key] = Triple(ing.name.trim(), scaled, ing.unit.trim())
                            }
                        }
                    }
                }
                map.values.toList()
            }

            Dialog(onDismissRequest = { showShoppingListModal = false }) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(24.dp))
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
                                text = "🛒 Fabbisogno & Spesa Linea",
                                fontFamily = PlusJakartaSans,
                                color = RicetteTextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            IconButton(
                                onClick = { showShoppingListModal = false },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = RicetteTextPrimary)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (!shoppingWholeWeek) RicetteGreenPrimary else RicetteSurfaceHighlight)
                                    .clickable { shoppingWholeWeek = false }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Giorno (${selectedDay.shortName})",
                                    color = if (!shoppingWholeWeek) RicetteOnPrimary else RicetteTextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (shoppingWholeWeek) RicetteGreenPrimary else RicetteSurfaceHighlight)
                                    .clickable { shoppingWholeWeek = true }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Tutta la Settimana",
                                    color = if (shoppingWholeWeek) RicetteOnPrimary else RicetteTextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (aggregated.isEmpty()) {
                            Text(
                                text = "Nessuna ricetta pianificata da produrre per questo intervallo.",
                                color = RicetteTextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            aggregated.forEach { (ingName, totalAmt, unit) ->
                                val fmt = if (totalAmt % 1.0 == 0.0) totalAmt.toInt().toString() else String.format(java.util.Locale.US, "%.1f", totalAmt)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("• $ingName", color = RicetteTextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    Text(
                                        text = "$fmt $unit",
                                        fontFamily = JetBrainsMono,
                                        color = RicetteGreenPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { showShoppingListModal = false },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Chiudi", color = RicetteTextSecondary, fontWeight = FontWeight.Bold)
                            }
                            if (aggregated.isNotEmpty()) {
                                Button(
                                    onClick = {
                                        val txt = buildString {
                                            appendLine("=== FABBISOGNO LINEA (${if (shoppingWholeWeek) "SETTIMANA" else selectedDay.fullName.uppercase()}) ===")
                                            aggregated.forEach { (n, a, u) ->
                                                val f = if (a % 1.0 == 0.0) a.toInt().toString() else String.format(java.util.Locale.US, "%.1f", a)
                                                appendLine("- $n: $f $u")
                                            }
                                        }
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, txt)
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Condividi Fabbisogno Linea"))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.3f)
                                ) {
                                    Text("📤 Condividi Lista", color = RicetteOnPrimary, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Modal 1: Add Task from Recipe (1:1 with iOS #taskFromRecipeModal)
        if (showRecipePickerModal) {
            Dialog(onDismissRequest = { showRecipePickerModal = false }) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "📖 Pianifica Ricetta in Linea",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "SCEGLI RICETTA",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(RicetteSurfaceHighlight)
                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(14.dp))
                                .padding(8.dp)
                        ) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(recipes) { r ->
                                    val isSel = r.id == selectedRecipeForTask?.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSel) RicetteGreenTint else Color.Transparent)
                                            .border(
                                                width = 1.dp,
                                                color = if (isSel) RicetteGreenPrimary else Color.Transparent,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedRecipeForTask = r }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = r.title,
                                            color = if (isSel) RicetteGreenPrimary else RicetteTextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${r.prepTimeMinutes}m",
                                            fontFamily = JetBrainsMono,
                                            color = RicetteTextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PORZIONI DA PRODURRE",
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteTextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = recipePortionsStr,
                                    onValueChange = { recipePortionsStr = it },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = RicetteSurfaceHighlight,
                                        unfocusedContainerColor = RicetteSurfaceHighlight,
                                        focusedBorderColor = RicetteGreenPrimary,
                                        unfocusedBorderColor = RicetteCardBorder,
                                        focusedTextColor = RicetteTextPrimary,
                                        unfocusedTextColor = RicetteTextPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "GIORNO",
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteTextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(top = 6.dp)
                                ) {
                                    items(KitchenDayOfWeek.values()) { d ->
                                        val isSel = d == recipeTaskDay
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSel) RicetteGreenPrimary else RicetteSurfaceHighlight)
                                                .clickable { recipeTaskDay = d }
                                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = d.shortName,
                                                color = if (isSel) RicetteOnPrimary else RicetteTextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "TURNO DI LINEA",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(KitchenShift.values().filter { it != KitchenShift.TUTTI }) { sh ->
                                val isSel = sh == recipeTaskShift
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) RicetteGreenTint else RicetteSurfaceHighlight)
                                        .border(
                                            1.dp,
                                            if (isSel) RicetteGreenPrimary else RicetteCardBorder,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { recipeTaskShift = sh }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = sh.displayName,
                                        color = if (isSel) RicetteGreenPrimary else RicetteTextSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "RESPONSABILE",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = recipeAssignedTo,
                            onValueChange = { recipeAssignedTo = it },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = RicetteSurfaceHighlight,
                                unfocusedContainerColor = RicetteSurfaceHighlight,
                                focusedBorderColor = RicetteGreenPrimary,
                                unfocusedBorderColor = RicetteCardBorder,
                                focusedTextColor = RicetteTextPrimary,
                                unfocusedTextColor = RicetteTextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showRecipePickerModal = false },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Annulla", color = RicetteTextSecondary, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    val r = selectedRecipeForTask ?: recipes.firstOrNull()
                                    if (r != null) {
                                        val portions = recipePortionsStr.toIntOrNull()?.coerceAtLeast(1) ?: 20
                                        onAddTaskFromRecipe(
                                            r,
                                            portions,
                                            recipeTaskDay,
                                            recipeTaskShift,
                                            recipeAssignedTo.ifBlank { "Capo Partita" },
                                            TaskPriority.ALTA
                                        )
                                        selectedDay = recipeTaskDay
                                        showRecipePickerModal = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Text("+ Aggiungi al Piano", color = RicetteOnPrimary, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }

        // Modal 2: Create Custom Task (uses unified TaskEditorDialog like iOS openTaskEditorModal(null))
        if (showCustomTaskModal) {
            EditTaskDialog(
                task = KitchenTask(
                    id = UUID.randomUUID().toString(),
                    title = "",
                    station = KitchenStation.PRIMI,
                    dayOfWeek = selectedDay,
                    shift = selectedShift.takeIf { it != KitchenShift.TUTTI } ?: KitchenShift.MISE_EN_PLACE,
                    estimatedMinutes = 25,
                    assignedTo = "Brigata",
                    priority = TaskPriority.MEDIA,
                    portions = 0,
                    notes = ""
                ),
                dialogTitle = "Nuova Attività di Linea",
                onDismiss = { showCustomTaskModal = false },
                onSave = { newTask ->
                    onAddTask(newTask)
                    selectedDay = newTask.dayOfWeek
                    showCustomTaskModal = false
                }
            )
        }

        // Modal 3: Edit Existing Task Dialog
        taskToEdit?.let { task ->
            EditTaskDialog(
                task = task,
                dialogTitle = "Modifica Compito To-Do",
                onDismiss = { taskToEdit = null },
                onSave = { updated ->
                    onUpdateTask(updated)
                    selectedDay = updated.dayOfWeek
                    taskToEdit = null
                }
            )
        }
    }
}

@Composable
fun EditTaskDialog(
    task: KitchenTask,
    dialogTitle: String = "Modifica Compito To-Do",
    onDismiss: () -> Unit,
    onSave: (KitchenTask) -> Unit
) {
    var title by remember { mutableStateOf(task.title) }
    var selectedStation by remember { mutableStateOf(task.station) }
    var selectedDay by remember { mutableStateOf(task.dayOfWeek) }
    var selectedShift by remember { mutableStateOf(task.shift) }
    var assignedTo by remember { mutableStateOf(task.assignedTo) }
    var estimatedMinutes by remember { mutableStateOf(task.estimatedMinutes.toString()) }
    var priority by remember { mutableStateOf(task.priority) }
    var notes by remember { mutableStateOf(task.notes) }
    var portionsStr by remember { mutableStateOf(task.portions.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, RicetteCardBorder, RoundedCornerShape(24.dp))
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
                        text = dialogTitle,
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Chiudi",
                            tint = RicetteTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("TITOLO / DESCRIZIONE *", color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("es. Preparare 30 porzioni di Risotto...", color = RicetteTextMuted) },
                    singleLine = false,
                    maxLines = 3,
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

                Spacer(modifier = Modifier.height(12.dp))

                Text("PARTITA DI CUCINA", color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(KitchenStation.values()) { st ->
                        val isSel = st == selectedStation
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) RicetteGreenPrimary else RicetteSurfaceHighlight)
                                .clickable { selectedStation = st }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = st.displayName,
                                color = if (isSel) RicetteOnPrimary else RicetteTextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("GIORNO DELLA SETTIMANA", color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(KitchenDayOfWeek.values()) { day ->
                        val isSel = day == selectedDay
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) RicetteGreenPrimary else RicetteSurfaceHighlight)
                                .clickable { selectedDay = day }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = day.shortName,
                                color = if (isSel) RicetteOnPrimary else RicetteTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("TURNO DI LINEA", color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(KitchenShift.values().filter { it != KitchenShift.TUTTI }) { shift ->
                        val isSel = shift == selectedShift
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) RicetteGreenTint else RicetteSurfaceHighlight)
                                .border(
                                    1.dp,
                                    if (isSel) RicetteGreenPrimary else RicetteCardBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedShift = shift }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = shift.displayName,
                                color = if (isSel) RicetteGreenPrimary else RicetteTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1.3f)) {
                        Text("RESPONSABILE", color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = assignedTo,
                            onValueChange = { assignedTo = it },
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
                    }

                    Column(modifier = Modifier.weight(0.8f)) {
                        Text("PORZIONI", color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = portionsStr,
                            onValueChange = { portionsStr = it },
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
                    }

                    Column(modifier = Modifier.weight(0.8f)) {
                        Text("TEMPO (M)", color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = estimatedMinutes,
                            onValueChange = { estimatedMinutes = it },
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
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("PRIORITÀ", color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.values().forEach { prio ->
                        val isSel = prio == priority
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) Color(prio.colorHex).copy(alpha = 0.2f) else RicetteSurfaceHighlight)
                                .border(1.dp, if (isSel) Color(prio.colorHex) else RicetteCardBorder, RoundedCornerShape(10.dp))
                                .clickable { priority = prio }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = prio.displayName,
                                color = if (isSel) Color(prio.colorHex) else RicetteTextMuted,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("NOTE E DETTAGLI", color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = { Text("Note opzionali per la brigata...", color = RicetteTextMuted) },
                    maxLines = 2,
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

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Annulla", color = RicetteTextSecondary, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onSave(
                                    task.copy(
                                        title = title.trim(),
                                        station = selectedStation,
                                        dayOfWeek = selectedDay,
                                        shift = selectedShift,
                                        assignedTo = assignedTo.trim().ifBlank { "Brigata" },
                                        estimatedMinutes = estimatedMinutes.toIntOrNull() ?: 25,
                                        priority = priority,
                                        notes = notes.trim(),
                                        portions = portionsStr.toIntOrNull() ?: task.portions
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("✓ Salva Compito", color = RicetteOnPrimary, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
