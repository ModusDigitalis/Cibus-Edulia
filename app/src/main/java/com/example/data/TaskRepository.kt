package com.example.data

import android.content.Context
import com.example.model.KitchenDayOfWeek
import com.example.model.KitchenShift
import com.example.model.KitchenStation
import com.example.model.KitchenTask
import com.example.model.Recipe
import com.example.model.TaskPriority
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
    }

    private val cacheFileName = "tasks_cache.json"
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _tasks = MutableStateFlow<List<KitchenTask>>(loadTasks())
    val tasks: StateFlow<List<KitchenTask>> = _tasks.asStateFlow()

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

                        loaded.add(
                            KitchenTask(
                                id = obj.optString("id", UUID.randomUUID().toString()),
                                title = obj.optString("title", "Attività Cucina"),
                                recipeId = obj.optString("recipeId", "").ifBlank { null },
                                portions = obj.optInt("portions", 4),
                                dayOfWeek = day,
                                shift = shift,
                                station = station,
                                priority = priority,
                                assignedTo = obj.optString("assignedTo", "Brigata"),
                                estimatedMinutes = obj.optInt("estimatedMinutes", 20),
                                isCompleted = obj.optBoolean("isCompleted", false),
                                notes = obj.optString("notes", "")
                            )
                        )
                    }
                    if (loaded.isNotEmpty()) return loaded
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
                    val obj = JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("recipeId", t.recipeId ?: "")
                        put("portions", t.portions)
                        put("dayOfWeek", t.dayOfWeek.name)
                        put("shift", t.shift.name)
                        put("station", t.station.name)
                        put("priority", t.priority.name)
                        put("assignedTo", t.assignedTo)
                        put("estimatedMinutes", t.estimatedMinutes)
                        put("isCompleted", t.isCompleted)
                        put("notes", t.notes)
                    }
                    arr.put(obj)
                }
                File(ctx.filesDir, cacheFileName).writeText(arr.toString())
            } catch (_: Exception) {}
        }
    }

    fun addTask(task: KitchenTask) {
        _tasks.value = listOf(task) + _tasks.value
        saveToDisk()
    }

    fun addTaskFromRecipe(
        recipe: Recipe,
        portions: Int,
        day: KitchenDayOfWeek,
        shift: KitchenShift,
        assignedTo: String,
        priority: TaskPriority
    ) {
        val newTask = KitchenTask(
            id = UUID.randomUUID().toString(),
            title = "Preparazione ${recipe.title} (${portions} porz.)",
            recipeId = recipe.id,
            portions = portions,
            dayOfWeek = day,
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
        _tasks.value = _tasks.value.map {
            if (it.id == id) it.copy(isCompleted = !it.isCompleted) else it
        }
        saveToDisk()
    }

    fun deleteTask(id: String) {
        _tasks.value = _tasks.value.filter { it.id != id }
        saveToDisk()
    }

    fun updateTask(task: KitchenTask) {
        _tasks.value = _tasks.value.map {
            if (it.id == task.id) task else it
        }
        saveToDisk()
    }

    fun clearCompleted(day: KitchenDayOfWeek) {
        _tasks.value = _tasks.value.filterNot { it.dayOfWeek == day && it.isCompleted }
        saveToDisk()
    }

    fun clearAllTasks() {
        _tasks.value = emptyList()
        saveToDisk()
    }

    fun generateWeeklyPlanTxt(): String {
        return buildString {
            appendLine("=== PIANO DI LAVORO SETTIMANALE & LINEA CUCINA ===")
            appendLine("Data generazione: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.ITALY).format(java.util.Date())}")
            appendLine("==================================================")
            KitchenDayOfWeek.values().forEach { day ->
                val dayTasks = _tasks.value.filter { it.dayOfWeek == day }
                if (dayTasks.isNotEmpty()) {
                    appendLine("\n📅 ${day.fullName.uppercase()} (${dayTasks.count { it.isCompleted }}/${dayTasks.size} completati):")
                    dayTasks.forEach { task ->
                        val check = if (task.isCompleted) "[X]" else "[ ]"
                        appendLine("• $check ${task.title} | Turno: ${task.shift.displayName} | Resp: ${task.assignedTo} | Priorità: ${task.priority.displayName}")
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
