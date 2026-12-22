package com.example.model

enum class KitchenDayOfWeek(val shortName: String, val fullName: String) {
    LUN("Lun", "Lunedì"),
    MAR("Mar", "Martedì"),
    MER("Mer", "Mercoledì"),
    GIO("Gio", "Giovedì"),
    VEN("Ven", "Venerdì"),
    SAB("Sab", "Sabato"),
    DOM("Dom", "Domenica")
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
    val shift: KitchenShift = KitchenShift.MISE_EN_PLACE,
    val station: KitchenStation = KitchenStation.TUTTE,
    val priority: TaskPriority = TaskPriority.MEDIA,
    val assignedTo: String = "Brigata",
    val estimatedMinutes: Int = 30,
    val isCompleted: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
