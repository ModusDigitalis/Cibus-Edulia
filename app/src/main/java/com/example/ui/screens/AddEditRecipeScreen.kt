package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Image
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.Crop
import com.example.ai.RecipeAIEngine
import com.example.ui.components.CoverPhotoCropDialog
import com.example.ui.components.PhotoCropOcrStudioDialog
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.GmailSwipeContainer
import androidx.compose.foundation.horizontalScroll
import com.example.model.Allergen
import com.example.model.KitchenStation
import com.example.model.Recipe
import com.example.model.RecipeCategory
import com.example.model.RecipeIngredient
import com.example.model.RecipeStep
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteDarkBg
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextMuted
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.theme.RicetteTextSecondary
import java.util.UUID

@Composable
fun AddEditRecipeScreen(
    onDismiss: () -> Unit,
    onSaveRecipe: (Recipe) -> Unit,
    recipeToEdit: Recipe? = null,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }

    val isEditing = recipeToEdit != null
    var title by remember { mutableStateOf(recipeToEdit?.title ?: "") }
    var description by remember { mutableStateOf(recipeToEdit?.description ?: "") }
    var selectedCategory by remember { mutableStateOf(recipeToEdit?.category ?: RecipeCategory.PRIMI) }
    var selectedStation by remember { mutableStateOf(recipeToEdit?.station ?: KitchenStation.PRIMI) }
    var prepTimeMinutes by remember { mutableIntStateOf(recipeToEdit?.prepTimeMinutes ?: 20) }
    var servings by remember { mutableIntStateOf(recipeToEdit?.servings ?: 4) }
    var notes by remember { mutableStateOf(recipeToEdit?.notes ?: "") }
    var miseEnPlace by remember { mutableStateOf(recipeToEdit?.miseEnPlace ?: "") }
    var recipeImageUrl by remember { mutableStateOf<String?>(recipeToEdit?.imageUrl) }
    var currentDrawableResId by remember { mutableStateOf<Int?>(recipeToEdit?.drawableResId) }
    val selectedAllergens = remember {
        mutableStateListOf<Allergen>().apply {
            if (recipeToEdit != null) addAll(recipeToEdit.allergens)
        }
    }

    // Dynamic ingredients (clean start for new recipes)
    val ingredients = remember {
        mutableStateListOf<RecipeIngredient>().apply {
            if (recipeToEdit != null && recipeToEdit.ingredients.isNotEmpty()) {
                addAll(recipeToEdit.ingredients)
            }
        }
    }

    var newIngName by remember { mutableStateOf("") }
    var newIngAmount by remember { mutableStateOf("") }
    var newIngUnit by remember { mutableStateOf("g") }

    // Dynamic steps (clean start for new recipes)
    val steps = remember {
        mutableStateListOf<RecipeStep>().apply {
            if (recipeToEdit != null && recipeToEdit.steps.isNotEmpty()) {
                addAll(recipeToEdit.steps)
            }
        }
    }

    var newStepInstruction by remember { mutableStateOf("") }
    var newStepTimer by remember { mutableStateOf("") }
    var showAdvancedDetails by remember {
        mutableStateOf(
            recipeToEdit != null && (
                recipeToEdit.description.isNotBlank() ||
                recipeToEdit.miseEnPlace.isNotBlank() ||
                recipeToEdit.notes.isNotBlank() ||
                recipeToEdit.allergens.isNotEmpty()
            )
        )
    }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showAiDialog by remember { mutableStateOf(false) }
    var isEnhancing by remember { mutableStateOf(false) }
    var aiDraftText by remember { mutableStateOf("") }
    var lastEnhancementNotice by remember { mutableStateOf<String?>(null) }

    // Studio & Cover Crop States
    var studioCropPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var coverCropPhotoUri by remember { mutableStateOf<Uri?>(null) }

    var editingStepIndex by remember { mutableStateOf<Int?>(null) }
    var stepEditInstruction by remember { mutableStateOf("") }
    var stepEditTimer by remember { mutableStateOf("") }

    var editingIngredientIndex by remember { mutableStateOf<Int?>(null) }
    var ingEditName by remember { mutableStateOf("") }
    var ingEditAmount by remember { mutableStateOf("") }
    var ingEditUnit by remember { mutableStateOf("") }
    var ingEditNote by remember { mutableStateOf("") }

    var pendingDeleteIngIndex by remember { mutableStateOf<Int?>(null) }
    var pendingDeleteStepIndex by remember { mutableStateOf<Int?>(null) }
    val ingRowBounds = remember { androidx.compose.runtime.mutableStateMapOf<Int, Rect>() }
    var draggedIngIndex by remember { mutableStateOf<Int?>(null) }
    var hoveredIngIndex by remember { mutableStateOf<Int?>(null) }
    val stepRowBounds = remember { androidx.compose.runtime.mutableStateMapOf<Int, Rect>() }
    var draggedStepIndex by remember { mutableStateOf<Int?>(null) }
    var hoveredStepIndex by remember { mutableStateOf<Int?>(null) }

    var showFullTextModal by remember { mutableStateOf(false) }
    var fullTextRecipeContent by remember { mutableStateOf("") }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                aiDraftText = spoken
                showAiDialog = true
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                coroutineScope.launch( kotlinx.coroutines.Dispatchers.IO ) {
                    val privateUri = RecipeAIEngine.saveUriToPrivateStorage(context, uri) ?: uri.toString()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        recipeImageUrl = privateUri
                        currentDrawableResId = null
                        Toast.makeText(context, "Foto salvata nella cartella privata dell'app", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    )

    val photoCoverCropLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                coverCropPhotoUri = uri
            }
        }
    )

    val photoAiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                studioCropPhotoUri = uri
            }
        }
    )

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RicetteDarkBg)
            .padding(bottom = 24.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(RicetteCardBg)
                        .border(1.dp, RicetteCardBorder, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Chiudi",
                        tint = RicetteTextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = if (isEditing) "Modifica Ricetta" else "Nuova Ricetta",
                    color = RicetteTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val recipe = if (recipeToEdit != null) {
                            recipeToEdit.copy(
                                title = title.trim(),
                                category = selectedCategory,
                                station = selectedStation,
                                prepTimeMinutes = prepTimeMinutes,
                                servings = servings,
                                description = description.ifBlank { recipeToEdit.description },
                                miseEnPlace = miseEnPlace,
                                drawableResId = if (recipeImageUrl != null) null else currentDrawableResId,
                                imageUrl = recipeImageUrl,
                                ingredients = ingredients.toList(),
                                steps = steps.toList(),
                                allergens = selectedAllergens.toList(),
                                notes = notes
                            )
                        } else {
                            Recipe(
                                id = UUID.randomUUID().toString(),
                                title = title.trim(),
                                category = selectedCategory,
                                station = selectedStation,
                                prepTimeMinutes = prepTimeMinutes,
                                servings = servings,
                                description = description.trim(),
                                miseEnPlace = miseEnPlace,
                                drawableResId = null,
                                imageUrl = recipeImageUrl,
                                ingredients = ingredients.toList(),
                                steps = steps.toList(),
                                allergens = selectedAllergens.toList(),
                                notes = notes,
                                createdAt = System.currentTimeMillis()
                            )
                        }
                        onSaveRecipe(recipe)
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RicetteGreenPrimary,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("save_recipe_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Salva", fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
        ) {
            // Minimal Scan & AI Quick Bar (symbol / AI buttons + dynamic section title on top)
            var activeQuickToolTitle by remember { mutableStateOf("Scansione & Strumenti AI") }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lastEnhancementNotice ?: activeQuickToolTitle,
                            color = RicetteGreenPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = "AI • OCR",
                            color = RicetteTextMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Voice Dictation (Symbol only)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(RicetteGreenPrimary)
                                .clickable {
                                    activeQuickToolTitle = "🎙️ Dettatura Vocale Ricetta"
                                    try {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "it-IT")
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Detta la ricetta...")
                                        }
                                        speechLauncher.launch(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Dettatura vocale non disponibile: usa AI", Toast.LENGTH_SHORT).show()
                                        showAiDialog = true
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Voce", tint = Color.Black, modifier = Modifier.size(17.dp))
                        }

                        // 2. AI Text Structuring (Symbol + AI)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(RicetteGreenTint)
                                .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                                .clickable {
                                    activeQuickToolTitle = "✨ Struttura Testo con AI"
                                    showAiDialog = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = RicetteGreenPrimary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("AI", color = RicetteGreenPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                            }
                        }

                        // 3. Handwritten / Photo OCR Studio (Symbol + AI)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(RicetteGreenTint)
                                .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                                .clickable {
                                    activeQuickToolTitle = "📷 Scansione Foto & Manoscritto AI"
                                    photoAiLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = "Foto OCR AI", tint = RicetteGreenPrimary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("AI", color = RicetteGreenPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                            }
                        }

                        // 4. Cover Photo Pick & Crop (Symbol only)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(RicetteSurfaceHighlight)
                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(9.dp))
                                .clickable {
                                    activeQuickToolTitle = "✂️ Ritaglia Foto Copertina"
                                    photoCoverCropLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                                .testTag("pick_and_crop_cover_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Crop, contentDescription = "Copertina", tint = RicetteTextPrimary, modifier = Modifier.size(16.dp))
                        }
                    }

                    // Compact inline cover preview when a photo is present (Symbol-only buttons)
                    if (recipeImageUrl != null || currentDrawableResId != null) {
                        Spacer(modifier = Modifier.height(7.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(RicetteDarkBg)
                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(10.dp))
                                .padding(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AsyncImage(
                                model = recipeImageUrl ?: currentDrawableResId,
                                contentDescription = "Foto del piatto",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 56.dp, height = 38.dp)
                                    .clip(RoundedCornerShape(7.dp))
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(RicetteGreenPrimary)
                                    .clickable {
                                        activeQuickToolTitle = "✂️ Ritaglia Foto Copertina"
                                        if (recipeImageUrl != null) {
                                            coverCropPhotoUri = Uri.parse(recipeImageUrl)
                                        } else {
                                            photoCoverCropLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        }
                                    }
                                    .testTag("crop_cover_photo_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Crop, contentDescription = "Ritaglia", tint = Color.Black, modifier = Modifier.size(15.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(RicetteSurfaceHighlight)
                                    .clickable {
                                        activeQuickToolTitle = "📷 Cambia Foto Copertina"
                                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = "Cambia", tint = RicetteGreenPrimary, modifier = Modifier.size(15.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(RicetteSurfaceHighlight)
                                    .clickable {
                                        activeQuickToolTitle = "🗑️ Copertina Rimossa"
                                        recipeImageUrl = null
                                        currentDrawableResId = null
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Rimuovi", tint = Color(0xFFEF4444), modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }

            // Title input
            Text("Nome della ricetta *", color = RicetteTextSecondary, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("es. Focaccia Barese Croccante", color = RicetteTextMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = RicetteCardBg,
                    unfocusedContainerColor = RicetteCardBg,
                    focusedBorderColor = RicetteGreenPrimary,
                    unfocusedBorderColor = RicetteCardBorder,
                    focusedTextColor = RicetteTextPrimary,
                    unfocusedTextColor = RicetteTextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_recipe_title_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Category Selector
            Text("Categoria", color = RicetteTextSecondary, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecipeCategory.values().filter {
                    it != RecipeCategory.TUTTE
                }.forEach { cat ->
                    val isSel = cat == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) RicetteGreenTint else RicetteCardBg)
                            .border(1.dp, if (isSel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat.displayName,
                            color = if (isSel) RicetteGreenPrimary else RicetteTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Meta Row (Tempo, Porzioni)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tempo (min)", color = RicetteTextSecondary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = prepTimeMinutes.toString(),
                        onValueChange = { prepTimeMinutes = it.toIntOrNull() ?: 0 },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RicetteCardBg,
                            unfocusedContainerColor = RicetteCardBg,
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text("Porzioni", color = RicetteTextSecondary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = servings.toString(),
                        onValueChange = { servings = it.toIntOrNull() ?: 1 },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RicetteCardBg,
                            unfocusedContainerColor = RicetteCardBg,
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

            Spacer(modifier = Modifier.height(20.dp))

            // Ingredients Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ingredienti", color = RicetteTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "(${ingredients.size})",
                        color = RicetteTextMuted,
                        fontSize = 13.sp
                    )
                }
                if (ingredients.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(RicetteSurfaceHighlight)
                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    val scaled = ingredients.map { it.copy(amount = ((it.amount * 0.5) * 10.0).toInt() / 10.0) }
                                    ingredients.clear()
                                    ingredients.addAll(scaled)
                                    servings = (servings / 2).coerceAtLeast(1)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("÷2 Dosi", color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(RicetteGreenTint)
                                .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable {
                                    val scaled = ingredients.map { it.copy(amount = ((it.amount * 2.0) * 10.0).toInt() / 10.0) }
                                    ingredients.clear()
                                    ingredients.addAll(scaled)
                                    servings = (servings * 2).coerceAtLeast(1)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("×2 Dosi", color = RicetteGreenPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            ingredients.forEachIndexed { index, ing ->
                var rowOrigin by remember(index, ing.name) { mutableStateOf(Offset.Zero) }
                var ptr by remember(index, ing.name) { mutableStateOf(Offset.Zero) }
                val isDragging = draggedIngIndex == index
                val isDropTarget = hoveredIngIndex == index && draggedIngIndex != null && draggedIngIndex != index

                GmailSwipeContainer(
                    itemKey = "edit_ing_${index}_${ing.name}",
                    cornerRadius = 12.dp,
                    onSwipeEdit = {
                        editingIngredientIndex = index
                        ingEditName = ing.name
                        ingEditAmount = if (ing.amount % 1.0 == 0.0) ing.amount.toInt().toString() else ing.amount.toString()
                        ingEditUnit = ing.unit
                        ingEditNote = ing.note ?: ""
                    },
                    onSwipeDeleteRequest = { pendingDeleteIngIndex = index },
                    modifier = Modifier
                        .padding(vertical = 3.dp)
                        .onGloballyPositioned { coords ->
                            rowOrigin = coords.positionInRoot()
                            ingRowBounds[index] = coords.boundsInRoot()
                        }
                ) { swipeMod ->
                    Row(
                        modifier = swipeMod
                            .fillMaxWidth()
                            .alpha(if (isDragging) 0.4f else 1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RicetteCardBg)
                            .border(
                                width = if (isDropTarget) 2.dp else 1.dp,
                                color = if (isDropTarget) RicetteGreenPrimary else RicetteCardBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .pointerInput(index, ingredients.size) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { start ->
                                        ptr = start
                                        draggedIngIndex = index
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        ptr += amount
                                        val rootPt = rowOrigin + ptr
                                        hoveredIngIndex = ingRowBounds.entries.firstOrNull { (i, r) ->
                                            i != index && r.contains(rootPt)
                                        }?.key
                                    },
                                    onDragEnd = {
                                        val from = draggedIngIndex
                                        val to = hoveredIngIndex
                                        if (from != null && to != null && from != to && from in ingredients.indices && to in ingredients.indices) {
                                            val item = ingredients.removeAt(from)
                                            ingredients.add(to, item)
                                        }
                                        draggedIngIndex = null
                                        hoveredIngIndex = null
                                    },
                                    onDragCancel = {
                                        draggedIngIndex = null
                                        hoveredIngIndex = null
                                    }
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ing.name, color = RicetteTextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${if (ing.amount % 1.0 == 0.0) ing.amount.toInt() else ing.amount} ${ing.unit}", color = RicetteGreenPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Add Ingredient inline row
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newIngName,
                    onValueChange = { newIngName = it },
                    placeholder = { Text("Ingrediente", color = RicetteTextMuted, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RicetteCardBg,
                        unfocusedContainerColor = RicetteCardBg,
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.5f)
                )

                OutlinedTextField(
                    value = newIngAmount,
                    onValueChange = { newIngAmount = it },
                    placeholder = { Text("Q.tà", color = RicetteTextMuted, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RicetteCardBg,
                        unfocusedContainerColor = RicetteCardBg,
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(0.9f)
                )

                OutlinedTextField(
                    value = newIngUnit,
                    onValueChange = { newIngUnit = it },
                    placeholder = { Text("Unità (g, ml)", color = RicetteTextMuted, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RicetteCardBg,
                        unfocusedContainerColor = RicetteCardBg,
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(0.9f)
                )

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(RicetteGreenPrimary)
                        .clickable {
                            if (newIngName.isNotBlank()) {
                                ingredients.add(
                                    RecipeIngredient(
                                        name = newIngName.trim(),
                                        amount = newIngAmount.replace(',', '.').toDoubleOrNull() ?: 1.0,
                                        unit = newIngUnit.trim().ifBlank { "g" }
                                    )
                                )
                                newIngName = ""
                                newIngAmount = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Aggiungi", tint = Color.Black)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Steps Section with Auto-Timer & full text editor trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Passaggi", color = RicetteTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (steps.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(RicetteSurfaceHighlight)
                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    val minRegex = Regex("(\\d+)\\s*(?:minuti|minuto|min|m\\b)", RegexOption.IGNORE_CASE)
                                    val hourRegex = Regex("(\\d+)\\s*(?:ore|ora|h\\b)", RegexOption.IGNORE_CASE)
                                    var updatedCount = 0
                                    val scanned = steps.map { st ->
                                        if (st.timerMinutes != null && st.timerMinutes > 0) st
                                        else {
                                            val mMatch = minRegex.find(st.instruction)
                                            val hMatch = hourRegex.find(st.instruction)
                                            val detected = mMatch?.groupValues?.get(1)?.toIntOrNull()
                                                ?: hMatch?.groupValues?.get(1)?.toIntOrNull()?.times(60)
                                            if (detected != null && detected > 0) {
                                                updatedCount++
                                                st.copy(timerMinutes = detected)
                                            } else st
                                        }
                                    }
                                    steps.clear()
                                    steps.addAll(scanned)
                                    val totalTimers = steps.sumOf { it.timerMinutes ?: 0 }
                                    if (totalTimers > 0) prepTimeMinutes = totalTimers
                                    Toast.makeText(context, "⏱ Rilevati $updatedCount timer nei passaggi", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("⏱ Auto-Timer", color = RicetteTextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(RicetteGreenTint)
                            .clickable {
                                fullTextRecipeContent = buildString {
                                    appendLine("Titolo: $title")
                                    appendLine("Porzioni: $servings")
                                    appendLine("Tempo: $prepTimeMinutes min")
                                    if (description.isNotBlank()) appendLine("Descrizione: $description")
                                    appendLine("\nIngredienti:")
                                    ingredients.forEach {
                                        val amt = if (it.amount % 1.0 == 0.0) it.amount.toInt() else it.amount
                                        appendLine("- ${it.name}: $amt ${it.unit}")
                                    }
                                    appendLine("\nProcedimento:")
                                    steps.forEach {
                                        val timerStr = if (it.timerMinutes != null && it.timerMinutes > 0) " (${it.timerMinutes} min)" else ""
                                        appendLine("${it.stepNumber}. ${it.instruction}$timerStr")
                                    }
                                }
                                showFullTextModal = true
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("📝 Testo", color = RicetteGreenPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            steps.forEachIndexed { index, step ->
                var rowOrigin by remember(index, step.instruction) { mutableStateOf(Offset.Zero) }
                var ptr by remember(index, step.instruction) { mutableStateOf(Offset.Zero) }
                val isDragging = draggedStepIndex == index
                val isDropTarget = hoveredStepIndex == index && draggedStepIndex != null && draggedStepIndex != index

                GmailSwipeContainer(
                    itemKey = "edit_step_${index}_${step.instruction.take(12)}",
                    cornerRadius = 12.dp,
                    onSwipeEdit = {
                        editingStepIndex = index
                        stepEditInstruction = step.instruction
                        stepEditTimer = step.timerMinutes?.toString() ?: ""
                    },
                    onSwipeDeleteRequest = { pendingDeleteStepIndex = index },
                    modifier = Modifier
                        .padding(vertical = 3.dp)
                        .onGloballyPositioned { coords ->
                            rowOrigin = coords.positionInRoot()
                            stepRowBounds[index] = coords.boundsInRoot()
                        }
                ) { swipeMod ->
                    Row(
                        modifier = swipeMod
                            .fillMaxWidth()
                            .alpha(if (isDragging) 0.4f else 1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RicetteCardBg)
                            .border(
                                width = if (isDropTarget) 2.dp else 1.dp,
                                color = if (isDropTarget) RicetteGreenPrimary else RicetteCardBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .pointerInput(index, steps.size) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { start ->
                                        ptr = start
                                        draggedStepIndex = index
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        ptr += amount
                                        val rootPt = rowOrigin + ptr
                                        hoveredStepIndex = stepRowBounds.entries.firstOrNull { (i, r) ->
                                            i != index && r.contains(rootPt)
                                        }?.key
                                    },
                                    onDragEnd = {
                                        val from = draggedStepIndex
                                        val to = hoveredStepIndex
                                        if (from != null && to != null && from != to && from in steps.indices && to in steps.indices) {
                                            val item = steps.removeAt(from)
                                            steps.add(to, item)
                                            val reindexed = steps.mapIndexed { idx, s -> s.copy(stepNumber = idx + 1) }
                                            steps.clear()
                                            steps.addAll(reindexed)
                                        }
                                        draggedStepIndex = null
                                        hoveredStepIndex = null
                                    },
                                    onDragCancel = {
                                        draggedStepIndex = null
                                        hoveredStepIndex = null
                                    }
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text("${index + 1}. ${step.instruction}", color = RicetteTextSecondary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        if (step.timerMinutes != null && step.timerMinutes > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${step.timerMinutes}m", color = RicetteGreenPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            pendingDeleteIngIndex?.let { idx ->
                val target = ingredients.getOrNull(idx)
                if (target != null) {
                    ConfirmDeleteDialog(
                        title = "Eliminare?",
                        message = "Eliminare ingrediente \"${target.name}\"?",
                        onDismiss = { pendingDeleteIngIndex = null },
                        onConfirm = {
                            if (idx in ingredients.indices) ingredients.removeAt(idx)
                            pendingDeleteIngIndex = null
                        }
                    )
                } else {
                    pendingDeleteIngIndex = null
                }
            }

            pendingDeleteStepIndex?.let { idx ->
                val target = steps.getOrNull(idx)
                if (target != null) {
                    ConfirmDeleteDialog(
                        title = "Eliminare?",
                        message = "Eliminare passaggio ${idx + 1}?",
                        onDismiss = { pendingDeleteStepIndex = null },
                        onConfirm = {
                            if (idx in steps.indices) {
                                steps.removeAt(idx)
                                val updated = steps.mapIndexed { i, s -> s.copy(stepNumber = i + 1) }
                                steps.clear()
                                steps.addAll(updated)
                            }
                            pendingDeleteStepIndex = null
                        }
                    )
                } else {
                    pendingDeleteStepIndex = null
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newStepInstruction,
                    onValueChange = { newStepInstruction = it },
                    placeholder = { Text("Descrivi il passaggio...", color = RicetteTextMuted, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RicetteCardBg,
                        unfocusedContainerColor = RicetteCardBg,
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(2f)
                )

                OutlinedTextField(
                    value = newStepTimer,
                    onValueChange = { newStepTimer = it },
                    placeholder = { Text("Timer (min)", color = RicetteTextMuted, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RicetteCardBg,
                        unfocusedContainerColor = RicetteCardBg,
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(RicetteGreenPrimary)
                        .clickable {
                            if (newStepInstruction.isNotBlank()) {
                                val cleanInstr = newStepInstruction.trim()
                                val manualTmr = newStepTimer.toIntOrNull()
                                val autoTmr = manualTmr ?: Regex("(\\d+)\\s*(?:minuti|minuto|min|m\\b)", RegexOption.IGNORE_CASE)
                                    .find(cleanInstr)?.groupValues?.get(1)?.toIntOrNull()
                                steps.add(
                                    RecipeStep(
                                        stepNumber = steps.size + 1,
                                        instruction = cleanInstr,
                                        timerMinutes = autoTmr
                                    )
                                )
                                newStepInstruction = ""
                                newStepTimer = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Aggiungi", tint = Color.Black)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Collapsible Advanced Optional Fields
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RicetteCardBg)
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(12.dp))
                    .clickable { showAdvancedDetails = !showAdvancedDetails }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "⚙️ Dettagli Avanzati (Partita, Allergeni, Note)",
                    color = RicetteTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = if (showAdvancedDetails) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = RicetteGreenPrimary
                )
            }

            if (showAdvancedDetails) {
                Spacer(modifier = Modifier.height(14.dp))

                Text("Partita di Cucina", color = RicetteTextSecondary, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KitchenStation.values().forEach { st ->
                        val isSel = st == selectedStation
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSel) RicetteGreenTint else RicetteCardBg)
                                .border(1.dp, if (isSel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(12.dp))
                                .clickable { selectedStation = st }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = st.displayName,
                                color = if (isSel) RicetteGreenPrimary else RicetteTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("Mise en place preliminare", color = RicetteTextSecondary, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = miseEnPlace,
                    onValueChange = { miseEnPlace = it },
                    placeholder = { Text("es. Tagliare carote a brunoise, setacciare farina...", color = RicetteTextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RicetteCardBg,
                        unfocusedContainerColor = RicetteCardBg,
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allergeni Presenti", color = RicetteTextSecondary, fontSize = 14.sp)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(RicetteGreenTint)
                            .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable {
                                val corpus = ingredients.joinToString(" ") { it.name.lowercase() }
                                val detected = mutableSetOf<Allergen>()
                                if (Regex("farina|semola|spaghetti|pasta|pane|savoiardi|brioche|orzo|farro|malto|glutine").containsMatchIn(corpus)) detected.add(Allergen.GLUTINE)
                                if (Regex("latte|burro|panna|parmigiano|pecorino|mascarpone|mozzarella|formaggio|ricotta|yogurt").containsMatchIn(corpus)) detected.add(Allergen.LATTE)
                                if (Regex("uov[ao]|tuorl[oi]|album[ei]").containsMatchIn(corpus)) detected.add(Allergen.UOVA)
                                if (Regex("noci|mandorl|pistacch|nocciol|pinoli|anacard").containsMatchIn(corpus)) detected.add(Allergen.FRUTTA_GUSCIO)
                                if (Regex("gamber|scamp|aragost|astice|granchio|mazzancoll").containsMatchIn(corpus)) detected.add(Allergen.CROSTACEI)
                                if (Regex("cozz|vongol|calamar|polp|seppi|ostric|capesant").containsMatchIn(corpus)) detected.add(Allergen.MOLLUSCHI)
                                if (Regex("pesce|acciug|alici|tonno|salmone|branzino|orata|merluzzo|baccal").containsMatchIn(corpus)) detected.add(Allergen.PESCE)
                                if (Regex("sedano").containsMatchIn(corpus)) detected.add(Allergen.SEDANO)
                                if (Regex("senape").containsMatchIn(corpus)) detected.add(Allergen.SENAPE)
                                if (Regex("sesamo").containsMatchIn(corpus)) detected.add(Allergen.SESAMO)
                                if (Regex("soia").containsMatchIn(corpus)) detected.add(Allergen.SOIA)
                                if (Regex("arachid").containsMatchIn(corpus)) detected.add(Allergen.ARACHIDI)
                                if (Regex("vino|aceto|madeira|marsala|solfit").containsMatchIn(corpus)) detected.add(Allergen.SOLFITI)
                                selectedAllergens.clear()
                                selectedAllergens.addAll(detected)
                                Toast.makeText(context, "⚠️ Rilevati ${detected.size} allergeni dagli ingredienti", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("⚠️ Auto-Rileva", color = RicetteGreenPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Allergen.values().forEach { al ->
                        val isSel = selectedAllergens.contains(al)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) Color(0xFFEF4444).copy(alpha = 0.16f) else RicetteCardBg)
                                .border(
                                    1.dp,
                                    if (isSel) Color(0xFFEF4444) else RicetteCardBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    if (isSel) selectedAllergens.remove(al) else selectedAllergens.add(al)
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "${al.code} · ${al.displayName}",
                                color = if (isSel) Color(0xFFFCA5A5) else RicetteTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("Note Tecniche (Opzionali)", color = RicetteTextSecondary, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = { Text("es. Temperatura al cuore 52°C", color = RicetteTextMuted) },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RicetteCardBg,
                        unfocusedContainerColor = RicetteCardBg,
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }

    if (showAiDialog) {
        AlertDialog(
            onDismissRequest = { if (!isEnhancing) showAiDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Assistente AI Chef", color = RicetteTextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Detta o incolla la ricetta grezza. L'assistente struttura pesi, procedimenti e tempi di cottura (anche 100% offline).",
                        color = RicetteTextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = aiDraftText,
                        onValueChange = { aiDraftText = it },
                        placeholder = { Text("Es: Risotto con funghi porcini per 4 persone. 320g riso carnaroli, 250g porcini freschi, brodo vegetale caldo, burro e parmigiano. Tostare il riso a secco per 2 minuti, sfumare con brodo per 16 minuti, mantecare con burro e parmigiano fuori dal fuoco...", color = RicetteTextMuted, fontSize = 12.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RicetteDarkBg,
                            unfocusedContainerColor = RicetteDarkBg,
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            try {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "it-IT")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Detta la ricetta...")
                                }
                                speechLauncher.launch(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Dettatura vocale non disponibile", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("🎙️ Avvia Dettatura Vocale", color = RicetteGreenPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (aiDraftText.isNotBlank()) {
                            coroutineScope.launch {
                                isEnhancing = true
                                val result = RecipeAIEngine.enhanceRecipe(aiDraftText)
                                title = result.title
                                selectedCategory = result.category
                                selectedStation = result.station
                                prepTimeMinutes = result.prepTimeMinutes
                                servings = result.servings
                                description = result.description
                                if (result.miseEnPlace.isNotBlank()) miseEnPlace = result.miseEnPlace
                                if (result.notes.isNotBlank()) notes = result.notes
                                ingredients.clear()
                                ingredients.addAll(result.ingredients)
                                steps.clear()
                                steps.addAll(result.steps)
                                if (result.allergens.isNotEmpty()) {
                                    selectedAllergens.clear()
                                    selectedAllergens.addAll(result.allergens)
                                }

                                lastEnhancementNotice = if (result.isAiGenerated) {
                                    "✨ Scheda ottimizzata con Gemini AI!"
                                } else {
                                    "⚡ Scheda strutturata con Motore Chef Offline!"
                                }
                                isEnhancing = false
                                showAiDialog = false
                            }
                        }
                    },
                    enabled = aiDraftText.isNotBlank() && !isEnhancing,
                    colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isEnhancing) {
                        CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Elaborazione...", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Text("Elabora Ricetta", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAiDialog = false },
                    enabled = !isEnhancing
                ) {
                    Text("Annulla", color = RicetteTextMuted)
                }
            },
            containerColor = RicetteCardBg
        )
    }

    // Photo Crop, OCR & Manual Text Correction Studio Dialog
    studioCropPhotoUri?.let { uri ->
        PhotoCropOcrStudioDialog(
            imageUri = uri,
            onDismiss = { studioCropPhotoUri = null },
            onRecipeConfirmed = { result ->
                title = result.title
                selectedCategory = result.category
                selectedStation = result.station
                prepTimeMinutes = result.prepTimeMinutes
                servings = result.servings
                description = result.description
                if (result.miseEnPlace.isNotBlank()) miseEnPlace = result.miseEnPlace
                if (result.notes.isNotBlank()) notes = result.notes
                ingredients.clear()
                ingredients.addAll(result.ingredients)
                steps.clear()
                steps.addAll(result.steps)
                if (result.allergens.isNotEmpty()) {
                    selectedAllergens.clear()
                    selectedAllergens.addAll(result.allergens)
                }
                recipeImageUrl = result.imageUrl
                currentDrawableResId = null
                lastEnhancementNotice = "📸 Ricetta e foto importate con selezione testo/ritaglio!"
                studioCropPhotoUri = null
            }
        )
    }

    // Standalone Cover Photo Crop Dialog
    coverCropPhotoUri?.let { uri ->
        CoverPhotoCropDialog(
            imageUri = uri,
            onDismiss = { coverCropPhotoUri = null },
            onCroppedUriSaved = { croppedUri ->
                recipeImageUrl = croppedUri
                currentDrawableResId = null
                coverCropPhotoUri = null
                Toast.makeText(context, "Copertina ritagliata e salvata!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Edit Ingredient Dialog
    editingIngredientIndex?.let { index ->
        AlertDialog(
            onDismissRequest = { editingIngredientIndex = null },
            title = {
                Text("Modifica Ingrediente", color = RicetteTextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
            text = {
                Column {
                    Text("Nome ingrediente", color = RicetteTextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = ingEditName,
                        onValueChange = { ingEditName = it },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RicetteDarkBg,
                            unfocusedContainerColor = RicetteDarkBg,
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Quantità", color = RicetteTextSecondary, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = ingEditAmount,
                                onValueChange = { ingEditAmount = it },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = RicetteDarkBg,
                                    unfocusedContainerColor = RicetteDarkBg,
                                    focusedBorderColor = RicetteGreenPrimary,
                                    unfocusedBorderColor = RicetteCardBorder,
                                    focusedTextColor = RicetteTextPrimary,
                                    unfocusedTextColor = RicetteTextPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unità", color = RicetteTextSecondary, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = ingEditUnit,
                                onValueChange = { ingEditUnit = it },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = RicetteDarkBg,
                                    unfocusedContainerColor = RicetteDarkBg,
                                    focusedBorderColor = RicetteGreenPrimary,
                                    unfocusedBorderColor = RicetteCardBorder,
                                    focusedTextColor = RicetteTextPrimary,
                                    unfocusedTextColor = RicetteTextPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Note o taglio (opzionale)", color = RicetteTextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = ingEditNote,
                        onValueChange = { ingEditNote = it },
                        placeholder = { Text("es. a dadini, setacciata...", color = RicetteTextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RicetteDarkBg,
                            unfocusedContainerColor = RicetteDarkBg,
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (ingEditName.isNotBlank() && index in ingredients.indices) {
                            ingredients[index] = RecipeIngredient(
                                name = ingEditName.trim(),
                                amount = ingEditAmount.toDoubleOrNull() ?: 1.0,
                                unit = ingEditUnit.trim().ifBlank { "g" },
                                note = ingEditNote.trim().ifBlank { null }
                            )
                            editingIngredientIndex = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Salva", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingIngredientIndex = null }) {
                    Text("Annulla", color = RicetteTextMuted)
                }
            },
            containerColor = RicetteCardBg
        )
    }

    // Edit Step / Procedure Dialog
    editingStepIndex?.let { index ->
        AlertDialog(
            onDismissRequest = { editingStepIndex = null },
            title = {
                Text("Modifica Passaggio #${index + 1}", color = RicetteTextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
            text = {
                Column {
                    Text("Testo del procedimento", color = RicetteTextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = stepEditInstruction,
                        onValueChange = { stepEditInstruction = it },
                        placeholder = { Text("Istruzioni dettagliate del passaggio...", color = RicetteTextMuted) },
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RicetteDarkBg,
                            unfocusedContainerColor = RicetteDarkBg,
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Timer (minuti, opzionale)", color = RicetteTextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = stepEditTimer,
                        onValueChange = { stepEditTimer = it },
                        placeholder = { Text("es. 15", color = RicetteTextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RicetteDarkBg,
                            unfocusedContainerColor = RicetteDarkBg,
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (stepEditInstruction.isNotBlank() && index in steps.indices) {
                            steps[index] = RecipeStep(
                                stepNumber = index + 1,
                                instruction = stepEditInstruction.trim(),
                                timerMinutes = stepEditTimer.toIntOrNull()
                            )
                            editingStepIndex = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Salva", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingStepIndex = null }) {
                    Text("Annulla", color = RicetteTextMuted)
                }
            },
            containerColor = RicetteCardBg
        )
    }

    // Full Text Recipe Editor Dialog
    if (showFullTextModal) {
        AlertDialog(
            onDismissRequest = { showFullTextModal = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Modifica Tutto come Testo", color = RicetteTextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Modifica liberamente titolo, dosi e passaggi di procedimento come testo continuo. Verranno aggiornati tutti i campi della scheda.",
                        color = RicetteTextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = fullTextRecipeContent,
                        onValueChange = { fullTextRecipeContent = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RicetteDarkBg,
                            unfocusedContainerColor = RicetteDarkBg,
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (fullTextRecipeContent.isNotBlank()) {
                            val parsed = RecipeAIEngine.enhanceRecipeOffline(fullTextRecipeContent)
                            title = parsed.title
                            selectedCategory = parsed.category
                            prepTimeMinutes = parsed.prepTimeMinutes
                            servings = parsed.servings
                            if (parsed.ingredients.isNotEmpty()) {
                                ingredients.clear()
                                ingredients.addAll(parsed.ingredients)
                            }
                            if (parsed.steps.isNotEmpty()) {
                                steps.clear()
                                steps.addAll(parsed.steps)
                            }
                            showFullTextModal = false
                            Toast.makeText(context, "Scheda aggiornata dal testo!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Applica Modifiche", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFullTextModal = false }) {
                    Text("Annulla", color = RicetteTextMuted)
                }
            },
            containerColor = RicetteCardBg
        )
    }
}
