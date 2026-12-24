package com.example.server

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.ai.RecipeAIEngine
import com.example.data.RecipeRepository
import com.example.data.ShoppingListRepository
import com.example.data.StockRepository
import com.example.data.TaskRepository
import com.example.data.TxtRecipeParser
import com.example.model.Allergen
import com.example.model.DefaultKitchenPalette
import com.example.model.KitchenDayOfWeek
import com.example.model.KitchenSettings
import com.example.model.KitchenShift
import com.example.model.KitchenStation
import com.example.model.KitchenTask
import com.example.model.Recipe
import com.example.model.RecipeCategory
import com.example.model.RecipeIngredient
import com.example.model.RecipeStep
import com.example.model.ShoppingCategory
import com.example.model.ShoppingItem
import com.example.model.TaskPriority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.UUID

import android.util.LruCache
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import java.net.InetSocketAddress

class LocalKitchenServer(
    private val context: Context,
    private val recipeRepo: RecipeRepository,
    private val stockRepo: StockRepository,
    private val taskRepo: TaskRepository,
    private val shoppingRepo: ShoppingListRepository = ShoppingListRepository.getInstance(context),
    @Volatile var settingsProvider: () -> KitchenSettings = { KitchenSettings() },
    @Volatile var onUpdateSettings: (KitchenSettings) -> Unit = {},
    val port: Int = 8080
) {
    companion object {
        @Volatile
        private var INSTANCE: LocalKitchenServer? = null

        fun getInstance(
            context: Context,
            recipeRepo: RecipeRepository = RecipeRepository.getInstance(context),
            stockRepo: StockRepository = StockRepository.getInstance(),
            taskRepo: TaskRepository = TaskRepository.getInstance(context),
            shoppingRepo: ShoppingListRepository = ShoppingListRepository.getInstance(context),
            settingsProvider: () -> KitchenSettings = { KitchenSettings() },
            onUpdateSettings: (KitchenSettings) -> Unit = {}
        ): LocalKitchenServer {
            return INSTANCE?.also {
                it.settingsProvider = settingsProvider
                it.onUpdateSettings = onUpdateSettings
            } ?: synchronized(this) {
                INSTANCE ?: LocalKitchenServer(
                    context = context.applicationContext,
                    recipeRepo = recipeRepo,
                    stockRepo = stockRepo,
                    taskRepo = taskRepo,
                    shoppingRepo = shoppingRepo,
                    settingsProvider = settingsProvider,
                    onUpdateSettings = onUpdateSettings
                ).also { INSTANCE = it }
            }
        }
    }

    @Volatile
    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _serverIp = MutableStateFlow(getLocalIpAddress())
    val serverIp: StateFlow<String> = _serverIp.asStateFlow()

    @Volatile
    private var cachedWebAppHtmlBytes: ByteArray? = null

    @Volatile
    private var cachedApiJsonBytes: ByteArray? = null

    private val imageBytesCache = object : LruCache<String, ByteArray>(32) {}

    init {
        scope.launch {
            recipeRepo.recipes.collect { cachedApiJsonBytes = null }
        }
        scope.launch {
            taskRepo.tasks.collect { cachedApiJsonBytes = null }
        }
    }

    fun invalidateJsonCache() {
        cachedApiJsonBytes = null
    }

    fun refreshIpAddress(): String {
        val ip = getLocalIpAddress()
        _serverIp.value = ip
        return ip
    }

    @Synchronized
    fun startServer() {
        if (_isRunning.value && serverSocket?.isClosed == false && serverJob?.isActive == true) {
            refreshIpAddress()
            return
        }
        _isRunning.value = true
        refreshIpAddress()

        serverJob?.cancel()
        serverJob = scope.launch {
            while (_isRunning.value) {
                try {
                    val ss = ServerSocket()
                    ss.reuseAddress = true
                    ss.bind(InetSocketAddress(port), 128)
                    serverSocket = ss
                    refreshIpAddress()

                    while (_isRunning.value && !ss.isClosed) {
                        val client = ss.accept()
                        scope.launch { handleClient(client) }
                    }
                } catch (_: Exception) {
                    if (_isRunning.value) {
                        try {
                            serverSocket?.close()
                        } catch (_: Exception) {}
                        delay(1200)
                    }
                }
            }
        }
    }

    @Synchronized
    fun stopServer() {
        _isRunning.value = false
        serverJob?.cancel()
        serverJob = null
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
    }

    private fun readAsciiLine(input: java.io.InputStream): String? {
        val baos = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (baos.size() == 0) null else baos.toString("UTF-8")
            }
            if (b == '\n'.code) break
            if (b != '\r'.code) baos.write(b)
        }
        return baos.toString("UTF-8")
    }

    private fun handleClient(socket: Socket) {
        try {
            socket.soTimeout = 15000
            socket.tcpNoDelay = true
            socket.keepAlive = true
            val input = java.io.BufferedInputStream(socket.getInputStream(), 8192)
            val output = java.io.BufferedOutputStream(socket.getOutputStream(), 16384)

            val requestLine = readAsciiLine(input) ?: return
            val parts = requestLine.split(" ")
            val method = parts.getOrNull(0) ?: "GET"
            val fullPath = parts.getOrNull(1) ?: "/"

            var contentLength = 0
            var line = readAsciiLine(input)
            while (!line.isNullOrEmpty()) {
                if (line.lowercase().startsWith("content-length:")) {
                    contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                }
                line = readAsciiLine(input)
            }

            val body = if (contentLength > 0) {
                val bytes = ByteArray(contentLength)
                var totalRead = 0
                while (totalRead < contentLength) {
                    val read = input.read(bytes, totalRead, contentLength - totalRead)
                    if (read == -1) break
                    totalRead += read
                }
                String(bytes, 0, totalRead, Charsets.UTF_8)
            } else ""

            when {
                method == "OPTIONS" -> {
                    sendRawResponse(output, "200 OK", "text/plain", ByteArray(0))
                }

                method == "GET" && fullPath == "/api/ping" -> {
                    sendResponse(output, "200 OK", "application/json; charset=utf-8", "{\"ok\":true,\"ip\":\"${_serverIp.value}\"}")
                }

                method == "GET" && (fullPath == "/api/data" || fullPath.startsWith("/api/data?") || fullPath.contains("format=json")) -> {
                    val jsonBytes = cachedApiJsonBytes ?: buildJsonData().toByteArray(Charsets.UTF_8).also {
                        cachedApiJsonBytes = it
                    }
                    sendRawResponse(output, "200 OK", "application/json; charset=utf-8", jsonBytes)
                }

                method == "GET" && (fullPath == "/api/export-txt" || fullPath == "/api/recipes.txt") -> {
                    val allTxt = recipeRepo.recipes.value.joinToString("\n\n") { TxtRecipeParser.toTxt(it) }
                    sendResponse(output, "200 OK", "text/plain; charset=utf-8", allTxt)
                }

                method == "GET" && fullPath == "/api/export-plan-txt" -> {
                    val planTxt = buildWeeklyPlanTxt()
                    sendResponse(output, "200 OK", "text/plain; charset=utf-8", planTxt)
                }

                method == "GET" && fullPath.startsWith("/api/recipe-image") -> {
                    val id = fullPath.substringAfter("id=", "").substringBefore("&")
                    val recipe = recipeRepo.getRecipeById(id)
                    val bytes = loadRecipeImageBytes(recipe)
                    if (bytes != null) {
                        sendRawResponse(output, "200 OK", "image/jpeg", bytes, cacheControl = "public, max-age=3600")
                    } else {
                        sendRawResponse(output, "404 Not Found", "text/plain", ByteArray(0))
                    }
                }

                method == "POST" && fullPath == "/api/action" -> {
                    val resultJson = handlePostAction(body)
                    cachedApiJsonBytes = null
                    sendResponse(output, "200 OK", "application/json; charset=utf-8", resultJson)
                }

                method == "GET" && (fullPath == "/manifest.json" || fullPath.startsWith("/manifest.json?")) -> {
                    val bytes = loadAssetBytes("manifest.json")
                    if (bytes != null) {
                        sendRawResponse(output, "200 OK", "application/manifest+json; charset=utf-8", bytes)
                    } else {
                        sendRawResponse(output, "404 Not Found", "text/plain", ByteArray(0))
                    }
                }

                method == "GET" && (fullPath == "/privacy.html" || fullPath.startsWith("/privacy.html?")) -> {
                    val bytes = loadAssetBytes("privacy.html")
                    if (bytes != null) {
                        sendRawResponse(output, "200 OK", "text/html; charset=utf-8", bytes)
                    } else {
                        sendRawResponse(output, "404 Not Found", "text/plain", ByteArray(0))
                    }
                }

                method == "GET" && (fullPath == "/sw.js" || fullPath.startsWith("/sw.js?")) -> {
                    val bytes = loadAssetBytes("sw.js")
                    if (bytes != null) {
                        sendRawResponse(
                            output,
                            "200 OK",
                            "application/javascript; charset=utf-8",
                            bytes,
                            cacheControl = "no-cache, no-store, must-revalidate"
                        )
                    } else {
                        sendRawResponse(output, "404 Not Found", "text/plain", ByteArray(0))
                    }
                }

                method == "GET" && (
                    fullPath == "/icon-192.png" ||
                        fullPath == "/icon-512.png" ||
                        fullPath == "/icon-maskable-512.png" ||
                        fullPath == "/apple-touch-icon.png"
                    ) -> {
                    val assetName = fullPath.removePrefix("/").substringBefore("?")
                    val bytes = loadAssetBytes(assetName)
                    if (bytes != null) {
                        sendRawResponse(output, "200 OK", "image/png", bytes, cacheControl = "public, max-age=86400")
                    } else {
                        sendRawResponse(output, "404 Not Found", "text/plain", ByteArray(0))
                    }
                }

                else -> {
                    val htmlBytes = getCachedWebAppHtmlBytes()
                    sendRawResponse(output, "200 OK", "text/html; charset=utf-8", htmlBytes)
                }
            }

            output.flush()
            socket.close()
        } catch (_: Exception) {
            try {
                socket.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun loadRecipeImageBytes(recipe: Recipe?): ByteArray? {
        if (recipe == null) return null
        val cacheKey = "${recipe.id}_${recipe.createdAt}_${recipe.imageUrl}_${recipe.drawableResId}"
        imageBytesCache.get(cacheKey)?.let { return it }
        return try {
            if (!recipe.imageUrl.isNullOrBlank()) {
                val uriStr = recipe.imageUrl
                val bmp = if (uriStr.startsWith("content://") || uriStr.startsWith("file://")) {
                    RecipeAIEngine.loadOrientedBitmap(context, Uri.parse(uriStr), maxDimension = 1000)
                } else {
                    val f = File(uriStr)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                }
                if (bmp != null) {
                    val baos = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                    val arr = baos.toByteArray()
                    imageBytesCache.put(cacheKey, arr)
                    return arr
                }
            }
            val resId = recipe.drawableResId
            if (resId != null) {
                val bmp = BitmapFactory.decodeResource(context.resources, resId) ?: return null
                val baos = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                val arr = baos.toByteArray()
                imageBytesCache.put(cacheKey, arr)
                return arr
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun saveBase64ImageToFile(base64Str: String): String? {
        return try {
            val cleanBase64 = base64Str.substringAfter("base64,", base64Str)
            val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            RecipeAIEngine.saveBitmapToPrivateStorage(context, bmp)
        } catch (_: Exception) {
            null
        }
    }

    private fun buildWeeklyPlanTxt(): String {
        val tasks = taskRepo.tasks.value
        return buildString {
            appendLine("=== PIANO SETTIMANALE DI LINEA (${settingsProvider().restaurantName.uppercase()}) ===")
            KitchenDayOfWeek.values().forEach { day ->
                val dayTasks = tasks.filter { it.dayOfWeek == day }
                if (dayTasks.isNotEmpty()) {
                    appendLine("\n[${day.fullName.uppercase()}]")
                    dayTasks.forEach { t ->
                        val check = if (t.isCompleted) "[X]" else "[ ]"
                        val porz = if (t.portions > 0) " (${t.portions} porz.)" else ""
                        appendLine("$check ${t.title}$porz - ${t.station.displayName} - ${t.shift.displayName} (Resp: ${t.assignedTo}, ${t.estimatedMinutes} min)")
                        if (t.notes.isNotBlank()) {
                            appendLine("    Nota: ${t.notes}")
                        }
                    }
                }
            }
        }
    }

    private fun handlePostAction(body: String): String {
        return try {
            if (body.trimStart().startsWith("{")) {
                val json = JSONObject(body)
                return handleJsonAction(json)
            }

            val params = body.split("&").associate {
                val kv = it.split("=")
                val k = URLDecoder.decode(kv.getOrNull(0) ?: "", "UTF-8")
                val v = URLDecoder.decode(kv.getOrNull(1) ?: "", "UTF-8")
                k to v
            }

            when (params["type"]) {
                "toggle_task" -> {
                    val id = params["id"] ?: ""
                    if (id.isNotBlank()) taskRepo.toggleTaskCompletion(id)
                }

                "delete_task" -> {
                    val id = params["id"] ?: ""
                    if (id.isNotBlank()) taskRepo.deleteTask(id)
                }

                "add_task" -> {
                    val title = params["title"] ?: ""
                    val stationName = params["station"] ?: KitchenStation.PRIMI.name
                    val shiftName = params["shift"] ?: KitchenShift.MISE_EN_PLACE.name
                    val dayName = params["day"] ?: KitchenDayOfWeek.LUN.name
                    val prioName = params["priority"] ?: TaskPriority.MEDIA.name
                    val assignedTo = params["assignedTo"]?.ifBlank { "Brigata" } ?: "Brigata"
                    val minutes = params["minutes"]?.toIntOrNull() ?: 25
                    val portions = params["portions"]?.toIntOrNull() ?: 0
                    val notes = params["notes"] ?: ""
                    val dateIso = params["dateIso"]?.ifBlank { null }
                    val repeatDays = params["repeatDays"]
                        ?.split(",")
                        ?.mapNotNull { raw ->
                            try { KitchenDayOfWeek.valueOf(raw.trim().uppercase()) } catch (_: Exception) { null }
                        }?.toSet() ?: emptySet()

                    if (title.isNotBlank()) {
                        val station = try { KitchenStation.valueOf(stationName) } catch (_: Exception) { KitchenStation.PRIMI }
                        val shift = try { KitchenShift.valueOf(shiftName) } catch (_: Exception) { KitchenShift.MISE_EN_PLACE }
                        val day = try { KitchenDayOfWeek.valueOf(dayName) } catch (_: Exception) { KitchenDayOfWeek.LUN }
                        val priority = try { TaskPriority.valueOf(prioName) } catch (_: Exception) { TaskPriority.MEDIA }

                        taskRepo.addTask(
                            KitchenTask(
                                id = UUID.randomUUID().toString(),
                                title = title.trim(),
                                station = station,
                                dayOfWeek = day,
                                dateIso = dateIso,
                                repeatDays = repeatDays,
                                shift = shift,
                                estimatedMinutes = minutes,
                                assignedTo = assignedTo.trim(),
                                priority = priority,
                                portions = portions,
                                colorIndex = (params["colorIndex"]?.toIntOrNull() ?: 0).coerceIn(0, 4),
                                notes = notes.trim()
                            )
                        )
                    }
                }

                "edit_task" -> {
                    val id = params["id"] ?: ""
                    val existing = taskRepo.tasks.value.find { it.id == id }
                    if (existing != null) {
                        val title = params["title"]?.ifBlank { existing.title } ?: existing.title
                        val station = params["station"]?.let {
                            try { KitchenStation.valueOf(it) } catch (_: Exception) { null }
                        } ?: existing.station
                        val day = params["day"]?.let {
                            try { KitchenDayOfWeek.valueOf(it) } catch (_: Exception) { null }
                        } ?: existing.dayOfWeek
                        val shift = params["shift"]?.let {
                            try { KitchenShift.valueOf(it) } catch (_: Exception) { null }
                        } ?: existing.shift
                        val prio = params["priority"]?.let {
                            try { TaskPriority.valueOf(it) } catch (_: Exception) { null }
                        } ?: existing.priority
                        val assignedTo = params["assignedTo"]?.ifBlank { existing.assignedTo } ?: existing.assignedTo
                        val minutes = params["minutes"]?.toIntOrNull() ?: existing.estimatedMinutes
                        val portions = params["portions"]?.toIntOrNull() ?: existing.portions
                        val notes = params["notes"] ?: existing.notes
                        val dateIso = if (params.containsKey("dateIso")) params["dateIso"]?.ifBlank { null } else existing.dateIso
                        val repeatDays = if (params.containsKey("repeatDays")) {
                            params["repeatDays"]
                                ?.split(",")
                                ?.mapNotNull { raw ->
                                    try { KitchenDayOfWeek.valueOf(raw.trim().uppercase()) } catch (_: Exception) { null }
                                }?.toSet() ?: emptySet()
                        } else existing.repeatDays

                        taskRepo.updateTask(
                            existing.copy(
                                title = title.trim(),
                                station = station,
                                dayOfWeek = day,
                                dateIso = dateIso,
                                repeatDays = repeatDays,
                                shift = shift,
                                priority = prio,
                                assignedTo = assignedTo.trim(),
                                estimatedMinutes = minutes,
                                portions = portions,
                                colorIndex = params["colorIndex"]?.toIntOrNull()?.coerceIn(0, 4) ?: existing.colorIndex,
                                notes = notes.trim()
                            )
                        )
                    }
                }

                "add_task_from_recipe" -> {
                    val recipeId = params["recipeId"] ?: ""
                    val recipe = recipeRepo.getRecipeById(recipeId)
                    if (recipe != null) {
                        val portions = params["portions"]?.toIntOrNull() ?: recipe.servings
                        val day = params["day"]?.let {
                            try { KitchenDayOfWeek.valueOf(it) } catch (_: Exception) { null }
                        } ?: KitchenDayOfWeek.LUN
                        val shift = params["shift"]?.let {
                            try { KitchenShift.valueOf(it) } catch (_: Exception) { null }
                        } ?: KitchenShift.MISE_EN_PLACE
                        val assignedTo = params["assignedTo"]?.ifBlank { "Capo Partita" } ?: "Capo Partita"
                        val prio = params["priority"]?.let {
                            try { TaskPriority.valueOf(it) } catch (_: Exception) { null }
                        } ?: TaskPriority.ALTA
                        val dateIso = params["dateIso"]?.ifBlank { null }
                        val repeatDays = params["repeatDays"]
                            ?.split(",")
                            ?.mapNotNull { raw ->
                                try { KitchenDayOfWeek.valueOf(raw.trim().uppercase()) } catch (_: Exception) { null }
                            }?.toSet() ?: emptySet()

                        taskRepo.addTaskFromRecipe(recipe, portions, day, shift, assignedTo, prio, dateIso, repeatDays)
                    }
                }

                "clear_completed_tasks" -> {
                    val day = params["day"]?.let {
                        try { KitchenDayOfWeek.valueOf(it) } catch (_: Exception) { null }
                    } ?: KitchenDayOfWeek.LUN
                    taskRepo.clearCompleted(day)
                }

                "toggle_work_day" -> {
                    val dateIso = params["dateIso"] ?: ""
                    if (dateIso.isNotBlank()) taskRepo.toggleWorkDay(dateIso)
                }

                "set_day_event" -> {
                    val dateIso = params["dateIso"] ?: ""
                    val eventTitle = params["eventTitle"] ?: ""
                    if (dateIso.isNotBlank()) taskRepo.setDayEvent(dateIso, eventTitle)
                }

                "reschedule_task" -> {
                    val id = params["id"] ?: ""
                    val dateIso = params["dateIso"] ?: ""
                    val dayName = params["day"] ?: ""
                    if (id.isNotBlank() && dateIso.isNotBlank()) {
                        val day = try { KitchenDayOfWeek.valueOf(dayName) } catch (_: Exception) { KitchenDayOfWeek.LUN }
                        taskRepo.rescheduleTaskToDate(id, dateIso, day)
                    }
                }

                "reorder_tasks" -> {
                    val fromId = params["fromId"] ?: ""
                    val toId = params["toId"] ?: ""
                    if (fromId.isNotBlank() && toId.isNotBlank()) {
                        taskRepo.reorderTasks(fromId, toId)
                    }
                }

                "reorder_recipes" -> {
                    val fromId = params["fromId"] ?: ""
                    val toId = params["toId"] ?: ""
                    if (fromId.isNotBlank() && toId.isNotBlank()) {
                        recipeRepo.reorderRecipes(fromId, toId)
                    }
                }

                "move_recipe_category" -> {
                    val id = params["id"] ?: ""
                    val catName = params["category"] ?: ""
                    val orig = recipeRepo.getRecipeById(id)
                    if (orig != null && catName.isNotBlank()) {
                        val cat = RecipeCategory.values().firstOrNull {
                            it.name.equals(catName, ignoreCase = true) ||
                                it.displayName.equals(catName, ignoreCase = true)
                        }
                        if (cat != null && cat != RecipeCategory.TUTTE) {
                            recipeRepo.updateRecipe(orig.copy(category = cat))
                        }
                    }
                }

                "reorder_shopping" -> {
                    val fromId = params["fromId"] ?: ""
                    val toId = params["toId"] ?: ""
                    if (fromId.isNotBlank() && toId.isNotBlank()) {
                        shoppingRepo.reorderItems(fromId, toId)
                    }
                }

                "move_shopping_category" -> {
                    val id = params["id"] ?: ""
                    val category = params["category"] ?: ""
                    if (id.isNotBlank() && category.isNotBlank()) {
                        shoppingRepo.moveItemToCategory(id, category)
                    }
                }

                "copy_task_to_shopping" -> {
                    val id = params["id"] ?: ""
                    val task = taskRepo.tasks.value.find { it.id == id }
                    if (task != null) {
                        shoppingRepo.addItem(
                            name = task.title,
                            quantity = "",
                            category = shoppingRepo.guessCategoryForName(task.title),
                            note = "Da To-Do"
                        )
                    }
                }

                "copy_recipe_to_task" -> {
                    val id = params["id"] ?: ""
                    val dateIso = params["dateIso"]?.ifBlank { null }
                    val dayName = params["day"] ?: ""
                    val day = try { KitchenDayOfWeek.valueOf(dayName) } catch (_: Exception) { KitchenDayOfWeek.LUN }
                    val recipe = recipeRepo.getRecipeById(id)
                    if (recipe != null) {
                        taskRepo.addTaskFromRecipe(
                            recipe = recipe,
                            portions = recipe.servings,
                            day = day,
                            shift = KitchenShift.MISE_EN_PLACE,
                            assignedTo = "Brigata",
                            priority = TaskPriority.MEDIA,
                            dateIso = dateIso
                        )
                    }
                }

                "copy_shopping_to_task" -> {
                    val id = params["id"] ?: ""
                    val dateIso = params["dateIso"]?.ifBlank { null }
                    val dayName = params["day"] ?: ""
                    val day = try { KitchenDayOfWeek.valueOf(dayName) } catch (_: Exception) { KitchenDayOfWeek.LUN }
                    val item = shoppingRepo.items.value.find { it.id == id }
                    if (item != null) {
                        val qty = if (item.quantity.isNotBlank()) " (${item.quantity})" else ""
                        taskRepo.addTask(
                            KitchenTask(
                                id = UUID.randomUUID().toString(),
                                title = "Comprare ${item.name}$qty",
                                dayOfWeek = day,
                                dateIso = dateIso
                            )
                        )
                    }
                }

                "import_recipe_to_shopping" -> {
                    val id = params["id"] ?: ""
                    val recipe = recipeRepo.getRecipeById(id)
                    if (recipe != null) {
                        shoppingRepo.importFromRecipe(recipe, recipe.servings)
                    }
                }

                "add_shopping_item" -> {
                    val name = params["name"]?.trim() ?: ""
                    if (name.isNotEmpty()) {
                        shoppingRepo.addItem(
                            name = name,
                            quantity = params["quantity"] ?: "",
                            category = params["category"]?.ifBlank { ShoppingCategory.ALTRO.displayName } ?: ShoppingCategory.ALTRO.displayName,
                            note = params["note"] ?: "",
                            sourceRecipeTitle = params["sourceRecipeTitle"]?.ifBlank { null }
                        )
                    }
                }

                "edit_shopping_item" -> {
                    val id = params["id"] ?: ""
                    val existing = shoppingRepo.items.value.find { it.id == id }
                    val name = params["name"]?.trim() ?: existing?.name ?: ""
                    if (existing != null && name.isNotEmpty()) {
                        shoppingRepo.updateItem(
                            existing.copy(
                                name = name,
                                quantity = params["quantity"] ?: existing.quantity,
                                category = params["category"]?.ifBlank { existing.category } ?: existing.category,
                                note = params["note"] ?: existing.note
                            )
                        )
                    }
                }

                "toggle_shopping_item" -> {
                    val id = params["id"] ?: ""
                    if (id.isNotBlank()) shoppingRepo.toggleChecked(id)
                }

                "delete_shopping_item" -> {
                    val id = params["id"] ?: ""
                    if (id.isNotBlank()) shoppingRepo.deleteItem(id)
                }

                "clear_checked_shopping" -> {
                    shoppingRepo.clearChecked()
                }

                "clear_all_shopping" -> {
                    shoppingRepo.clearAll()
                }

                "add_recipe_txt" -> {
                    val txt = params["txt"] ?: ""
                    if (txt.isNotBlank()) {
                        val chunks = if (txt.contains("=== SCHEDA TECNICA RICETTA")) {
                            txt.split("=== SCHEDA TECNICA RICETTA")
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .map { "=== SCHEDA TECNICA RICETTA\n$it" }
                        } else {
                            listOf(txt)
                        }
                        val parsedList = chunks.map { TxtRecipeParser.parseTxt(it) }
                        recipeRepo.importAndSaveRecipes(parsedList)
                    }
                }

                "duplicate_recipe" -> {
                    val id = params["id"] ?: ""
                    val orig = recipeRepo.getRecipeById(id)
                    if (orig != null) {
                        recipeRepo.addRecipe(
                            orig.copy(
                                id = UUID.randomUUID().toString(),
                                title = "${orig.title} (Copia)",
                                createdAt = System.currentTimeMillis()
                            )
                        )
                    }
                }

                "delete_recipe" -> {
                    val id = params["id"] ?: ""
                    if (id.isNotBlank()) recipeRepo.deleteRecipe(id)
                }

                "toggle_favorite" -> {
                    val id = params["id"] ?: ""
                    if (id.isNotBlank()) recipeRepo.toggleFavorite(id)
                }

                "update_settings" -> {
                    val cur = settingsProvider()
                    val restName = params["restaurantName"]?.ifBlank { cur.restaurantName } ?: cur.restaurantName
                    val chefName = params["chefName"]?.ifBlank { cur.chefName } ?: cur.chefName
                    val fontSize = params["fontSize"]?.let {
                        try { com.example.model.KitchenFontSize.valueOf(it) } catch (_: Exception) { null }
                    } ?: cur.fontSize
                    val showEsp32 = params["showEsp32Option"]?.toBooleanStrictOrNull() ?: cur.showEsp32Option
                    val catOrderParam = params["categoryOrder"]?.trim()
                    val newCatOrder = if (!catOrderParam.isNullOrBlank()) {
                        com.example.model.DefaultRecipeCategories.normalizedList(catOrderParam.split(","))
                    } else {
                        cur.categoryOrder
                    }
                    val customBg = if (params.containsKey("customBgColor")) {
                        parseCssHexToLong(params["customBgColor"]) ?: DefaultKitchenPalette.BG_HEX
                    } else cur.customBgHex
                    val customCard = if (params.containsKey("customCardColor")) {
                        parseCssHexToLong(params["customCardColor"]) ?: DefaultKitchenPalette.CARD_HEX
                    } else cur.customCardHex
                    val customSurface = if (params.containsKey("customSurfaceColor")) {
                        parseCssHexToLong(params["customSurfaceColor"]) ?: DefaultKitchenPalette.SURFACE_HEX
                    } else cur.customSurfaceHex
                    val customBorder = if (params.containsKey("customBorderColor")) {
                        parseCssHexToLong(params["customBorderColor"]) ?: DefaultKitchenPalette.BORDER_HEX
                    } else cur.customBorderHex
                    val customPrimary = if (params.containsKey("customPrimaryColor")) {
                        parseCssHexToLong(params["customPrimaryColor"]) ?: DefaultKitchenPalette.PRIMARY_HEX
                    } else cur.customPrimaryHex
                    val customTextPrimary = if (params.containsKey("customTextPrimaryColor")) {
                        parseCssHexToLong(params["customTextPrimaryColor"]) ?: DefaultKitchenPalette.TEXT_PRIMARY_HEX
                    } else cur.customTextPrimaryHex
                    val customTextSec = if (params.containsKey("customTextSecColor")) {
                        parseCssHexToLong(params["customTextSecColor"]) ?: DefaultKitchenPalette.TEXT_SECONDARY_HEX
                    } else cur.customTextSecondaryHex

                    val newTodoColors = params["todoColors"]?.takeIf { it.isNotBlank() }?.let { raw ->
                        try {
                            val arr = org.json.JSONArray(raw)
                            val parsed = (0 until arr.length()).map { i ->
                                val o = arr.getJSONObject(i)
                                val hexLong = parseCssHexToLong(o.optString("color"))
                                    ?: com.example.model.DefaultToDoColors.DEFAULT_SLOTS.getOrNull(i)?.colorHex
                                    ?: 0xFF10B981L
                                com.example.model.ToDoColorSlot(
                                    index = i,
                                    label = o.optString("label", "").trim(),
                                    colorHex = hexLong
                                )
                            }
                            com.example.model.DefaultToDoColors.normalized(parsed)
                        } catch (_: Exception) {
                            cur.todoColors
                        }
                    } ?: cur.todoColors

                    onUpdateSettings(
                        cur.copy(
                            restaurantName = restName.trim(),
                            chefName = chefName.trim(),
                            fontSize = fontSize,
                            customBgHex = customBg,
                            customCardHex = customCard,
                            customSurfaceHex = customSurface,
                            customBorderHex = customBorder,
                            customPrimaryHex = customPrimary,
                            customTextPrimaryHex = customTextPrimary,
                            customTextSecondaryHex = customTextSec,
                            showEsp32Option = showEsp32,
                            categoryOrder = newCatOrder,
                            todoColors = newTodoColors
                        )
                    )
                }
            }
            "{\"ok\":true}"
        } catch (e: Exception) {
            "{\"ok\":false,\"error\":${quote(e.message ?: "Errore")}}"
        }
    }

    private fun handleJsonAction(json: JSONObject): String {
        return when (json.optString("type")) {
            "save_recipe_json" -> {
                val id = json.optString("id", "").ifBlank { UUID.randomUUID().toString() }
                val existing = recipeRepo.getRecipeById(id)
                val title = json.optString("title", "Nuova Ricetta").trim().ifBlank { "Nuova Ricetta" }
                val rawCustomCat = json.optString("customCategory", "").trim().ifBlank { json.optString("category", "").trim() }
                val normalizedCatName = com.example.model.DefaultRecipeCategories.normalizeName(rawCustomCat).ifBlank { "Primi" }
                val category = try {
                    RecipeCategory.valueOf(normalizedCatName.uppercase())
                } catch (_: Exception) {
                    RecipeCategory.values().find { it.displayName.equals(normalizedCatName, ignoreCase = true) } ?: RecipeCategory.PRIMI
                }
                val stationName = json.optString("station", KitchenStation.PRIMI.name)
                val station = try { KitchenStation.valueOf(stationName) } catch (_: Exception) { KitchenStation.PRIMI }
                val servings = json.optInt("servings", 4).coerceAtLeast(1)
                val prepTime = json.optInt("prepTimeMinutes", 20).coerceAtLeast(1)
                val description = json.optString("description", "").trim().ifBlank { "Ricetta creata in cucina con ingredienti freschi." }
                val miseEnPlace = json.optString("miseEnPlace", "").trim()
                val notes = json.optString("notes", "").trim()

                val removeImage = json.optBoolean("removeImage", false)
                var imageUrl = existing?.imageUrl
                val imageBase64 = json.optString("imageBase64", "")
                if (imageBase64.isNotBlank()) {
                    val savedUri = saveBase64ImageToFile(imageBase64)
                    if (savedUri != null) imageUrl = savedUri
                } else if (removeImage) {
                    imageUrl = null
                }

                val ingredients = mutableListOf<RecipeIngredient>()
                val ingArr = json.optJSONArray("ingredients")
                if (ingArr != null) {
                    for (i in 0 until ingArr.length()) {
                        val o = ingArr.getJSONObject(i)
                        val n = o.optString("name", "").trim()
                        val a = o.optDouble("amount", 1.0).let { if (it.isNaN() || it <= 0.0) 1.0 else it }
                        val u = o.optString("unit", "g").trim().ifBlank { "g" }
                        val nt = o.optString("note", "").trim().ifBlank { null }
                        if (n.isNotEmpty()) {
                            ingredients.add(RecipeIngredient(name = n, amount = a, unit = u, note = nt))
                        }
                    }
                }

                val steps = mutableListOf<RecipeStep>()
                val stpArr = json.optJSONArray("steps")
                if (stpArr != null) {
                    for (i in 0 until stpArr.length()) {
                        val o = stpArr.getJSONObject(i)
                        val instr = o.optString("instruction", "").trim()
                        val tmr = o.optInt("timer", 0).takeIf { it > 0 }
                        if (instr.isNotEmpty()) {
                            steps.add(RecipeStep(stepNumber = steps.size + 1, instruction = instr, timerMinutes = tmr))
                        }
                    }
                }

                val allergens = mutableListOf<Allergen>()
                val alArr = json.optJSONArray("allergens")
                if (alArr != null) {
                    for (i in 0 until alArr.length()) {
                        val codeOrName = alArr.optString(i, "")
                        val found = Allergen.values().find {
                            it.name.equals(codeOrName, true) || it.displayName.equals(codeOrName, true)
                        }
                        if (found != null) allergens.add(found)
                    }
                }

                val recipe = Recipe(
                    id = id,
                    title = title,
                    category = category,
                    station = station,
                    prepTimeMinutes = prepTime,
                    servings = servings,
                    description = description,
                    miseEnPlace = miseEnPlace,
                    ingredients = if (ingredients.isNotEmpty()) ingredients else listOf(RecipeIngredient("Ingrediente", 100.0, "g")),
                    steps = if (steps.isNotEmpty()) steps else listOf(RecipeStep(1, "Eseguire la preparazione.")),
                    allergens = allergens,
                    drawableResId = if (imageUrl != null || removeImage) null else existing?.drawableResId,
                    imageUrl = imageUrl,
                    customCategory = normalizedCatName,
                    isFavorite = existing?.isFavorite ?: false,
                    notes = notes,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                )
                recipeRepo.addRecipe(recipe)
                "{\"ok\":true,\"id\":${quote(recipe.id)}}"
            }

            "ai_enhance", "clean_ocr_text" -> {
                val rawText = json.optString("text", "")
                val enhanced = runBlocking { RecipeAIEngine.enhanceRecipe(rawText) }
                val structJson = JSONObject(buildEnhancementJson(enhanced))
                structJson.put("formattedText", RecipeAIEngine.formatStructuredAsEssentialText(enhanced))
                structJson.toString()
            }

            "offline_handwriting_ai" -> {
                val rawText = json.optString("text", "")
                val reconstructed = RecipeAIEngine.reconstructHandwrittenTextOffline(rawText)
                val normalized = RecipeAIEngine.normalizeOcrNoiseAndCase(reconstructed)
                val enhanced = RecipeAIEngine.enhanceRecipeOffline(normalized)
                val structJson = JSONObject(buildEnhancementJson(enhanced))
                structJson.put("formattedText", RecipeAIEngine.formatStructuredAsEssentialText(enhanced))
                structJson.toString()
            }

            "translate_recipe" -> {
                val rawText = json.optString("text", "")
                val targetLang = json.optString("targetLang", "IT").ifBlank { "IT" }
                val (translatedFormatted, translatedStructured) = runBlocking {
                    RecipeAIEngine.translateRecipeText(rawText, targetLang)
                }
                val structJson = JSONObject(buildEnhancementJson(translatedStructured))
                structJson.put("translatedText", translatedFormatted)
                structJson.put("formattedText", translatedFormatted)
                structJson.toString()
            }

            "ocr_photo" -> {
                val base64Str = json.optString("imageBase64", "")
                val handwritingMode = json.optBoolean("handwritingMode", true)
                val cleanBase64 = base64Str.substringAfter("base64,", base64Str)
                val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                var enhancedInkBase64 = ""
                if (bmp != null) {
                    val inkBmp = RecipeAIEngine.enhanceHandwritingBitmapForOcr(bmp)
                    val baos = ByteArrayOutputStream()
                    inkBmp.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                    enhancedInkBase64 = "data:image/jpeg;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                }
                val boxes = if (bmp != null) {
                    runBlocking { RecipeAIEngine.extractOcrBoxesFromBitmap(bmp, handwritingMode = handwritingMode) }
                } else emptyList()
                val ocrText = if (boxes.isNotEmpty()) {
                    RecipeAIEngine.reconstructTextFromOcrBoxes(boxes)
                } else if (bmp != null) {
                    runBlocking { RecipeAIEngine.extractTextFromBitmap(bmp) }
                } else ""
                val structured = RecipeAIEngine.enhanceRecipeOffline(ocrText.ifBlank { "Nuova Ricetta da Foto" })
                val formattedClean = if (ocrText.isNotBlank()) {
                    RecipeAIEngine.formatStructuredAsEssentialText(structured)
                } else ""
                val structJson = JSONObject(buildEnhancementJson(structured))
                structJson.put("rawText", formattedClean)
                structJson.put("originalRawText", ocrText)
                structJson.put("enhancedInkBase64", enhancedInkBase64)
                val boxesArr = JSONArray()
                boxes.forEach { b ->
                    boxesArr.put(JSONObject().apply {
                        put("id", b.id)
                        put("text", b.text)
                        put("leftRatio", b.leftRatio.toDouble())
                        put("topRatio", b.topRatio.toDouble())
                        put("rightRatio", b.rightRatio.toDouble())
                        put("bottomRatio", b.bottomRatio.toDouble())
                        put("isSelected", b.isSelected)
                    })
                }
                structJson.put("boxes", boxesArr)
                structJson.toString()
            }

            else -> "{\"ok\":false}"
        }
    }

    private fun buildEnhancementJson(res: com.example.ai.RecipeEnhancementResult): String {
        val obj = JSONObject()
        obj.put("ok", true)
        obj.put("title", res.title)
        obj.put("category", res.category.name)
        obj.put("station", res.station.name)
        obj.put("servings", res.servings)
        obj.put("prepTimeMinutes", res.prepTimeMinutes)
        obj.put("description", res.description)
        obj.put("miseEnPlace", res.miseEnPlace)
        obj.put("notes", res.notes)
        obj.put("isAiGenerated", res.isAiGenerated)
        val ingArr = JSONArray()
        res.ingredients.forEach { ing ->
            ingArr.put(JSONObject().apply {
                put("name", ing.name)
                put("amount", ing.amount)
                put("unit", ing.unit)
                put("note", ing.note ?: "")
            })
        }
        obj.put("ingredients", ingArr)
        val stpArr = JSONArray()
        res.steps.forEach { stp ->
            stpArr.put(JSONObject().apply {
                put("number", stp.stepNumber)
                put("instruction", stp.instruction)
                put("timer", stp.timerMinutes ?: 0)
            })
        }
        obj.put("steps", stpArr)
        val alArr = JSONArray()
        res.allergens.forEach { alArr.put(it.name) }
        obj.put("allergens", alArr)
        return obj.toString()
    }

    private fun buildJsonData(): String {
        val recipes = recipeRepo.recipes.value
        val tasks = taskRepo.tasks.value
        val s = settingsProvider()

        val effectiveCatOrder = com.example.model.DefaultRecipeCategories.normalizedList(s.categoryOrder)

        return buildString {
            append("{")
            append("\"status\":\"online\",")
            append("\"settings\":{")
            append("\"restaurantName\":${quote(s.restaurantName)},")
            append("\"chefName\":${quote(s.chefName)},")
            append("\"fontSize\":${quote(s.fontSize.name)},")
            append("\"customBgColor\":${quote(longToCssHex(s.customBgHex))},")
            append("\"customCardColor\":${quote(longToCssHex(s.customCardHex))},")
            append("\"customSurfaceColor\":${quote(longToCssHex(s.customSurfaceHex))},")
            append("\"customBorderColor\":${quote(longToCssHex(s.customBorderHex))},")
            append("\"customPrimaryColor\":${quote(longToCssHex(s.customPrimaryHex))},")
            append("\"customTextPrimaryColor\":${quote(longToCssHex(s.customTextPrimaryHex))},")
            append("\"customTextSecColor\":${quote(longToCssHex(s.customTextSecondaryHex))},")
            append("\"showEsp32Option\":${s.showEsp32Option},")
            append("\"categoryOrder\":[${effectiveCatOrder.joinToString(",") { quote(it) }}],")
            val normColors = com.example.model.DefaultToDoColors.normalized(s.todoColors)
            append("\"todoColors\":[${normColors.joinToString(",") { "{\"index\":${it.index},\"label\":${quote(it.label)},\"color\":${quote(longToCssHex(it.colorHex))}}" }}]")
            append("},")
            append("\"recipes\":[")
            append(recipes.joinToString(",") { r ->
                val hasImg = r.drawableResId != null || !r.imageUrl.isNullOrBlank()
                buildString {
                    append("{")
                    append("\"id\":${quote(r.id)},")
                    append("\"title\":${quote(r.title)},")
                    append("\"category\":${quote(r.effectiveCategoryName)},")
                    append("\"customCategory\":${quote(r.effectiveCategoryName)},")
                    append("\"categoryKey\":${quote(r.effectiveCategoryName)},")
                    append("\"station\":${quote(r.station.displayName)},")
                    append("\"stationKey\":${quote(r.station.name)},")
                    append("\"servings\":${r.servings},")
                    append("\"prepTime\":${r.prepTimeMinutes},")
                    append("\"isFavorite\":${r.isFavorite},")
                    append("\"description\":${quote(r.description)},")
                    append("\"miseEnPlace\":${quote(r.miseEnPlace)},")
                    append("\"notes\":${quote(r.notes)},")
                    append("\"createdAt\":${r.createdAt},")
                    append("\"imageUrl\":${if (hasImg) quote("/api/recipe-image?id=${r.id}&t=${r.createdAt}") else "null"},")
                    append("\"allergens\":[${r.allergens.joinToString(",") { quote(it.displayName) }}],")
                    append("\"allergenKeys\":[${r.allergens.joinToString(",") { quote(it.name) }}],")
                    append("\"ingredients\":[")
                    append(r.ingredients.joinToString(",") { ing ->
                        "{\"name\":${quote(ing.name)},\"amount\":${ing.amount},\"unit\":${quote(ing.unit)},\"note\":${quote(ing.note ?: "")}}"
                    })
                    append("],")
                    append("\"steps\":[")
                    append(r.steps.joinToString(",") { stp ->
                        "{\"number\":${stp.stepNumber},\"instruction\":${quote(stp.instruction)},\"timer\":${stp.timerMinutes ?: 0}}"
                    })
                    append("]")
                    append("}")
                }
            })
            append("],")
            append("\"tasks\":[")
            append(tasks.joinToString(",") { t ->
                buildString {
                    append("{")
                    append("\"id\":${quote(t.id)},")
                    append("\"recipeId\":${if (!t.recipeId.isNullOrBlank()) quote(t.recipeId) else "null"},")
                    append("\"title\":${quote(t.title)},")
                    append("\"station\":${quote(t.station.displayName)},")
                    append("\"stationKey\":${quote(t.station.name)},")
                    append("\"day\":${quote(t.dayOfWeek.name)},")
                    append("\"dayFull\":${quote(t.dayOfWeek.fullName)},")
                    append("\"dateIso\":${if (!t.dateIso.isNullOrBlank()) quote(t.dateIso) else "null"},")
                    append("\"repeatDays\":[${t.repeatDays.joinToString(",") { quote(it.name) }}],")
                    append("\"shift\":${quote(t.shift.displayName)},")
                    append("\"shiftKey\":${quote(t.shift.name)},")
                    append("\"minutes\":${t.estimatedMinutes},")
                    append("\"assignedTo\":${quote(t.assignedTo)},")
                    append("\"priority\":${quote(t.priority.displayName)},")
                    append("\"priorityKey\":${quote(t.priority.name)},")
                    append("\"portions\":${t.portions},")
                    append("\"notes\":${quote(t.notes)},")
                    append("\"completed\":${t.isCompleted},")
                    append("\"completedAt\":${t.completedAt ?: "null"},")
                    append("\"colorIndex\":${t.colorIndex.coerceIn(0, 4)}")
                    append("}")
                }
            })
            append("],")
            append("\"calendarDays\":{")
            append(taskRepo.calendarDays.value.entries.joinToString(",") { (k, v) ->
                "${quote(k)}:{\"dateIso\":${quote(v.dateIso)},\"isWorkDay\":${v.isWorkDay},\"eventTitle\":${quote(v.eventTitle)}}"
            })
            append("},")
            append("\"shoppingItems\":[")
            append(shoppingRepo.items.value.joinToString(",") { s ->
                buildString {
                    append("{")
                    append("\"id\":${quote(s.id)},")
                    append("\"name\":${quote(s.name)},")
                    append("\"quantity\":${quote(s.quantity)},")
                    append("\"category\":${quote(s.category)},")
                    append("\"note\":${quote(s.note)},")
                    append("\"checked\":${s.checked},")
                    append("\"sourceRecipeTitle\":${if (!s.sourceRecipeTitle.isNullOrBlank()) quote(s.sourceRecipeTitle) else "null"},")
                    append("\"createdAt\":${s.createdAt}")
                    append("}")
                }
            })
            append("]")
            append("}")
        }
    }

    private fun parseCssHexToLong(hexStr: String?): Long? {
        val clean = hexStr?.trim()?.removePrefix("#") ?: return null
        if (clean.length != 6) return null
        return try {
            val rgb = clean.toLong(16)
            0xFF000000L or rgb
        } catch (_: Exception) {
            null
        }
    }

    private fun longToCssHex(colorLong: Long?): String {
        if (colorLong == null) return ""
        val rgb = colorLong and 0xFFFFFFL
        return String.format("#%06X", rgb)
    }

    private fun quote(s: String): String {
        val escaped = s
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "")
        return "\"$escaped\""
    }

    private fun sendResponse(output: OutputStream, status: String, contentType: String, content: String) {
        val bytes = content.toByteArray(Charsets.UTF_8)
        sendRawResponse(output, status, contentType, bytes)
    }

    private fun sendRawResponse(
        output: OutputStream,
        status: String,
        contentType: String,
        bytes: ByteArray,
        cacheControl: String = "no-cache"
    ) {
        val headers = buildString {
            append("HTTP/1.1 $status\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Access-Control-Allow-Headers: Content-Type\r\n")
            append("Cache-Control: $cacheControl\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(headers.toByteArray(Charsets.UTF_8))
        output.write(bytes)
    }

    private fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val intf = interfaces.nextElement()
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return addr.hostAddress ?: "127.0.0.1"
                    }
                }
            }
        } catch (_: Exception) {
        }
        return "127.0.0.1"
    }

    private fun loadAssetBytes(fileName: String): ByteArray? {
        return try {
            context.assets.open(fileName).use { it.readBytes() }
        } catch (_: Exception) {
            null
        }
    }

    private fun getCachedWebAppHtmlBytes(): ByteArray {
        cachedWebAppHtmlBytes?.let { return it }
        return try {
            val stream = runCatching { context.assets.open("index.html") }.getOrElse {
                context.assets.open("ios_webapp.html")
            }
            stream.use { it.readBytes() }.also {
                cachedWebAppHtmlBytes = it
            }
        } catch (e: Exception) {
            "<html><body><h1>Errore caricamento Web App iOS</h1></body></html>".toByteArray(Charsets.UTF_8)
        }
    }
}
