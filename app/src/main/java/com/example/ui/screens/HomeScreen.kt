package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.content.Intent
import com.example.data.TxtRecipeParser
import com.example.model.KitchenSettings
import com.example.model.Recipe
import com.example.model.RecipeCategory
import com.example.model.SortOption
import com.example.ui.components.DragPayload
import com.example.ui.components.GmailSwipeContainer
import com.example.ui.components.LocalGlobalDragController
import com.example.ui.components.PhotoCropOcrStudioDialog
import com.example.ui.components.RecipeContextMenuSheet
import com.example.ui.components.RecipeGridCard
import com.example.ui.components.RecipeListCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteAmbientHeaderBrush
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteDarkBg
import com.example.ui.theme.RicetteGoldAccent
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicettePrimaryButtonBrush
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextMuted
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.theme.RicetteTextSecondary

@Composable
fun HomeScreen(
    recipes: List<Recipe>,
    allRecipes: List<Recipe> = recipes,
    settings: KitchenSettings,
    selectedCategory: RecipeCategory,
    sortOption: SortOption,
    searchQuery: String,
    isSearchOpen: Boolean,
    isGridView: Boolean,
    onCategorySelected: (RecipeCategory) -> Unit,
    onSortSelected: (SortOption) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onToggleGridView: () -> Unit,
    onAddRecipeClick: () -> Unit,
    onOpenTxtDialog: () -> Unit,
    onOpenSocialWebImport: () -> Unit = onOpenTxtDialog,
    onOpenScanner: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onRecipeLongClick: (Recipe) -> Unit = {},
    onToggleFavorite: (String) -> Unit = {},
    onEditRecipe: (Recipe) -> Unit = {},
    onDuplicateRecipe: (String) -> Unit = {},
    onDeleteRecipe: (String) -> Unit = {},
    onReorderRecipes: (String, String) -> Unit = { _, _ -> },
    onChangeRecipeCategory: (String, RecipeCategory) -> Unit = { _, _ -> },
    onPlanRecipeInLine: (Recipe) -> Unit = {},
    onMoveCategoryOrder: (Int, Int) -> Unit,
    onSyncRemoteServer: (String, (Int, () -> Unit) -> Unit, (String) -> Unit) -> Unit,
    onImportRecipe: (Recipe) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dragController = LocalGlobalDragController.current
    val activeRecipeDrag = dragController.activePayload as? DragPayload.RecipeDrag
    val catDropBounds = remember { mutableStateMapOf<RecipeCategory, Rect>() }
    val recipeDropBounds = remember { mutableStateMapOf<String, Rect>() }
    var hoveredCatDrop by remember { mutableStateOf<RecipeCategory?>(null) }
    var hoveredRecipeDropId by remember { mutableStateOf<String?>(null) }

    var showSortMenu by remember { mutableStateOf(false) }
    var showCategoryReorderDialog by remember { mutableStateOf(false) }
    var showSyncDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var onlyFavoritesFilter by remember { mutableStateOf(false) }
    var onlyQuickPrepFilter by remember { mutableStateOf(false) }
    var contextMenuRecipe by remember { mutableStateOf<Recipe?>(null) }
    var recipePendingDelete by remember { mutableStateOf<Recipe?>(null) }

    var studioPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                studioPhotoUri = uri
            }
        }
    )

    // Sync state
    var remoteServerIpInput by remember(settings.remoteServerIp) {
        mutableStateOf(settings.remoteServerIp.ifBlank { "192.168.1.100:8080" })
    }
    var pendingSyncCount by remember { mutableStateOf<Int?>(null) }
    var pendingSyncAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val displayedRecipes = remember(recipes, allRecipes, onlyFavoritesFilter, onlyQuickPrepFilter) {
        val baseList = if (onlyFavoritesFilter) {
            allRecipes.filter { it.isFavorite }
        } else {
            recipes
        }
        if (onlyQuickPrepFilter) baseList.filter { it.prepTimeMinutes in 1..20 } else baseList
    }
    val favoriteCount = remember(allRecipes) { allRecipes.count { it.isFavorite } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RicetteDarkBg)
    ) {
        // Subtle Ambient Top Glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(RicetteAmbientHeaderBrush)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal Top Header: ONLY "Ricettario" + Search + ONE unified menu button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ricettario",
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleSearch,
                        modifier = Modifier.testTag("search_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isSearchOpen) Icons.Default.Clear else Icons.Default.Search,
                            contentDescription = "Cerca",
                            tint = if (isSearchOpen) RicetteGreenPrimary else RicetteTextSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.testTag("add_recipe_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Menu",
                                tint = RicetteTextPrimary,
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            modifier = Modifier
                                .background(RicetteSurfaceHighlight)
                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(14.dp))
                        ) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = RicetteGreenPrimary) },
                                text = { Text("Nuova ricetta", color = RicetteTextPrimary, fontWeight = FontWeight.Bold) },
                                onClick = { showMoreMenu = false; onAddRecipeClick() }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = RicetteGreenPrimary) },
                                text = { Text("Foto / OCR", color = RicetteTextPrimary) },
                                onClick = { showMoreMenu = false; onOpenScanner() }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.CloudDownload, contentDescription = null, tint = RicetteGreenPrimary) },
                                text = { Text("Link / Web", color = RicetteTextPrimary) },
                                onClick = { showMoreMenu = false; onOpenSocialWebImport() }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, tint = RicetteTextSecondary) },
                                text = { Text("Importa / Esporta .TXT", color = RicetteTextPrimary) },
                                onClick = { showMoreMenu = false; onOpenTxtDialog() }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = RicetteGreenPrimary) },
                                text = { Text("Filtri & Categorie", color = RicetteTextPrimary) },
                                onClick = { showMoreMenu = false; showFilterSheet = true }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, tint = RicetteTextSecondary) },
                                text = { Text("Ordina: ${sortOption.displayName}", color = RicetteTextPrimary) },
                                onClick = { showMoreMenu = false; showSortMenu = true }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isGridView) Icons.Default.ViewList else Icons.Default.GridView,
                                        contentDescription = null,
                                        tint = RicetteTextSecondary
                                    )
                                },
                                text = { Text(if (isGridView) "Vista lista" else "Vista griglia", color = RicetteTextPrimary) },
                                onClick = { showMoreMenu = false; onToggleGridView() }
                            )
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            modifier = Modifier
                                .background(RicetteSurfaceHighlight)
                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(12.dp))
                        ) {
                            SortOption.values().forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.displayName,
                                            color = if (option == sortOption) RicetteGreenPrimary else RicetteTextPrimary,
                                            fontWeight = if (option == sortOption) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = { onSortSelected(option); showSortMenu = false }
                                )
                            }
                        }
                    }
                }
            }

            // Expandable Search Field
            AnimatedVisibility(
                visible = isSearchOpen,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChanged,
                        placeholder = {
                            Text(
                                text = "Cerca titolo, ingrediente, partita...",
                                color = RicetteTextMuted,
                                fontSize = 14.sp
                            )
                        },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = RicetteGreenPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChanged("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Cancella",
                                        tint = RicetteTextMuted
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RicetteSurfaceHighlight,
                            unfocusedContainerColor = RicetteSurfaceHighlight,
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary,
                            cursorColor = RicetteGreenPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recipe_search_input")
                    )
                }
            }

            // Show compact dismissible pill ONLY when a filter is active
            if (onlyFavoritesFilter || selectedCategory != RecipeCategory.TUTTE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val label = if (onlyFavoritesFilter) "Preferite" else selectedCategory.displayName
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(RicetteGreenTint)
                            .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                            .clickable {
                                onlyFavoritesFilter = false
                                onCategorySelected(RecipeCategory.TUTTE)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(label, color = RicetteGreenPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.Clear, contentDescription = "Azzera filtro", tint = RicetteGreenPrimary, modifier = Modifier.size(14.dp))
                    }
                }
            }

            // Category drop-zone strip shown ONLY while dragging a recipe
            AnimatedVisibility(
                visible = activeRecipeDrag != null,
                enter = fadeIn(tween(140)) + expandVertically(tween(160)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(140))
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(RecipeCategory.values().filter { it != RecipeCategory.TUTTE }) { cat ->
                        val isHover = hoveredCatDrop == cat
                        Box(
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    catDropBounds[cat] = coords.boundsInRoot()
                                }
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isHover) RicetteGreenPrimary else RicetteGreenTint)
                                .border(
                                    width = if (isHover) 2.dp else 1.dp,
                                    color = RicetteGreenPrimary,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = cat.displayName,
                                color = if (isHover) Color.Black else RicetteGreenPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            if (showFilterSheet) {
                AlertDialog(
                    onDismissRequest = { showFilterSheet = false },
                    containerColor = RicetteCardBg,
                    title = { Text("Filtri", color = RicetteTextPrimary, fontWeight = FontWeight.ExtraBold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (onlyFavoritesFilter) RicetteGoldAccent.copy(alpha = 0.18f) else RicetteSurfaceHighlight)
                                    .clickable {
                                        onlyFavoritesFilter = !onlyFavoritesFilter
                                        showFilterSheet = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Preferite", color = if (onlyFavoritesFilter) RicetteGoldAccent else RicetteTextPrimary, fontWeight = FontWeight.Bold)
                                Text("$favoriteCount", color = RicetteTextMuted, fontFamily = JetBrainsMono, fontSize = 12.sp)
                            }
                            RecipeCategory.values().forEach { cat ->
                                val isSel = !onlyFavoritesFilter && cat == selectedCategory
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) RicetteGreenTint else RicetteSurfaceHighlight)
                                        .clickable {
                                            onlyFavoritesFilter = false
                                            onCategorySelected(cat)
                                            showFilterSheet = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(cat.displayName, color = if (isSel) RicetteGreenPrimary else RicetteTextPrimary, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showFilterSheet = false; showCategoryReorderDialog = true }) {
                            Text("Ordine", color = RicetteGreenPrimary)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showFilterSheet = false }) {
                            Text("Chiudi", color = RicetteTextSecondary)
                        }
                    }
                )
            }


            // Recipe List / Grid
            if (displayedRecipes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(RicetteGreenTint)
                                .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestaurantMenu,
                                contentDescription = null,
                                tint = RicetteGreenPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (onlyFavoritesFilter) "Nessuna ricetta tra le preferite" else "Nessuna ricetta in questa partita",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Importa schede tecniche da foto, scansiona da galleria o crea una nuova preparazione.",
                            color = RicetteTextSecondary,
                            fontSize = 13.5.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Da Galleria Foto", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            Button(
                                onClick = onAddRecipeClick,
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                                border = androidx.compose.foundation.BorderStroke(1.dp, RicetteCardBorder),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = RicetteTextPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Nuova Scheda", color = RicetteTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                androidx.compose.foundation.layout.BoxWithConstraints(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val isWideScreen = maxWidth >= 600.dp
                    if (isGridView) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 165.dp),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 100.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(displayedRecipes, key = { it.id }) { recipe ->
                                var origin by remember(recipe.id) { mutableStateOf(Offset.Zero) }
                                var pt by remember(recipe.id) { mutableStateOf(Offset.Zero) }
                                val isDragged = activeRecipeDrag?.recipe?.id == recipe.id
                                val isDropTarget = hoveredRecipeDropId == recipe.id && activeRecipeDrag?.recipe?.id != recipe.id

                                GmailSwipeContainer(
                                    itemKey = recipe.id,
                                    cornerRadius = 18.dp,
                                    onSwipeEdit = { onEditRecipe(recipe) },
                                    onSwipeDeleteRequest = { recipePendingDelete = recipe },
                                    modifier = Modifier
                                        .animateItem()
                                        .onGloballyPositioned { coords ->
                                            origin = coords.positionInRoot()
                                            recipeDropBounds[recipe.id] = coords.boundsInRoot()
                                        }
                                ) { swipeMod ->
                                    Box(
                                        modifier = swipeMod
                                            .alpha(if (isDragged) 0.32f else 1f)
                                            .then(
                                                if (isDropTarget) Modifier.border(2.dp, RicetteGreenPrimary, RoundedCornerShape(18.dp)) else Modifier
                                            )
                                            .pointerInput(recipe.id) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = { startOffset ->
                                                        pt = startOffset
                                                        dragController.start(DragPayload.RecipeDrag(recipe), origin + startOffset)
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        pt += dragAmount
                                                        val rootPt = origin + pt
                                                        dragController.move(rootPt)
                                                        if (dragController.hoveredTab != null) {
                                                            hoveredCatDrop = null
                                                            hoveredRecipeDropId = null
                                                        } else {
                                                            val cHit = catDropBounds.entries.firstOrNull { (_, r) -> r.contains(rootPt) }?.key
                                                            hoveredCatDrop = cHit
                                                            hoveredRecipeDropId = if (cHit == null) {
                                                                recipeDropBounds.entries.firstOrNull { (id, r) -> id != recipe.id && r.contains(rootPt) }?.key
                                                            } else null
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        val cTarget = hoveredCatDrop
                                                        val rTarget = hoveredRecipeDropId
                                                        val handled = dragController.end()
                                                        if (!handled) {
                                                            when {
                                                                cTarget != null && cTarget != recipe.category -> {
                                                                    onChangeRecipeCategory(recipe.id, cTarget)
                                                                    Toast.makeText(context, "Spostata in ${cTarget.displayName}", Toast.LENGTH_SHORT).show()
                                                                }
                                                                rTarget != null -> onReorderRecipes(recipe.id, rTarget)
                                                            }
                                                        }
                                                        hoveredCatDrop = null
                                                        hoveredRecipeDropId = null
                                                    },
                                                    onDragCancel = {
                                                        dragController.cancel()
                                                        hoveredCatDrop = null
                                                        hoveredRecipeDropId = null
                                                    }
                                                )
                                            }
                                    ) {
                                        RecipeGridCard(
                                            recipe = recipe,
                                            onClick = { onRecipeClick(recipe.id) },
                                            onLongClick = { contextMenuRecipe = recipe },
                                            onToggleFavorite = { onToggleFavorite(recipe.id) }
                                        )
                                    }
                                }
                            }
                        }
                    } else if (isWideScreen) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 320.dp),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 100.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(displayedRecipes, key = { it.id }) { recipe ->
                                var origin by remember(recipe.id) { mutableStateOf(Offset.Zero) }
                                var pt by remember(recipe.id) { mutableStateOf(Offset.Zero) }
                                val isDragged = activeRecipeDrag?.recipe?.id == recipe.id
                                val isDropTarget = hoveredRecipeDropId == recipe.id && activeRecipeDrag?.recipe?.id != recipe.id

                                GmailSwipeContainer(
                                    itemKey = recipe.id,
                                    cornerRadius = 18.dp,
                                    onSwipeEdit = { onEditRecipe(recipe) },
                                    onSwipeDeleteRequest = { recipePendingDelete = recipe },
                                    modifier = Modifier
                                        .animateItem()
                                        .onGloballyPositioned { coords ->
                                            origin = coords.positionInRoot()
                                            recipeDropBounds[recipe.id] = coords.boundsInRoot()
                                        }
                                ) { swipeMod ->
                                    Box(
                                        modifier = swipeMod
                                            .alpha(if (isDragged) 0.32f else 1f)
                                            .then(
                                                if (isDropTarget) Modifier.border(2.dp, RicetteGreenPrimary, RoundedCornerShape(18.dp)) else Modifier
                                            )
                                            .pointerInput(recipe.id) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = { startOffset ->
                                                        pt = startOffset
                                                        dragController.start(DragPayload.RecipeDrag(recipe), origin + startOffset)
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        pt += dragAmount
                                                        val rootPt = origin + pt
                                                        dragController.move(rootPt)
                                                        if (dragController.hoveredTab != null) {
                                                            hoveredCatDrop = null
                                                            hoveredRecipeDropId = null
                                                        } else {
                                                            val cHit = catDropBounds.entries.firstOrNull { (_, r) -> r.contains(rootPt) }?.key
                                                            hoveredCatDrop = cHit
                                                            hoveredRecipeDropId = if (cHit == null) {
                                                                recipeDropBounds.entries.firstOrNull { (id, r) -> id != recipe.id && r.contains(rootPt) }?.key
                                                            } else null
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        val cTarget = hoveredCatDrop
                                                        val rTarget = hoveredRecipeDropId
                                                        val handled = dragController.end()
                                                        if (!handled) {
                                                            when {
                                                                cTarget != null && cTarget != recipe.category -> {
                                                                    onChangeRecipeCategory(recipe.id, cTarget)
                                                                    Toast.makeText(context, "Spostata in ${cTarget.displayName}", Toast.LENGTH_SHORT).show()
                                                                }
                                                                rTarget != null -> onReorderRecipes(recipe.id, rTarget)
                                                            }
                                                        }
                                                        hoveredCatDrop = null
                                                        hoveredRecipeDropId = null
                                                    },
                                                    onDragCancel = {
                                                        dragController.cancel()
                                                        hoveredCatDrop = null
                                                        hoveredRecipeDropId = null
                                                    }
                                                )
                                            }
                                    ) {
                                        RecipeListCard(
                                            recipe = recipe,
                                            onClick = { onRecipeClick(recipe.id) },
                                            onLongClick = { contextMenuRecipe = recipe },
                                            onToggleFavorite = { onToggleFavorite(recipe.id) }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 100.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(displayedRecipes, key = { it.id }) { recipe ->
                                var origin by remember(recipe.id) { mutableStateOf(Offset.Zero) }
                                var pt by remember(recipe.id) { mutableStateOf(Offset.Zero) }
                                val isDragged = activeRecipeDrag?.recipe?.id == recipe.id
                                val isDropTarget = hoveredRecipeDropId == recipe.id && activeRecipeDrag?.recipe?.id != recipe.id

                                GmailSwipeContainer(
                                    itemKey = recipe.id,
                                    cornerRadius = 18.dp,
                                    onSwipeEdit = { onEditRecipe(recipe) },
                                    onSwipeDeleteRequest = { recipePendingDelete = recipe },
                                    modifier = Modifier
                                        .animateItem()
                                        .onGloballyPositioned { coords ->
                                            origin = coords.positionInRoot()
                                            recipeDropBounds[recipe.id] = coords.boundsInRoot()
                                        }
                                ) { swipeMod ->
                                    Box(
                                        modifier = swipeMod
                                            .alpha(if (isDragged) 0.32f else 1f)
                                            .then(
                                                if (isDropTarget) Modifier.border(2.dp, RicetteGreenPrimary, RoundedCornerShape(18.dp)) else Modifier
                                            )
                                            .pointerInput(recipe.id) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = { startOffset ->
                                                        pt = startOffset
                                                        dragController.start(DragPayload.RecipeDrag(recipe), origin + startOffset)
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        pt += dragAmount
                                                        val rootPt = origin + pt
                                                        dragController.move(rootPt)
                                                        if (dragController.hoveredTab != null) {
                                                            hoveredCatDrop = null
                                                            hoveredRecipeDropId = null
                                                        } else {
                                                            val cHit = catDropBounds.entries.firstOrNull { (_, r) -> r.contains(rootPt) }?.key
                                                            hoveredCatDrop = cHit
                                                            hoveredRecipeDropId = if (cHit == null) {
                                                                recipeDropBounds.entries.firstOrNull { (id, r) -> id != recipe.id && r.contains(rootPt) }?.key
                                                            } else null
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        val cTarget = hoveredCatDrop
                                                        val rTarget = hoveredRecipeDropId
                                                        val handled = dragController.end()
                                                        if (!handled) {
                                                            when {
                                                                cTarget != null && cTarget != recipe.category -> {
                                                                    onChangeRecipeCategory(recipe.id, cTarget)
                                                                    Toast.makeText(context, "Spostata in ${cTarget.displayName}", Toast.LENGTH_SHORT).show()
                                                                }
                                                                rTarget != null -> onReorderRecipes(recipe.id, rTarget)
                                                            }
                                                        }
                                                        hoveredCatDrop = null
                                                        hoveredRecipeDropId = null
                                                    },
                                                    onDragCancel = {
                                                        dragController.cancel()
                                                        hoveredCatDrop = null
                                                        hoveredRecipeDropId = null
                                                    }
                                                )
                                            }
                                    ) {
                                        RecipeListCard(
                                            recipe = recipe,
                                            onClick = { onRecipeClick(recipe.id) },
                                            onLongClick = { contextMenuRecipe = recipe },
                                            onToggleFavorite = { onToggleFavorite(recipe.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Contextual Quick Actions Bottom Sheet on Recipe Card
        contextMenuRecipe?.let { targetRecipe ->
            val liveRecipe = allRecipes.find { it.id == targetRecipe.id } ?: targetRecipe
            RecipeContextMenuSheet(
                recipe = liveRecipe,
                onDismiss = { contextMenuRecipe = null },
                onToggleFavorite = { onToggleFavorite(liveRecipe.id) },
                onPlanInLine = { onPlanRecipeInLine(liveRecipe) },
                onEdit = { onEditRecipe(liveRecipe) },
                onDuplicate = {
                    onDuplicateRecipe(liveRecipe.id)
                    Toast.makeText(context, "Ricetta '${liveRecipe.title}' duplicata!", Toast.LENGTH_SHORT).show()
                },
                onExportTxt = {
                    val txt = TxtRecipeParser.toTxt(liveRecipe)
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, txt)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Esporta Scheda ${liveRecipe.title}"))
                },
                onDelete = {
                    recipePendingDelete = liveRecipe
                }
            )
        }

        recipePendingDelete?.let { delRecipe ->
            AlertDialog(
                onDismissRequest = { recipePendingDelete = null },
                title = { Text("Elimina Ricetta", color = RicetteTextPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Vuoi eliminare definitivamente '${delRecipe.title}' dall'archivio di brigata?",
                        color = RicetteTextSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onDeleteRecipe(delRecipe.id)
                            recipePendingDelete = null
                            Toast.makeText(context, "Ricetta eliminata", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) {
                        Text("Elimina", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { recipePendingDelete = null }) {
                        Text("Annulla", color = RicetteTextMuted)
                    }
                },
                containerColor = RicetteCardBg
            )
        }

        // Dialog: Reorder Categories & Sections Manually
        if (showCategoryReorderDialog) {
            Dialog(onDismissRequest = { showCategoryReorderDialog = false }) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Riorganizza Ordine Partite", fontFamily = PlusJakartaSans, color = RicetteTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Sposta le sezioni con le frecce per dare priorità alla tua linea:", color = RicetteTextMuted, fontSize = 12.sp)

                        Spacer(modifier = Modifier.height(14.dp))

                        LazyColumn(modifier = Modifier.height(240.dp)) {
                            items(settings.categoryOrder.size) { index ->
                                val catName = settings.categoryOrder[index]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(RicetteSurfaceHighlight)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${index + 1}. $catName", color = RicetteTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Row {
                                        IconButton(
                                            onClick = { if (index > 0) onMoveCategoryOrder(index, index - 1) },
                                            enabled = index > 0,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Sposta Su", tint = if (index > 0) RicetteGreenPrimary else RicetteTextMuted)
                                        }
                                        IconButton(
                                            onClick = { if (index < settings.categoryOrder.size - 1) onMoveCategoryOrder(index, index + 1) },
                                            enabled = index < settings.categoryOrder.size - 1,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Sposta Giù", tint = if (index < settings.categoryOrder.size - 1) RicetteGreenPrimary else RicetteTextMuted)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { showCategoryReorderDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salva Ordine", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Dialog: Remote Server Sync
        if (showSyncDialog) {
            Dialog(onDismissRequest = { showSyncDialog = false }) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Sync, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Sincronizza Server Cucina", fontFamily = PlusJakartaSans, color = RicetteTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Inserisci l'indirizzo IP del dispositivo Android che fa da server per scaricare le ricette aggiornate:",
                            color = RicetteTextSecondary,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = remoteServerIpInput,
                            onValueChange = { remoteServerIpInput = it },
                            label = { Text("Indirizzo IP Server (es. 192.168.1.45:8080)", color = RicetteTextMuted) },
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

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(
                                onClick = { showSyncDialog = false },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Annulla", color = RicetteTextMuted)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onSyncRemoteServer(
                                        remoteServerIpInput,
                                        { count, action ->
                                            pendingSyncCount = count
                                            pendingSyncAction = action
                                            showSyncDialog = false
                                        },
                                        { err ->
                                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                        }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Verifica & Connetti", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Automatic / Explicit Sync Confirmation Dialog
        if (pendingSyncCount != null) {
            AlertDialog(
                onDismissRequest = { pendingSyncCount = null },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = RicetteGreenPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Server Cucina Rilevato", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Text("Trovate $pendingSyncCount ricette aggiornate sul server.\n\nVuoi sincronizzarle e salvarle in memoria locale su questo dispositivo per poterle consultare anche offline?")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            pendingSyncAction?.invoke()
                            Toast.makeText(context, "✅ $pendingSyncCount ricette sincronizzate e salvate in memoria locale!", Toast.LENGTH_LONG).show()
                            pendingSyncCount = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary)
                    ) {
                        Text("Sincronizza e Salva", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingSyncCount = null }) {
                        Text("Ignora", color = RicetteTextMuted)
                    }
                },
                containerColor = RicetteCardBg
            )
        }

        studioPhotoUri?.let { uri ->
            PhotoCropOcrStudioDialog(
                imageUri = uri,
                onDismiss = { studioPhotoUri = null },
                onRecipeConfirmed = { newRecipe ->
                    onImportRecipe(newRecipe)
                    studioPhotoUri = null
                    Toast.makeText(context, "Ricetta '${newRecipe.title}' importata e corretta!", Toast.LENGTH_LONG).show()
                }
            )
        }
    }
}
