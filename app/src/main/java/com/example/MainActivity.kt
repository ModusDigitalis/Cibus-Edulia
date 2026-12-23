package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import android.widget.Toast
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.DragPayload
import com.example.ui.components.GlobalDragController
import com.example.ui.components.GlobalDragOverlayPill
import com.example.ui.components.KitchenToolsBottomSheet
import com.example.ui.components.LocalGlobalDragController
import com.example.ui.components.RicetteBottomBar
import com.example.ui.screens.AddEditRecipeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocalServerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RecipeDetailScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.ShoppingListScreen
import com.example.ui.screens.TablesScreen
import com.example.ui.screens.TxtDialogMode
import com.example.ui.screens.TxtImportExportDialog
import com.example.ui.screens.WeeklyPlannerScreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteBlueFab
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteDarkBg
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextMuted
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.theme.RicetteTextSecondary
import com.example.ui.viewmodel.MainNavigationTab
import com.example.ui.viewmodel.RecipeViewModel

class MainActivity : ComponentActivity() {
    private val pendingSharedText = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractSharedTextFromIntent(intent)
        runCatching { deleteSharedPreferences("cibus_ads_prefs") }
        enableEdgeToEdge()
        setContent {
            val viewModel: RecipeViewModel = viewModel()
            val settings by viewModel.settings.collectAsState()
            val incomingShare by pendingSharedText.collectAsState()

            LaunchedEffect(incomingShare) {
                if (!incomingShare.isNullOrBlank()) {
                    viewModel.handleIncomingSharedText(incomingShare!!)
                    pendingSharedText.value = null
                }
            }

            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
            MyApplicationTheme(
                fontSize = settings.fontSize,
                customBgHex = settings.customBgHex,
                customCardHex = settings.customCardHex,
                customSurfaceHex = settings.customSurfaceHex,
                customBorderHex = settings.customBorderHex,
                customPrimaryHex = settings.customPrimaryHex,
                customTextPrimaryHex = settings.customTextPrimaryHex,
                customTextSecondaryHex = settings.customTextSecondaryHex
            ) {
                RicetteApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedTextFromIntent(intent)
    }

    private fun extractSharedTextFromIntent(intent: android.content.Intent?) {
        if (intent?.action == android.content.Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val sharedText = intent.getStringExtra(android.content.Intent.EXTRA_TEXT)
            val sharedSubject = intent.getStringExtra(android.content.Intent.EXTRA_SUBJECT)
            val combined = listOfNotNull(sharedSubject?.takeIf { it.isNotBlank() }, sharedText?.takeIf { it.isNotBlank() })
                .joinToString("\n")
                .trim()
            if (combined.isNotBlank()) {
                pendingSharedText.value = combined
                intent.removeExtra(android.content.Intent.EXTRA_TEXT)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RicetteApp(
    viewModel: RecipeViewModel = viewModel()
) {
    val activeTab by viewModel.activeTab.collectAsState()
    val recipes by viewModel.filteredRecipes.collectAsState()
    val allRecipes by viewModel.allRecipes.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val calendarDays by viewModel.calendarDays.collectAsState()
    val namedTimers by viewModel.namedTimers.collectAsState()
    val timerPresets by viewModel.timerPresets.collectAsState()
    val shoppingItems by viewModel.shoppingItems.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSearchOpen by viewModel.isSearchOpen.collectAsState()
    val isGridView by viewModel.isGridView.collectAsState()
    val selectedRecipeId by viewModel.selectedRecipeId.collectAsState()
    val editingRecipe by viewModel.editingRecipe.collectAsState()

    val showAddRecipeDialog by viewModel.showAddRecipeDialog.collectAsState()
    val showTxtDialog by viewModel.showTxtDialog.collectAsState()
    val txtDialogInitialMode by viewModel.txtDialogInitialMode.collectAsState()
    val sharedSocialText by viewModel.sharedSocialText.collectAsState()
    val showKitchenTools by viewModel.showKitchenTools.collectAsState()
    val timerState by viewModel.timerState.collectAsState()

    val isServerRunning by viewModel.isServerRunning.collectAsState()
    val serverIp by viewModel.serverIp.collectAsState()
    val serverSyncPrompt by viewModel.serverSyncPrompt.collectAsState()
    val isScanningSubnet by viewModel.isScanningSubnet.collectAsState()
    var isScannerOpen by remember { mutableStateOf(false) }
    var isProfileOpen by remember { mutableStateOf(false) }

    // Combined tools / server sub-tab selector (Default to SETTINGS so Impostazioni opens immediately)
    var toolsSubTab by remember { mutableStateOf("SETTINGS") } // "SETTINGS", "SERVER", "TABELLE"

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val selectedRecipe = selectedRecipeId?.let { id ->
        allRecipes.find { it.id == id }
    }

    // Back handling
    if (editingRecipe != null) {
        BackHandler { viewModel.closeEditRecipe() }
    } else if (selectedRecipe != null) {
        BackHandler { viewModel.closeRecipeDetail() }
    } else if (showAddRecipeDialog) {
        BackHandler { viewModel.closeAddRecipe() }
    } else if (isScannerOpen) {
        BackHandler { isScannerOpen = false }
    } else if (isProfileOpen) {
        BackHandler { isProfileOpen = false }
    } else if (activeTab != MainNavigationTab.PLANNER) {
        BackHandler { viewModel.selectTab(MainNavigationTab.PLANNER) }
    }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val dragController = remember { GlobalDragController() }

    LaunchedEffect(dragController, context, haptic) {
        dragController.onHapticTick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        dragController.onCrossTabDrop = { targetTab, payload ->
            when (payload) {
                is DragPayload.TaskDrag -> when (targetTab) {
                    MainNavigationTab.SHOPPING -> {
                        viewModel.copyTaskToShopping(payload.task)
                        Toast.makeText(context, "Aggiunto in Lista spesa", Toast.LENGTH_SHORT).show()
                    }
                    MainNavigationTab.RECIPES -> {
                        viewModel.copyTaskToNewRecipe(payload.task)
                        Toast.makeText(context, "Nuova ricetta precompilata", Toast.LENGTH_SHORT).show()
                    }
                    else -> {}
                }
                is DragPayload.RecipeDrag -> when (targetTab) {
                    MainNavigationTab.SHOPPING -> {
                        val added = viewModel.importShoppingFromRecipe(payload.recipe, payload.recipe.servings)
                        val msg = if (added > 0) "$added ingredienti copiati in Lista spesa" else "Ingredienti già presenti / uniti"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    MainNavigationTab.PLANNER -> {
                        viewModel.copyRecipeToTask(payload.recipe)
                        Toast.makeText(context, "Aggiunta al To-Do", Toast.LENGTH_SHORT).show()
                    }
                    else -> {}
                }
                is DragPayload.ShoppingDrag -> when (targetTab) {
                    MainNavigationTab.PLANNER -> {
                        viewModel.copyShoppingItemToTask(payload.item)
                        Toast.makeText(context, "Aggiunto al To-Do", Toast.LENGTH_SHORT).show()
                    }
                    else -> {}
                }
                is DragPayload.IngredientDrag -> when (targetTab) {
                    MainNavigationTab.SHOPPING -> {
                        viewModel.copyIngredientToShopping(
                            name = payload.name,
                            amount = payload.amount,
                            unit = payload.unit,
                            note = payload.note,
                            sourceRecipeTitle = payload.sourceRecipeTitle
                        )
                        Toast.makeText(context, "${payload.name} copiato in Lista spesa", Toast.LENGTH_SHORT).show()
                    }
                    else -> {}
                }
            }
        }
    }

    CompositionLocalProvider(LocalGlobalDragController provides dragController) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RicetteDarkBg)
            .onGloballyPositioned { coords ->
                dragController.rootOrigin = coords.positionInRoot()
            }
    ) {
        Scaffold(
            bottomBar = {
                if (selectedRecipe == null && !showAddRecipeDialog && editingRecipe == null && !isScannerOpen && !isProfileOpen) {
                    RicetteBottomBar(
                        currentTab = activeTab,
                        onTabSelected = { tab -> viewModel.selectTab(tab) },
                        dragController = dragController
                    )
                }
            },
            containerColor = RicetteDarkBg,
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = paddingValues.calculateBottomPadding())
                    .statusBarsPadding()
            ) {
                val currentScreenStateKey = when {
                    editingRecipe != null -> "EDIT_${editingRecipe?.id}"
                    selectedRecipe != null -> "DETAIL_${selectedRecipe.id}"
                    showAddRecipeDialog -> "ADD"
                    isScannerOpen -> "SCANNER"
                    isProfileOpen -> "PROFILE"
                    else -> "TAB_${activeTab.name}"
                }

                AnimatedContent(
                    targetState = currentScreenStateKey,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.985f, animationSpec = tween(220, easing = FastOutSlowInEasing)))
                            .togetherWith(fadeOut(animationSpec = tween(150)))
                    },
                    label = "mainScreenTransition"
                ) { _ ->
                    when {
                        editingRecipe != null -> {
                            AddEditRecipeScreen(
                                recipeToEdit = editingRecipe,
                                onDismiss = { viewModel.closeEditRecipe() },
                                onSaveRecipe = { updated -> viewModel.updateRecipe(updated) }
                            )
                        }

                        selectedRecipe != null -> {
                            RecipeDetailScreen(
                                recipe = selectedRecipe,
                            onBackClick = { viewModel.closeRecipeDetail() },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onDeleteRecipe = { viewModel.deleteRecipe(it) },
                            onStartTimer = { title, minutes ->
                                viewModel.startTimer(title, minutes)
                                viewModel.openKitchenTools()
                            },
                            onEditRecipe = { recipe ->
                                viewModel.openEditRecipe(recipe)
                            },
                            onUpdateRecipe = { updated ->
                                viewModel.updateRecipe(updated)
                            },
                            onDuplicateRecipe = { id ->
                                viewModel.duplicateRecipe(id)
                            },
                            onPlanRecipeInLine = { recipe, portions, day, shift, assignedTo ->
                                viewModel.addTaskFromRecipe(
                                    recipe = recipe,
                                    portions = portions,
                                    day = day,
                                    shift = shift,
                                    assignedTo = assignedTo,
                                    priority = com.example.model.TaskPriority.ALTA
                                )
                            }
                        )
                    }

                    showAddRecipeDialog -> {
                        AddEditRecipeScreen(
                            onDismiss = { viewModel.closeAddRecipe() },
                            onSaveRecipe = { newRecipe -> viewModel.addRecipe(newRecipe) }
                        )
                    }

                    isScannerOpen -> {
                        ScannerScreen(
                            onImportRecipe = { imported ->
                                viewModel.importRecipe(imported)
                                isScannerOpen = false
                                viewModel.openRecipeDetail(imported.id)
                            },
                            onBackClick = { isScannerOpen = false }
                        )
                    }

                    isProfileOpen -> {
                        ProfileScreen(
                            recipes = allRecipes,
                            settings = settings,
                            onUpdateSettings = { viewModel.updateSettings(it) },
                            onOpenLocalServer = {
                                isProfileOpen = false
                                viewModel.selectTab(MainNavigationTab.SERVER_TOOLS)
                                toolsSubTab = "SERVER"
                            },
                            onOpenTxtDialog = {
                                isProfileOpen = false
                                viewModel.openTxtDialog()
                            },
                            onClearAllData = { viewModel.clearAllAppData() }
                        )
                    }

                    else -> {
                        when (activeTab) {
                            MainNavigationTab.RECIPES -> {
                                HomeScreen(
                                    recipes = recipes,
                                    allRecipes = allRecipes,
                                    settings = settings,
                                    selectedCategory = selectedCategory,
                                    sortOption = sortOption,
                                    searchQuery = searchQuery,
                                    isSearchOpen = isSearchOpen,
                                    isGridView = isGridView,
                                    onCategorySelected = { viewModel.selectCategory(it) },
                                    onSortSelected = { viewModel.setSortOption(it) },
                                    onSearchQueryChanged = { viewModel.setSearchQuery(it) },
                                    onToggleSearch = { viewModel.toggleSearch() },
                                    onToggleGridView = { viewModel.toggleGridView() },
                                    onAddRecipeClick = { viewModel.openAddRecipe() },
                                    onOpenTxtDialog = { viewModel.openTxtDialog() },
                                    onOpenSocialWebImport = { viewModel.openSocialWebImportDialog() },
                                    onOpenScanner = { isScannerOpen = true },
                                    onRecipeClick = { id -> viewModel.openRecipeDetail(id) },
                                    onRecipeLongClick = { recipe -> viewModel.openRecipeDetail(recipe.id) },
                                    onToggleFavorite = { id -> viewModel.toggleFavorite(id) },
                                    onEditRecipe = { recipe -> viewModel.openEditRecipe(recipe) },
                                    onDuplicateRecipe = { id -> viewModel.duplicateRecipe(id) },
                                    onDeleteRecipe = { id -> viewModel.deleteRecipe(id) },
                                    onReorderRecipes = { fromId, toId -> viewModel.reorderRecipes(fromId, toId) },
                                    onChangeRecipeCategory = { id, cat -> viewModel.changeRecipeCategory(id, cat) },
                                    onPlanRecipeInLine = { recipe -> viewModel.openRecipeDetail(recipe.id) },
                                    onMoveCategoryOrder = { from, to -> viewModel.moveCategoryOrder(from, to) },
                                    onSyncRemoteServer = { ip, onPrompt, onError ->
                                        viewModel.syncFromRemoteServer(ip, onPrompt, onError)
                                    },
                                    onImportRecipe = { viewModel.importRecipe(it) }
                                )
                            }

                            MainNavigationTab.PLANNER -> {
                                WeeklyPlannerScreen(
                                    tasks = tasks,
                                    calendarDays = calendarDays,
                                    todoColors = settings.todoColors,
                                    onToggleTask = { viewModel.toggleTask(it) },
                                    onDeleteTask = { viewModel.deleteTask(it) },
                                    onAddTask = { viewModel.addKitchenTask(it) },
                                    onUpdateTask = { viewModel.updateTask(it) },
                                    onRescheduleTask = { id, dateIso, day ->
                                        viewModel.rescheduleTaskToDate(id, dateIso, day)
                                    },
                                    onReorderTasks = { fromId, toId -> viewModel.reorderTasks(fromId, toId) },
                                    onSelectedDateChanged = { dateIso -> viewModel.setSelectedPlannerDateIso(dateIso) },
                                    onToggleWorkDay = { dateIso -> viewModel.toggleWorkDay(dateIso) },
                                    onSetDayEvent = { dateIso, title -> viewModel.setDayEvent(dateIso, title) }
                                )
                            }

                            MainNavigationTab.SHOPPING -> {
                                ShoppingListScreen(
                                    items = shoppingItems,
                                    recipes = allRecipes,
                                    onAddItem = { name, qty, cat, note ->
                                        viewModel.addShoppingItem(name, qty, cat, note)
                                    },
                                    onUpdateItem = { viewModel.updateShoppingItem(it) },
                                    onToggleItem = { viewModel.toggleShoppingItem(it) },
                                    onDeleteItem = { viewModel.deleteShoppingItem(it) },
                                    onReorderItems = { fromId, toId -> viewModel.reorderShoppingItems(fromId, toId) },
                                    onMoveItemToCategory = { id, cat -> viewModel.moveShoppingItemToCategory(id, cat) },
                                    onClearChecked = { viewModel.clearCheckedShoppingItems() },
                                    onClearAll = { viewModel.clearAllShoppingItems() },
                                    onImportFromRecipe = { recipe, servings ->
                                        viewModel.importShoppingFromRecipe(recipe, servings)
                                    },
                                    onImportFromPlanner = { onlyPending ->
                                        viewModel.importShoppingFromPlanner(onlyPending)
                                    },
                                    onExportTxt = { viewModel.exportShoppingTxt() }
                                )
                            }

                            MainNavigationTab.SERVER_TOOLS -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // iOS Segmented Sub-Tab Switcher (Impostazioni first for clarity!)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val tabs = listOf(
                                            Triple("SETTINGS", "Aspetto", Icons.Outlined.Tune),
                                            Triple("SERVER", "Rete", Icons.Outlined.Dns),
                                            Triple("TABELLE", "Calcoli", Icons.Outlined.Calculate)
                                        )
                                        tabs.forEach { (key, label, icon) ->
                                            val isSel = toolsSubTab == key
                                            val bg by animateColorAsState(
                                                targetValue = if (isSel) RicetteGreenTint else RicetteSurfaceHighlight,
                                                label = "subTabBg"
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(bg)
                                                    .border(
                                                        width = 1.dp,
                                                        color = if (isSel) RicetteGreenPrimary else RicetteCardBorder,
                                                        shape = RoundedCornerShape(14.dp)
                                                    )
                                                    .clickable { toolsSubTab = key }
                                                    .padding(vertical = 11.dp, horizontal = 6.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = if (isSel) RicetteGreenPrimary else RicetteTextSecondary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = label,
                                                    fontFamily = PlusJakartaSans,
                                                    color = if (isSel) RicetteGreenPrimary else RicetteTextPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    AnimatedContent(
                                        targetState = toolsSubTab,
                                        transitionSpec = {
                                            fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing))
                                                .togetherWith(fadeOut(animationSpec = tween(140)))
                                        },
                                        label = "toolsSubTabTransition"
                                    ) { currentSubTab ->
                                        when (currentSubTab) {
                                            "SERVER" -> {
                                                LocalServerScreen(
                                                    isServerRunning = isServerRunning,
                                                    serverIp = serverIp,
                                                    port = viewModel.serverPort,
                                                    onToggleServer = { start -> viewModel.toggleLocalServer(start) },
                                                    settings = settings,
                                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                                    onSyncRemoteServer = { ip, onPrompt, onError ->
                                                        viewModel.syncFromRemoteServer(ip, onPrompt, onError)
                                                    },
                                                    onScanSubnet = { onResult -> viewModel.scanSubnetForKitchenServer(onResult) },
                                                    isScanningSubnet = isScanningSubnet,
                                                    onOpenTxtDialog = { viewModel.openTxtDialog() }
                                                )
                                            }
                                            "TABELLE" -> {
                                                TablesScreen()
                                            }
                                            "SETTINGS" -> {
                                                ProfileScreen(
                                                    recipes = allRecipes,
                                                    settings = settings,
                                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                                    onOpenLocalServer = { toolsSubTab = "SERVER" },
                                                    onOpenTxtDialog = { viewModel.openTxtDialog() },
                                                    onClearAllData = { viewModel.clearAllAppData() }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            MainNavigationTab.PROFILE -> {
                                ProfileScreen(
                                    recipes = allRecipes,
                                    settings = settings,
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                    onOpenLocalServer = {
                                        viewModel.selectTab(MainNavigationTab.SERVER_TOOLS)
                                        toolsSubTab = "SERVER"
                                    },
                                    onOpenTxtDialog = { viewModel.openTxtDialog() },
                                    onClearAllData = { viewModel.clearAllAppData() }
                                )
                            }
                        }
                    }
                }
                }

                // Restored Floating Blue Timer FAB (opens classic single quick timer)
                val showFloatingTimerFab = selectedRecipe == null &&
                    !showAddRecipeDialog &&
                    editingRecipe == null &&
                    !isScannerOpen &&
                    !isProfileOpen
                if (showFloatingTimerFab) {
                    val isTimerActive = timerState.isRunning || timerState.isFinished
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 18.dp, bottom = 14.dp)
                            .size(56.dp)
                            .shadow(10.dp, RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                when {
                                    timerState.isFinished -> Color(0xFFEF4444)
                                    isTimerActive -> RicetteGreenPrimary
                                    else -> RicetteBlueFab
                                }
                            )
                            .clickable { viewModel.openKitchenTools() }
                            .testTag("blue_kitchen_tools_fab"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isTimerActive && timerState.remainingSeconds > 0) {
                            val mins = timerState.remainingSeconds / 60
                            val secs = timerState.remainingSeconds % 60
                            Text(
                                text = String.format(java.util.Locale.US, "%d:%02d", mins, secs),
                                fontFamily = JetBrainsMono,
                                color = Color.Black,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = "Timer",
                                tint = Color.Black,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }

        // Txt & Social/Web Import/Export Dialog
        if (showTxtDialog) {
            TxtImportExportDialog(
                initialMode = txtDialogInitialMode,
                initialSharedText = sharedSocialText,
                recipesToExport = allRecipes,
                onImportRecipe = { imported ->
                    viewModel.importRecipe(imported)
                    viewModel.openRecipeDetail(imported.id)
                },
                onDismiss = { viewModel.closeTxtDialog() }
            )
        }

        // Kitchen Tools Modal Bottom Sheet (Timer, Presets)
        if (showKitchenTools) {
            KitchenToolsBottomSheet(
                timerState = timerState,
                onStartTimer = { title, mins -> viewModel.startTimer(title, mins) },
                onPauseTimer = { viewModel.pauseTimer() },
                onResumeTimer = { viewModel.resumeTimer() },
                onResetTimer = { viewModel.resetTimer() },
                onAdjustTimerSeconds = { delta -> viewModel.adjustTimerSeconds(delta) },
                onDismiss = { viewModel.closeKitchenTools() },
                sheetState = sheetState
            )
        }

        // Automatic Sync Prompt from Unused Android Server
        serverSyncPrompt?.let { prompt ->
            val context = androidx.compose.ui.platform.LocalContext.current
            AlertDialog(
                onDismissRequest = { viewModel.dismissServerSyncPrompt() },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = RicetteGreenPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Server Cucina Rilevato", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column {
                        Text(
                            text = "Rilevate ${prompt.recipeCount} ricette disponibili sul Server Cucina (${prompt.serverUrl}):",
                            color = RicetteTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        prompt.recipeTitles.take(4).forEach { t ->
                            Text("• $t", color = RicetteGreenPrimary, fontSize = 13.sp)
                        }
                        if (prompt.recipeTitles.size > 4) {
                            Text("... ed altre ${prompt.recipeTitles.size - 4} ricette", color = RicetteTextMuted, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Vuoi salvarle automaticamente nella memoria di questo dispositivo per consultarle anche offline?",
                            color = RicetteTextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            prompt.onConfirm()
                            android.widget.Toast.makeText(context, "✅ ${prompt.recipeCount} ricette salvate sul dispositivo!", android.widget.Toast.LENGTH_LONG).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary)
                    ) {
                        Text("Salva sul Dispositivo", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissServerSyncPrompt() }) {
                        Text("Più tardi", color = RicetteTextMuted)
                    }
                },
                containerColor = RicetteCardBg
            )
        }
        GlobalDragOverlayPill(controller = dragController)
    }
    }
}
