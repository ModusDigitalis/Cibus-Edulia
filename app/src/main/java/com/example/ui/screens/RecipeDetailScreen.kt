package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import com.example.data.TxtRecipeParser
import com.example.model.KitchenDayOfWeek
import com.example.model.KitchenShift
import com.example.model.Recipe
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.GmailSwipeContainer
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteCardGradientBrush
import com.example.ui.theme.RicetteDarkBg
import com.example.ui.theme.RicetteGoldAccent
import com.example.ui.theme.RicetteGreenDark
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicettePrimaryButtonBrush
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

    var pendingDeleteIngIdx by remember { mutableStateOf<Int?>(null) }
    var pendingDeleteStepIdx by remember { mutableStateOf<Int?>(null) }
    val ingBounds = remember { mutableStateMapOf<Int, Rect>() }
    var draggedIngIdx by remember { mutableStateOf<Int?>(null) }
    var hoveredIngIdx by remember { mutableStateOf<Int?>(null) }
    val stepBounds = remember { mutableStateMapOf<Int, Rect>() }
    var draggedStepIdx by remember { mutableStateOf<Int?>(null) }
    var hoveredStepIdx by remember { mutableStateOf<Int?>(null) }

    val context = LocalContext.current
    var currentServings by remember(recipe.id) { mutableIntStateOf(recipe.servings.coerceAtLeast(1)) }
    val baseServings = if (recipe.servings > 0) recipe.servings else 1
    var customRatioOverride by remember(recipe.id) { mutableStateOf<Double?>(null) }
    val ratio = customRatioOverride ?: (currentServings.toDouble() / baseServings)

    var showPercentageMode by remember(recipe.id) { mutableStateOf(false) }
    var ingredientForScaling by remember { mutableStateOf<com.example.model.RecipeIngredient?>(null) }
    var ingredientScaleInput by remember { mutableStateOf("") }

    // Calculate total scaled weight in grams/ml and total flour for Baker's %
    val totalBaseGrams = remember(recipe.ingredients) {
        recipe.ingredients.sumOf { ing ->
            when (ing.unit.lowercase().trim()) {
                "kg", "l" -> ing.amount * 1000.0
                "g", "ml", "gr" -> ing.amount
                else -> 0.0
            }
        }
    }
    val flourBaseGrams = remember(recipe.ingredients) {
        recipe.ingredients.filter {
            val n = it.name.lowercase()
            n.contains("farina") || n.contains("semola") || n.contains("manitoba")
        }.sumOf { ing ->
            when (ing.unit.lowercase().trim()) {
                "kg" -> ing.amount * 1000.0
                "g", "gr" -> ing.amount
                else -> 0.0
            }
        }
    }
    val totalScaledGrams = (totalBaseGrams * ratio).toInt()
    val perPortionGrams = if (currentServings > 0 && totalScaledGrams > 0) (totalScaledGrams / currentServings) else 0

    val checkedIngredients = remember(recipe.id) { mutableStateMapOf<String, Boolean>() }
    val checkedSteps = remember(recipe.id) { mutableStateMapOf<Int, Boolean>() }
    var showStepByStepChefMode by remember { mutableStateOf(false) }
    var activeChefStepIndex by remember { mutableIntStateOf(0) }
    var showPlanInLineDialog by remember { mutableStateOf(false) }

    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.ITALIAN
            }
        }
        ttsEngine = instance
        onDispose {
            instance?.stop()
            instance?.shutdown()
        }
    }

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RicetteDarkBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 104.dp)
        ) {
            // Hero Image Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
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
                            imageVector = Icons.Outlined.Restaurant,
                            contentDescription = null,
                            tint = RicetteGreenPrimary.copy(alpha = 0.6f),
                            modifier = Modifier.size(68.dp)
                        )
                    }
                }

                // Multi-stop smooth editorial scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Transparent,
                                    RicetteDarkBg.copy(alpha = 0.85f),
                                    RicetteDarkBg
                                )
                            )
                        )
                )

                // Top Actions Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            .clickable(onClick = onBackClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro", tint = Color.White, modifier = Modifier.size(20.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Export .txt
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                                .clickable {
                                    val txt = TxtRecipeParser.toTxt(recipe)
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, txt)
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Esporta Scheda Ricetta .txt"))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Description, contentDescription = "Esporta .txt", tint = RicetteGreenPrimary, modifier = Modifier.size(19.dp))
                        }

                        // Edit Recipe
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                                .clickable { onEditRecipe(recipe) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Modifica Ricetta", tint = RicetteGreenPrimary, modifier = Modifier.size(19.dp))
                        }

                        // Favorite
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                                .clickable { onToggleFavorite(recipe.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (recipe.isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Preferito",
                                tint = if (recipe.isFavorite) RicetteGoldAccent else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Delete
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                                .clickable { onDeleteRecipe(recipe.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Elimina", tint = Color(0xFFEF4444), modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }

            // Recipe Content Column
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                // Station, Category & Inline Metrics Pills
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(RicetteGreenTint)
                            .border(0.5.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = recipe.station.displayName.uppercase(),
                            fontFamily = PlusJakartaSans,
                            color = RicetteGreenPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(RicetteSurfaceHighlight)
                            .border(0.5.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = recipe.category.displayName.uppercase(),
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(RicetteCardBg)
                            .border(0.5.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "⏱ ${recipe.prepTimeMinutes}m",
                            fontFamily = JetBrainsMono,
                            color = RicetteTextPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(RicetteCardBg)
                            .border(0.5.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "👥 ${recipe.servings} porz.",
                            fontFamily = JetBrainsMono,
                            color = RicetteTextPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(RicetteCardBg)
                            .border(0.5.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "🥣 ${recipe.ingredients.size} ingr.",
                            fontFamily = JetBrainsMono,
                            color = RicetteTextPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Title
                Text(
                    text = recipe.title,
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 32.sp,
                    letterSpacing = (-0.6).sp
                )

                if (recipe.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = recipe.description,
                        color = RicetteTextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Unified Compact Single-Row Action Bar (Step-by-Step, Plan, Edit, Duplicate)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (recipe.steps.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1.25f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RicettePrimaryButtonBrush)
                                .clickable {
                                    activeChefStepIndex = 0
                                    showStepByStepChefMode = true
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "▶ Passo-Passo",
                                fontFamily = PlusJakartaSans,
                                color = Color.Black,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.05f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RicetteGreenTint)
                            .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable { showPlanInLineDialog = true }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "📅 In Linea ($currentServings)",
                            fontFamily = PlusJakartaSans,
                            color = RicetteGreenPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.95f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RicetteCardBg)
                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(10.dp))
                            .clickable { onEditRecipe(recipe) }
                            .padding(horizontal = 8.dp)
                            .testTag("edit_recipe_layout_card"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✏️ Modifica",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.85f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RicetteSurfaceHighlight)
                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                onDuplicateRecipe(recipe.id)
                                Toast.makeText(context, "Ricetta '${recipe.title}' duplicata!", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "📋 Duplica",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                // Official Allergens (Reg. UE 1169/2011)
                if (recipe.allergens.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Allergeni Dichiarati (Reg. UE 1169/2011)", fontFamily = PlusJakartaSans, color = RicetteTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        recipe.allergens.forEach { allergen ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFEF4444).copy(alpha = 0.14f))
                                    .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text("⚠️ ${allergen.displayName}", color = Color(0xFFFCA5A5), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (recipe.miseEnPlace.isNotBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RicetteSurfaceHighlight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(15.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Restaurant, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mise en place preliminare", fontFamily = PlusJakartaSans, color = RicetteGreenPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(recipe.miseEnPlace, color = RicetteTextSecondary, fontSize = 13.5.sp, lineHeight = 20.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Servings Scaler Control + Total Weight & Quick Presets
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(RicetteCardGradientBrush)
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Resa di Produzione", fontFamily = PlusJakartaSans, color = RicetteTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(RicetteGreenTint)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%.2fx", ratio).replace(".00x", ".0x"),
                                        fontFamily = JetBrainsMono,
                                        color = RicetteGreenPrimary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = if (totalScaledGrams > 0) {
                                    "⚖️ Tot: $totalScaledGrams g • ~$perPortionGrams g/porz."
                                } else {
                                    "Tocca una dose per ricalcolare da ingrediente"
                                },
                                color = RicetteTextMuted,
                                fontSize = 11.sp
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(RicetteSurfaceHighlight)
                                    .border(1.dp, RicetteCardBorder, CircleShape)
                                    .clickable {
                                        customRatioOverride = null
                                        if (currentServings > 1) currentServings--
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Meno porzioni", tint = RicetteTextPrimary, modifier = Modifier.size(16.dp))
                            }

                            Text(
                                text = "$currentServings",
                                fontFamily = JetBrainsMono,
                                color = RicetteGreenPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(RicetteGreenPrimary)
                                    .clickable {
                                        customRatioOverride = null
                                        currentServings++
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Più porzioni", tint = Color.Black, modifier = Modifier.size(16.dp))
                            }

                            if (currentServings != recipe.servings || customRatioOverride != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(RicetteGreenTint)
                                        .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .clickable {
                                            customRatioOverride = null
                                            currentServings = recipe.servings
                                        }
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("↺", fontFamily = JetBrainsMono, color = RicetteGreenPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Quick portion presets row (1:1 parity with Web/iOS)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 2, 4, 6, 10, 25, 50, 100).forEach { preset ->
                            val isSelectedPreset = customRatioOverride == null && currentServings == preset
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelectedPreset) RicetteGreenPrimary else RicetteSurfaceHighlight)
                                    .border(1.dp, if (isSelectedPreset) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(8.dp))
                                    .clickable {
                                        customRatioOverride = null
                                        currentServings = preset
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${preset}x",
                                    fontFamily = JetBrainsMono,
                                    color = if (isSelectedPreset) Color.Black else RicetteTextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                androidx.compose.foundation.layout.BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val isWideDetail = maxWidth >= 700.dp

                    val ingredientsBlock: @Composable () -> Unit = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Ingredienti (${checkedIngredients.values.count { it }}/${recipe.ingredients.size})",
                                        fontFamily = PlusJakartaSans,
                                        color = RicetteTextPrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Tocca la dose per ricalcolare su quell'ingrediente",
                                        color = RicetteTextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (checkedIngredients.values.any { it } || checkedSteps.values.any { it }) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(RicetteSurfaceHighlight)
                                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    checkedIngredients.clear()
                                                    checkedSteps.clear()
                                                }
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                        ) {
                                            Text("↺", color = RicetteTextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    // Baker's % / Weight % Toggle
                                    if (totalBaseGrams > 0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (showPercentageMode) RicetteGreenPrimary else RicetteSurfaceHighlight)
                                                .border(1.dp, if (showPercentageMode) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(8.dp))
                                                .clickable { showPercentageMode = !showPercentageMode }
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = "⚖️ %",
                                                fontFamily = JetBrainsMono,
                                                color = if (showPercentageMode) Color.Black else RicetteGreenPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    // Read Ingredients Aloud TTS
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(RicetteSurfaceHighlight)
                                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                                            .clickable {
                                                val spoken = recipe.ingredients.joinToString(". ") { ing ->
                                                    val s = ing.amount * ratio
                                                    val f = if (s % 1.0 == 0.0) s.toInt().toString() else String.format(Locale.ITALIAN, "%.1f", s)
                                                    "${ing.name}: $f ${ing.unit}"
                                                }
                                                ttsEngine?.speak("Ingredienti per ${recipe.title}: $spoken", TextToSpeech.QUEUE_FLUSH, null, "ings_tts")
                                            }
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = "Leggi ingredienti", tint = RicetteGreenPrimary, modifier = Modifier.size(15.dp))
                                    }

                                    // Copy Scaled Ingredients to Clipboard
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(RicetteGreenTint)
                                            .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                            .clickable {
                                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                val text = buildString {
                                                    appendLine("${recipe.title} ($currentServings porzioni):")
                                                    recipe.ingredients.forEach { ing ->
                                                        val s = ing.amount * ratio
                                                        val f = if (s % 1.0 == 0.0) s.toInt().toString() else String.format(Locale.US, "%.1f", s)
                                                        appendLine("• ${ing.name}: $f ${ing.unit}")
                                                    }
                                                }
                                                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Dosi Ricetta", text))
                                                Toast.makeText(context, "Dosi ricalcolate copiate negli appunti!", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copia Dosi", tint = RicetteGreenPrimary, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize()
                                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(20.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    val refBaseGrams = if (flourBaseGrams > 0.0) flourBaseGrams else totalBaseGrams
                                    recipe.ingredients.forEachIndexed { index, ingredient ->
                                        val isChecked = checkedIngredients[ingredient.name] ?: false
                                        val scaledAmount = ingredient.amount * ratio
                                        val formattedAmount = if (scaledAmount % 1.0 == 0.0) scaledAmount.toInt().toString() else String.format(Locale.US, "%.1f", scaledAmount)
                                        val ingGrams = when (ingredient.unit.lowercase().trim()) {
                                            "kg", "l" -> ingredient.amount * 1000.0
                                            "g", "ml", "gr" -> ingredient.amount
                                            else -> 0.0
                                        }
                                        val pctStr = if (showPercentageMode && refBaseGrams > 0 && ingGrams > 0) {
                                            val pct = (ingGrams / refBaseGrams) * 100.0
                                            " (${String.format(Locale.US, "%.1f%%", pct)})"
                                        } else ""
                                        var ingOrigin by remember(index, ingredient.name) { mutableStateOf(Offset.Zero) }
                                        var ingPtr by remember(index, ingredient.name) { mutableStateOf(Offset.Zero) }
                                        val isIngDragged = draggedIngIdx == index
                                        val isIngDrop = hoveredIngIdx == index && draggedIngIdx != null && draggedIngIdx != index

                                        GmailSwipeContainer(
                                            itemKey = "det_ing_${recipe.id}_${index}_${ingredient.name}",
                                            cornerRadius = 12.dp,
                                            onSwipeEdit = { onEditRecipe(recipe) },
                                            onSwipeDeleteRequest = { pendingDeleteIngIdx = index },
                                            modifier = Modifier.onGloballyPositioned { coords ->
                                                ingOrigin = coords.positionInRoot()
                                                ingBounds[index] = coords.boundsInRoot()
                                            }
                                        ) { swipeMod ->
                                            Row(
                                                modifier = swipeMod
                                                    .fillMaxWidth()
                                                    .alpha(if (isIngDragged) 0.35f else 1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(RicetteCardBg)
                                                    .then(
                                                        if (isIngDrop) Modifier.border(2.dp, RicetteGreenPrimary, RoundedCornerShape(12.dp)) else Modifier
                                                    )
                                                    .pointerInput(recipe.id, index, recipe.ingredients.size) {
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = { start ->
                                                                ingPtr = start
                                                                draggedIngIdx = index
                                                            },
                                                            onDrag = { change, amount ->
                                                                change.consume()
                                                                ingPtr += amount
                                                                val rootPt = ingOrigin + ingPtr
                                                                hoveredIngIdx = ingBounds.entries.firstOrNull { (i, r) ->
                                                                    i != index && r.contains(rootPt)
                                                                }?.key
                                                            },
                                                            onDragEnd = {
                                                                val from = draggedIngIdx
                                                                val to = hoveredIngIdx
                                                                if (from != null && to != null && from != to && from in recipe.ingredients.indices && to in recipe.ingredients.indices) {
                                                                    val mutable = recipe.ingredients.toMutableList()
                                                                    val moved = mutable.removeAt(from)
                                                                    mutable.add(to, moved)
                                                                    onUpdateRecipe(recipe.copy(ingredients = mutable))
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
                                                    .clickable { checkedIngredients[ingredient.name] = !isChecked }
                                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = isChecked,
                                                    onCheckedChange = { checkedIngredients[ingredient.name] = it },
                                                    colors = CheckboxDefaults.colors(
                                                        checkedColor = RicetteGreenPrimary,
                                                        uncheckedColor = RicetteTextMuted,
                                                        checkmarkColor = Color.Black
                                                    )
                                                )

                                                Spacer(modifier = Modifier.width(6.dp))

                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = ingredient.name,
                                                        color = if (isChecked) RicetteTextMuted else RicetteTextPrimary,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                                                    )
                                                    if (!ingredient.note.isNullOrBlank()) {
                                                        Text(text = ingredient.note, color = RicetteTextMuted, fontSize = 11.5.sp)
                                                    }
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isChecked) RicetteSurfaceHighlight else RicetteGreenTint)
                                                        .border(0.5.dp, RicetteGreenPrimary.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            ingredientForScaling = ingredient
                                                            ingredientScaleInput = formattedAmount
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = "$formattedAmount ${ingredient.unit}$pctStr".trim(),
                                                        fontFamily = JetBrainsMono,
                                                        color = if (isChecked) RicetteTextMuted else RicetteGreenPrimary,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        if (index < recipe.ingredients.size - 1) {
                                            HorizontalDivider(color = RicetteCardBorder.copy(alpha = 0.6f), thickness = 0.5.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val stepsBlock: @Composable () -> Unit = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Procedimento Esecutivo", fontFamily = PlusJakartaSans, color = RicetteTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(14.dp))

                            recipe.steps.forEachIndexed { stepIdx, step ->
                                val isStepDone = checkedSteps[step.stepNumber] ?: false
                                var stOrigin by remember(stepIdx, step.stepNumber) { mutableStateOf(Offset.Zero) }
                                var stPtr by remember(stepIdx, step.stepNumber) { mutableStateOf(Offset.Zero) }
                                val isStDragged = draggedStepIdx == stepIdx
                                val isStDrop = hoveredStepIdx == stepIdx && draggedStepIdx != null && draggedStepIdx != stepIdx

                                GmailSwipeContainer(
                                    itemKey = "det_step_${recipe.id}_${stepIdx}_${step.stepNumber}",
                                    cornerRadius = 20.dp,
                                    onSwipeEdit = { onEditRecipe(recipe) },
                                    onSwipeDeleteRequest = { pendingDeleteStepIdx = stepIdx },
                                    modifier = Modifier
                                        .padding(bottom = 12.dp)
                                        .onGloballyPositioned { coords ->
                                            stOrigin = coords.positionInRoot()
                                            stepBounds[stepIdx] = coords.boundsInRoot()
                                        }
                                ) { swipeMod ->
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                                    modifier = swipeMod
                                        .fillMaxWidth()
                                        .alpha(if (isStDragged) 0.35f else 1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(RicetteCardGradientBrush)
                                        .border(
                                            width = if (isStDrop) 2.dp else 1.dp,
                                            color = if (isStDrop || isStepDone) RicetteGreenPrimary.copy(alpha = if (isStDrop) 1f else 0.6f) else RicetteCardBorder,
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .pointerInput(recipe.id, stepIdx, recipe.steps.size) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { start ->
                                                    stPtr = start
                                                    draggedStepIdx = stepIdx
                                                },
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    stPtr += amount
                                                    val rootPt = stOrigin + stPtr
                                                    hoveredStepIdx = stepBounds.entries.firstOrNull { (i, r) ->
                                                        i != stepIdx && r.contains(rootPt)
                                                    }?.key
                                                },
                                                onDragEnd = {
                                                    val from = draggedStepIdx
                                                    val to = hoveredStepIdx
                                                    if (from != null && to != null && from != to && from in recipe.steps.indices && to in recipe.steps.indices) {
                                                        val mutable = recipe.steps.toMutableList()
                                                        val moved = mutable.removeAt(from)
                                                        mutable.add(to, moved)
                                                        val reindexed = mutable.mapIndexed { idx, s -> s.copy(stepNumber = idx + 1) }
                                                        onUpdateRecipe(recipe.copy(steps = reindexed))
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
                                        .clickable { checkedSteps[step.stepNumber] = !isStepDone }
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isStepDone) RicetteGreenPrimary else RicetteGreenTint)
                                                        .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "${step.stepNumber}",
                                                        fontFamily = JetBrainsMono,
                                                        color = if (isStepDone) Color.Black else RicetteGreenPrimary,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = "Passaggio ${step.stepNumber}",
                                                    fontFamily = PlusJakartaSans,
                                                    color = RicetteTextPrimary,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            Icon(
                                                imageVector = if (isStepDone) Icons.Outlined.CheckCircle else Icons.Outlined.Circle,
                                                contentDescription = null,
                                                tint = if (isStepDone) RicetteGreenPrimary else RicetteTextMuted,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = step.instruction,
                                            color = if (isStepDone) RicetteTextMuted else RicetteTextSecondary,
                                            fontSize = 14.5.sp,
                                            lineHeight = 22.sp,
                                            textDecoration = if (isStepDone) TextDecoration.LineThrough else TextDecoration.None
                                        )

                                        if (step.timerMinutes != null && step.timerMinutes > 0) {
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(RicetteGreenTint)
                                                    .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                                    .clickable { onStartTimer("Passo ${step.stepNumber}: ${recipe.title}", step.timerMinutes) }
                                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Outlined.Timer, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Avvia Timer (${step.timerMinutes} min)",
                                                    fontFamily = JetBrainsMono,
                                                    color = RicetteGreenPrimary,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                                }
                            }

                            if (recipe.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = RicetteSurfaceHighlight),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("Note dello Chef Executive", fontFamily = PlusJakartaSans, color = RicetteGoldAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(recipe.notes, color = RicetteTextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
                                    }
                                }
                            }
                        }
                    }

                    if (isWideDetail) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.weight(1f)) { ingredientsBlock() }
                            Box(modifier = Modifier.weight(1.25f)) { stepsBlock() }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ingredientsBlock()
                            Spacer(modifier = Modifier.height(26.dp))
                            stepsBlock()
                        }
                    }
                }
            }
        }

        // Dialog: Scale Entire Recipe by Available Ingredient Weight
        ingredientForScaling?.let { targetIng ->
            AlertDialog(
                onDismissRequest = { ingredientForScaling = null },
                title = {
                    Text("⚖️ Ricalcola da Ingrediente", color = RicetteTextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                },
                text = {
                    Column {
                        Text(
                            text = "Inserisci la quantità disponibile di '${targetIng.name}' (${targetIng.unit}). Tutte le altre dosi si adatteranno in proporzione:",
                            color = RicetteTextSecondary,
                            fontSize = 12.5.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = ingredientScaleInput,
                            onValueChange = { ingredientScaleInput = it },
                            label = { Text("Nuova dose (${targetIng.unit})", color = RicetteTextMuted) },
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
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val newVal = ingredientScaleInput.replace(',', '.').toDoubleOrNull()
                            if (newVal != null && newVal > 0 && targetIng.amount > 0) {
                                val newRatio = newVal / targetIng.amount
                                customRatioOverride = newRatio
                                currentServings = (baseServings * newRatio).toInt().coerceAtLeast(1)
                            }
                            ingredientForScaling = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary)
                    ) {
                        Text("✓ Ricalcola Ricetta", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { ingredientForScaling = null }) {
                        Text("Annulla", color = RicetteTextMuted)
                    }
                },
                containerColor = RicetteCardBg
            )
        }

        // Interactive Step-by-Step Chef Mode Dialog
        if (showStepByStepChefMode && recipe.steps.isNotEmpty()) {
            val currentStep = recipe.steps[activeChefStepIndex.coerceIn(0, recipe.steps.lastIndex)]
            val stepMatchedIngredients = remember(currentStep, recipe.ingredients, ratio) {
                val instrLow = currentStep.instruction.lowercase()
                recipe.ingredients.filter { ing ->
                    val tokens = ing.name.lowercase().split(" ").filter { it.length >= 4 }
                    tokens.any { instrLow.contains(it) }
                }
            }
            Dialog(
                onDismissRequest = { showStepByStepChefMode = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(RicetteDarkBg.copy(alpha = 0.98f))
                        .padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "MODALITÀ LINEA PASSO-PASSO",
                                    fontFamily = JetBrainsMono,
                                    color = RicetteGreenPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = recipe.title,
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteTextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = { showStepByStepChefMode = false },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(RicetteCardBg)
                                    .border(1.dp, RicetteCardBorder, CircleShape)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = RicetteTextPrimary)
                            }
                        }

                        // Center Step Card
                        Card(
                            shape = RoundedCornerShape(26.dp),
                            colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize()
                                .border(1.5.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(26.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(RicetteGreenTint)
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "FASE ${activeChefStepIndex + 1} DI ${recipe.steps.size}",
                                        fontFamily = JetBrainsMono,
                                        color = RicetteGreenPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(22.dp))

                                AnimatedContent(
                                    targetState = currentStep.instruction,
                                    transitionSpec = {
                                        fadeIn(tween(220, easing = FastOutSlowInEasing))
                                            .togetherWith(fadeOut(tween(150)))
                                    },
                                    label = "chefStepText"
                                ) { instructionText ->
                                    Text(
                                        text = instructionText,
                                        fontFamily = PlusJakartaSans,
                                        color = RicetteTextPrimary,
                                        fontSize = 21.sp,
                                        lineHeight = 30.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }

                                if (stepMatchedIngredients.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        stepMatchedIngredients.forEach { ing ->
                                            val s = ing.amount * ratio
                                            val f = if (s % 1.0 == 0.0) s.toInt().toString() else String.format(Locale.US, "%.1f", s)
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(RicetteSurfaceHighlight)
                                                    .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = "🥣 ${ing.name}: $f ${ing.unit}",
                                                    fontFamily = JetBrainsMono,
                                                    color = RicetteGreenPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (currentStep.timerMinutes != null && currentStep.timerMinutes > 0) {
                                    Spacer(modifier = Modifier.height(24.dp))
                                    Button(
                                        onClick = {
                                            onStartTimer("Fase ${currentStep.stepNumber}: ${recipe.title}", currentStep.timerMinutes)
                                            showStepByStepChefMode = false
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Outlined.Timer, contentDescription = null, tint = Color.Black)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Avvia Timer ${currentStep.timerMinutes} min",
                                            color = Color.Black,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        val speechText = "Fase ${activeChefStepIndex + 1}. ${currentStep.instruction}"
                                        ttsEngine?.speak(speechText, TextToSpeech.QUEUE_FLUSH, null, "chef_step_${currentStep.stepNumber}")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenTint),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = "Leggi ad alta voce", tint = RicetteGreenPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Leggi ad Alta Voce", color = RicetteGreenPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }

                        // Bottom Navigation
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { if (activeChefStepIndex > 0) activeChefStepIndex-- },
                                enabled = activeChefStepIndex > 0,
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteCardBg),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = RicetteTextPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Precedente", color = RicetteTextPrimary, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    checkedSteps[currentStep.stepNumber] = true
                                    if (activeChefStepIndex < recipe.steps.lastIndex) {
                                        activeChefStepIndex++
                                    } else {
                                        showStepByStepChefMode = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                            ) {
                                Text(
                                    text = if (activeChefStepIndex < recipe.steps.lastIndex) "Prossima Fase" else "Completa",
                                    color = Color.Black,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.Black)
                            }
                        }
                    }
                }
            }
        }

        // Quick Plan Recipe in Line Dialog
        if (showPlanInLineDialog) {
            var planPortions by remember { mutableStateOf(currentServings.toString()) }
            var planDay by remember { mutableStateOf(KitchenDayOfWeek.LUN) }
            var planShift by remember { mutableStateOf(KitchenShift.MISE_EN_PLACE) }
            var planAssignee by remember { mutableStateOf("Capo Partita ${recipe.station.displayName}") }

            AlertDialog(
                onDismissRequest = { showPlanInLineDialog = false },
                title = {
                    Text("Pianifica in To-Do Linea", color = RicetteTextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                },
                text = {
                    Column {
                        Text(
                            text = "Aggiungi '${recipe.title}' al piano settimanale di produzione:",
                            color = RicetteTextSecondary,
                            fontSize = 12.5.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Giorno della settimana", color = RicetteTextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            KitchenDayOfWeek.values().forEach { day ->
                                val isSel = day == planDay
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) RicetteGreenTint else RicetteSurfaceHighlight)
                                        .border(1.dp, if (isSel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(10.dp))
                                        .clickable { planDay = day }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = day.shortName,
                                        color = if (isSel) RicetteGreenPrimary else RicetteTextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Turno di servizio", color = RicetteTextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            KitchenShift.values().filter { it != KitchenShift.TUTTI }.forEach { shift ->
                                val isSel = shift == planShift
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) RicetteGreenTint else RicetteSurfaceHighlight)
                                        .border(1.dp, if (isSel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(10.dp))
                                        .clickable { planShift = shift }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = shift.displayName,
                                        color = if (isSel) RicetteGreenPrimary else RicetteTextPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = planPortions,
                                onValueChange = { planPortions = it },
                                label = { Text("Porzioni", color = RicetteTextMuted, fontSize = 11.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = RicetteSurfaceHighlight,
                                    unfocusedContainerColor = RicetteSurfaceHighlight,
                                    focusedBorderColor = RicetteGreenPrimary,
                                    unfocusedBorderColor = RicetteCardBorder,
                                    focusedTextColor = RicetteTextPrimary,
                                    unfocusedTextColor = RicetteTextPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.9f)
                            )
                            OutlinedTextField(
                                value = planAssignee,
                                onValueChange = { planAssignee = it },
                                label = { Text("Responsabile", color = RicetteTextMuted, fontSize = 11.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = RicetteSurfaceHighlight,
                                    unfocusedContainerColor = RicetteSurfaceHighlight,
                                    focusedBorderColor = RicetteGreenPrimary,
                                    unfocusedBorderColor = RicetteCardBorder,
                                    focusedTextColor = RicetteTextPrimary,
                                    unfocusedTextColor = RicetteTextPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1.3f)
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val p = planPortions.toIntOrNull()?.coerceAtLeast(1) ?: currentServings
                            onPlanRecipeInLine(recipe, p, planDay, planShift, planAssignee.trim())
                            showPlanInLineDialog = false
                            Toast.makeText(context, "Pianificata in Linea (${planDay.fullName})!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary)
                    ) {
                        Text("Aggiungi in Linea", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPlanInLineDialog = false }) {
                        Text("Annulla", color = RicetteTextMuted)
                    }
                },
                containerColor = RicetteCardBg
            )
        }

        pendingDeleteIngIdx?.let { idx ->
            val target = recipe.ingredients.getOrNull(idx)
            if (target != null) {
                ConfirmDeleteDialog(
                    title = "Eliminare?",
                    message = "Eliminare ingrediente \"${target.name}\"?",
                    onDismiss = { pendingDeleteIngIdx = null },
                    onConfirm = {
                        val updated = recipe.ingredients.filterIndexed { i, _ -> i != idx }
                        onUpdateRecipe(recipe.copy(ingredients = updated))
                        pendingDeleteIngIdx = null
                    }
                )
            } else {
                pendingDeleteIngIdx = null
            }
        }

        pendingDeleteStepIdx?.let { idx ->
            val target = recipe.steps.getOrNull(idx)
            if (target != null) {
                ConfirmDeleteDialog(
                    title = "Eliminare?",
                    message = "Eliminare passaggio ${target.stepNumber}?",
                    onDismiss = { pendingDeleteStepIdx = null },
                    onConfirm = {
                        val updated = recipe.steps
                            .filterIndexed { i, _ -> i != idx }
                            .mapIndexed { i, s -> s.copy(stepNumber = i + 1) }
                        onUpdateRecipe(recipe.copy(steps = updated))
                        pendingDeleteStepIdx = null
                    }
                )
            } else {
                pendingDeleteStepIdx = null
            }
        }
    }
}
