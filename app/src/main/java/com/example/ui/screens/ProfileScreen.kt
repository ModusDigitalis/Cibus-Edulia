package com.example.ui.screens

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DefaultKitchenPalette
import com.example.model.DefaultToDoColors
import com.example.model.KitchenFontSize
import com.example.model.KitchenSettings
import com.example.model.Recipe
import com.example.model.ToDoColorSlot
import com.example.ui.theme.JetBrainsMono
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

private enum class ColorParamKey(
    val title: String,
    val subtitle: String,
    val defaultHex: Long
) {
    BG("1. Sfondo Principale", "Colore di fondo generale dell'applicazione", DefaultKitchenPalette.BG_HEX),
    CARD("2. Sfondo Schede (Card)", "Contenitori ricette, box e modali", DefaultKitchenPalette.CARD_HEX),
    SURFACE("3. Superfici & Campi Input", "Campi di testo, chip e pulsanti secondari", DefaultKitchenPalette.SURFACE_HEX),
    BORDER("4. Bordi & Divisori", "Contorni delle schede e linee divisorie", DefaultKitchenPalette.BORDER_HEX),
    PRIMARY("5. Colore Accento Principale", "Pulsanti primari, badge attivi e icone", DefaultKitchenPalette.PRIMARY_HEX),
    TEXT_PRIMARY("6. Testo Principale", "Titoli, intestazioni e nomi delle ricette", DefaultKitchenPalette.TEXT_PRIMARY_HEX),
    TEXT_SECONDARY("7. Testo Secondario", "Sottotitoli, descrizioni, note e dettagli", DefaultKitchenPalette.TEXT_SECONDARY_HEX)
}

private fun formatHex(colorLong: Long): String {
    return String.format("#%06X", colorLong and 0xFFFFFFL)
}

private fun parseHexInput(input: String): Long? {
    val clean = input.trim().removePrefix("#")
    if (clean.length != 6) return null
    return try {
        0xFF000000L or clean.toLong(16)
    } catch (_: Exception) {
        null
    }
}

private fun colorLongToHsv(colorLong: Long): FloatArray {
    val r = ((colorLong shr 16) and 0xFF).toInt()
    val g = ((colorLong shr 8) and 0xFF).toInt()
    val b = (colorLong and 0xFF).toInt()
    val hsv = FloatArray(3)
    AndroidColor.RGBToHSV(r, g, b, hsv)
    return hsv
}

private fun hsvToColorLong(h: Float, s: Float, v: Float): Long {
    val argb = AndroidColor.HSVToColor(floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))
    return (argb.toLong() and 0xFFFFFFL) or 0xFF000000L
}

