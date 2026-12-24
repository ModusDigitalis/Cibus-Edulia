package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.DefaultRecipeCategories
import com.example.model.KitchenStation
import com.example.model.Recipe
import com.example.model.RecipeCategory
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
import java.io.File
import java.util.Locale
import java.util.UUID

@Composable
fun AddEditRecipeScreen(
    onDismiss: () -> Unit,
    onSaveRecipe: (Recipe) -> Unit,
    recipeToEdit: Recipe? = null,
    availableCategories: List<String> = DefaultRecipeCategories.DEFAULT_LIST,
    initialCategoryName: String? = null,
    onAddCustomCategory: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val isEditing = recipeToEdit != null

    val categoryOptions = remember(availableCategories) {
        DefaultRecipeCategories.normalizedList(availableCategories)
    }
    var extraCategories by remember { mutableStateOf<List<String>>(emptyList()) }
    val allCategoryChips = remember(categoryOptions, extraCategories) {
        DefaultRecipeCategories.normalizedList(categoryOptions + extraCategories)
    }

    var title by remember { mutableStateOf(recipeToEdit?.title ?: "") }
    var selectedCategoryName by remember {
        mutableStateOf(
            recipeToEdit?.effectiveCategoryName?.takeIf { it.isNotBlank() }
                ?: initialCategoryName?.takeIf { it.isNotBlank() }
                ?: allCategoryChips.firstOrNull()
                ?: "Primi"
        )
    }
    var showQuickAddCatDialog by remember { mutableStateOf(false) }
    var quickCatInput by remember { mutableStateOf("") }
    var recipeImageUrl by remember { mutableStateOf<String?>(recipeToEdit?.imageUrl) }
    val drawableResId = recipeToEdit?.drawableResId

    val ingredients = remember {
        mutableStateListOf<RecipeIngredient>().apply {
            if (recipeToEdit != null) addAll(recipeToEdit.ingredients)
        }
    }
    val steps = remember {
        mutableStateListOf<RecipeStep>().apply {
            if (recipeToEdit != null) addAll(recipeToEdit.steps)
        }
    }

    var newIngName by remember { mutableStateOf("") }
    var newIngAmount by remember { mutableStateOf("") }
    var newIngUnit by remember { mutableStateOf("g") }
    var editingIngIndex by remember { mutableStateOf<Int?>(null) }

    var newStepText by remember { mutableStateOf("") }
    var editingStepIndex by remember { mutableStateOf<Int?>(null) }

    var pendingDeleteIngIdx by remember { mutableStateOf<Int?>(null) }
    var pendingDeleteStepIdx by remember { mutableStateOf<Int?>(null) }

    val ingBounds = remember { mutableStateMapOf<Int, Rect>() }
    var draggedIngIdx by remember { mutableStateOf<Int?>(null) }
    var hoveredIngIdx by remember { mutableStateOf<Int?>(null) }

    val stepBounds = remember { mutableStateMapOf<Int, Rect>() }
    var draggedStepIdx by remember { mutableStateOf<Int?>(null) }
    var hoveredStepIdx by remember { mutableStateOf<Int?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val dest = File(context.filesDir, "recipe_${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                recipeImageUrl = Uri.fromFile(dest).toString()
            } catch (_: Exception) {
                recipeImageUrl = uri.toString()
            }
        }
    }

    fun resolveEnumCategory(name: String): RecipeCategory = when (name.trim().uppercase()) {
        "ANTIPASTI" -> RecipeCategory.ANTIPASTI
        "PRIMI" -> RecipeCategory.PRIMI
        "SECONDI" -> RecipeCategory.SECONDI
        "CONTORNI" -> RecipeCategory.CONTORNI
        "LIEVITATI" -> RecipeCategory.LIEVITATI
        "BASI", "BASI & FONDI" -> RecipeCategory.BASI
        else -> if (name.contains("dolc", ignoreCase = true)) RecipeCategory.DOLCI else RecipeCategory.PRIMI
    }

    fun submitRecipe() {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val cleanCat = selectedCategoryName.trim().ifBlank { allCategoryChips.firstOrNull() ?: "Primi" }
        val enumCat = resolveEnumCategory(cleanCat)
        val normalizedSteps = steps.mapIndexed { i, s -> s.copy(stepNumber = i + 1) }
        val recipe = if (recipeToEdit != null) {
            recipeToEdit.copy(
                title = cleanTitle,
                category = enumCat,
                customCategory = cleanCat,
                imageUrl = recipeImageUrl,
                ingredients = ingredients.toList(),
                steps = normalizedSteps
            )
        } else {
            Recipe(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                category = enumCat,
                station = KitchenStation.TUTTE,
                prepTimeMinutes = 0,
                servings = 1,
                allergens = emptyList(),
                drawableResId = null,
                imageUrl = recipeImageUrl,
                description = "",
                ingredients = ingredients.toList(),
                steps = normalizedSteps,
                difficulty = "",
                isFavorite = false,
                isStoredOffline = true,
                notes = "",
                miseEnPlace = "",
                customCategory = cleanCat
            )
        }
        onSaveRecipe(recipe)
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RicetteDarkBg)
    ) {
        // Minimal Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("editor_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro", tint = RicetteTextPrimary)
                }
                Text(
                    text = if (isEditing) "Modifica ricetta" else "Nuova ricetta",
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Button(
                onClick = { submitRecipe() },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .padding(end = 8.dp)
                    .heightIn(min = 48.dp)
                    .testTag("save_recipe_button")
            ) {
                Text("Salva", color = RicetteOnPrimary, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp)
                .padding(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cover Photo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicetteCardBg)
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                    .clickable {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .testTag("editor_photo_picker"),
                contentAlignment = Alignment.Center
            ) {
                if (!recipeImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = recipeImageUrl,
                        contentDescription = "Foto ricetta",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (drawableResId != null) {
                    Image(
                        painter = painterResource(id = drawableResId),
                        contentDescription = "Foto ricetta",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(32.dp))
                        Text("Aggiungi foto", color = RicetteTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (!recipeImageUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        IconButton(onClick = { recipeImageUrl = null }) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Rimuovi foto", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Title
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("Titolo", color = RicetteTextMuted) },
                singleLine = true,
                colors = editorFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input")
            )

            // Category chips (customizable macros + inline add chip)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Categoria", color = RicetteTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(allCategoryChips) { catName ->
                        val isSel = catName.equals(selectedCategoryName, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isSel) RicetteGreenPrimary else RicetteSurfaceHighlight)
                                .border(1.dp, if (isSel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(999.dp))
                                .clickable { selectedCategoryName = catName }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = catName,
                                color = if (isSel) RicetteOnPrimary else RicetteTextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .background(RicetteGreenTint)
                                .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                                .clickable {
                                    quickCatInput = ""
                                    showQuickAddCatDialog = true
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("editor_add_category_chip"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Add, contentDescription = "Nuova categoria", tint = RicetteGreenPrimary, modifier = Modifier.size(16.dp))
                                Text("Nuova", color = RicetteGreenPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Ingredients
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ingredienti", color = RicetteTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)

                ingredients.forEachIndexed { idx, ing ->
                    var origin by remember(idx, ing.name) { mutableStateOf(Offset.Zero) }
                    var pt by remember(idx, ing.name) { mutableStateOf(Offset.Zero) }
                    val isDragged = draggedIngIdx == idx
                    val isTarget = hoveredIngIdx == idx && draggedIngIdx != null && draggedIngIdx != idx

                    GmailSwipeContainer(
                        itemKey = "ed_ing_$idx",
                        cornerRadius = 12.dp,
                        onSwipeEdit = {
                            editingIngIndex = idx
                            newIngName = ing.name
                            newIngAmount = if (ing.amount % 1.0 == 0.0) ing.amount.toInt().toString() else ing.amount.toString()
                            newIngUnit = ing.unit
                        },
                        onSwipeDeleteRequest = { pendingDeleteIngIdx = idx },
                        modifier = Modifier.onGloballyPositioned { coords ->
                            origin = coords.positionInRoot()
                            ingBounds[idx] = coords.boundsInRoot()
                        }
                    ) { swipeMod ->
                        Row(
                            modifier = swipeMod
                                .fillMaxWidth()
                                .alpha(if (isDragged) 0.35f else 1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RicetteCardBg)
                                .border(if (isTarget) 2.dp else 1.dp, if (isTarget) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(12.dp))
                                .pointerInput(idx, ingredients.size) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { start -> pt = start; draggedIngIdx = idx; hoveredIngIdx = null },
                                        onDrag = { change, amt ->
                                            change.consume()
                                            pt += amt
                                            val rootPt = origin + pt
                                            hoveredIngIdx = ingBounds.entries.firstOrNull { (k, r) -> k != idx && r.contains(rootPt) }?.key
                                        },
                                        onDragEnd = {
                                            val target = hoveredIngIdx
                                            if (target != null && target != idx) {
                                                val item = ingredients.removeAt(idx)
                                                ingredients.add(target.coerceIn(0, ingredients.size), item)
                                            }
                                            draggedIngIdx = null
                                            hoveredIngIdx = null
                                        },
                                        onDragCancel = { draggedIngIdx = null; hoveredIngIdx = null }
                                    )
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ing.name, color = RicetteTextPrimary, fontSize = 14.5.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formatEditorAmount(ing.amount, ing.unit),
                                fontFamily = JetBrainsMono,
                                color = RicetteGreenPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RicetteCardBg)
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newIngName,
                        onValueChange = { newIngName = it },
                        placeholder = { Text("Ingrediente", color = RicetteTextMuted) },
                        singleLine = true,
                        colors = editorFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newIngAmount,
                            onValueChange = { newIngAmount = it },
                            placeholder = { Text("Q.tà", color = RicetteTextMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = editorFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newIngUnit,
                            onValueChange = { newIngUnit = it },
                            placeholder = { Text("g / ml / pz", color = RicetteTextMuted) },
                            singleLine = true,
                            colors = editorFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val cleanName = newIngName.trim()
                                if (cleanName.isNotEmpty()) {
                                    val amt = newIngAmount.replace(",", ".").toDoubleOrNull() ?: 0.0
                                    val item = RecipeIngredient(name = cleanName, amount = amt, unit = newIngUnit.trim())
                                    val editIdx = editingIngIndex
                                    if (editIdx != null && editIdx in ingredients.indices) {
                                        ingredients[editIdx] = item
                                        editingIngIndex = null
                                    } else {
                                        ingredients.add(item)
                                    }
                                    newIngName = ""
                                    newIngAmount = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 52.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Aggiungi ingrediente", tint = RicetteOnPrimary)
                        }
                    }
                }
            }

            // Steps
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Passaggi", color = RicetteTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)

                steps.forEachIndexed { idx, step ->
                    var origin by remember(idx, step.instruction) { mutableStateOf(Offset.Zero) }
                    var pt by remember(idx, step.instruction) { mutableStateOf(Offset.Zero) }
                    val isDragged = draggedStepIdx == idx
                    val isTarget = hoveredStepIdx == idx && draggedStepIdx != null && draggedStepIdx != idx

                    GmailSwipeContainer(
                        itemKey = "ed_step_$idx",
                        cornerRadius = 12.dp,
                        onSwipeEdit = {
                            editingStepIndex = idx
                            newStepText = step.instruction
                        },
                        onSwipeDeleteRequest = { pendingDeleteStepIdx = idx },
                        modifier = Modifier.onGloballyPositioned { coords ->
                            origin = coords.positionInRoot()
                            stepBounds[idx] = coords.boundsInRoot()
                        }
                    ) { swipeMod ->
                        Row(
                            modifier = swipeMod
                                .fillMaxWidth()
                                .alpha(if (isDragged) 0.35f else 1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RicetteCardBg)
                                .border(if (isTarget) 2.dp else 1.dp, if (isTarget) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(12.dp))
                                .pointerInput(idx, steps.size) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { start -> pt = start; draggedStepIdx = idx; hoveredStepIdx = null },
                                        onDrag = { change, amt ->
                                            change.consume()
                                            pt += amt
                                            val rootPt = origin + pt
                                            hoveredStepIdx = stepBounds.entries.firstOrNull { (k, r) -> k != idx && r.contains(rootPt) }?.key
                                        },
                                        onDragEnd = {
                                            val target = hoveredStepIdx
                                            if (target != null && target != idx) {
                                                val item = steps.removeAt(idx)
                                                steps.add(target.coerceIn(0, steps.size), item)
                                            }
                                            draggedStepIdx = null
                                            hoveredStepIdx = null
                                        },
                                        onDragCancel = { draggedStepIdx = null; hoveredStepIdx = null }
                                    )
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(RicetteGreenTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${idx + 1}", fontFamily = JetBrainsMono, color = RicetteGreenPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(step.instruction, color = RicetteTextPrimary, fontSize = 14.5.sp, modifier = Modifier.weight(1f))
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RicetteCardBg)
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newStepText,
                        onValueChange = { newStepText = it },
                        placeholder = { Text("Scrivi passaggio...", color = RicetteTextMuted) },
                        minLines = 2,
                        maxLines = 5,
                        colors = editorFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val clean = newStepText.trim()
                            if (clean.isNotEmpty()) {
                                val editIdx = editingStepIndex
                                if (editIdx != null && editIdx in steps.indices) {
                                    steps[editIdx] = steps[editIdx].copy(instruction = clean)
                                    editingStepIndex = null
                                } else {
                                    steps.add(RecipeStep(stepNumber = steps.size + 1, instruction = clean))
                                }
                                newStepText = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = RicetteOnPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (editingStepIndex != null) "Aggiorna passaggio" else "Aggiungi passaggio", color = RicetteOnPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    pendingDeleteIngIdx?.let { idx ->
        val ing = ingredients.getOrNull(idx)
        if (ing != null) {
            ConfirmDeleteDialog(
                title = "Eliminare?",
                message = "Eliminare \"${ing.name}\"?",
                onDismiss = { pendingDeleteIngIdx = null },
                onConfirm = {
                    ingredients.removeAt(idx)
                    if (editingIngIndex == idx) editingIngIndex = null
                    pendingDeleteIngIdx = null
                }
            )
        }
    }

    pendingDeleteStepIdx?.let { idx ->
        if (idx in steps.indices) {
            ConfirmDeleteDialog(
                title = "Eliminare?",
                message = "Eliminare passaggio ${idx + 1}?",
                onDismiss = { pendingDeleteStepIdx = null },
                onConfirm = {
                    steps.removeAt(idx)
                    if (editingStepIndex == idx) editingStepIndex = null
                    pendingDeleteStepIdx = null
                }
            )
        }
    }

    if (showQuickAddCatDialog) {
        AlertDialog(
            onDismissRequest = { showQuickAddCatDialog = false },
            containerColor = RicetteCardBg,
            title = { Text("Nuova categoria", color = RicetteTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = quickCatInput,
                    onValueChange = { quickCatInput = it },
                    placeholder = { Text("es. Dolci al cucchiaio", color = RicetteTextMuted) },
                    singleLine = true,
                    colors = editorFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = quickCatInput.trim()
                        if (clean.isNotEmpty()) {
                            onAddCustomCategory(clean)
                            extraCategories = extraCategories + clean
                            selectedCategoryName = clean
                        }
                        showQuickAddCatDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary)
                ) {
                    Text("Aggiungi", color = RicetteOnPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickAddCatDialog = false }) {
                    Text("Annulla", color = RicetteTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun editorFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = RicetteSurfaceHighlight,
    unfocusedContainerColor = RicetteSurfaceHighlight,
    focusedBorderColor = RicetteGreenPrimary,
    unfocusedBorderColor = RicetteCardBorder,
    focusedTextColor = RicetteTextPrimary,
    unfocusedTextColor = RicetteTextPrimary
)

private fun formatEditorAmount(amount: Double, unit: String): String {
    val cleanAmt = if (amount <= 0.0) "" else if (amount % 1.0 == 0.0) amount.toInt().toString() else String.format(Locale.US, "%.2f", amount).trimEnd('0').trimEnd('.')
    return listOf(cleanAmt, unit.trim()).filter { it.isNotEmpty() }.joinToString(" ")
}
