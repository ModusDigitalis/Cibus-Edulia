package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.MenuBook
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.model.KitchenDayOfWeek
import com.example.model.KitchenShift
import com.example.model.Recipe
import com.example.model.RecipeIngredient
import com.example.model.RecipeStep
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.GmailSwipeContainer
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteDarkBg
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicetteOnPrimary
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextMuted
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.theme.RicetteTextSecondary
import java.util.Locale

@Composable
fun RecipeDetailScreen(
    recipe: Recipe,
    onBackClick: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteRecipe: (String) -> Unit,
    onStartTimer: (String, Int) -> Unit,
    onEditRecipe: (Recipe) -> Unit,
    onUpdateRecipe: (Recipe) -> Unit = {},
    onDuplicateRecipe: (String) -> Unit = {},
    onPlanRecipeInLine: (Recipe, Int, KitchenDayOfWeek, KitchenShift, String) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val scrollState = rememberScrollState()
    val checkedIngredients = remember(recipe.id) { mutableStateMapOf<Int, Boolean>() }
    val checkedSteps = remember(recipe.id) { mutableStateMapOf<Int, Boolean>() }

    var pendingDeleteRecipe by remember { mutableStateOf(false) }
    var pendingDeleteIngIdx by remember { mutableStateOf<Int?>(null) }
    var pendingDeleteStepIdx by remember { mutableStateOf<Int?>(null) }
    var editingIngIdx by remember { mutableStateOf<Int?>(null) }
    var editingStepIdx by remember { mutableStateOf<Int?>(null) }

    val ingBounds = remember { mutableStateMapOf<Int, Rect>() }
    var draggedIngIdx by remember { mutableStateOf<Int?>(null) }
    var hoveredIngIdx by remember { mutableStateOf<Int?>(null) }

    val stepBounds = remember { mutableStateMapOf<Int, Rect>() }
    var draggedStepIdx by remember { mutableStateOf<Int?>(null) }
    var hoveredStepIdx by remember { mutableStateOf<Int?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RicetteDarkBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 110.dp)
        ) {
            // Minimal Hero Cover Photo + Back / Edit / Duplicate / Delete
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .background(RicetteSurfaceHighlight)
            ) {
                if (!recipe.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = recipe.imageUrl,
                        contentDescription = recipe.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (recipe.drawableResId != null) {
                    Image(
                        painter = painterResource(id = recipe.drawableResId),
                        contentDescription = recipe.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(RicetteGreenTint, RicetteSurfaceHighlight)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = null,
                            tint = RicetteGreenPrimary.copy(alpha = 0.65f),
                            modifier = Modifier.size(64.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.5f),
                                    Color.Transparent,
                                    RicetteDarkBg.copy(alpha = 0.88f),
                                    RicetteDarkBg
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DetailCircleAction(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Indietro",
                        tint = Color.White,
                        onClick = onBackClick,
                        testTag = "detail_back_button"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DetailCircleAction(
                            icon = Icons.Default.Edit,
                            contentDescription = "Modifica",
                            tint = RicetteGreenPrimary,
                            onClick = { onEditRecipe(recipe) },
                            testTag = "detail_edit_button"
                        )
                        DetailCircleAction(
                            icon = Icons.Default.ContentCopy,
                            contentDescription = "Duplica",
                            tint = Color.White,
                            onClick = { onDuplicateRecipe(recipe.id) },
                            testTag = "detail_duplicate_button"
                        )
                        DetailCircleAction(
                            icon = Icons.Default.Delete,
                            contentDescription = "Elimina",
                            tint = Color(0xFFEF4444),
                            onClick = { pendingDeleteRecipe = true },
                            testTag = "detail_delete_button"
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(RicetteGreenTint)
                        .border(0.5.dp, RicetteGreenPrimary.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = recipe.effectiveCategoryName.uppercase(),
                        fontFamily = PlusJakartaSans,
                        color = RicetteGreenPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = recipe.title,
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Ingredients section
                Text(
                    text = "Ingredienti",
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (recipe.ingredients.isEmpty()) {
                    Text("Nessun ingrediente", color = RicetteTextMuted, fontSize = 13.5.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recipe.ingredients.forEachIndexed { idx, ing ->
                            val isChecked = checkedIngredients[idx] == true
                            var rowOrigin by remember(idx, ing.name) { mutableStateOf(Offset.Zero) }
                            var pt by remember(idx, ing.name) { mutableStateOf(Offset.Zero) }
                            val isDragged = draggedIngIdx == idx
                            val isTarget = hoveredIngIdx == idx && draggedIngIdx != null && draggedIngIdx != idx

                            GmailSwipeContainer(
                                itemKey = "ing_${recipe.id}_$idx",
                                cornerRadius = 14.dp,
                                onSwipeEdit = { editingIngIdx = idx },
                                onSwipeDeleteRequest = { pendingDeleteIngIdx = idx },
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    rowOrigin = coords.positionInRoot()
                                    ingBounds[idx] = coords.boundsInRoot()
                                }
                            ) { swipeMod ->
                                Row(
                                    modifier = swipeMod
                                        .fillMaxWidth()
                                        .alpha(if (isDragged) 0.35f else if (isChecked) 0.55f else 1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(RicetteCardBg)
                                        .border(
                                            width = if (isTarget) 2.dp else 1.dp,
                                            color = if (isTarget) RicetteGreenPrimary else RicetteCardBorder,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .pointerInput(recipe.id, idx, recipe.ingredients.size) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { start ->
                                                    pt = start
                                                    draggedIngIdx = idx
                                                    hoveredIngIdx = null
                                                },
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    pt += amount
                                                    val rootPt = rowOrigin + pt
                                                    hoveredIngIdx = ingBounds.entries.firstOrNull { (k, r) ->
                                                        k != idx && r.contains(rootPt)
                                                    }?.key
                                                },
                                                onDragEnd = {
                                                    val target = hoveredIngIdx
                                                    if (target != null && target != idx) {
                                                        val list = recipe.ingredients.toMutableList()
                                                        val item = list.removeAt(idx)
                                                        list.add(target.coerceIn(0, list.size), item)
                                                        onUpdateRecipe(recipe.copy(ingredients = list))
                                                    }
                                                    draggedIngIdx = null
                                                    hoveredIngIdx = null
                                                },
                                                onDragCancel = {
                                                    draggedIngIdx = null
                                                    hoveredIngIdx = null
                                                }
                                            )
                                        }
                                        .clickable { checkedIngredients[idx] = !isChecked }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(if (isChecked) RicetteGreenPrimary else Color.Transparent)
                                                .border(2.dp, if (isChecked) RicetteGreenPrimary else RicetteTextMuted, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isChecked) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = RicetteOnPrimary, modifier = Modifier.size(13.dp))
                                            }
                                        }
                                    }
                                    Text(
                                        text = ing.name,
                                        color = if (isChecked) RicetteTextMuted else RicetteTextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatDetailAmount(ing.amount, ing.unit),
                                        fontFamily = JetBrainsMono,
                                        color = if (isChecked) RicetteTextMuted else RicetteGreenPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(end = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Numbered steps section
                Text(
                    text = "Passaggi",
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (recipe.steps.isEmpty()) {
                    Text("Nessun passaggio", color = RicetteTextMuted, fontSize = 13.5.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        recipe.steps.forEachIndexed { idx, step ->
                            val isChecked = checkedSteps[idx] == true
                            var rowOrigin by remember(idx, step.instruction) { mutableStateOf(Offset.Zero) }
                            var pt by remember(idx, step.instruction) { mutableStateOf(Offset.Zero) }
                            val isDragged = draggedStepIdx == idx
                            val isTarget = hoveredStepIdx == idx && draggedStepIdx != null && draggedStepIdx != idx

                            GmailSwipeContainer(
                                itemKey = "step_${recipe.id}_$idx",
                                cornerRadius = 14.dp,
                                onSwipeEdit = { editingStepIdx = idx },
                                onSwipeDeleteRequest = { pendingDeleteStepIdx = idx },
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    rowOrigin = coords.positionInRoot()
                                    stepBounds[idx] = coords.boundsInRoot()
                                }
                            ) { swipeMod ->
                                Row(
                                    modifier = swipeMod
                                        .fillMaxWidth()
                                        .alpha(if (isDragged) 0.35f else if (isChecked) 0.55f else 1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(RicetteCardBg)
                                        .border(
                                            width = if (isTarget) 2.dp else 1.dp,
                                            color = if (isTarget) RicetteGreenPrimary else RicetteCardBorder,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .pointerInput(recipe.id, idx, recipe.steps.size) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { start ->
                                                    pt = start
                                                    draggedStepIdx = idx
                                                    hoveredStepIdx = null
                                                },
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    pt += amount
                                                    val rootPt = rowOrigin + pt
                                                    hoveredStepIdx = stepBounds.entries.firstOrNull { (k, r) ->
                                                        k != idx && r.contains(rootPt)
                                                    }?.key
                                                },
                                                onDragEnd = {
                                                    val target = hoveredStepIdx
                                                    if (target != null && target != idx) {
                                                        val list = recipe.steps.toMutableList()
                                                        val item = list.removeAt(idx)
                                                        list.add(target.coerceIn(0, list.size), item)
                                                        val renumbered = list.mapIndexed { i, s -> s.copy(stepNumber = i + 1) }
                                                        onUpdateRecipe(recipe.copy(steps = renumbered))
                                                    }
                                                    draggedStepIdx = null
                                                    hoveredStepIdx = null
                                                },
                                                onDragCancel = {
                                                    draggedStepIdx = null
                                                    hoveredStepIdx = null
                                                }
                                            )
                                        }
                                        .clickable { checkedSteps[idx] = !isChecked }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isChecked) RicetteGreenPrimary else RicetteGreenTint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isChecked) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = RicetteOnPrimary, modifier = Modifier.size(15.dp))
                                        } else {
                                            Text(
                                                text = "${idx + 1}",
                                                fontFamily = JetBrainsMono,
                                                color = RicetteGreenPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    Text(
                                        text = step.instruction,
                                        color = if (isChecked) RicetteTextMuted else RicetteTextPrimary,
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingDeleteRecipe) {
        ConfirmDeleteDialog(
            title = "Eliminare?",
            message = "Eliminare \"${recipe.title}\"?",
            onDismiss = { pendingDeleteRecipe = false },
            onConfirm = {
                pendingDeleteRecipe = false
                onDeleteRecipe(recipe.id)
                onBackClick()
            }
        )
    }

    pendingDeleteIngIdx?.let { idx ->
        val ing = recipe.ingredients.getOrNull(idx)
        if (ing != null) {
            ConfirmDeleteDialog(
                title = "Eliminare?",
                message = "Eliminare \"${ing.name}\"?",
                onDismiss = { pendingDeleteIngIdx = null },
                onConfirm = {
                    val updated = recipe.ingredients.toMutableList().apply { removeAt(idx) }
                    onUpdateRecipe(recipe.copy(ingredients = updated))
                    pendingDeleteIngIdx = null
                }
            )
        }
    }

    pendingDeleteStepIdx?.let { idx ->
        val step = recipe.steps.getOrNull(idx)
        if (step != null) {
            ConfirmDeleteDialog(
                title = "Eliminare?",
                message = "Eliminare passaggio ${idx + 1}?",
                onDismiss = { pendingDeleteStepIdx = null },
                onConfirm = {
                    val updated = recipe.steps.toMutableList().apply { removeAt(idx) }
                        .mapIndexed { i, s -> s.copy(stepNumber = i + 1) }
                    onUpdateRecipe(recipe.copy(steps = updated))
                    pendingDeleteStepIdx = null
                }
            )
        }
    }

    editingIngIdx?.let { idx ->
        val ing = recipe.ingredients.getOrNull(idx)
        if (ing != null) {
            var name by remember(idx) { mutableStateOf(ing.name) }
            var amount by remember(idx) { mutableStateOf(formatRawNumber(ing.amount)) }
            var unit by remember(idx) { mutableStateOf(ing.unit) }
            Dialog(onDismissRequest = { editingIngIdx = null }) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, RicetteCardBorder, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Modifica ingrediente", color = RicetteTextPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        OutlinedTextField(value = name, onValueChange = { name = it }, placeholder = { Text("Nome", color = RicetteTextMuted) }, singleLine = true, colors = minimalFieldColors(), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = amount, onValueChange = { amount = it }, placeholder = { Text("Q.tà", color = RicetteTextMuted) }, singleLine = true, colors = minimalFieldColors(), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                            OutlinedTextField(value = unit, onValueChange = { unit = it }, placeholder = { Text("Unità", color = RicetteTextMuted) }, singleLine = true, colors = minimalFieldColors(), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { editingIngIdx = null }, colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Annulla", color = RicetteTextPrimary) }
                            Button(
                                onClick = {
                                    val cleanName = name.trim()
                                    if (cleanName.isNotEmpty()) {
                                        val parsedAmt = amount.replace(",", ".").toDoubleOrNull() ?: ing.amount
                                        val list = recipe.ingredients.toMutableList()
                                        list[idx] = ing.copy(name = cleanName, amount = parsedAmt, unit = unit.trim())
                                        onUpdateRecipe(recipe.copy(ingredients = list))
                                        editingIngIdx = null
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Salva", color = RicetteOnPrimary, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
    }

    editingStepIdx?.let { idx ->
        val step = recipe.steps.getOrNull(idx)
        if (step != null) {
            var text by remember(idx) { mutableStateOf(step.instruction) }
            Dialog(onDismissRequest = { editingStepIdx = null }) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, RicetteCardBorder, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Modifica passaggio ${idx + 1}", color = RicetteTextPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        OutlinedTextField(value = text, onValueChange = { text = it }, minLines = 3, maxLines = 6, colors = minimalFieldColors(), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { editingStepIdx = null }, colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Annulla", color = RicetteTextPrimary) }
                            Button(
                                onClick = {
                                    val clean = text.trim()
                                    if (clean.isNotEmpty()) {
                                        val list = recipe.steps.toMutableList()
                                        list[idx] = step.copy(instruction = clean)
                                        onUpdateRecipe(recipe.copy(steps = list))
                                        editingStepIdx = null
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Salva", color = RicetteOnPrimary, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailCircleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.58f))
                .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun minimalFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = RicetteSurfaceHighlight,
    unfocusedContainerColor = RicetteSurfaceHighlight,
    focusedBorderColor = RicetteGreenPrimary,
    unfocusedBorderColor = RicetteCardBorder,
    focusedTextColor = RicetteTextPrimary,
    unfocusedTextColor = RicetteTextPrimary
)

private fun formatRawNumber(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString()
    else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}

private fun formatDetailAmount(amount: Double, unit: String): String {
    val cleanAmt = if (amount > 0.0) formatRawNumber(amount) else ""
    val cleanUnit = unit.trim()
    return listOf(cleanAmt, cleanUnit).filter { it.isNotEmpty() }.joinToString(" ")
}