@Composable
fun ProfileScreen(
    recipes: List<Recipe>,
    settings: KitchenSettings,
    onUpdateSettings: (KitchenSettings) -> Unit,
    onOpenLocalServer: () -> Unit,
    onOpenTxtDialog: () -> Unit,
    onClearAllData: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var restaurantNameInput by remember { mutableStateOf(settings.restaurantName) }
    var chefNameInput by remember { mutableStateOf(settings.chefName) }
    var activeColorParam by remember { mutableStateOf<ColorParamKey?>(ColorParamKey.BG) }
    var activeTodoColorIdx by remember { mutableStateOf<Int?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(settings.restaurantName, settings.chefName) {
        restaurantNameInput = settings.restaurantName
        chefNameInput = settings.chefName
    }

    fun getParamHex(key: ColorParamKey): Long = when (key) {
        ColorParamKey.BG -> settings.customBgHex
        ColorParamKey.CARD -> settings.customCardHex
        ColorParamKey.SURFACE -> settings.customSurfaceHex
        ColorParamKey.BORDER -> settings.customBorderHex
        ColorParamKey.PRIMARY -> settings.customPrimaryHex
        ColorParamKey.TEXT_PRIMARY -> settings.customTextPrimaryHex
        ColorParamKey.TEXT_SECONDARY -> settings.customTextSecondaryHex
    }

    fun updateParamHex(key: ColorParamKey, newHex: Long) {
        val updated = when (key) {
            ColorParamKey.BG -> settings.copy(customBgHex = newHex)
            ColorParamKey.CARD -> settings.copy(customCardHex = newHex)
            ColorParamKey.SURFACE -> settings.copy(customSurfaceHex = newHex)
            ColorParamKey.BORDER -> settings.copy(customBorderHex = newHex)
            ColorParamKey.PRIMARY -> settings.copy(customPrimaryHex = newHex)
            ColorParamKey.TEXT_PRIMARY -> settings.copy(customTextPrimaryHex = newHex)
            ColorParamKey.TEXT_SECONDARY -> settings.copy(customTextSecondaryHex = newHex)
        }
        onUpdateSettings(updated)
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp)
                .padding(bottom = 110.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Impostazioni",
                fontFamily = PlusJakartaSans,
                color = RicetteTextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Selezionatore colore libero per ogni parametro e preferenze",
                color = RicetteTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(16.dp))

            // SEZIONE 1: SELEZIONATORE COLORE PER TUTTI I PARAMETRI (SENZA TEMI PREDEFINITI)
            Text(
                text = "SELEZIONATORE COLORI INTERFACCIA (ANDROID & WEB iOS)",
                fontFamily = PlusJakartaSans,
                color = RicetteTextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicetteCardBg)
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RicetteGreenTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = RicetteGreenPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Colori Parametri Interfaccia",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Tocca un parametro per aprire il selettore colore spettro/RGB/HEX",
                            color = RicetteTextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ColorParamKey.values().forEach { param ->
                        val currentHex = getParamHex(param)
                        val isExpanded = activeColorParam == param

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(RicetteSurfaceHighlight)
                                .border(
                                    width = if (isExpanded) 1.5.dp else 1.dp,
                                    color = if (isExpanded) RicetteGreenPrimary else RicetteCardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        activeColorParam = if (isExpanded) null else param
                                    }
                                    .padding(horizontal = 12.dp, vertical = 11.dp)
                                    .testTag("color_param_${param.name.lowercase()}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Color(currentHex))
                                            .border(1.5.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                                    )
                                    Column {
                                        Text(
                                            text = param.title,
                                            fontFamily = PlusJakartaSans,
                                            color = RicetteTextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = param.subtitle,
                                            color = RicetteTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = formatHex(currentHex),
                                        fontFamily = JetBrainsMono,
                                        color = RicetteGreenPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = RicetteTextSecondary
                                    )
                                }
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                ParameterColorPickerPanel(
                                    colorHex = currentHex,
                                    defaultHex = param.defaultHex,
                                    onColorChanged = { updateParamHex(param, it) }
                                )
                            }
                        }
                    }
                }

                if (settings.hasCustomColors) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onUpdateSettings(
                                settings.copy(
                                    customBgHex = DefaultKitchenPalette.BG_HEX,
                                    customCardHex = DefaultKitchenPalette.CARD_HEX,
                                    customSurfaceHex = DefaultKitchenPalette.SURFACE_HEX,
                                    customBorderHex = DefaultKitchenPalette.BORDER_HEX,
                                    customPrimaryHex = DefaultKitchenPalette.PRIMARY_HEX,
                                    customTextPrimaryHex = DefaultKitchenPalette.TEXT_PRIMARY_HEX,
                                    customTextSecondaryHex = DefaultKitchenPalette.TEXT_SECONDARY_HEX
                                )
                            )
                            Toast.makeText(context, "Tutti i colori ripristinati ai valori base", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RicetteSurfaceHighlight,
                            contentColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_all_colors_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ripristina Tutti i Colori Iniziali",
                            fontFamily = PlusJakartaSans,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // SEZIONE 1B: 5 COLORI BASE TO-DO
            val normalizedTodoColors = remember(settings.todoColors) {
                DefaultToDoColors.normalized(settings.todoColors)
            }
            val todoColorsChanged = remember(normalizedTodoColors) {
                normalizedTodoColors != DefaultToDoColors.DEFAULT_SLOTS
            }
            Text(
                text = "COLORI TO-DO",
                fontFamily = PlusJakartaSans,
                color = RicetteTextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicetteCardBg)
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                normalizedTodoColors.forEach { slot ->
                    val isExpanded = activeTodoColorIdx == slot.index
                    val slotColor = Color(slot.colorHex)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(RicetteSurfaceHighlight)
                            .border(
                                width = if (isExpanded) 1.5.dp else 1.dp,
                                color = if (isExpanded) slotColor else RicetteCardBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    activeTodoColorIdx = if (isExpanded) null else slot.index
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("todo_color_slot_${slot.index}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(slotColor)
                                        .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                                )
                                Text(
                                    text = slot.label,
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteTextPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = RicetteTextSecondary
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            var labelDraft by remember(slot.index, slot.label) { mutableStateOf(slot.label) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = labelDraft,
                                    onValueChange = { raw ->
                                        val clipped = raw.take(16)
                                        labelDraft = clipped
                                        val clean = clipped.trim().ifBlank { DefaultToDoColors.DEFAULT_SLOTS[slot.index].label }
                                        val updatedList = normalizedTodoColors.map {
                                            if (it.index == slot.index) it.copy(label = clean) else it
                                        }
                                        onUpdateSettings(settings.copy(todoColors = updatedList))
                                    },
                                    placeholder = { Text("Etichetta", color = RicetteTextMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = slotColor,
                                        unfocusedBorderColor = RicetteCardBorder,
                                        focusedTextColor = RicetteTextPrimary,
                                        unfocusedTextColor = RicetteTextPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                // 12-color quick palette (2 rows x 6)
                                DefaultToDoColors.QUICK_PALETTE.chunked(6).forEach { paletteRow ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        paletteRow.forEach { palHex ->
                                            val isSelectedHex = (slot.colorHex and 0xFFFFFFL) == (palHex and 0xFFFFFFL)
                                            val pColor = Color(palHex)
                                            val checkColor = if (pColor.luminance() > 0.52f) Color(0xFF0A0F14) else Color.White
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        val updatedList = normalizedTodoColors.map {
                                                            if (it.index == slot.index) it.copy(colorHex = palHex) else it
                                                        }
                                                        onUpdateSettings(settings.copy(todoColors = updatedList))
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(if (isSelectedHex) 32.dp else 26.dp)
                                                        .clip(CircleShape)
                                                        .background(pColor)
                                                        .border(
                                                            width = if (isSelectedHex) 2.5.dp else 1.dp,
                                                            color = if (isSelectedHex) Color.White else Color.White.copy(alpha = 0.2f),
                                                            shape = CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isSelectedHex) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = checkColor,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (todoColorsChanged) {
                    Button(
                        onClick = {
                            onUpdateSettings(settings.copy(todoColors = DefaultToDoColors.DEFAULT_SLOTS))
                            activeTodoColorIdx = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RicetteSurfaceHighlight,
                            contentColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_todo_colors_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ripristina",
                            fontFamily = PlusJakartaSans,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // SEZIONE 2: IDENTITÀ RISTORANTE & CHEF
            Text(
                text = "IDENTITÀ CUCINA E BRIGATA",
                fontFamily = PlusJakartaSans,
                color = RicetteTextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicetteCardBg)
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF59E0B).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Intestazione Ricettario",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Mostrata nella schermata principale e nelle esportazioni",
                            color = RicetteTextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "NOME RISTORANTE / LABORATORIO",
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                )
                Spacer(modifier = Modifier.height(5.dp))
                OutlinedTextField(
                    value = restaurantNameInput,
                    onValueChange = { restaurantNameInput = it },
                    placeholder = { Text("es. Brigata Centrale", color = RicetteTextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RicetteSurfaceHighlight,
                        unfocusedContainerColor = RicetteSurfaceHighlight,
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "RESPONSABILE / EXECUTIVE CHEF",
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                )
                Spacer(modifier = Modifier.height(5.dp))
                OutlinedTextField(
                    value = chefNameInput,
                    onValueChange = { chefNameInput = it },
                    placeholder = { Text("es. Executive Chef", color = RicetteTextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RicetteSurfaceHighlight,
                        unfocusedContainerColor = RicetteSurfaceHighlight,
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        val cleanRest = restaurantNameInput.trim().ifBlank { "Brigata Centrale" }
                        val cleanChef = chefNameInput.trim().ifBlank { "Executive Chef" }
                        onUpdateSettings(
                            settings.copy(
                                restaurantName = cleanRest,
                                chefName = cleanChef
                            )
                        )
                        Toast.makeText(context, "✓ Intestazione brigata salvata!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RicetteGreenPrimary,
                        contentColor = RicetteOnPrimary
                    ),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Salva Intestazione",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // SEZIONE 3: DISPLAY E PREFERENZE DI LETTURA
            Text(
                text = "DISPLAY E PREFERENZE DI SERVIZIO",
                fontFamily = PlusJakartaSans,
                color = RicetteTextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicetteCardBg)
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF38BDF8).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ScreenLockPortrait,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Schermo sempre acceso",
                                fontFamily = PlusJakartaSans,
                                color = RicetteTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Impedisce il blocco schermo mentre cucini",
                                color = RicetteTextSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    Switch(
                        checked = settings.keepScreenOn,
                        onCheckedChange = { onUpdateSettings(settings.copy(keepScreenOn = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = RicetteOnPrimary,
                            checkedTrackColor = RicetteGreenPrimary,
                            uncheckedTrackColor = RicetteSurfaceHighlight
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = RicetteCardBorder, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DIMENSIONE TESTO APP E RICETTE",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                    Text(
                        text = "${(settings.fontSize.scaleFactor * 100).toInt()}%",
                        fontFamily = JetBrainsMono,
                        color = RicetteGreenPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KitchenFontSize.values().forEach { fs ->
                        val isSel = fs == settings.fontSize
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (isSel) RicetteGreenTint else RicetteSurfaceHighlight)
                                .border(
                                    width = if (isSel) 1.5.dp else 1.dp,
                                    color = if (isSel) RicetteGreenPrimary else RicetteCardBorder,
                                    shape = RoundedCornerShape(11.dp)
                                )
                                .clickable {
                                    onUpdateSettings(settings.copy(fontSize = fs))
                                    Toast.makeText(
                                        context,
                                        "Dimensione testo: ${fs.displayName} (${(fs.scaleFactor * 100).toInt()}%)",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                                .testTag("font_size_${fs.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = fs.displayName,
                                fontFamily = PlusJakartaSans,
                                color = if (isSel) RicetteGreenPrimary else RicetteTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = RicetteCardBorder, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Pannello Hardware ESP32",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Mostra endpoint JSON per display esterni nella sezione Wi-Fi",
                            color = RicetteTextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                    Switch(
                        checked = settings.showEsp32Option,
                        onCheckedChange = { onUpdateSettings(settings.copy(showEsp32Option = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = RicetteOnPrimary,
                            checkedTrackColor = RicetteGreenPrimary,
                            uncheckedTrackColor = RicetteSurfaceHighlight
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // SEZIONE 4: ACCESSO RAPIDO STRUMENTI
            Text(
                text = "SCORCIATOIE RAPIDE (${recipes.size} RICETTE IN ARCHIVIO)",
                fontFamily = PlusJakartaSans,
                color = RicetteTextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(15.dp))
                        .background(RicetteCardBg)
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(15.dp))
                        .clickable(onClick = onOpenLocalServer)
                        .padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = null,
                        tint = RicetteGreenPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "QR & Wi-Fi",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(15.dp))
                        .background(RicetteCardBg)
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(15.dp))
                        .clickable(onClick = onOpenTxtDialog)
                        .padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Backup .TXT",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // SEZIONE 5: PRIVACY & INFORMAZIONI APP
            Text(
                text = "PRIVACY & INFORMAZIONI APP",
                fontFamily = PlusJakartaSans,
                color = RicetteTextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicetteCardBg)
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RicetteGreenTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = RicetteGreenPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "App Gratuita & Privacy Locale",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Gratuita, senza pubblicità • v${com.example.BuildConfig.VERSION_NAME} • ${context.packageName}",
                            color = RicetteTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val pkg = context.packageName
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")))
                            } catch (_: Exception) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
                                    )
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RicetteSurfaceHighlight,
                            contentColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Valuta App", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val pkg = context.packageName
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Cibus Edulia — Ricettario & Linea di Cucina per Chef: https://play.google.com/store/apps/details?id=$pkg"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Condividi Cibus Edulia"))
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RicetteSurfaceHighlight,
                            contentColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Condividi", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = { showPrivacyDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RicetteSurfaceHighlight,
                        contentColor = RicetteTextPrimary
                    ),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Policy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Privacy Policy", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { showDeleteConfirmDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF4444).copy(alpha = 0.14f),
                        contentColor = Color(0xFFF87171)
                    ),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Elimina Tutti i Dati Locali (Data Safety)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        if (showPrivacyDialog) {
            AlertDialog(
                onDismissRequest = { showPrivacyDialog = false },
                containerColor = RicetteCardBg,
                title = {
                    Text(
                        "Privacy Policy & Termini Cibus Edulia",
                        color = RicetteTextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "1. Archiviazione Locale: Le ricette, il planner di linea e il magazzino vengono salvati localmente sul dispositivo. Non vendiamo dati personali a terzi.",
                            color = RicetteTextSecondary,
                            fontSize = 12.5.sp
                        )
                        Text(
                            "2. Fotocamera e Galleria: L'accesso alla fotocamera è usato esclusivamente su richiesta per la scansione OCR delle ricette; la selezione foto usa Android Photo Picker senza permessi di archiviazione estesi.",
                            color = RicetteTextSecondary,
                            fontSize = 12.5.sp
                        )
                        Text(
                            "3. Nessuna Pubblicità né Tracciamento: Questa versione è completamente gratuita, priva di banner, annunci o identificatori pubblicitari.",
                            color = RicetteTextSecondary,
                            fontSize = 12.5.sp
                        )
                        Text(
                            "4. Cancellazione Dati: Puoi eliminare tutte le ricette, attività e preferenze in locale in qualsiasi momento dal pulsante 'Elimina Tutti i Dati Locali'.",
                            color = RicetteTextSecondary,
                            fontSize = 12.5.sp
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { showPrivacyDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary)
                    ) {
                        Text("Chiudi", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://modusdigitalis.github.io/cibusedulia/privacy.html")
                                    )
                                )
                            }
                        }
                    ) {
                        Text("Pagina Online", color = RicetteGreenPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        if (showDeleteConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                containerColor = RicetteCardBg,
                title = {
                    Text("Eliminare tutti i dati?", color = Color(0xFFF87171), fontWeight = FontWeight.ExtraBold)
                },
                text = {
                    Text(
                        "Questa operazione rimuove definitivamente ricette, attività di linea, scorte e impostazioni salvate su questo dispositivo.",
                        color = RicetteTextSecondary,
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onClearAllData()
                            showDeleteConfirmDialog = false
                            Toast.makeText(context, "Tutti i dati locali eliminati.", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) {
                        Text("Elimina Tutto", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmDialog = false }) {
                        Text("Annulla", color = RicetteTextMuted)
                    }
                }
            )
        }
    }
}

@Composable
private fun ParameterColorPickerPanel(
    colorHex: Long,
    defaultHex: Long,
    onColorChanged: (Long) -> Unit
) {
    val initialHsv = remember(colorHex) { colorLongToHsv(colorHex) }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember(colorHex) { mutableStateOf(formatHex(colorHex)) }

    LaunchedEffect(colorHex) {
        val currentComputed = hsvToColorLong(hue, sat, value)
        if (currentComputed != colorHex) {
            val h = colorLongToHsv(colorHex)
            hue = h[0]
            sat = h[1]
            value = h[2]
        }
        hexInput = formatHex(colorHex)
    }

    val rComp = ((colorHex shr 16) and 0xFF).toInt()
    val gComp = ((colorHex shr 8) and 0xFF).toInt()
    val bComp = (colorHex and 0xFF).toInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(RicetteCardBg.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        // 1. 2D Saturation / Brightness Spectrum Box
        Text(
            text = "SPETTRO SATURAZIONE / LUMINOSITÀ (TRASCINA SUL RIQUADRO)",
            fontFamily = PlusJakartaSans,
            color = RicetteTextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(6.dp))

        val pureHueColor = Color(hsvToColorLong(hue, 1f, 1f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(135.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, RicetteCardBorder, RoundedCornerShape(12.dp))
                .pointerInput(hue) {
                    detectTapGestures { offset ->
                        val newS = (offset.x / size.width).coerceIn(0f, 1f)
                        val newV = (1f - (offset.y / size.height)).coerceIn(0f, 1f)
                        sat = newS
                        value = newV
                        onColorChanged(hsvToColorLong(hue, newS, newV))
                    }
                }
                .pointerInput(hue) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val newS = (change.position.x / size.width).coerceIn(0f, 1f)
                        val newV = (1f - (change.position.y / size.height)).coerceIn(0f, 1f)
                        sat = newS
                        value = newV
                        onColorChanged(hsvToColorLong(hue, newS, newV))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.White, pureHueColor)
                    )
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black)
                    )
                )
                val cx = sat * size.width
                val cy = (1f - value) * size.height
                drawCircle(
                    color = Color.Black.copy(alpha = 0.6f),
                    radius = 11.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 9.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Hue Rainbow Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "TONALITÀ COLORE (HUE)",
                fontFamily = PlusJakartaSans,
                color = RicetteTextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "${hue.toInt()}°",
                fontFamily = JetBrainsMono,
                color = RicetteTextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(5.dp))

        val hueColors = remember {
            listOf(
                Color(0xFFFF0000),
                Color(0xFFFFFF00),
                Color(0xFF00FF00),
                Color(0xFF00FFFF),
                Color(0xFF0000FF),
                Color(0xFFFF00FF),
                Color(0xFFFF0000)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .border(1.dp, RicetteCardBorder, RoundedCornerShape(13.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val newH = ((offset.x / size.width) * 360f).coerceIn(0f, 360f)
                        hue = newH
                        val effSat = if (sat < 0.04f) 0.75f else sat
                        val effVal = if (value < 0.08f) 0.75f else value
                        sat = effSat
                        value = effVal
                        onColorChanged(hsvToColorLong(newH, effSat, effVal))
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val newH = ((change.position.x / size.width) * 360f).coerceIn(0f, 360f)
                        hue = newH
                        onColorChanged(hsvToColorLong(newH, sat, value))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(brush = Brush.horizontalGradient(hueColors))
                val hx = (hue / 360f) * size.width
                drawCircle(
                    color = Color.White,
                    radius = (size.height / 2f) - 2.dp.toPx(),
                    center = Offset(hx, size.height / 2f),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. RGB Sliders for Fine Tuning
        RgbChannelSlider(
            label = "R",
            channelValue = rComp,
            activeColor = Color(0xFFEF4444),
            onValueChange = { newR ->
                val updated = 0xFF000000L or ((newR.toLong() and 0xFF) shl 16) or ((gComp.toLong() and 0xFF) shl 8) or (bComp.toLong() and 0xFF)
                onColorChanged(updated)
            }
        )
        RgbChannelSlider(
            label = "G",
            channelValue = gComp,
            activeColor = Color(0xFF10B981),
            onValueChange = { newG ->
                val updated = 0xFF000000L or ((rComp.toLong() and 0xFF) shl 16) or ((newG.toLong() and 0xFF) shl 8) or (bComp.toLong() and 0xFF)
                onColorChanged(updated)
            }
        )
        RgbChannelSlider(
            label = "B",
            channelValue = bComp,
            activeColor = Color(0xFF38BDF8),
            onValueChange = { newB ->
                val updated = 0xFF000000L or ((rComp.toLong() and 0xFF) shl 16) or ((gComp.toLong() and 0xFF) shl 8) or (newB.toLong() and 0xFF)
                onColorChanged(updated)
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 4. Direct HEX input + Reset single parameter button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(colorHex))
                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Colorize,
                    contentDescription = null,
                    tint = if (Color(colorHex).luminance() > 0.45f) Color.Black else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedTextField(
                value = hexInput,
                onValueChange = {
                    hexInput = it
                    parseHexInput(it)?.let { parsed ->
                        onColorChanged(parsed)
                    }
                },
                placeholder = { Text(formatHex(defaultHex), color = RicetteTextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(11.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = RicetteSurfaceHighlight,
                    unfocusedContainerColor = RicetteSurfaceHighlight,
                    focusedBorderColor = RicetteGreenPrimary,
                    unfocusedBorderColor = RicetteCardBorder,
                    focusedTextColor = RicetteTextPrimary,
                    unfocusedTextColor = RicetteTextPrimary
                ),
                modifier = Modifier.weight(1f)
            )

            if (colorHex != defaultHex) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(RicetteSurfaceHighlight)
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(11.dp))
                        .clickable { onColorChanged(defaultHex) }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "↺ Default",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RgbChannelSlider(
    label: String,
    channelValue: Int,
    activeColor: Color,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMono,
            color = activeColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.width(16.dp)
        )
        Slider(
            value = channelValue.toFloat(),
            onValueChange = { onValueChange(it.toInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = activeColor,
                activeTrackColor = activeColor,
                inactiveTrackColor = RicetteCardBorder
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = channelValue.toString(),
            fontFamily = JetBrainsMono,
            color = RicetteTextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(28.dp)
        )
    }
}
