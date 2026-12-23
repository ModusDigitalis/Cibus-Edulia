package com.example.data

import android.content.Context
import com.example.model.CalendarDayEntry
import com.example.model.KitchenDayOfWeek
import com.example.model.KitchenShift
import com.example.model.KitchenStation
import com.example.model.KitchenTask
import com.example.model.NamedKitchenTimer
import com.example.model.Recipe
import com.example.model.TaskPriority
import com.example.model.TimerPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class TaskRepository(
    private val context: Context? = null
) {
    companion object {
        @Volatile
        private var INSTANCE: TaskRepository? = null

        fun getInstance(context: Context): TaskRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: TaskRepository(context.applicationContext).also { INSTANCE = it }
            }
        }

        fun defaultTimerPresets(): List<TimerPreset> = listOf(
            TimerPreset("p-3", "3m", 3),
            TimerPreset("p-5", "5m", 5),
            TimerPreset("p-10", "10m", 10),
            TimerPreset("p-15", "15m", 15),
            TimerPreset("p-25", "25m", 25),
            TimerPreset("p-45", "45m", 45)
        )

        const val AUTO_DELETE_AFTER_MS = 24L * 60L * 60L * 1000L
    }

    private val cacheFileName = "tasks_cache.json"
    private val calendarFileName = "calendar_days_cache.json"
    private val timerPresetsFileName = "timer_presets_cache.json"
    private val timersFileName = "named_timers_cache.json"
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _tasks = MutableStateFlow<List<KitchenTask>>(loadTasks())
    val tasks: StateFlow<List<KitchenTask>> = _tasks.asStateFlow()

    private val _calendarDays = MutableStateFlow<Map<String, CalendarDayEntry>>(loadCalendarDays())
    val calendarDays: StateFlow<Map<String, CalendarDayEntry>> = _calendarDays.asStateFlow()

    private val _timerPresets = MutableStateFlow<List<TimerPreset>>(loadTimerPresets())
    val timerPresets: StateFlow<List<TimerPreset>> = _timerPresets.asStateFlow()

    private val _namedTimers = MutableStateFlow<List<NamedKitchenTimer>>(loadNamedTimers())
    val namedTimers: StateFlow<List<NamedKitchenTimer>> = _namedTimers.asStateFlow()

    private fun loadTasks(): List<KitchenTask> {
        if (context != null) {
            try {
                val file = File(context.filesDir, cacheFileName)
                if (file.exists()) {
                    val arr = JSONArray(file.readText())
                    val loaded = mutableListOf<KitchenTask>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val day = KitchenDayOfWeek.values().find {
                            it.name.equals(obj.optString("dayOfWeek"), ignoreCase = true) ||
                                it.shortName.equals(obj.optString("dayOfWeek"), ignoreCase = true)
                        } ?: KitchenDayOfWeek.LUN
                        val shift = KitchenShift.values().find {
                            it.name.equals(obj.optString("shift"), ignoreCase = true) ||
                                it.displayName.equals(obj.optString("shift"), ignoreCase = true)
                        } ?: KitchenShift.MISE_EN_PLACE
                        val station = KitchenStation.values().find {
                            it.name.equals(obj.optString("station"), ignoreCase = true) ||
                                it.displayName.equals(obj.optString("station"), ignoreCase = true)
                        } ?: KitchenStation.TUTTE
                        val priority = TaskPriority.values().find {
                            it.name.equals(obj.optString("priority"), ignoreCase = true) ||
                                it.displayName.equals(obj.optString("priority"), ignoreCase = true)
                        } ?: TaskPriority.MEDIA
                        val dateIso = obj.optString("dateIso", "").ifBlank { null }
                        val repeatDays = mutableSetOf<KitchenDayOfWeek>()
                        val repArr = obj.optJSONArray("repeatDays")
                        if (repArr != null) {
                            for (j in 0 until repArr.length()) {
                                val raw = repArr.optString(j)
                                KitchenDayOfWeek.values().find {
                                    it.name.equals(raw, ignoreCase = true)
                                }?.let { repeatDays.add(it) }
                            }
                        }

                        loaded.add(
                            KitchenTask(
                                id = obj.optString("id", UUID.randomUUID().toString()),
                                title = obj.optString("title", "Attività Cucina"),
                                recipeId = obj.optString("recipeId", "").ifBlank { null },
                                portions = obj.optInt("portions", 4),
                                dayOfWeek = day,
                                dateIso = dateIso,
                                repeatDays = repeatDays,
                                shift = shift,
                                station = station,
                                priority = priority,
                                assignedTo = obj.optString("assignedTo", "Brigata"),
                                estimatedMinutes = obj.optInt("estimatedMinutes", 20),
                                isCompleted = obj.optBoolean("isCompleted", false),
                                completedAt = obj.optLong("completedAt", 0L).takeIf { it > 0L },
                                colorIndex = obj.optInt("colorIndex", 0).coerceIn(0, 4),
                                notes = obj.optString("notes", "")
                            )
                        )
                    }
                    val now = System.currentTimeMillis()
                    return loaded.filterNot {
                        it.isCompleted && it.completedAt != null && (now - it.completedAt) >= AUTO_DELETE_AFTER_MS
                    }
                }
            } catch (_: Exception) {}
        }
        return getInitialTasks()
    }

    private fun saveToDisk() {
        val ctx = context ?: return
        val snapshot = _tasks.value
        ioScope.launch {
            try {
                val arr = JSONArray()
                snapshot.forEach { t ->
                    val repArr = JSONArray()
                    t.repeatDays.forEach { repArr.put(it.name) }
                    val obj = JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("recipeId", t.recipeId ?: "")
                        put("portions", t.portions)
                        put("dayOfWeek", t.dayOfWeek.name)
                        put("dateIso", t.dateIso ?: "")
                        put("repeatDays", repArr)
                        put("shift", t.shift.name)
                        put("station", t.station.name)
                        put("priority", t.priority.name)
                        put("assignedTo", t.assignedTo)
                        put("estimatedMinutes", t.estimatedMinutes)
                        put("isCompleted", t.isCompleted)
                        put("completedAt", t.completedAt ?: 0L)
                        put("colorIndex", t.colorIndex.coerceIn(0, 4))
                        put("notes", t.notes)
                    }
                    arr.put(obj)
                }
                File(ctx.filesDir, cacheFileName).writeText(arr.toString())
            } catch (_: Exception) {}
        }
    }

    private fun loadCalendarDays(): Map<String, CalendarDayEntry> {
        val ctx = context ?: return emptyMap()
        return try {
            val file = File(ctx.filesDir, calendarFileName)
            if (!file.exists()) return emptyMap()
            val arr = JSONArray(file.readText())
            val map = linkedMapOf<String, CalendarDayEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val dateIso = obj.optString("dateIso", "")
                if (dateIso.isNotBlank()) {
                    map[dateIso] = CalendarDayEntry(
                        dateIso = dateIso,
                        isWorkDay = obj.optBoolean("isWorkDay", true),
                        eventTitle = obj.optString("eventTitle", "")
                    )
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveCalendarDaysToDisk() {
        val ctx = context ?: return
        val snapshot = _calendarDays.value
        ioScope.launch {
            try {
                val arr = JSONArray()
                snapshot.values.forEach { entry ->
                    arr.put(
                        JSONObject().apply {
                            put("dateIso", entry.dateIso)
                            put("isWorkDay", entry.isWorkDay)
                            put("eventTitle", entry.eventTitle)
                        }
                    )
                }
                File(ctx.filesDir, calendarFileName).writeText(arr.toString())
            } catch (_: Exception) {}
        }
    }

    private fun loadTimerPresets(): List<TimerPreset> {
        val ctx = context ?: return defaultTimerPresets()
        return try {
            val file = File(ctx.filesDir, timerPresetsFileName)
            if (!file.exists()) return defaultTimerPresets()
            val arr = JSONArray(file.readText())
            val list = mutableListOf<TimerPreset>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val mins = obj.optInt("minutes", 0)
                if (mins > 0) {
                    list.add(
                        TimerPreset(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            label = obj.optString("label", "${mins}m").ifBlank { "${mins}m" },
                            minutes = mins
                        )
                    )
                }
            }
            if (list.isNotEmpty()) list else defaultTimerPresets()
        } catch (_: Exception) {
            defaultTimerPresets()
        }
    }

    private fun saveTimerPresetsToDisk() {
        val ctx = context ?: return
        val snapshot = _timerPresets.value
        ioScope.launch {
            try {
                val arr = JSONArray()
                snapshot.forEach { p ->
                    arr.put(
                        JSONObject().apply {
                            put("id", p.id)
                            put("label", p.label)
                            put("minutes", p.minutes)
                        }
                    )
                }
                File(ctx.filesDir, timerPresetsFileName).writeText(arr.toString())
            } catch (_: Exception) {}
        }
    }

    private fun loadNamedTimers(): List<NamedKitchenTimer> {
        val ctx = context ?: return emptyList()
        return try {
            val file = File(ctx.filesDir, timersFileName)
            if (!file.exists()) return emptyList()
            val arr = JSONArray(file.readText())
            val now = System.currentTimeMillis()
            val list = mutableListOf<NamedKitchenTimer>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val isRunning = obj.optBoolean("isRunning", false)
                val endEpochMs = obj.optLong("endEpochMs", 0L)
                val savedRem = obj.optInt("remainingSeconds", 0)
                val total = obj.optInt("totalSeconds", savedRem).coerceAtLeast(1)
                val rem = if (isRunning && endEpochMs > 0L) {
                    ((endEpochMs - now) / 1000L).toInt().coerceAtLeast(0)
                } else {
                    savedRem.coerceAtLeast(0)
                }
                val finished = obj.optBoolean("isFinished", false) || (isRunning && rem == 0)
                list.add(
                    NamedKitchenTimer(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        label = obj.optString("label", "Timer"),
                        totalSeconds = total,
                        remainingSeconds = rem,
                        isRunning = isRunning && rem > 0,
                        isFinished = finished,
                        endEpochMs = if (isRunning && rem > 0) endEpochMs else 0L
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun persistNamedTimers(timers: List<NamedKitchenTimer>) {
        _namedTimers.value = timers
        val ctx = context ?: return
        ioScope.launch {
            try {
                val arr = JSONArray()
                timers.forEach { t ->
                    arr.put(
                        JSONObject().apply {
                            put("id", t.id)
                            put("label", t.label)
                            put("totalSeconds", t.totalSeconds)
                            put("remainingSeconds", t.remainingSeconds)
                            put("isRunning", t.isRunning)
                            put("isFinished", t.isFinished)
                            put("endEpochMs", t.endEpochMs)
                        }
                    )
                }
                File(ctx.filesDir, timersFileName).writeText(arr.toString())
            } catch (_: Exception) {}
        }
    }

    fun addTimerPreset(label: String, minutes: Int) {
        val safeMins = minutes.coerceIn(1, 720)
        val cleanLabel = label.trim().ifBlank { "${safeMins}m" }
        _timerPresets.value = _timerPresets.value + TimerPreset(
            id = UUID.randomUUID().toString(),
            label = cleanLabel,
            minutes = safeMins
        )
        saveTimerPresetsToDisk()
    }

    fun updateTimerPreset(preset: TimerPreset) {
        _timerPresets.value = _timerPresets.value.map {
            if (it.id == preset.id) preset.copy(
                label = preset.label.trim().ifBlank { "${preset.minutes}m" },
                minutes = preset.minutes.coerceIn(1, 720)
            ) else it
        }
        saveTimerPresetsToDisk()
    }

    fun deleteTimerPreset(id: String) {
        _timerPresets.value = _timerPresets.value.filterNot { it.id == id }
        saveTimerPresetsToDisk()
    }

    fun resetTimerPresets() {
        _timerPresets.value = defaultTimerPresets()
        saveTimerPresetsToDisk()
    }

    fun setCalendarDay(entry: CalendarDayEntry) {
        val updated = _calendarDays.value.toMutableMap()
        if (entry.isWorkDay && entry.eventTitle.isBlank()) {
            updated.remove(entry.dateIso)
        } else {
            updated[entry.dateIso] = entry.copy(eventTitle = entry.eventTitle.trim())
        }
        _calendarDays.value = updated
        saveCalendarDaysToDisk()
    }

    fun toggleWorkDay(dateIso: String) {
        val current = _calendarDays.value[dateIso] ?: CalendarDayEntry(dateIso = dateIso, isWorkDay = true)
        setCalendarDay(current.copy(isWorkDay = !current.isWorkDay))
    }

    fun setDayEvent(dateIso: String, eventTitle: String) {
        val current = _calendarDays.value[dateIso] ?: CalendarDayEntry(dateIso = dateIso, isWorkDay = true)
        setCalendarDay(current.copy(eventTitle = eventTitle.trim()))
    }

    fun addTask(task: KitchenTask) {
        val normalizedDay = task.repeatDays.firstOrNull() ?: task.dayOfWeek
        _tasks.value = listOf(task.copy(dayOfWeek = normalizedDay)) + _tasks.value
        saveToDisk()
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
        val newTask = KitchenTask(
            id = UUID.randomUUID().toString(),
            title = "Preparazione ${recipe.title} ($portions porz.)",
            recipeId = recipe.id,
            portions = portions,
            dayOfWeek = repeatDays.firstOrNull() ?: day,
            dateIso = dateIso,
            repeatDays = repeatDays,
            shift = shift,
            station = recipe.station,
            priority = priority,
            assignedTo = assignedTo.ifBlank { "Capo Partita ${recipe.station.displayName}" },
            estimatedMinutes = recipe.prepTimeMinutes,
            notes = "Controllare scheda tecnica e prelievo ingredienti in magazzino."
        )
        addTask(newTask)
    }

    fun toggleTaskCompletion(id: String) {
        val now = System.currentTimeMillis()
        _tasks.value = _tasks.value.map {
            if (it.id == id) {
                val nextDone = !it.isCompleted
                it.copy(
                    isCompleted = nextDone,
                    completedAt = if (nextDone) now else null
                )
            } else it
        }
        saveToDisk()
    }

    fun purgeExpiredCompletedTasks(now: Long = System.currentTimeMillis()): Int {
        val current = _tasks.value
        val kept = current.filterNot {
            it.isCompleted && it.completedAt != null && (now - it.completedAt) >= AUTO_DELETE_AFTER_MS
        }
        val removed = current.size - kept.size
        if (removed > 0) {
            _tasks.value = kept
            saveToDisk()
        }
        return removed
    }

    fun rescheduleTaskToDate(id: String, targetDateIso: String, targetDay: KitchenDayOfWeek) {
        _tasks.value = _tasks.value.map {
            if (it.id == id) {
                it.copy(
                    dateIso = targetDateIso,
                    dayOfWeek = targetDay,
                    repeatDays = emptySet()
                )
            } else it
        }
        saveToDisk()
    }

    fun reorderTasks(fromId: String, toId: String) {
        if (fromId == toId) return
        val mutable = _tasks.value.toMutableList()
        val fromIdx = mutable.indexOfFirst { it.id == fromId }
        val toIdx = mutable.indexOfFirst { it.id == toId }
        if (fromIdx < 0 || toIdx < 0 || fromIdx == toIdx) return
        val moved = mutable.removeAt(fromIdx)
        mutable.add(toIdx, moved)
        _tasks.value = mutable
        saveToDisk()
    }

    fun deleteTask(id: String) {
        _tasks.value = _tasks.value.filter { it.id != id }
        saveToDisk()
    }

    fun updateTask(task: KitchenTask) {
        val normalizedDay = task.repeatDays.firstOrNull() ?: task.dayOfWeek
        _tasks.value = _tasks.value.map {
            if (it.id == task.id) task.copy(dayOfWeek = normalizedDay) else it
        }
        saveToDisk()
    }

    fun clearCompleted(day: KitchenDayOfWeek) {
        _tasks.value = _tasks.value.filterNot {
            it.isCompleted && (it.dayOfWeek == day || day in it.repeatDays)
        }
        saveToDisk()
    }

    fun clearAllTasks() {
        _tasks.value = emptyList()
        _calendarDays.value = emptyMap()
        saveToDisk()
        saveCalendarDaysToDisk()
    }

    fun generateWeeklyPlanTxt(): String {
        return buildString {
            appendLine("=== PIANO DI LAVORO SETTIMANALE & LINEA CUCINA ===")
            appendLine("Data generazione: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.ITALY).format(java.util.Date())}")
            appendLine("==================================================")
            KitchenDayOfWeek.values().forEach { day ->
                val dayTasks = _tasks.value.filter {
                    if (it.repeatDays.isNotEmpty()) day in it.repeatDays else it.dayOfWeek == day
                }
                if (dayTasks.isNotEmpty()) {
                    appendLine("\n📅 ${day.fullName.uppercase()} (${dayTasks.count { it.isCompleted }}/${dayTasks.size} completati):")
                    dayTasks.forEach { task ->
                        val check = if (task.isCompleted) "[X]" else "[ ]"
                        val rep = if (task.repeatDays.isNotEmpty()) " | Ripete: ${task.repeatDays.joinToString(",") { it.shortName }}" else ""
                        appendLine("• $check ${task.title} | Turno: ${task.shift.displayName} | Resp: ${task.assignedTo} | Priorità: ${task.priority.displayName}$rep")
                    }
                }
            }
        }
    }

    private fun getInitialTasks(): List<KitchenTask> {
        return listOf(
            KitchenTask(
                id = "task-1",
                title = "Impasto e prima lievitazione Pane (28 porz.)",
                recipeId = "pane-rustico",
                portions = 28,
                dayOfWeek = KitchenDayOfWeek.LUN,
                repeatDays = setOf(KitchenDayOfWeek.LUN, KitchenDayOfWeek.MER, KitchenDayOfWeek.VEN),
                shift = KitchenShift.MISE_EN_PLACE,
                station = KitchenStation.LIEVITATI_FORNO,
                priority = TaskPriority.ALTA,
                assignedTo = "Fornaio",
                estimatedMinutes = 180,
                isCompleted = true,
                notes = "Autolisi ore 07:30, maturazione in cella a 4°C"
            ),
            KitchenTask(
                id = "task-2",
                title = "Stiratura e cottura Grissini 1.5 per cestini pranzo",
                recipeId = "grissini-1",
                portions = 50,
                dayOfWeek = KitchenDayOfWeek.LUN,
                shift = KitchenShift.MISE_EN_PLACE,
                station = KitchenStation.LIEVITATI_FORNO,
                priority = TaskPriority.MEDIA,
                assignedTo = "Aiuto Cuoco",
                estimatedMinutes = 35,
                isCompleted = false
            ),
            KitchenTask(
                id = "task-3",
                title = "Mise en place Guanciale e pastella Carbonara (linea espressa)",
                recipeId = "carbonara-perfetta",
                portions = 20,
                dayOfWeek = KitchenDayOfWeek.LUN,
                shift = KitchenShift.PRANZO,
                station = KitchenStation.PRIMI,
                priority = TaskPriority.ALTA,
                assignedTo = "Chef Primi",
                estimatedMinutes = 20,
                isCompleted = false
            ),
            KitchenTask(
                id = "task-4",
                title = "Chiusura e riordino postazioni di linea fine servizio",
                dayOfWeek = KitchenDayOfWeek.LUN,
                repeatDays = KitchenDayOfWeek.values().toSet(),
                shift = KitchenShift.CHIUSURA_PULIZIE,
                station = KitchenStation.TUTTE,
                priority = TaskPriority.MEDIA,
                assignedTo = "Tutta la Brigata",
                estimatedMinutes = 15,
                isCompleted = false
            ),
            KitchenTask(
                id = "task-5",
                title = "Preparazione 10 vasi Soluzione Giardiniera per scorta",
                recipeId = "giardiniera-soluzione",
                portions = 10,
                dayOfWeek = KitchenDayOfWeek.MAR,
                shift = KitchenShift.POMERIGGIO_LINEA,
                station = KitchenStation.ANTIPASTI_GARDE_MANGER,
                priority = TaskPriority.MEDIA,
                assignedTo = "Garde Manger",
                estimatedMinutes = 45,
                isCompleted = false
            )
        )
    }
}
