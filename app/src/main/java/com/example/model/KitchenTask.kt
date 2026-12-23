package com.example.model

enum class KitchenDayOfWeek(val shortName: String, val initial: String, val fullName: String) {
    LUN("Lun", "L", "Lunedì"),
    MAR("Mar", "M", "Martedì"),
    MER("Mer", "M", "Mercoledì"),
    GIO("Gio", "G", "Giovedì"),
    VEN("Ven", "V", "Venerdì"),
    SAB("Sab", "S", "Sabato"),
    DOM("Dom", "D", "Domenica")
}

enum class PlannerScope(val label: String) {
    GIORNO("Giorno"),
    SETTIMANA("Settimana"),
    MESE("Mese")
}

enum class KitchenShift(val displayName: String) {
    TUTTI("Tutti"),
    MISE_EN_PLACE("Mise en place Mattina"),
    PRANZO("Servizio Pranzo"),
    POMERIGGIO_LINEA("Linea Pomeriggio"),
    CENA("Servizio Cena"),
    CHIUSURA_PULIZIE("Chiusura & Riordino")
}

enum class TaskPriority(val displayName: String, val colorHex: Long) {
    ALTA("Alta / Urgente", 0xFFEF4444),
    MEDIA("Media", 0xFFF59E0B),
    BASSA("Normale", 0xFF22C55E)
}

data class KitchenTask(
    val id: String,
    val title: String,
    val recipeId: String? = null,
    val portions: Int = 1,
    val dayOfWeek: KitchenDayOfWeek = KitchenDayOfWeek.LUN,
    val dateIso: String? = null,
    val repeatDays: Set<KitchenDayOfWeek> = emptySet(),
    val shift: KitchenShift = KitchenShift.MISE_EN_PLACE,
    val station: KitchenStation = KitchenStation.TUTTE,
    val priority: TaskPriority = TaskPriority.MEDIA,
    val assignedTo: String = "Brigata",
    val estimatedMinutes: Int = 30,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val colorIndex: Int = 0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun matchesDate(targetDateIso: String, targetDay: KitchenDayOfWeek): Boolean {
        return when {
            repeatDays.isNotEmpty() -> targetDay in repeatDays
            !dateIso.isNullOrBlank() -> dateIso == targetDateIso
            else -> dayOfWeek == targetDay
        }
    }

    val isRecurring: Boolean get() = repeatDays.isNotEmpty()
}

data class CalendarDayEntry(
    val dateIso: String,
    val isWorkDay: Boolean = true,
    val eventTitle: String = ""
)

data class NamedKitchenTimer(
    val id: String,
    val label: String,
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val endEpochMs: Long = 0L
)

data class TimerPreset(
    val id: String,
    val label: String,
    val minutes: Int
)
