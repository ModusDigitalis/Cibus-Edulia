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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    onPlanRecipeInLine: (Recipe) -> Unit = {},
    onMoveCategoryOrder: (Int, Int) -> Unit,
    onSyncRemoteServer: (String, (Int, () -> Unit) -> Unit, (String) -> Unit) -> Unit,
    onImportRecipe: (Recipe) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSortMenu by remember { mutableStateOf(false) }
    var showCategoryReorderDialog by remember { mutableStateOf(false) }
    var showSyncDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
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
    val quickPrepCount = remember(allRecipes) { allRecipes.count { it.prepTimeMinutes in 1..20 } }
    val activeStationsCount = remember(allRecipes) { allRecipes.map { it.station }.distinct().size }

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
            // Top Bar Header (1:1 with ios_webapp.html screenRecipes)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(RicetteGreenTint)
                            .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.3f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(RicetteGreenPrimary)
                        )
                        Text(
                            text = "Sincronizzato Live",
                            fontFamily = PlusJakartaSans,
                            color = RicetteGreenPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = settings.restaurantName.ifBlank { "Cibus Edulia" },
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Archivio Gastronomico • ${settings.chefName}",
                        color = RicetteTextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    // Search Squircle Button
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSearchOpen) RicetteGreenTint else RicetteCardBg)
                            .border(
                                1.dp,
                                if (isSearchOpen) RicetteGreenPrimary else RicetteCardBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(onClick = onToggleSearch)
                            .testTag("search_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSearchOpen) Icons.Default.Clear else Icons.Default.Search,
                            contentDescription = "Cerca ricette",
                            tint = if (isSearchOpen) RicetteGreenPrimary else RicetteTextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Social / Web Link Import Squircle Button
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RicetteGreenTint)
                            .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenSocialWebImport)
                            .testTag("social_web_import_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = "Importa da Link o Web",
                            tint = RicetteGreenPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // OCR Camera Scanner Squircle Button
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RicetteCardBg)
                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenScanner)
                            .testTag("home_scanner_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scanner OCR",
                            tint = RicetteTextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // .TXT Import/Export Squircle Button
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RicetteCardBg)
                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenTxtDialog)
                            .testTag("remote_sync_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = "Importa o Esporta .TXT",
                            tint = RicetteTextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Add Recipe Squircle Button (Primary Fill)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .shadow(6.dp, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(RicettePrimaryButtonBrush)
                            .clickable(onClick = onAddRecipeClick)
                            .testTag("add_recipe_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Nuova Ricetta",
                            tint = Color.Black,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Expandable Search Field
            AnimatedVisibility(
                visible = isSearchOpen,
                enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                exit = fadeOut(tween(160)) + shrinkVertically(tween(200))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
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

            // Compact Inline 4-Column Quick Executive Summary Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. Ricette Totali
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(RicetteCardBg)
                        .border(
                            1.dp,
                            if (!onlyFavoritesFilter && !onlyQuickPrepFilter && selectedCategory == RecipeCategory.TUTTE) RicetteGreenPrimary else RicetteCardBorder,
                            RoundedCornerShape(11.dp)
                        )
                        .clickable {
                            onlyFavoritesFilter = false
                            onlyQuickPrepFilter = false
                            onCategorySelected(RecipeCategory.TUTTE)
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${allRecipes.size}",
                        fontFamily = PlusJakartaSans,
                        color = RicetteGreenPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "SCHEDE",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 2. Preferite ★
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (onlyFavoritesFilter) RicetteGoldAccent.copy(alpha = 0.14f) else RicetteCardBg)
                        .border(
                            1.dp,
                            if (onlyFavoritesFilter) RicetteGoldAccent else RicetteCardBorder,
                            RoundedCornerShape(11.dp)
                        )
                        .clickable { onlyFavoritesFilter = !onlyFavoritesFilter }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$favoriteCount",
                        fontFamily = PlusJakartaSans,
                        color = RicetteGoldAccent,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "★ PREF.",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 3. Rapide ≤20m ⚡
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (onlyQuickPrepFilter) RicetteGreenTint else RicetteCardBg)
                        .border(
                            1.dp,
                            if (onlyQuickPrepFilter) RicetteGreenPrimary else RicetteCardBorder,
                            RoundedCornerShape(11.dp)
                        )
                        .clickable { onlyQuickPrepFilter = !onlyQuickPrepFilter }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$quickPrepCount",
                        fontFamily = PlusJakartaSans,
                        color = RicetteGreenPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "⚡ ≤20M",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 4. Partite Attive
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(RicetteCardBg)
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(11.dp))
                        .clickable { showCategoryReorderDialog = true }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$activeStationsCount",
                        fontFamily = PlusJakartaSans,
                        color = Color(0xFF38BDF8),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "PARTITE",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Horizontal Rounded-Full Category Chips Row (1:1 with .chip in ios_webapp.html)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allCats = RecipeCategory.values().toList()
                    val ordered = settings.categoryOrder.mapNotNull { name ->
                        allCats.find { it.displayName.equals(name, ignoreCase = true) }
                    } + allCats.filterNot { cat -> settings.categoryOrder.any { it.equals(cat.displayName, ignoreCase = true) } }

                    items(ordered) { category ->
                        val isSelected = !onlyFavoritesFilter && category == selectedCategory
                        val catCount = remember(allRecipes, category) {
                            if (category == RecipeCategory.TUTTE) allRecipes.size
                            else allRecipes.count { it.category == category }
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isSelected) RicettePrimaryButtonBrush
                                    else Brush.horizontalGradient(listOf(RicetteCardBg, RicetteCardBg))
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) RicetteGreenPrimary else RicetteCardBorder,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .clickable {
                                    onlyFavoritesFilter = false
                                    onCategorySelected(category)
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                .testTag("category_chip_${category.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = category.displayName,
                                fontFamily = PlusJakartaSans,
                                color = if (isSelected) Color.Black else RicetteTextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (isSelected) Color.Black.copy(alpha = 0.2f)
                                        else RicetteSurfaceHighlight
                                    )
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$catCount",
                                    fontFamily = JetBrainsMono,
                                    color = if (isSelected) Color.Black else RicetteTextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = { showCategoryReorderDialog = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "Riorganizza Categorie", tint = RicetteTextMuted, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Subheader: Category title + Grid toggle + Sort dropdown
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            onlyFavoritesFilter -> "Ricette Preferite (${displayedRecipes.size})"
                            selectedCategory == RecipeCategory.TUTTE -> "Tutte le schede (${displayedRecipes.size})"
                            else -> "${selectedCategory.displayName} (${displayedRecipes.size})"
                        },
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextPrimary,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tocca per aprire la scheda • Tieni premuto per azioni",
                        color = RicetteTextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Grid / List Toggle Button
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RicetteCardBg)
                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleGridView)
                            .testTag("view_mode_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isGridView) Icons.Default.ViewList else Icons.Default.GridView,
                            contentDescription = "Cambia vista",
                            tint = RicetteTextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Sort Dropdown Button
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(RicetteCardBg)
                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(10.dp))
                                .clickable { showSortMenu = true }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("sort_menu_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sortOption.displayName,
                                fontFamily = PlusJakartaSans,
                                color = RicetteGreenPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = null,
                                tint = RicetteGreenPrimary,
                                modifier = Modifier.size(15.dp)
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
                                            fontSize = 14.sp,
                                            fontWeight = if (option == sortOption) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        onSortSelected(option)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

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
                                RecipeGridCard(
                                    recipe = recipe,
                                    onClick = { onRecipeClick(recipe.id) },
                                    onLongClick = { contextMenuRecipe = recipe },
                                    onToggleFavorite = { onToggleFavorite(recipe.id) },
                                    modifier = Modifier.animateItem()
                                )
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
                                RecipeListCard(
                                    recipe = recipe,
                                    onClick = { onRecipeClick(recipe.id) },
                                    onLongClick = { contextMenuRecipe = recipe },
                                    onToggleFavorite = { onToggleFavorite(recipe.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 100.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(displayedRecipes, key = { it.id }) { recipe ->
                                RecipeListCard(
                                    recipe = recipe,
                                    onClick = { onRecipeClick(recipe.id) },
                                    onLongClick = { contextMenuRecipe = recipe },
                                    onToggleFavorite = { onToggleFavorite(recipe.id) },
                                    modifier = Modifier.animateItem()
                                )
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
