package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RecipeRepository
import com.example.data.ShoppingListRepository
import com.example.data.StockRepository
import com.example.data.TaskRepository
import com.example.data.TxtRecipeParser
import com.example.model.CalendarDayEntry
import com.example.model.KitchenDayOfWeek
import com.example.model.KitchenSettings
import com.example.model.KitchenShift
import com.example.model.KitchenTask
import com.example.model.NamedKitchenTimer
import com.example.model.Recipe
import com.example.model.RecipeCategory
import com.example.model.ShoppingItem
import com.example.model.SortOption
import com.example.model.StockItem
import com.example.model.TaskPriority
import com.example.model.TimerPreset
import com.example.server.KitchenServerForegroundService
import com.example.server.LocalKitchenServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainNavigationTab {
    PLANNER,
    RECIPES,
    SHOPPING,
    SERVER_TOOLS,
    PROFILE
}

data class TimerState(
    val title: String = "Timer Cucina",
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false
)

data class ServerSyncPrompt(
    val serverUrl: String,
    val recipeCount: Int,
    val recipeTitles: List<String>,
    val onConfirm: () -> Unit
)

class RecipeViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val recipeRepo = RecipeRepository.getInstance(application.applicationContext)
    private val stockRepo = StockRepository.getInstance()
    private val taskRepo = TaskRepository.getInstance(application.applicationContext)
    private val shoppingRepo = ShoppingListRepository.getInstance(application.applicationContext)
    private val prefs = application.getSharedPreferences("kitchen_settings", android.content.Context.MODE_PRIVATE)

    private fun loadSettings(): KitchenSettings {
        val fontSizeName = prefs.getString("font_size", com.example.model.KitchenFontSize.MEDIUM.name) ?: com.example.model.KitchenFontSize.MEDIUM.name
        val fontSize = try { com.example.model.KitchenFontSize.valueOf(fontSizeName) } catch (_: Exception) { com.example.model.KitchenFontSize.MEDIUM }
        val keepScreenOn = prefs.getBoolean("keep_screen_on", true)
        val customBgHex = prefs.getLong("custom_bg_hex", -1L).takeIf { it != -1L } ?: com.example.model.DefaultKitchenPalette.BG_HEX
        val customCardHex = prefs.getLong("custom_card_hex", -1L).takeIf { it != -1L } ?: com.example.model.DefaultKitchenPalette.CARD_HEX
        val customSurfaceHex = prefs.getLong("custom_surface_hex", -1L).takeIf { it != -1L } ?: com.example.model.DefaultKitchenPalette.SURFACE_HEX
        val customBorderHex = prefs.getLong("custom_border_hex", -1L).takeIf { it != -1L } ?: com.example.model.DefaultKitchenPalette.BORDER_HEX
        val customPrimaryHex = prefs.getLong("custom_primary_hex", -1L).takeIf { it != -1L } ?: com.example.model.DefaultKitchenPalette.PRIMARY_HEX
        val customTextPrimaryHex = prefs.getLong("custom_text_primary_hex", -1L).takeIf { it != -1L } ?: com.example.model.DefaultKitchenPalette.TEXT_PRIMARY_HEX
        val customTextSecHex = prefs.getLong("custom_text_sec_hex", -1L).takeIf { it != -1L } ?: com.example.model.DefaultKitchenPalette.TEXT_SECONDARY_HEX
        val restName = prefs.getString("restaurant_name", "") ?: ""
        val chefName = prefs.getString("chef_name", "") ?: ""
        val defaultRemote = "https://modusdigitalis.github.io/cibusedulia/"
        val rawRemote = prefs.getString("remote_server_ip", defaultRemote) ?: defaultRemote
        val remoteIp = when {
            rawRemote == "192.168.1.100:8080" || rawRemote.isBlank() -> defaultRemote
            rawRemote.contains("cibusedulia.github.io", ignoreCase = true) -> {
                prefs.edit().putString("remote_server_ip", defaultRemote).apply()
                defaultRemote
            }
            else -> rawRemote
        }
        val autoSync = prefs.getBoolean("auto_sync", false)
        val lastSyncTs = prefs.getLong("last_sync_ts", 0L)
        val lastSyncCount = prefs.getInt("last_sync_count", 0)
        val showEsp32 = prefs.getBoolean("show_esp32_option", false)
        val rawTodoColors = prefs.getString("todo_colors_json", null)
        val todoColors = if (!rawTodoColors.isNullOrBlank()) {
            try {
                val arr = org.json.JSONArray(rawTodoColors)
                val parsed = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    com.example.model.ToDoColorSlot(
                        index = i,
                        label = o.optString("label", com.example.model.DefaultToDoColors.DEFAULT_SLOTS.getOrNull(i)?.label ?: "Colore ${i + 1}"),
                        colorHex = o.optLong("colorHex", com.example.model.DefaultToDoColors.DEFAULT_SLOTS.getOrNull(i)?.colorHex ?: 0xFF10B981L)
                    )
                }
                com.example.model.DefaultToDoColors.normalized(parsed)
            } catch (_: Exception) {
                com.example.model.DefaultToDoColors.DEFAULT_SLOTS
            }
        } else {
            com.example.model.DefaultToDoColors.DEFAULT_SLOTS
        }

        val rawCatOrder = prefs.getString("category_order_json", null)
        val loadedCatOrder = if (!rawCatOrder.isNullOrBlank()) {
            try {
                val arr = org.json.JSONArray(rawCatOrder)
                com.example.model.DefaultRecipeCategories.normalizedList(
                    (0 until arr.length()).map { arr.optString(it, "") }
                )
            } catch (_: Exception) {
                com.example.model.DefaultRecipeCategories.DEFAULT_LIST
            }
        } else {
            com.example.model.DefaultRecipeCategories.DEFAULT_LIST
        }

        return KitchenSettings(
            restaurantName = restName,
            chefName = chefName,
            customBgHex = customBgHex,
            customCardHex = customCardHex,
            customSurfaceHex = customSurfaceHex,
            customBorderHex = customBorderHex,
            customPrimaryHex = customPrimaryHex,
            customTextPrimaryHex = customTextPrimaryHex,
            customTextSecondaryHex = customTextSecHex,
            fontSize = fontSize,
            keepScreenOn = keepScreenOn,
            categoryOrder = loadedCatOrder,
            remoteServerIp = remoteIp,
            autoSyncOnConnect = autoSync,
            lastSyncTimestamp = lastSyncTs,
            lastSyncedRecipeCount = lastSyncCount,
            showEsp32Option = showEsp32,
            todoColors = todoColors
        )
    }

    private fun saveSettings(s: KitchenSettings) {
        val colorsArr = org.json.JSONArray()
        com.example.model.DefaultToDoColors.normalized(s.todoColors).forEach { slot ->
            colorsArr.put(
                org.json.JSONObject().apply {
                    put("index", slot.index)
                    put("label", slot.label)
                    put("colorHex", slot.colorHex)
                }
            )
        }
        val catOrderArr = org.json.JSONArray()
        com.example.model.DefaultRecipeCategories.normalizedList(s.categoryOrder).forEach { catOrderArr.put(it) }
        prefs.edit()
            .putString("font_size", s.fontSize.name)
            .putBoolean("keep_screen_on", s.keepScreenOn)
            .putLong("custom_bg_hex", s.customBgHex)
            .putLong("custom_card_hex", s.customCardHex)
            .putLong("custom_surface_hex", s.customSurfaceHex)
            .putLong("custom_border_hex", s.customBorderHex)
            .putLong("custom_primary_hex", s.customPrimaryHex)
            .putLong("custom_text_primary_hex", s.customTextPrimaryHex)
            .putLong("custom_text_sec_hex", s.customTextSecondaryHex)
            .putString("restaurant_name", s.restaurantName)
            .putString("chef_name", s.chefName)
            .putString("remote_server_ip", s.remoteServerIp)
            .putBoolean("auto_sync", s.autoSyncOnConnect)
            .putLong("last_sync_ts", s.lastSyncTimestamp)
            .putInt("last_sync_count", s.lastSyncedRecipeCount)
            .putBoolean("show_esp32_option", s.showEsp32Option)
            .putString("category_order_json", catOrderArr.toString())
            .putString("todo_colors_json", colorsArr.toString())
            .apply()
    }

    // Kitchen Settings
    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<KitchenSettings> = _settings.asStateFlow()

    private val localServer = LocalKitchenServer.getInstance(
        context = application.applicationContext,
        recipeRepo = recipeRepo,
        stockRepo = stockRepo,
        taskRepo = taskRepo,
        shoppingRepo = shoppingRepo,
        settingsProvider = { _settings.value },
        onUpdateSettings = { updateSettings(it) }
    )

    init {
        val keepServerAlive = prefs.getBoolean(KitchenServerForegroundService.PREF_SERVER_KEEP_ALIVE, true)
        if (keepServerAlive) {
            KitchenServerForegroundService.start(application.applicationContext)
        }
        ensureMultiTimerLoop()
        startAutoPurgeLoop()
    }

    private fun startAutoPurgeLoop() {
        taskRepo.purgeExpiredCompletedTasks()
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                if (taskRepo.purgeExpiredCompletedTasks() > 0) {
                    localServer.invalidateJsonCache()
                }
            }
        }
    }

    // Navigation & View State (To-Do Linea is first/default landing screen)
    private val _activeTab = MutableStateFlow(MainNavigationTab.PLANNER)
    val activeTab: StateFlow<MainNavigationTab> = _activeTab.asStateFlow()

    private val _selectedRecipeId = MutableStateFlow<String?>(null)
    val selectedRecipeId: StateFlow<String?> = _selectedRecipeId.asStateFlow()

    private val _showAddRecipeDialog = MutableStateFlow(false)
    val showAddRecipeDialog: StateFlow<Boolean> = _showAddRecipeDialog.asStateFlow()

    private val _editingRecipe = MutableStateFlow<Recipe?>(null)
    val editingRecipe: StateFlow<Recipe?> = _editingRecipe.asStateFlow()

    private val _showTxtDialog = MutableStateFlow(false)
    val showTxtDialog: StateFlow<Boolean> = _showTxtDialog.asStateFlow()

    private val _txtDialogInitialMode = MutableStateFlow(com.example.ui.screens.TxtDialogMode.IMPORT)
    val txtDialogInitialMode: StateFlow<com.example.ui.screens.TxtDialogMode> = _txtDialogInitialMode.asStateFlow()

    private val _sharedSocialText = MutableStateFlow<String?>(null)
    val sharedSocialText: StateFlow<String?> = _sharedSocialText.asStateFlow()

    private val _showKitchenTools = MutableStateFlow(false)
    val showKitchenTools: StateFlow<Boolean> = _showKitchenTools.asStateFlow()

    // Recipe filtering & search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchOpen = MutableStateFlow(false)
    val isSearchOpen: StateFlow<Boolean> = _isSearchOpen.asStateFlow()

    private val _selectedCategory = MutableStateFlow(RecipeCategory.TUTTE)
    val selectedCategory: StateFlow<RecipeCategory> = _selectedCategory.asStateFlow()

    private val _sortOption = MutableStateFlow(
        prefs.getString("sort_option", SortOption.RECENTI.name)?.let {
            runCatching { SortOption.valueOf(it) }.getOrNull()
        } ?: SortOption.RECENTI
    )
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _selectedPlannerDateIso = MutableStateFlow(
        com.example.ui.components.calendarTodayIso()
    )
    val selectedPlannerDateIso: StateFlow<String> = _selectedPlannerDateIso.asStateFlow()

    fun setSelectedPlannerDateIso(dateIso: String) {
        _selectedPlannerDateIso.value = dateIso
    }

    private val _isGridView = MutableStateFlow(false)
    val isGridView: StateFlow<Boolean> = _isGridView.asStateFlow()

    // Timer management
    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()
    private var timerJob: Job? = null

    // Server State & Client Sync
    val isServerRunning: StateFlow<Boolean> = localServer.isRunning
    val serverIp: StateFlow<String> = localServer.serverIp
    val serverPort: Int = localServer.port

    private val _serverSyncPrompt = MutableStateFlow<ServerSyncPrompt?>(null)
    val serverSyncPrompt: StateFlow<ServerSyncPrompt?> = _serverSyncPrompt.asStateFlow()

    private val _isScanningSubnet = MutableStateFlow(false)
    val isScanningSubnet: StateFlow<Boolean> = _isScanningSubnet.asStateFlow()

    // Repositories State
    val allRecipes = recipeRepo.recipes
    val stockItems = stockRepo.stockItems
    val tasks = taskRepo.tasks
    val calendarDays: StateFlow<Map<String, CalendarDayEntry>> = taskRepo.calendarDays
    val timerPresets: StateFlow<List<TimerPreset>> = taskRepo.timerPresets
    val namedTimers: StateFlow<List<NamedKitchenTimer>> = taskRepo.namedTimers
    val shoppingItems: StateFlow<List<ShoppingItem>> = shoppingRepo.items
    private var multiTimerJob: Job? = null

    // Filtered recipes
    val filteredRecipes: StateFlow<List<Recipe>> = combine(
        recipeRepo.recipes,
        _searchQuery,
        _selectedCategory,
        _sortOption
    ) { all, query, category, sort ->
        var list = all
        if (category != RecipeCategory.TUTTE) {
            list = list.filter { it.category == category }
        }
        if (query.isNotBlank()) {
            val terms = query.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            list = list.filter { r ->
                terms.all { q ->
                    r.title.lowercase().contains(q) ||
                    r.effectiveCategoryName.lowercase().contains(q) ||
                    r.ingredients.any { ing -> ing.name.lowercase().contains(q) }
                }
            }
        }
        when (sort) {
            SortOption.MANUALE -> list
            SortOption.RECENTI -> list.sortedByDescending { it.createdAt }
            SortOption.ALFABETICO -> list.sortedBy { it.title.lowercase() }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Settings actions
    fun updateSettings(newSettings: KitchenSettings) {
        _settings.value = newSettings
        saveSettings(newSettings)
        localServer.invalidateJsonCache()
    }

    // Navigation actions
    fun selectTab(tab: MainNavigationTab) {
        _activeTab.value = tab
    }

    fun openRecipeDetail(id: String) {
        _selectedRecipeId.value = id
    }

    fun closeRecipeDetail() {
        _selectedRecipeId.value = null
    }

    fun openAddRecipe() {
        _showAddRecipeDialog.value = true
    }

    fun closeAddRecipe() {
        _showAddRecipeDialog.value = false
    }

    fun openEditRecipe(recipe: Recipe) {
        _editingRecipe.value = recipe
    }

    fun closeEditRecipe() {
        _editingRecipe.value = null
    }

    fun updateRecipe(recipe: Recipe) {
        if (recipeRepo.getRecipeById(recipe.id) == null) {
            recipeRepo.addRecipe(recipe)
        } else {
            recipeRepo.updateRecipe(recipe)
        }
        localServer.invalidateJsonCache()
        _editingRecipe.value = null
    }

    fun openTxtDialog(mode: com.example.ui.screens.TxtDialogMode = com.example.ui.screens.TxtDialogMode.IMPORT) {
        _txtDialogInitialMode.value = mode
        _sharedSocialText.value = null
        _showTxtDialog.value = true
    }

    fun openSocialWebImportDialog(prefillText: String? = null) {
        _txtDialogInitialMode.value = com.example.ui.screens.TxtDialogMode.SOCIAL_WEB
        _sharedSocialText.value = prefillText
        _showTxtDialog.value = true
    }

    fun handleIncomingSharedText(sharedText: String) {
        val clean = sharedText.trim()
        if (clean.isBlank()) return
        _selectedRecipeId.value = null
        _editingRecipe.value = null
        _showAddRecipeDialog.value = false
        _txtDialogInitialMode.value = com.example.ui.screens.TxtDialogMode.SOCIAL_WEB
        _sharedSocialText.value = clean
        _showTxtDialog.value = true
    }

    fun closeTxtDialog() {
        _showTxtDialog.value = false
        _sharedSocialText.value = null
    }

    fun openKitchenTools() {
        _showKitchenTools.value = true
    }

    fun closeKitchenTools() {
        _showKitchenTools.value = false
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleSearch() {
        _isSearchOpen.value = !_isSearchOpen.value
        if (!_isSearchOpen.value) _searchQuery.value = ""
    }

    fun selectCategory(category: RecipeCategory) {
        _selectedCategory.value = category
    }

    fun setSortOption(sort: SortOption) {
        _sortOption.value = sort
        prefs.edit().putString("sort_option", sort.name).apply()
    }

    fun toggleGridView() {
        _isGridView.value = !_isGridView.value
    }

    // Recipe CRUD
    fun addRecipe(recipe: Recipe) {
        recipeRepo.addRecipe(recipe)
        closeAddRecipe()
    }

    fun importRecipe(recipe: Recipe) {
        recipeRepo.addRecipe(recipe)
        closeAddRecipe()
    }

    fun clearAllAppData() {
        recipeRepo.clearAllRecipes()
        taskRepo.clearAllTasks()
        stockRepo.clearAllStock()
        shoppingRepo.clearAll()
        val resetSettings = KitchenSettings()
        _settings.value = resetSettings
        saveSettings(resetSettings)
        localServer.invalidateJsonCache()
    }

    // Shopping List actions
    fun addShoppingItem(name: String, quantity: String, category: String, note: String = "") {
        shoppingRepo.addItem(name, quantity, category, note)
        localServer.invalidateJsonCache()
    }

    fun updateShoppingItem(item: ShoppingItem) {
        shoppingRepo.updateItem(item)
        localServer.invalidateJsonCache()
    }

    fun toggleShoppingItem(id: String) {
        shoppingRepo.toggleChecked(id)
        localServer.invalidateJsonCache()
    }

    fun deleteShoppingItem(id: String) {
        shoppingRepo.deleteItem(id)
        localServer.invalidateJsonCache()
    }

    fun clearCheckedShoppingItems() {
        shoppingRepo.clearChecked()
        localServer.invalidateJsonCache()
    }

    fun clearAllShoppingItems() {
        shoppingRepo.clearAll()
        localServer.invalidateJsonCache()
    }

    fun importShoppingFromRecipe(recipe: Recipe, targetServings: Int): Int {
        val count = shoppingRepo.importFromRecipe(recipe, targetServings)
        localServer.invalidateJsonCache()
        return count
    }

    fun importShoppingFromPlanner(onlyPending: Boolean): Int {
        val targetTasks = if (onlyPending) taskRepo.tasks.value.filterNot { it.isCompleted } else taskRepo.tasks.value
        val count = shoppingRepo.importFromPlannerTasks(targetTasks, recipeRepo.recipes.value)
        localServer.invalidateJsonCache()
        return count
    }

    fun exportShoppingTxt(): String = shoppingRepo.exportTxt()

    fun reorderShoppingItems(fromId: String, toId: String) {
        shoppingRepo.reorderItems(fromId, toId)
        localServer.invalidateJsonCache()
    }

    fun moveShoppingItemToCategory(id: String, category: String) {
        shoppingRepo.moveItemToCategory(id, category)
        localServer.invalidateJsonCache()
    }

    fun copyTaskToShopping(task: KitchenTask) {
        shoppingRepo.addItem(
            name = task.title,
            quantity = "",
            category = shoppingRepo.guessCategoryForName(task.title),
            note = "Da To-Do"
        )
        localServer.invalidateJsonCache()
    }

    fun copyTaskToNewRecipe(task: KitchenTask) {
        val draft = Recipe(
            id = java.util.UUID.randomUUID().toString(),
            title = task.title,
            category = RecipeCategory.PRIMI,
            prepTimeMinutes = task.estimatedMinutes.coerceAtLeast(10),
            servings = task.portions.coerceAtLeast(1),
            description = task.notes,
            ingredients = emptyList(),
            steps = emptyList()
        )
        _editingRecipe.value = draft
        _activeTab.value = MainNavigationTab.RECIPES
    }

    fun copyRecipeToTask(recipe: Recipe, dateIso: String = _selectedPlannerDateIso.value) {
        val day = com.example.ui.components.isoToKitchenDay(dateIso)
        taskRepo.addTaskFromRecipe(
            recipe = recipe,
            portions = recipe.servings,
            day = day,
            shift = KitchenShift.MISE_EN_PLACE,
            assignedTo = "",
            priority = TaskPriority.MEDIA,
            dateIso = dateIso
        )
        localServer.invalidateJsonCache()
    }

    fun copyShoppingItemToTask(item: ShoppingItem, dateIso: String = _selectedPlannerDateIso.value) {
        val day = com.example.ui.components.isoToKitchenDay(dateIso)
        val qty = if (item.quantity.isNotBlank()) " (${item.quantity})" else ""
        taskRepo.addTask(
            KitchenTask(
                id = java.util.UUID.randomUUID().toString(),
                title = "Comprare ${item.name}$qty",
                dayOfWeek = day,
                dateIso = dateIso
            )
        )
        localServer.invalidateJsonCache()
    }

    fun copyIngredientToShopping(
        name: String,
        amount: Double,
        unit: String,
        note: String?,
        sourceRecipeTitle: String
    ) {
        val qtyStr = if (amount > 0.0) {
            val fmt = if (amount >= 100.0 || amount % 1.0 == 0.0) {
                String.format(java.util.Locale.US, "%.0f", amount)
            } else {
                String.format(java.util.Locale.US, "%.1f", amount)
            }
            "$fmt $unit".trim()
        } else ""
        shoppingRepo.addItem(
            name = name,
            quantity = qtyStr,
            category = shoppingRepo.guessCategoryForName(name),
            note = note.orEmpty(),
            sourceRecipeTitle = sourceRecipeTitle
        )
        localServer.invalidateJsonCache()
    }

    fun reorderRecipes(fromId: String, toId: String) {
        if (_sortOption.value != SortOption.MANUALE) {
            // Freeze current displayed order into repo before applying manual swap
            val orderedIds = filteredRecipes.value.map { it.id }
            if (orderedIds.isNotEmpty()) {
                val byId = recipeRepo.recipes.value.associateBy { it.id }
                val currentOrdered = orderedIds.mapNotNull { byId[it] } +
                    recipeRepo.recipes.value.filter { it.id !in orderedIds }
                // Apply move sequentially via reorderRecipes
                val fromIdx = currentOrdered.indexOfFirst { it.id == fromId }
                val toIdx = currentOrdered.indexOfFirst { it.id == toId }
                if (fromIdx >= 0 && toIdx >= 0) {
                    setSortOption(SortOption.MANUALE)
                    recipeRepo.reorderRecipes(fromId, toId)
                    localServer.invalidateJsonCache()
                    return
                }
            }
            setSortOption(SortOption.MANUALE)
        }
        recipeRepo.reorderRecipes(fromId, toId)
        localServer.invalidateJsonCache()
    }

    fun deleteRecipe(id: String) {
        recipeRepo.deleteRecipe(id)
        if (_selectedRecipeId.value == id) _selectedRecipeId.value = null
        localServer.invalidateJsonCache()
    }

    fun toggleFavorite(id: String) {
        recipeRepo.toggleFavorite(id)
    }

    fun duplicateRecipe(recipeId: String) {
        val orig = recipeRepo.getRecipeById(recipeId) ?: return
        val duplicate = orig.copy(
            id = java.util.UUID.randomUUID().toString(),
            title = "${orig.title} (Variante)",
            createdAt = System.currentTimeMillis()
        )
        recipeRepo.addRecipe(duplicate)
    }

    fun changeRecipeCategory(recipeId: String, newCategory: RecipeCategory) {
        val orig = recipeRepo.getRecipeById(recipeId) ?: return
        recipeRepo.updateRecipe(orig.copy(category = newCategory, customCategory = newCategory.displayName))
        localServer.invalidateJsonCache()
    }

    fun changeRecipeCustomCategory(recipeId: String, categoryName: String) {
        val clean = com.example.model.DefaultRecipeCategories.normalizeName(categoryName)
        if (clean.isEmpty()) return
        val orig = recipeRepo.getRecipeById(recipeId) ?: return
        val mapped = RecipeCategory.values().find { it.displayName.equals(clean, ignoreCase = true) } ?: orig.category
        recipeRepo.updateRecipe(orig.copy(category = mapped, customCategory = clean))
        localServer.invalidateJsonCache()
    }

    fun addCustomCategory(name: String) {
        val clean = com.example.model.DefaultRecipeCategories.normalizeName(name)
        if (clean.isEmpty()) return
        val current = com.example.model.DefaultRecipeCategories.normalizedList(_settings.value.categoryOrder).toMutableList()
        if (current.none { it.equals(clean, ignoreCase = true) }) {
            current.add(clean)
            val updated = _settings.value.copy(categoryOrder = current)
            _settings.value = updated
            saveSettings(updated)
            localServer.invalidateJsonCache()
        }
    }

    fun renameCustomCategory(oldName: String, newName: String) {
        val cleanNew = com.example.model.DefaultRecipeCategories.normalizeName(newName)
        if (cleanNew.isEmpty()) return
        val current = com.example.model.DefaultRecipeCategories.normalizedList(_settings.value.categoryOrder).toMutableList()
        val idx = current.indexOfFirst { it.equals(oldName, ignoreCase = true) }
        if (idx >= 0) {
            if (current.any { it.equals(cleanNew, ignoreCase = true) && !it.equals(oldName, ignoreCase = true) }) return
            current[idx] = cleanNew
        } else if (current.none { it.equals(cleanNew, ignoreCase = true) }) {
            current.add(cleanNew)
        }
        val mappedEnum = RecipeCategory.values().find { it.displayName.equals(cleanNew, ignoreCase = true) }
        recipeRepo.recipes.value
            .filter { it.effectiveCategoryName.equals(oldName, ignoreCase = true) }
            .forEach { r ->
                recipeRepo.updateRecipe(
                    r.copy(
                        category = mappedEnum ?: r.category,
                        customCategory = cleanNew
                    )
                )
            }
        val updated = _settings.value.copy(categoryOrder = current)
        _settings.value = updated
        saveSettings(updated)
        localServer.invalidateJsonCache()
    }

    fun deleteCustomCategory(name: String) {
        val current = com.example.model.DefaultRecipeCategories.normalizedList(_settings.value.categoryOrder).toMutableList()
        current.removeAll { it.equals(name, ignoreCase = true) }
        val fallbackName = current.firstOrNull() ?: "Generale"
        if (current.isEmpty()) current.add(fallbackName)
        val fallbackEnum = RecipeCategory.values().find { it.displayName.equals(fallbackName, ignoreCase = true) } ?: RecipeCategory.PRIMI
        recipeRepo.recipes.value
            .filter { it.effectiveCategoryName.equals(name, ignoreCase = true) }
            .forEach { r ->
                recipeRepo.updateRecipe(
                    r.copy(
                        category = fallbackEnum,
                        customCategory = fallbackName
                    )
                )
            }
        val updated = _settings.value.copy(categoryOrder = current)
        _settings.value = updated
        saveSettings(updated)
        localServer.invalidateJsonCache()
    }

    fun moveCategoryOrder(fromIndex: Int, toIndex: Int) {
        val current = com.example.model.DefaultRecipeCategories.normalizedList(_settings.value.categoryOrder).toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices) {
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            val updated = _settings.value.copy(categoryOrder = current)
            _settings.value = updated
            saveSettings(updated)
            localServer.invalidateJsonCache()
        }
    }

    fun syncFromRemoteServer(
        serverUrlInput: String,
        onPrompt: (Int, () -> Unit) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val trimmed = serverUrlInput.trim()
                val cleanUrl = when {
                    trimmed.startsWith("https://", ignoreCase = true) ||
                        trimmed.startsWith("http://", ignoreCase = true) -> trimmed.trimEnd('/')
                    trimmed.contains("github.io", ignoreCase = true) ||
                        trimmed.contains("github.com", ignoreCase = true) -> "https://${trimmed.trimEnd('/')}"
                    else -> "http://${trimmed.trimEnd('/')}"
                }

                val isGitHub = cleanUrl.contains("github.io", ignoreCase = true) ||
                    cleanUrl.contains("github.com", ignoreCase = true) ||
                    cleanUrl.contains("githubusercontent.com", ignoreCase = true)

                if (isGitHub) {
                    val normalizedGhUrl = "$cleanUrl/"
                    val updated = _settings.value.copy(
                        remoteServerIp = normalizedGhUrl,
                        lastSyncTimestamp = System.currentTimeMillis()
                    )
                    _settings.value = updated
                    saveSettings(updated)
                    launch(kotlinx.coroutines.Dispatchers.Main) {
                        onPrompt(recipeRepo.recipes.value.size) {
                            saveSettings(updated)
                        }
                    }
                    return@launch
                }

                val target = if (cleanUrl.endsWith("/api/export-txt") || cleanUrl.endsWith("/api/recipes.txt")) cleanUrl else "$cleanUrl/api/export-txt"
                val conn = java.net.URL(target).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 4000
                conn.readTimeout = 4000
                val rawTxt = conn.inputStream.bufferedReader().use { it.readText() }
                val chunks = rawTxt.split("=== SCHEDA TECNICA RICETTA").filter { it.isNotBlank() }
                val parsedList = chunks.map { TxtRecipeParser.parseTxt("=== SCHEDA TECNICA RICETTA$it") }
                if (parsedList.isNotEmpty()) {
                    launch(kotlinx.coroutines.Dispatchers.Main) {
                        onPrompt(parsedList.size) {
                            val savedCount = recipeRepo.importAndSaveRecipes(parsedList)
                            val updated = _settings.value.copy(
                                remoteServerIp = cleanUrl,
                                lastSyncTimestamp = System.currentTimeMillis(),
                                lastSyncedRecipeCount = savedCount
                            )
                            _settings.value = updated
                            saveSettings(updated)
                        }
                    }
                } else {
                    launch(kotlinx.coroutines.Dispatchers.Main) {
                        onError("Nessuna ricetta valida trovata su $target")
                    }
                }
            } catch (e: Exception) {
                launch(kotlinx.coroutines.Dispatchers.Main) {
                    onError("Impossibile connettersi: ${e.message}")
                }
            }
        }
    }

    fun checkRemoteServerOnStartup() {
        val server = _settings.value.remoteServerIp.trim()
        if (server.isBlank() || !_settings.value.autoSyncOnConnect) return
        if (server.contains("github.io", ignoreCase = true) || server.contains("github.com", ignoreCase = true)) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val cleanUrl = if (server.startsWith("http://") || server.startsWith("https://")) server.trimEnd('/') else "http://${server.trimEnd('/')}"
                val target = if (cleanUrl.endsWith("/api/export-txt") || cleanUrl.endsWith("/api/recipes.txt")) cleanUrl else "$cleanUrl/api/export-txt"
                val conn = java.net.URL(target).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 2500
                conn.readTimeout = 2500
                if (conn.responseCode == 200) {
                    val rawTxt = conn.inputStream.bufferedReader().use { it.readText() }
                    val chunks = rawTxt.split("=== SCHEDA TECNICA RICETTA").filter { it.isNotBlank() }
                    val parsed = chunks.map { TxtRecipeParser.parseTxt("=== SCHEDA TECNICA RICETTA$it") }
                    if (parsed.isNotEmpty() && parsed.size != _settings.value.lastSyncedRecipeCount) {
                        launch(kotlinx.coroutines.Dispatchers.Main) {
                            _serverSyncPrompt.value = ServerSyncPrompt(
                                serverUrl = server,
                                recipeCount = parsed.size,
                                recipeTitles = parsed.map { it.title },
                                onConfirm = {
                                    recipeRepo.importAndSaveRecipes(parsed)
                                    _settings.value = _settings.value.copy(
                                        lastSyncTimestamp = System.currentTimeMillis(),
                                        lastSyncedRecipeCount = parsed.size
                                    )
                                    _serverSyncPrompt.value = null
                                }
                            )
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    fun dismissServerSyncPrompt() {
        _serverSyncPrompt.value = null
    }

    fun scanSubnetForKitchenServer(onResult: (List<String>) -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _isScanningSubnet.value = true
            val foundServers = mutableListOf<String>()
            try {
                val myIp = localServer.serverIp.value
                val subnet = if (myIp.count { it == '.' } == 3 && myIp != "127.0.0.1") {
                    myIp.substringBeforeLast(".")
                } else {
                    "192.168.1"
                }

                // Check common IPs on subnet
                val candidates = (1..25).map { "$subnet.$it" } + listOf("$subnet.100", "$subnet.101", "$subnet.150", "$subnet.200")
                for (ip in candidates) {
                    try {
                        val socket = java.net.Socket()
                        socket.connect(java.net.InetSocketAddress(ip, 8080), 120)
                        socket.close()
                        foundServers.add("$ip:8080")
                    } catch (_: Exception) {}
                }
            } catch (_: Exception) {}
            launch(kotlinx.coroutines.Dispatchers.Main) {
                _isScanningSubnet.value = false
                onResult(foundServers)
            }
        }
    }

    // Stock Actions
    fun adjustStockQuantity(id: String, delta: Double) {
        stockRepo.adjustQuantity(id, delta)
    }

    fun toggleShoppingList(id: String) {
        stockRepo.toggleShoppingList(id)
    }

    fun setOrderQuantity(id: String, qty: Double) {
        stockRepo.setOrderQuantity(id, qty)
    }

    fun addStockItem(item: StockItem) {
        stockRepo.addOrUpdate(item)
    }

    fun generateOrderTxt(): String {
        return stockRepo.generateOrderTxt()
    }

    fun deductRecipeStock(recipe: Recipe, batchMultiplier: Double): List<String> {
        return stockRepo.deductRecipeIngredients(recipe, batchMultiplier)
    }

    // Tasks Actions
    fun toggleTask(id: String) {
        taskRepo.toggleTaskCompletion(id)
        localServer.invalidateJsonCache()
    }

    fun deleteTask(id: String) {
        taskRepo.deleteTask(id)
        localServer.invalidateJsonCache()
    }

    fun rescheduleTaskToDate(id: String, targetDateIso: String, targetDay: KitchenDayOfWeek) {
        taskRepo.rescheduleTaskToDate(id, targetDateIso, targetDay)
        localServer.invalidateJsonCache()
    }

    fun reorderTasks(fromId: String, toId: String) {
        taskRepo.reorderTasks(fromId, toId)
        localServer.invalidateJsonCache()
    }

    fun purgeExpiredTasks() {
        if (taskRepo.purgeExpiredCompletedTasks() > 0) {
            localServer.invalidateJsonCache()
        }
    }

    fun updateTask(task: KitchenTask) {
        taskRepo.updateTask(task)
    }

    fun addKitchenTask(task: KitchenTask) {
        taskRepo.addTask(task)
    }

    fun addTaskFromRecipe(
        recipe: Recipe,
        portions: Int,
        day: KitchenDayOfWeek,
        shift: KitchenShift,
        assignedTo: String,
        priority: TaskPriority,
        dateIso: String? = null,
        repeatDays: Set<KitchenDayOfWeek> = emptySet()
    ) {
        taskRepo.addTaskFromRecipe(recipe, portions, day, shift, assignedTo, priority, dateIso, repeatDays)
    }

    fun clearCompletedTasks(day: KitchenDayOfWeek) {
        taskRepo.clearCompleted(day)
    }

    fun generateWeeklyPlanTxt(): String {
        return taskRepo.generateWeeklyPlanTxt()
    }

    // Calendar day actions (Work/Rest & Events)
    fun toggleWorkDay(dateIso: String) {
        taskRepo.toggleWorkDay(dateIso)
    }

    fun setDayEvent(dateIso: String, eventTitle: String) {
        taskRepo.setDayEvent(dateIso, eventTitle)
    }

    // Multi-timer & customizable quick presets actions
    private fun ensureMultiTimerLoop() {
        val hasRunning = taskRepo.namedTimers.value.any { it.isRunning }
        if (!hasRunning) {
            multiTimerJob?.cancel()
            multiTimerJob = null
            return
        }
        if (multiTimerJob?.isActive == true) return
        multiTimerJob = viewModelScope.launch {
            while (true) {
                delay(500)
                val now = System.currentTimeMillis()
                val current = taskRepo.namedTimers.value
                var anyChanged = false
                var anyExpired = false
                val updated = current.map { t ->
                    if (!t.isRunning) return@map t
                    val rem = if (t.endEpochMs > 0L) {
                        ((t.endEpochMs - now + 999L) / 1000L).toInt().coerceAtLeast(0)
                    } else {
                        (t.remainingSeconds - 1).coerceAtLeast(0)
                    }
                    if (rem != t.remainingSeconds || rem == 0) {
                        anyChanged = true
                    }
                    if (rem == 0) {
                        anyExpired = true
                        t.copy(remainingSeconds = 0, isRunning = false, isFinished = true, endEpochMs = 0L)
                    } else {
                        t.copy(remainingSeconds = rem)
                    }
                }
                if (anyChanged) {
                    taskRepo.persistNamedTimers(updated)
                }
                if (anyExpired) {
                    onTimerExpired()
                }
                if (updated.none { it.isRunning }) {
                    multiTimerJob = null
                    break
                }
            }
        }
    }

    fun addNamedTimer(label: String, minutes: Int, autoStart: Boolean = true) {
        val safeMins = minutes.coerceIn(1, 720)
        val totalSecs = safeMins * 60
        val now = System.currentTimeMillis()
        val newTimer = NamedKitchenTimer(
            id = java.util.UUID.randomUUID().toString(),
            label = label.trim().ifBlank { "Timer ${safeMins}m" },
            totalSeconds = totalSecs,
            remainingSeconds = totalSecs,
            isRunning = autoStart,
            isFinished = false,
            endEpochMs = if (autoStart) now + totalSecs * 1000L else 0L
        )
        taskRepo.persistNamedTimers(listOf(newTimer) + taskRepo.namedTimers.value)
        ensureMultiTimerLoop()
    }

    fun toggleNamedTimer(id: String) {
        val now = System.currentTimeMillis()
        val updated = taskRepo.namedTimers.value.map { t ->
            if (t.id != id) return@map t
            if (t.isRunning) {
                t.copy(isRunning = false, endEpochMs = 0L)
            } else {
                val rem = if (t.remainingSeconds > 0) t.remainingSeconds else t.totalSeconds
                t.copy(
                    remainingSeconds = rem,
                    isRunning = true,
                    isFinished = false,
                    endEpochMs = now + rem * 1000L
                )
            }
        }
        taskRepo.persistNamedTimers(updated)
        ensureMultiTimerLoop()
    }

    fun renameNamedTimer(id: String, newLabel: String) {
        val clean = newLabel.trim()
        if (clean.isBlank()) return
        taskRepo.persistNamedTimers(
            taskRepo.namedTimers.value.map { if (it.id == id) it.copy(label = clean) else it }
        )
    }

    fun adjustNamedTimerSeconds(id: String, deltaSeconds: Int) {
        val now = System.currentTimeMillis()
        val updated = taskRepo.namedTimers.value.map { t ->
            if (t.id != id) return@map t
            val newRem = (t.remainingSeconds + deltaSeconds).coerceAtLeast(0)
            val newTot = maxOf(t.totalSeconds, newRem).coerceAtLeast(1)
            val running = t.isRunning && newRem > 0
            t.copy(
                totalSeconds = newTot,
                remainingSeconds = newRem,
                isRunning = running,
                isFinished = false,
                endEpochMs = if (running) now + newRem * 1000L else 0L
            )
        }
        taskRepo.persistNamedTimers(updated)
        ensureMultiTimerLoop()
    }

    fun resetNamedTimer(id: String) {
        taskRepo.persistNamedTimers(
            taskRepo.namedTimers.value.map { t ->
                if (t.id == id) t.copy(
                    remainingSeconds = t.totalSeconds,
                    isRunning = false,
                    isFinished = false,
                    endEpochMs = 0L
                ) else t
            }
        )
        ensureMultiTimerLoop()
    }

    fun deleteNamedTimer(id: String) {
        taskRepo.persistNamedTimers(taskRepo.namedTimers.value.filterNot { it.id == id })
        ensureMultiTimerLoop()
    }

    fun addTimerPreset(label: String, minutes: Int) {
        taskRepo.addTimerPreset(label, minutes)
    }

    fun updateTimerPreset(preset: TimerPreset) {
        taskRepo.updateTimerPreset(preset)
    }

    fun deleteTimerPreset(id: String) {
        taskRepo.deleteTimerPreset(id)
    }

    fun resetTimerPresets() {
        taskRepo.resetTimerPresets()
    }

    // Server actions
    fun toggleLocalServer(start: Boolean) {
        val appCtx = getApplication<Application>().applicationContext
        if (start) {
            KitchenServerForegroundService.start(appCtx)
        } else {
            KitchenServerForegroundService.stop(appCtx)
        }
    }

    fun deleteStockItem(id: String) {
        stockRepo.deleteStockItem(id)
    }

    // Timer actions (legacy single timer + mirrored named timer for RecipeDetail compatibility)
    fun startTimer(title: String, minutes: Int) {
        addNamedTimer(title, minutes, autoStart = true)
        val totalSecs = (minutes * 60).coerceAtLeast(1)
        _timerState.value = TimerState(
            title = title,
            totalSeconds = totalSecs,
            remainingSeconds = totalSecs,
            isRunning = true,
            isFinished = false
        )
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_timerState.value.remainingSeconds > 0 && _timerState.value.isRunning) {
                delay(1000)
                val current = _timerState.value
                if (current.isRunning) {
                    val next = current.remainingSeconds - 1
                    _timerState.value = current.copy(
                        remainingSeconds = next,
                        isFinished = next == 0
                    )
                    if (next == 0) {
                        onTimerExpired()
                    }
                }
            }
        }
    }

    fun adjustTimerSeconds(deltaSeconds: Int) {
        val current = _timerState.value
        val newRem = (current.remainingSeconds + deltaSeconds).coerceAtLeast(0)
        val newTot = maxOf(current.totalSeconds, newRem)
        _timerState.value = current.copy(
            totalSeconds = newTot,
            remainingSeconds = newRem,
            isFinished = false
        )
        if (newRem > 0 && !current.isRunning) {
            resumeTimer()
        }
    }

    fun pauseTimer() {
        _timerState.value = _timerState.value.copy(isRunning = false)
    }

    fun resumeTimer() {
        if (_timerState.value.remainingSeconds > 0) {
            _timerState.value = _timerState.value.copy(isRunning = true)
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_timerState.value.remainingSeconds > 0 && _timerState.value.isRunning) {
                    delay(1000)
                    val current = _timerState.value
                    if (current.isRunning) {
                        val next = current.remainingSeconds - 1
                        _timerState.value = current.copy(
                            remainingSeconds = next,
                            isFinished = next == 0
                        )
                        if (next == 0) {
                            onTimerExpired()
                        }
                    }
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _timerState.value = TimerState()
    }

    private fun onTimerExpired() {
        try {
            val appContext = getApplication<Application>().applicationContext
            val notificationUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = android.media.RingtoneManager.getRingtone(appContext, notificationUri)
            ringtone?.play()
        } catch (_: Exception) {
            try {
                val tone = android.media.ToneGenerator(android.media.AudioManager.STREAM_ALARM, 100)
                tone.startTone(android.media.ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 2000)
            } catch (_: Exception) {}
        }
        try {
            val vibrator = getApplication<Application>().getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator?.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 500, 250, 500, 250, 800), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 500, 250, 500, 250, 800), -1)
            }
        } catch (_: Exception) {}
    }
}
