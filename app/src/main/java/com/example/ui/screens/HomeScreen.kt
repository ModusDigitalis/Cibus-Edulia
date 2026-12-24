package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.TxtRecipeParser
import com.example.model.DefaultRecipeCategories
import com.example.model.KitchenSettings
import com.example.model.Recipe
import com.example.model.RecipeCategory
import com.example.model.SortOption
import com.example.ui.components.CategoryManagerDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DragPayload
import com.example.ui.components.GmailSwipeContainer
import com.example.ui.components.LocalGlobalDragController
import com.example.ui.components.MacroCategoryHeaderRow
import com.example.ui.components.PhotoCropOcrStudioDialog
import com.example.ui.components.RecipeContextMenuSheet
import com.example.ui.components.RecipeGridCard
import com.example.ui.components.RecipeListCard
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteAmbientHeaderBrush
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
    onAddRecipeInCategory: (String) -> Unit = { onAddRecipeClick() },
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
    onChangeRecipeCustomCategory: (String, String) -> Unit = { _, _ -> },
    onPlanRecipeInLine: (Recipe) -> Unit = {},
    onMoveCategoryOrder: (Int, Int) -> Unit,
    onAddCustomCategory: (String) -> Unit = {},
    onRenameCustomCategory: (String, String) -> Unit = { _, _ -> },
    onDeleteCustomCategory: (String) -> Unit = {},
    onSyncRemoteServer: (String, (Int, () -> Unit) -> Unit, (String) -> Unit) -> Unit,
    onImportRecipe: (Recipe) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dragController = LocalGlobalDragController.current
    val activeRecipeDrag = dragController.activePayload as? DragPayload.RecipeDrag

    val catDropBounds = remember { mutableStateMapOf<String, Rect>() }
    val recipeDropBounds = remember { mutableStateMapOf<String, Rect>() }
    var hoveredCatDrop by remember { mutableStateOf<String?>(null) }
    var hoveredRecipeDropId by remember { mutableStateOf<String?>(null) }

    // Macro reorder drag state
    var draggedMacroIdx by remember { mutableStateOf<Int?>(null) }
    var hoveredMacroIdx by remember { mutableStateOf<Int?>(null) }
    val macroHeaderBounds = remember { mutableStateMapOf<Int, Rect>() }

    // Accordion macro expansion + per-macro search state
    val expandedMacros = remember { mutableStateMapOf<String, Boolean>() }
    val macroSearchOpen = remember { mutableStateMapOf<String, Boolean>() }
    val macroSearchQueries = remember { mutableStateMapOf<String, String>() }

    var showSortMenu by remember { mutableStateOf(false) }
    var showCategoryManagerDialog by remember { mutableStateOf(false) }
    var showSyncDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var contextMenuRecipe by remember { mutableStateOf<Recipe?>(null) }
    var recipePendingDelete by remember { mutableStateOf<Recipe?>(null) }

    var editingMacroName by remember { mutableStateOf<String?>(null) }
    var editingMacroInput by remember { mutableStateOf("") }
    var macroPendingDelete by remember { mutableStateOf<String?>(null) }

    var studioPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) studioPhotoUri = uri
        }
    )

    var remoteServerIpInput by remember(settings.remoteServerIp) {
        mutableStateOf(settings.remoteServerIp.ifBlank { "192.168.1.100:8080" })
    }
    var pendingSyncCount by remember { mutableStateOf<Int?>(null) }
    var pendingSyncAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val categories = remember(settings.categoryOrder, allRecipes) {
        DefaultRecipeCategories.normalizedList(
            settings.categoryOrder + allRecipes.map { it.effectiveCategoryName }
        )
    }

    val sortedAllRecipes = remember(allRecipes, sortOption) {
        when (sortOption) {
            SortOption.MANUALE -> allRecipes
            SortOption.RECENTI -> allRecipes.sortedByDescending { it.createdAt }
            SortOption.ALFABETICO -> allRecipes.sortedBy { it.title.lowercase() }
        }
    }

    val isGeneralSearchActive = searchQuery.isNotBlank()
    val generalMatches = remember(sortedAllRecipes, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else sortedAllRecipes.filter { r ->
            r.title.lowercase().contains(q) ||
                r.effectiveCategoryName.lowercase().contains(q) ||
                r.ingredients.any { it.name.lowercase().contains(q) }
        }
    }

    fun fallbackCategoryFor(name: String): RecipeCategory = when (name.trim().uppercase()) {
        "ANTIPASTI" -> RecipeCategory.ANTIPASTI
        "PRIMI" -> RecipeCategory.PRIMI
        "SECONDI" -> RecipeCategory.SECONDI
        "CONTORNI" -> RecipeCategory.CONTORNI
        "LIEVITATI" -> RecipeCategory.LIEVITATI
        "BASI", "BASI & FONDI" -> RecipeCategory.BASI
        else -> if (name.contains("dolc", ignoreCase = true)) RecipeCategory.DOLCI else RecipeCategory.PRIMI
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RicetteDarkBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(RicetteAmbientHeaderBrush)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Header: "Ricettario" | [Search] [+] [MoreVert]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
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
                    // General search button placed immediately to the LEFT of "+"
                    IconButton(
                        onClick = onToggleSearch,
                        modifier = Modifier.testTag("search_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isSearchOpen) Icons.Default.Clear else Icons.Default.Search,
                            contentDescription = "Cerca in tutto il ricettario",
                            tint = if (isSearchOpen) RicetteGreenPrimary else RicetteTextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Primary "+" button for adding a new recipe
                    IconButton(
                        onClick = onAddRecipeClick,
                        modifier = Modifier.testTag("add_recipe_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(RicetteGreenPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Nuova ricetta",
                                tint = RicetteOnPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.testTag("recipes_more_menu_button")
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
                                leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = RicetteGreenPrimary) },
                                text = { Text("Categorie", color = RicetteTextPrimary, fontWeight = FontWeight.Bold) },
                                onClick = { showMoreMenu = false; showCategoryManagerDialog = true }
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
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, tint = RicetteTextSecondary) },
                                text = { Text(sortOption.displayName, color = RicetteTextPrimary) },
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

            // Expandable General Search Field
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
                                text = "Cerca titolo, categoria, ingrediente...",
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

            // Body: either general search results OR customizable macro accordion
            if (isGeneralSearchActive) {
                if (generalMatches.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = RicetteTextMuted,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Nessuna ricetta trovata",
                                fontFamily = PlusJakartaSans,
                                color = RicetteTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isWideScreen = maxWidth >= 600.dp
                        if (isGridView) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 165.dp),
                                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 100.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(generalMatches, key = { "gs_${it.id}" }) { recipe ->
                                    GmailSwipeContainer(
                                        itemKey = "gs_${recipe.id}",
                                        cornerRadius = 18.dp,
                                        onSwipeEdit = { onEditRecipe(recipe) },
                                        onSwipeDeleteRequest = { recipePendingDelete = recipe },
                                        modifier = Modifier.animateItem()
                                    ) { swipeMod ->
                                        Box(modifier = swipeMod) {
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
                                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 100.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(generalMatches, key = { "gsw_${it.id}" }) { recipe ->
                                    GmailSwipeContainer(
                                        itemKey = "gsw_${recipe.id}",
                                        cornerRadius = 18.dp,
                                        onSwipeEdit = { onEditRecipe(recipe) },
                                        onSwipeDeleteRequest = { recipePendingDelete = recipe },
                                        modifier = Modifier.animateItem()
                                    ) { swipeMod ->
                                        Box(modifier = swipeMod) {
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
                                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 100.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(generalMatches, key = { "gsl_${it.id}" }) { recipe ->
                                    GmailSwipeContainer(
                                        itemKey = "gsl_${recipe.id}",
                                        cornerRadius = 18.dp,
                                        onSwipeEdit = { onEditRecipe(recipe) },
                                        onSwipeDeleteRequest = { recipePendingDelete = recipe },
                                        modifier = Modifier.animateItem()
                                    ) { swipeMod ->
                                        Box(modifier = swipeMod) {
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
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    categories.forEachIndexed { catIdx, catName ->
                        val catRecipesAll = sortedAllRecipes.filter {
                            it.effectiveCategoryName.equals(catName, ignoreCase = true)
                        }
                        val isExpanded = expandedMacros[catName] == true
                        val isMacroSearchOpen = macroSearchOpen[catName] == true
                        val macroQuery = macroSearchQueries[catName].orEmpty()
                        val filteredCatRecipes = if (macroQuery.isBlank()) {
                            catRecipesAll
                        } else {
                            val mq = macroQuery.trim().lowercase()
                            catRecipesAll.filter { r ->
                                r.title.lowercase().contains(mq) ||
                                    r.ingredients.any { it.name.lowercase().contains(mq) }
                            }
                        }

                        item(key = "macro_hdr_$catName") {
                            var macroOrigin by remember(catName) { mutableStateOf(Offset.Zero) }
                            var macroPt by remember(catName) { mutableStateOf(Offset.Zero) }
                            val isCatHovered = hoveredCatDrop == catName
                            val isMacroDragged = draggedMacroIdx == catIdx
                            val isMacroDropTarget = hoveredMacroIdx == catIdx && draggedMacroIdx != null && draggedMacroIdx != catIdx

                            GmailSwipeContainer(
                                itemKey = "macro_swipe_$catName",
                                cornerRadius = 16.dp,
                                onSwipeEdit = {
                                    editingMacroName = catName
                                    editingMacroInput = catName
                                },
                                onSwipeDeleteRequest = {
                                    macroPendingDelete = catName
                                },
                                modifier = Modifier
                                    .animateItem()
                                    .onGloballyPositioned { coords ->
                                        macroOrigin = coords.positionInRoot()
                                        catDropBounds[catName] = coords.boundsInRoot()
                                        macroHeaderBounds[catIdx] = coords.boundsInRoot()
                                    }
                            ) { swipeMod ->
                                Box(
                                    modifier = swipeMod
                                        .alpha(if (isMacroDragged) 0.35f else 1f)
                                        .then(
                                            if (isCatHovered || isMacroDropTarget) {
                                                Modifier.border(2.dp, RicetteGreenPrimary, RoundedCornerShape(16.dp))
                                            } else Modifier
                                        )
                                        .pointerInput(catIdx, categories.size) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { start ->
                                                    macroPt = start
                                                    draggedMacroIdx = catIdx
                                                    hoveredMacroIdx = null
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    macroPt += dragAmount
                                                    val rootPt = macroOrigin + macroPt
                                                    hoveredMacroIdx = macroHeaderBounds.entries
                                                        .firstOrNull { (idx, r) -> idx != catIdx && r.contains(rootPt) }
                                                        ?.key
                                                },
                                                onDragEnd = {
                                                    val target = hoveredMacroIdx
                                                    if (target != null && target != catIdx) {
                                                        onMoveCategoryOrder(catIdx, target)
                                                    }
                                                    draggedMacroIdx = null
                                                    hoveredMacroIdx = null
                                                },
                                                onDragCancel = {
                                                    draggedMacroIdx = null
                                                    hoveredMacroIdx = null
                                                }
                                            )
                                        }
                                ) {
                                    MacroCategoryHeaderRow(
                                        name = catName,
                                        count = catRecipesAll.size,
                                        isExpanded = isExpanded,
                                        isSearchOpen = isMacroSearchOpen,
                                        searchQuery = macroQuery,
                                        onToggleExpand = {
                                            val next = !isExpanded
                                            expandedMacros[catName] = next
                                            if (!next) {
                                                macroSearchOpen[catName] = false
                                                macroSearchQueries[catName] = ""
                                            }
                                        },
                                        onToggleSearch = {
                                            val next = !isMacroSearchOpen
                                            macroSearchOpen[catName] = next
                                            if (!next) macroSearchQueries[catName] = ""
                                        },
                                        onSearchQueryChange = { macroSearchQueries[catName] = it },
                                        onAddRecipeInMacro = { onAddRecipeInCategory(catName) }
                                    )
                                }
                            }
                        }

                        if (isExpanded) {
                            if (filteredCatRecipes.isEmpty()) {
                                item(key = "macro_empty_$catName") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, bottom = 6.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(RicetteCardBg.copy(alpha = 0.6f))
                                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (macroQuery.isNotBlank()) "Nessun risultato" else "Nessuna ricetta",
                                            color = RicetteTextMuted,
                                            fontSize = 13.5.sp
                                        )
                                        TextButton(onClick = { onAddRecipeInCategory(catName) }) {
                                            Icon(Icons.Default.Add, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Aggiungi", color = RicetteGreenPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    }
                                }
                            } else if (isGridView) {
                                val rows = filteredCatRecipes.chunked(2)
                                itemsIndexed(rows, key = { rIdx, pair -> "macro_grid_${catName}_${rIdx}_${pair.first().id}" }) { _, pair ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 6.dp, end = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        pair.forEach { recipe ->
                                            Box(modifier = Modifier.weight(1f)) {
                                                GmailSwipeContainer(
                                                    itemKey = "mg_${recipe.id}",
                                                    cornerRadius = 18.dp,
                                                    onSwipeEdit = { onEditRecipe(recipe) },
                                                    onSwipeDeleteRequest = { recipePendingDelete = recipe }
                                                ) { swipeMod ->
                                                    Box(modifier = swipeMod) {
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
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                items(filteredCatRecipes, key = { "ml_${catName}_${it.id}" }) { recipe ->
                                    var origin by remember(recipe.id) { mutableStateOf(Offset.Zero) }
                                    var pt by remember(recipe.id) { mutableStateOf(Offset.Zero) }
                                    val isDragged = activeRecipeDrag?.recipe?.id == recipe.id
                                    val isDropTarget = hoveredRecipeDropId == recipe.id && activeRecipeDrag?.recipe?.id != recipe.id

                                    GmailSwipeContainer(
                                        itemKey = "ml_${recipe.id}",
                                        cornerRadius = 18.dp,
                                        onSwipeEdit = { onEditRecipe(recipe) },
                                        onSwipeDeleteRequest = { recipePendingDelete = recipe },
                                        modifier = Modifier
                                            .animateItem()
                                            .padding(start = 8.dp)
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
                                                                    cTarget != null && !cTarget.equals(recipe.effectiveCategoryName, ignoreCase = true) -> {
                                                                        onChangeRecipeCustomCategory(recipe.id, cTarget)
                                                                        Toast.makeText(context, "Spostata in $cTarget", Toast.LENGTH_SHORT).show()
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

                    // Bottom action: add/manage custom categories
                    item(key = "add_category_footer") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(14.dp))
                                .background(RicetteCardBg.copy(alpha = 0.55f))
                                .clickable { showCategoryManagerDialog = true }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("open_category_manager_button"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = RicetteGreenPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Nuova categoria",
                                color = RicetteGreenPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (allRecipes.isEmpty()) {
                        item(key = "empty_archive_hint") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RestaurantMenu,
                                    contentDescription = null,
                                    tint = RicetteTextMuted,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Aggiungi una ricetta con + o importa da foto",
                                    color = RicetteTextSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                TextButton(onClick = {
                                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Da Galleria Foto", color = RicetteGreenPrimary, fontWeight = FontWeight.Bold)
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
            ConfirmDeleteDialog(
                title = "Elimina ricetta",
                message = "Vuoi eliminare \"${delRecipe.title}\"?",
                onDismiss = { recipePendingDelete = null },
                onConfirm = {
                    onDeleteRecipe(delRecipe.id)
                    recipePendingDelete = null
                    Toast.makeText(context, "Ricetta eliminata", Toast.LENGTH_SHORT).show()
                }
            )
        }

        editingMacroName?.let { oldName ->
            AlertDialog(
                onDismissRequest = { editingMacroName = null },
                containerColor = RicetteCardBg,
                title = { Text("Rinomina categoria", color = RicetteTextPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = editingMacroInput,
                        onValueChange = { editingMacroInput = it },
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
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val clean = editingMacroInput.trim()
                            if (clean.isNotEmpty() && clean != oldName) {
                                val wasExpanded = expandedMacros.remove(oldName) == true
                                if (wasExpanded) expandedMacros[clean] = true
                                onRenameCustomCategory(oldName, clean)
                            }
                            editingMacroName = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary)
                    ) {
                        Text("Salva", color = RicetteOnPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingMacroName = null }) {
                        Text("Annulla", color = RicetteTextSecondary)
                    }
                }
            )
        }

        macroPendingDelete?.let { delName ->
            ConfirmDeleteDialog(
                title = "Elimina categoria",
                message = "Vuoi eliminare \"$delName\"? Le ricette verranno spostate nella prima categoria disponibile.",
                onDismiss = { macroPendingDelete = null },
                onConfirm = {
                    expandedMacros.remove(delName)
                    macroSearchOpen.remove(delName)
                    macroSearchQueries.remove(delName)
                    onDeleteCustomCategory(delName)
                    macroPendingDelete = null
                }
            )
        }

        if (showCategoryManagerDialog) {
            CategoryManagerDialog(
                categories = categories,
                onDismiss = { showCategoryManagerDialog = false },
                onAddCategory = { onAddCustomCategory(it) },
                onRenameCategory = { oldName, newName ->
                    val wasExpanded = expandedMacros.remove(oldName) == true
                    if (wasExpanded) expandedMacros[newName] = true
                    onRenameCustomCategory(oldName, newName)
                },
                onDeleteCategory = { delName ->
                    expandedMacros.remove(delName)
                    macroSearchOpen.remove(delName)
                    macroSearchQueries.remove(delName)
                    onDeleteCustomCategory(delName)
                },
                onMoveCategory = { from, to -> onMoveCategoryOrder(from, to) }
            )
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
                            Text("Sincronizza archivio", fontFamily = PlusJakartaSans, color = RicetteTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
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
                                        { err -> Toast.makeText(context, err, Toast.LENGTH_LONG).show() }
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

        if (pendingSyncCount != null) {
            AlertDialog(
                onDismissRequest = { pendingSyncCount = null },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = RicetteGreenPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Server Rilevato", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Text("Trovate $pendingSyncCount ricette aggiornate sul server.\n\nVuoi sincronizzarle in memoria locale?")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            pendingSyncAction?.invoke()
                            Toast.makeText(context, "$pendingSyncCount ricette sincronizzate", Toast.LENGTH_LONG).show()
                            pendingSyncCount = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary)
                    ) {
                        Text("Sincronizza", color = Color.Black, fontWeight = FontWeight.Bold)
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
                    Toast.makeText(context, "Ricetta '${newRecipe.title}' importata!", Toast.LENGTH_LONG).show()
                }
            )
        }
    }
}
