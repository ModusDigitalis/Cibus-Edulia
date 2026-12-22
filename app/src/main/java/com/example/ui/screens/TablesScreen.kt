package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteAmbientHeaderBrush
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteDarkBg
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextMuted
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.theme.RicetteTextSecondary
import java.util.Locale

private enum class KitchenConvUnit(val code: String, val label: String, val factorToBase: Double) {
    G("g", "g (Grammi)", 1.0),
    KG("kg", "kg (Chili)", 1000.0),
    ML("ml", "ml (Millilitri)", 1.0),
    L("l", "l (Litri)", 1000.0),
    OZ("oz", "oz (28.35g)", 28.3495),
    LB("lb", "lb (453.6g)", 453.592),
    CUP("cup", "Tazza (240ml)", 240.0),
    TBSP("tbsp", "Cucchiaio (15ml)", 15.0),
    TSP("tsp", "Cucchiaino (5ml)", 5.0)
}

@Composable
fun TablesScreen(
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    // 1. Unit Converter State (Matches serverSub1 in ios_webapp.html)
    var convInputVal by remember { mutableStateOf("100") }
    var fromUnit by remember { mutableStateOf(KitchenConvUnit.G) }
    var toUnit by remember { mutableStateOf(KitchenConvUnit.KG) }

    val inputNum = convInputVal.replace(',', '.').toDoubleOrNull() ?: 0.0
    val convertedVal = (inputNum * fromUnit.factorToBase) / toUnit.factorToBase
    val formattedConverted = if (convertedVal >= 10.0) {
        String.format(Locale.US, "%.1f %s", convertedVal, toUnit.code)
    } else {
        String.format(Locale.US, "%.2f %s", convertedVal, toUnit.code)
    }

    // 2. Dough Hydration Calculator State (Matches serverSub1 in ios_webapp.html)
    var doughFlour by remember { mutableStateOf("1000") }
    var doughWater by remember { mutableStateOf("700") }
    var doughSalt by remember { mutableStateOf("25") }

    val flourVal = (doughFlour.replace(',', '.').toDoubleOrNull() ?: 1000.0).coerceAtLeast(1.0)
    val waterVal = (doughWater.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val saltVal = (doughSalt.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val hydrationPct = (waterVal / flourVal) * 100.0
    val saltPct = (saltVal / flourVal) * 100.0
    val totalDough = (flourVal + waterVal + saltVal).toInt()

    // Advanced Culinary Conversions Modal State
    var showAdvancedCalcModal by remember { mutableStateOf(false) }
    var advCalcTab by remember { mutableStateOf(0) } // 0=Teglie & GN, 1=Impasti & Lieviti, 2=Resa & Food Cost, 3=Densità & Brix

    // Shared Pan & Gastronorm State
    var panFromType by remember { mutableStateOf("ROUND") } // ROUND, RECT, GN1_1, GN1_2, GN2_3, GN2_1
    var panFromDim1 by remember { mutableStateOf("24") }
    var panFromDim2 by remember { mutableStateOf("20") }
    var panFromHeight by remember { mutableStateOf("4") }
    var panToType by remember { mutableStateOf("RECT") }
    var panToDim1 by remember { mutableStateOf("40") }
    var panToDim2 by remember { mutableStateOf("30") }
    var panToHeight by remember { mutableStateOf("4") }
    var panSampleWeightG by remember { mutableStateOf("500") }
    var panStyleFactor by remember { mutableStateOf(0.55) } // 0.45 Romana, 0.55 Classica, 0.65 Alta Idr.

    fun computePanDims(type: String, d1Str: String, d2Str: String): Pair<Double, String> {
        val d1 = (d1Str.replace(',', '.').toDoubleOrNull() ?: 24.0).coerceAtLeast(1.0)
        val d2 = (d2Str.replace(',', '.').toDoubleOrNull() ?: 20.0).coerceAtLeast(1.0)
        return when (type) {
            "ROUND" -> (Math.PI * (d1 / 2.0) * (d1 / 2.0)) to "Ø ${d1.toInt()} cm"
            "GN2_1" -> (65.0 * 53.0) to "GN 2/1 (65×53 cm)"
            "GN1_1" -> (53.0 * 32.5) to "GN 1/1 (53×32.5 cm)"
            "GN2_3" -> (35.4 * 32.5) to "GN 2/3 (35.4×32.5 cm)"
            "GN1_2" -> (32.5 * 26.5) to "GN 1/2 (32.5×26.5 cm)"
            "GN1_3" -> (32.5 * 17.6) to "GN 1/3 (32.5×17.6 cm)"
            else -> (d1 * d2) to "${d1.toInt()}×${d2.toInt()} cm"
        }
    }

    val (areaFrom, labelFrom) = computePanDims(panFromType, panFromDim1, panFromDim2)
    val (areaTo, labelTo) = computePanDims(panToType, panToDim1, panToDim2)
    val hFrom = (panFromHeight.replace(',', '.').toDoubleOrNull() ?: 4.0).coerceAtLeast(0.5)
    val hTo = (panToHeight.replace(',', '.').toDoubleOrNull() ?: 4.0).coerceAtLeast(0.5)
    val volFromLiters = (areaFrom * hFrom) / 1000.0
    val volToLiters = (areaTo * hTo) / 1000.0
    val panAreaMultiplier = (areaTo / areaFrom.coerceAtLeast(1.0))
    val panVolumeMultiplier = (volToLiters / volFromLiters.coerceAtLeast(0.01))
    val suggestedPizzaDoughGrams = (areaTo * panStyleFactor).toInt()
    val sampleBaseG = (panSampleWeightG.replace(',', '.').toDoubleOrNull() ?: 500.0).coerceAtLeast(0.0)
    val sampleScaledAreaG = (sampleBaseG * panAreaMultiplier).toInt()
    val sampleScaledVolG = (sampleBaseG * panVolumeMultiplier).toInt()

    // Tab 1: Water Temp (3T Rule) & Yeast Conversion State
    var targetDoughTemp by remember { mutableStateOf("24") }
    var roomTemp by remember { mutableStateOf("22") }
    var flourTemp by remember { mutableStateOf("21") }
    var mixerFriction by remember { mutableStateOf("9") } // 9 spirale, 14 tuffanti, 3 mano
    var yeastInputG by remember { mutableStateOf("10") }
    var yeastFromType by remember { mutableStateOf("FRESH") } // FRESH, DRY, SOURDOUGH

    // Tab 2: Waste, Cooking Loss & Food Cost State
    var grossWeightStr by remember { mutableStateOf("1000") }
    var wastePercentStr by remember { mutableStateOf("25") }
    var cookLossPercentStr by remember { mutableStateOf("15") }
    var rawPricePerKgStr by remember { mutableStateOf("18.0") }
    var dishFoodCostEurStr by remember { mutableStateOf("4.20") }
    var targetFoodCostPctStr by remember { mutableStateOf("28") }

    // Tab 3: Density (Weight <-> Volume) & Brine/Syrup Brix State
    var densityIngKey by remember { mutableStateOf("FARINA_00") }
    var densityInputVal by remember { mutableStateOf("250") }
    var densityModeGToMl by remember { mutableStateOf(true) }
    var brineWaterGStr by remember { mutableStateOf("1000") }
    var brineTargetPctStr by remember { mutableStateOf("10") }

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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Calcolatori & Tabelle Chef",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Conversioni rapide, teglie, impasti, resa e temperature",
                        color = RicetteTextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(RicetteGreenPrimary)
                        .clickable { showAdvancedCalcModal = true }
                        .padding(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "🧮 Studio Calcoli",
                        fontFamily = PlusJakartaSans,
                        color = RicetteDarkBg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // HERO BANNER CARD: Open Complex Culinary Conversions Modal
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicetteGreenTint)
                    .border(1.5.dp, RicetteGreenPrimary, RoundedCornerShape(18.dp))
                    .clickable { showAdvancedCalcModal = true }
                    .padding(15.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "📐 Studio Conversioni & Calcolatori Complessi",
                            fontFamily = PlusJakartaSans,
                            color = RicetteGreenPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Teglie Ton-Rett & Gastronorm • Temp. Acqua Impasto & Lieviti • Resa Cotto/Food Cost • Densità & Brix",
                            color = RicetteTextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(RicetteGreenPrimary)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Apri →",
                            color = RicetteDarkBg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0 to "📐 Teglie & GN",
                        1 to "🌡️ 3T & Lieviti",
                        2 to "🥩 Food Cost",
                        3 to "🧪 Densità/Brix"
                    ).forEach { (idx, lbl) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RicetteCardBg)
                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    advCalcTab = idx
                                    showAdvancedCalcModal = true
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                color = RicetteTextPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // CARD 1: Convertitore Pesi & Volumi (1:1 with ios_webapp.html)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicetteCardBg)
                    .border(1.dp, RicetteGreenPrimary, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "⚖️ Convertitore Pesi & Volumi",
                    fontFamily = PlusJakartaSans,
                    color = RicetteGreenPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = convInputVal,
                        onValueChange = { convInputVal = it },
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
                        modifier = Modifier.weight(1f)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(RicetteGreenTint)
                            .border(1.dp, RicetteGreenPrimary, RoundedCornerShape(13.dp))
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = formattedConverted,
                            fontFamily = JetBrainsMono,
                            color = RicetteGreenPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "DA UNITÀ:",
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextMuted,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KitchenConvUnit.values().forEach { unit ->
                        val isSel = unit == fromUnit
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) RicetteGreenTint else RicetteSurfaceHighlight)
                                .border(
                                    1.dp,
                                    if (isSel) RicetteGreenPrimary else RicetteCardBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { fromUnit = unit }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = unit.label,
                                fontFamily = PlusJakartaSans,
                                color = if (isSel) RicetteGreenPrimary else RicetteTextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "A UNITÀ:",
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextMuted,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KitchenConvUnit.values().forEach { unit ->
                        val isSel = unit == toUnit
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) RicetteGreenTint else RicetteSurfaceHighlight)
                                .border(
                                    1.dp,
                                    if (isSel) RicetteGreenPrimary else RicetteCardBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { toUnit = unit }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = unit.label,
                                fontFamily = PlusJakartaSans,
                                color = if (isSel) RicetteGreenPrimary else RicetteTextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // CARD 2: Calcolatore Idratazione & Panificazione (Baker's %)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicetteCardBg)
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "🥖 Calcolatore Idratazione & Panificazione",
                    fontFamily = PlusJakartaSans,
                    color = RicetteGreenPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Calcolo automatico percentuali sul peso della farina (Baker's %)",
                    color = RicetteTextSecondary,
                    fontSize = 11.5.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("FARINA (G)", color = RicetteTextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = doughFlour,
                            onValueChange = { doughFlour = it },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = RicetteSurfaceHighlight,
                                unfocusedContainerColor = RicetteSurfaceHighlight,
                                focusedBorderColor = RicetteGreenPrimary,
                                unfocusedBorderColor = RicetteCardBorder,
                                focusedTextColor = RicetteTextPrimary,
                                unfocusedTextColor = RicetteTextPrimary
                            )
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ACQUA (G)", color = RicetteTextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = doughWater,
                            onValueChange = { doughWater = it },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = RicetteSurfaceHighlight,
                                unfocusedContainerColor = RicetteSurfaceHighlight,
                                focusedBorderColor = RicetteGreenPrimary,
                                unfocusedBorderColor = RicetteCardBorder,
                                focusedTextColor = RicetteTextPrimary,
                                unfocusedTextColor = RicetteTextPrimary
                            )
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SALE (G)", color = RicetteTextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = doughSalt,
                            onValueChange = { doughSalt = it },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = RicetteSurfaceHighlight,
                                unfocusedContainerColor = RicetteSurfaceHighlight,
                                focusedBorderColor = RicetteGreenPrimary,
                                unfocusedBorderColor = RicetteCardBorder,
                                focusedTextColor = RicetteTextPrimary,
                                unfocusedTextColor = RicetteTextPrimary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(RicetteSurfaceHighlight)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Idratazione: ${String.format(Locale.US, "%.1f%%", hydrationPct)}",
                        fontFamily = PlusJakartaSans,
                        color = RicetteGreenPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Sale: ${String.format(Locale.US, "%.1f%%", saltPct)}",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Totale: $totalDough g",
                        fontFamily = PlusJakartaSans,
                        color = RicetteTextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Summary Card for Pan & Waste with direct Modal trigger
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicetteCardBg)
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                    .clickable {
                        advCalcTab = 0
                        showAdvancedCalcModal = true
                    }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📐 Convertitore Teglie & Stampi ($labelFrom → $labelTo)",
                        fontFamily = PlusJakartaSans,
                        color = RicetteGreenPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Espandi ⤢",
                        color = RicetteGreenPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(RicetteGreenTint)
                        .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Moltiplica: ${String.format(Locale.US, "%.2fx", panAreaMultiplier)}",
                        fontFamily = JetBrainsMono,
                        color = RicetteGreenPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Area: ${areaTo.toInt()} cm²",
                        fontFamily = JetBrainsMono,
                        color = RicetteTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Impasto: ~$suggestedPizzaDoughGrams g",
                        fontFamily = JetBrainsMono,
                        color = RicetteTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // CARD 3: Temperature al Cuore & Cottura Professionale
            val tables = listOf(
                "🌡️ Temperature al Cuore & Cottura Professionale" to listOf(
                    "Manzo / Agnello al sangue" to "52°C - 55°C",
                    "Manzo cottura media" to "58°C - 60°C",
                    "Maiale / Vitello rosa" to "65°C - 68°C",
                    "Pollame (Pollo / Tacchino)" to "74°C - 75°C",
                    "Pesce fresco al cuore" to "60°C - 62°C",
                    "Pane & Grandi Lievitati" to "94°C - 96°C",
                    "Crema Inglese / Pastorizzazione" to "82°C - 84°C"
                ),
                "⚖️ Grammature Standard per Porzione (Ristorazione)" to listOf(
                    "Pasta secca di semola" to "80 g - 100 g",
                    "Pasta fresca all'uovo / Ripiena" to "110 g - 130 g",
                    "Riso per Risotti" to "75 g - 85 g",
                    "Carne rossa / Filetto (peso crudo)" to "160 g - 200 g",
                    "Filetto di pesce pulito" to "150 g - 180 g",
                    "Contorno di verdure" to "120 g - 150 g"
                )
            )

            tables.forEach { (title, rows) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(RicetteCardBg)
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = title,
                        fontFamily = PlusJakartaSans,
                        color = RicetteGreenPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    rows.forEachIndexed { idx, (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                color = RicetteTextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = value,
                                fontFamily = JetBrainsMono,
                                color = RicetteTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (idx < rows.lastIndex) {
                            HorizontalDivider(color = RicetteCardBorder, thickness = 1.dp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        if (showAdvancedCalcModal) {
            val panOptions = listOf(
                "ROUND" to "Ø Rotonda",
                "RECT" to "Rettangolare",
                "GN1_1" to "GN 1/1 (53×32.5)",
                "GN2_3" to "GN 2/3 (35.4×32.5)",
                "GN1_2" to "GN 1/2 (32.5×26.5)",
                "GN1_3" to "GN 1/3 (32.5×17.6)",
                "GN2_1" to "GN 2/1 (65×53)"
            )
            val densityMap = listOf(
                Triple("FARINA_00", "Farina 00 / Semola", 0.55),
                Triple("ZUCCHERO", "Zucchero Semolato", 0.85),
                Triple("ZUCCHERO_VELO", "Zucchero a Velo", 0.56),
                Triple("MIELE", "Miele / Glucosio", 1.42),
                Triple("OLIO_EVO", "Olio EVO / Semi", 0.91),
                Triple("BURRO", "Burro Fuso / Morbido", 0.91),
                Triple("RISO", "Riso Carnaroli Crudo", 0.82),
                Triple("SALE_FINO", "Sale Fino", 1.20),
                Triple("CACAO", "Cacao Amaro Polvere", 0.45),
                Triple("ACQUA_LATTE", "Acqua / Latte / Panna", 1.00)
            )

            Dialog(
                onDismissRequest = { showAdvancedCalcModal = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(RicetteCardBg)
                        .border(1.5.dp, RicetteGreenPrimary, RoundedCornerShape(22.dp))
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🧮 Studio Calcolatori Chef",
                                fontFamily = PlusJakartaSans,
                                color = RicetteTextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Conversioni complesse di area/volume, impasti, food cost e densità",
                                color = RicetteTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(RicetteSurfaceHighlight)
                                .clickable { showAdvancedCalcModal = false }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("✕", color = RicetteTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Segmented Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RicetteSurfaceHighlight)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            0 to "📐 Teglie",
                            1 to "🌡️ 3T & Lieviti",
                            2 to "🥩 Resa/Costi",
                            3 to "🧪 Densità/Brix"
                        ).forEach { (idx, title) ->
                            val active = advCalcTab == idx
                            val tabBg by animateColorAsState(
                                targetValue = if (active) RicetteGreenPrimary else RicetteSurfaceHighlight,
                                animationSpec = tween(180),
                                label = "advCalcTabBg"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(tabBg)
                                    .clickable { advCalcTab = idx }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    color = if (active) RicetteDarkBg else RicetteTextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AnimatedContent(
                        targetState = advCalcTab,
                        transitionSpec = {
                            fadeIn(tween(200, easing = FastOutSlowInEasing))
                                .togetherWith(fadeOut(tween(140)))
                        },
                        label = "advCalcTabContent"
                    ) { currentCalcTab ->
                        Column(modifier = Modifier.fillMaxWidth().animateContentSize()) {
                            when (currentCalcTab) {
                                0 -> {
                                    Text(
                                        text = "📐 Teglie, Stampi & Gastronorm (Area & Volume 3D)",
                                        color = RicetteGreenPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                            Spacer(modifier = Modifier.height(8.dp))

                            Text("STAMPO DI PARTENZA (RICETTA ORIGINALE):", color = RicetteTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                panOptions.forEach { (code, lbl) ->
                                    val sel = panFromType == code
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (sel) RicetteGreenTint else RicetteSurfaceHighlight)
                                            .border(1.dp, if (sel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(9.dp))
                                            .clickable { panFromType = code }
                                            .padding(horizontal = 9.dp, vertical = 6.dp)
                                    ) {
                                        Text(lbl, color = if (sel) RicetteGreenPrimary else RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (panFromType == "ROUND" || panFromType == "RECT") {
                                    OutlinedTextField(
                                        value = panFromDim1,
                                        onValueChange = { panFromDim1 = it },
                                        label = { Text(if (panFromType == "ROUND") "Diametro Ø (cm)" else "Lato 1 (cm)", fontSize = 10.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (panFromType == "RECT") {
                                    OutlinedTextField(
                                        value = panFromDim2,
                                        onValueChange = { panFromDim2 = it },
                                        label = { Text("Lato 2 (cm)", fontSize = 10.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = panFromHeight,
                                    onValueChange = { panFromHeight = it },
                                    label = { Text("Altezza (cm)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(0.85f)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text("STAMPO DI DESTINAZIONE (NUOVA TEGLIA):", color = RicetteTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                panOptions.forEach { (code, lbl) ->
                                    val sel = panToType == code
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (sel) RicetteGreenTint else RicetteSurfaceHighlight)
                                            .border(1.dp, if (sel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(9.dp))
                                            .clickable { panToType = code }
                                            .padding(horizontal = 9.dp, vertical = 6.dp)
                                    ) {
                                        Text(lbl, color = if (sel) RicetteGreenPrimary else RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (panToType == "ROUND" || panToType == "RECT") {
                                    OutlinedTextField(
                                        value = panToDim1,
                                        onValueChange = { panToDim1 = it },
                                        label = { Text(if (panToType == "ROUND") "Diametro Ø (cm)" else "Lato 1 (cm)", fontSize = 10.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (panToType == "RECT") {
                                    OutlinedTextField(
                                        value = panToDim2,
                                        onValueChange = { panToDim2 = it },
                                        label = { Text("Lato 2 (cm)", fontSize = 10.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = panToHeight,
                                    onValueChange = { panToHeight = it },
                                    label = { Text("Altezza (cm)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(0.85f)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    0.45 to "Romana Sottile (0.45)",
                                    0.55 to "Classica (0.55)",
                                    0.65 to "Alta/Focaccia (0.65)"
                                ).forEach { (factor, label) ->
                                    val sel = panStyleFactor == factor
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) RicetteGreenTint else RicetteSurfaceHighlight)
                                            .border(1.dp, if (sel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { panStyleFactor = factor }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(label, color = if (sel) RicetteGreenPrimary else RicetteTextSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(RicetteGreenTint)
                                    .border(1.dp, RicetteGreenPrimary, RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Moltiplicatore Area:", color = RicetteTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(String.format(Locale.US, "%.2fx (%d → %d cm²)", panAreaMultiplier, areaFrom.toInt(), areaTo.toInt()), fontFamily = JetBrainsMono, color = RicetteGreenPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Moltiplicatore Volume 3D:", color = RicetteTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(String.format(Locale.US, "%.2fx (%.2f L → %.2f L)", panVolumeMultiplier, volFromLiters, volToLiters), fontFamily = JetBrainsMono, color = RicetteTextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Impasto Teglia Consigliato:", color = RicetteTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("~$suggestedPizzaDoughGrams g", fontFamily = JetBrainsMono, color = RicetteGreenPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = panSampleWeightG,
                                    onValueChange = { panSampleWeightG = it },
                                    label = { Text("Dose Ricetta da Scalare (g/ml)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(RicetteSurfaceHighlight)
                                        .padding(10.dp)
                                ) {
                                    Text("Su Area: $sampleScaledAreaG g", fontFamily = JetBrainsMono, color = RicetteGreenPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("Su Volume: $sampleScaledVolG g", fontFamily = JetBrainsMono, color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        1 -> {
                            val tTarget = (targetDoughTemp.replace(',', '.').toDoubleOrNull() ?: 24.0)
                            val tRoom = (roomTemp.replace(',', '.').toDoubleOrNull() ?: 22.0)
                            val tFlour = (flourTemp.replace(',', '.').toDoubleOrNull() ?: 21.0)
                            val tFriction = (mixerFriction.replace(',', '.').toDoubleOrNull() ?: 9.0)
                            val waterTempResult = (tTarget * 3.0) - tRoom - tFlour - tFriction

                            val yIn = (yeastInputG.replace(',', '.').toDoubleOrNull() ?: 10.0).coerceAtLeast(0.0)
                            val freshEquiv = when (yeastFromType) {
                                "DRY" -> yIn * 3.0
                                "SOURDOUGH" -> yIn / 7.5
                                else -> yIn
                            }
                            val dryEquiv = freshEquiv / 3.0
                            val sourdoughEquiv = freshEquiv * 7.5

                            Text(
                                text = "🌡️ Regola 3T: Temperatura Acqua d'Impasto",
                                color = RicetteGreenPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = targetDoughTemp,
                                    onValueChange = { targetDoughTemp = it },
                                    label = { Text("T° Finale (°C)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = roomTemp,
                                    onValueChange = { roomTemp = it },
                                    label = { Text("T° Amb. (°C)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = flourTemp,
                                    onValueChange = { flourTemp = it },
                                    label = { Text("T° Farina (°C)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = mixerFriction,
                                    onValueChange = { mixerFriction = it },
                                    label = { Text("Attrito Macchina (°C)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("3" to "A Mano (3°C)", "9" to "Spirale (9°C)", "14" to "Planetaria (14°C)").forEach { (v, lbl) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (mixerFriction == v) RicetteGreenTint else RicetteSurfaceHighlight)
                                            .clickable { mixerFriction = v }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(lbl, color = if (mixerFriction == v) RicetteGreenPrimary else RicetteTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RicetteGreenTint)
                                    .border(1.dp, RicetteGreenPrimary, RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = "💧 Temp. Acqua Consigliata: ${String.format(Locale.US, "%.1f °C", waterTempResult)}",
                                    fontFamily = JetBrainsMono,
                                    color = RicetteGreenPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "🦠 Convertitore Lieviti (Fresco ⇄ Secco ⇄ Madre)",
                                color = RicetteGreenPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "FRESH" to "Fresco Compresso",
                                    "DRY" to "Secco Istantaneo",
                                    "SOURDOUGH" to "Lievito Madre"
                                ).forEach { (code, lbl) ->
                                    val sel = yeastFromType == code
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) RicetteGreenTint else RicetteSurfaceHighlight)
                                            .border(1.dp, if (sel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { yeastFromType = code }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(lbl, color = if (sel) RicetteGreenPrimary else RicetteTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = yeastInputG,
                                onValueChange = { yeastInputG = it },
                                label = { Text("Quantità Lievito di Partenza (g)", fontSize = 10.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RicetteSurfaceHighlight)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("• Lievito di Birra Fresco: ${String.format(Locale.US, "%.1f g", freshEquiv)}", fontFamily = JetBrainsMono, color = RicetteTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("• Lievito Secco Disidratato: ${String.format(Locale.US, "%.1f g", dryEquiv)}", fontFamily = JetBrainsMono, color = RicetteGreenPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                Text("• Lievito Madre (idrat. 50%): ${String.format(Locale.US, "%.0f g", sourdoughEquiv)}", fontFamily = JetBrainsMono, color = RicetteTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        2 -> {
                            val grossW = (grossWeightStr.replace(',', '.').toDoubleOrNull() ?: 1000.0).coerceAtLeast(1.0)
                            val wastePct = (wastePercentStr.replace(',', '.').toDoubleOrNull() ?: 25.0).coerceIn(0.0, 95.0)
                            val cookLossPct = (cookLossPercentStr.replace(',', '.').toDoubleOrNull() ?: 15.0).coerceIn(0.0, 95.0)
                            val rawEurKg = (rawPricePerKgStr.replace(',', '.').toDoubleOrNull() ?: 18.0).coerceAtLeast(0.0)

                            val netRawG = grossW * (1.0 - wastePct / 100.0)
                            val netCookedG = netRawG * (1.0 - cookLossPct / 100.0)
                            val totalYieldFactor = (netCookedG / grossW).coerceAtLeast(0.05)
                            val realCostPerKgCooked = rawEurKg / totalYieldFactor
                            val grossFor1KgCooked = (1000.0 / totalYieldFactor).toInt()

                            val dishCost = (dishFoodCostEurStr.replace(',', '.').toDoubleOrNull() ?: 4.20).coerceAtLeast(0.0)
                            val targetFcPct = (targetFoodCostPctStr.replace(',', '.').toDoubleOrNull() ?: 28.0).coerceIn(5.0, 95.0)
                            val netMenuPrice = dishCost / (targetFcPct / 100.0)
                            val grossMenuPriceVat10 = netMenuPrice * 1.10
                            val grossMarginEur = netMenuPrice - dishCost

                            Text(
                                text = "🥩 Scarto Pulizia, Calo Cottura & Costo Reale",
                                color = RicetteGreenPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = grossWeightStr,
                                    onValueChange = { grossWeightStr = it },
                                    label = { Text("Peso Lordo (g)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = rawPricePerKgStr,
                                    onValueChange = { rawPricePerKgStr = it },
                                    label = { Text("Prezzo Lordo (€/kg)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = wastePercentStr,
                                    onValueChange = { wastePercentStr = it },
                                    label = { Text("Scarto Pulizia (%)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = cookLossPercentStr,
                                    onValueChange = { cookLossPercentStr = it },
                                    label = { Text("Calo Cottura (%)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RicetteGreenTint)
                                    .border(1.dp, RicetteGreenPrimary, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("• Netto Crudo: ${netRawG.toInt()} g • Netto Cotto: ${netCookedG.toInt()} g (${(totalYieldFactor * 100).toInt()}%)", fontFamily = JetBrainsMono, color = RicetteTextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text("• Costo Reale Cotto: € ${String.format(Locale.US, "%.2f", realCostPerKgCooked)} / kg", fontFamily = JetBrainsMono, color = RicetteGreenPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                Text("• Per 1 kg servito ordina: $grossFor1KgCooked g lordi", fontFamily = JetBrainsMono, color = RicetteTextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "💶 Food Cost & Prezzo Vendita Carta (IVA 10%)",
                                color = RicetteGreenPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = dishFoodCostEurStr,
                                    onValueChange = { dishFoodCostEurStr = it },
                                    label = { Text("Costo Piatto (€)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = targetFoodCostPctStr,
                                    onValueChange = { targetFoodCostPctStr = it },
                                    label = { Text("Food Cost Target (%)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RicetteSurfaceHighlight)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("• Prezzo Menu Consigliato (IVA 10%): € ${String.format(Locale.US, "%.2f", grossMenuPriceVat10)}", fontFamily = JetBrainsMono, color = RicetteGreenPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                Text("• Prezzo Netto: € ${String.format(Locale.US, "%.2f", netMenuPrice)} • Margine: +€ ${String.format(Locale.US, "%.2f", grossMarginEur)}", fontFamily = JetBrainsMono, color = RicetteTextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        3 -> {
                            val selectedDensity = densityMap.find { it.first == densityIngKey } ?: densityMap.first()
                            val dVal = (densityInputVal.replace(',', '.').toDoubleOrNull() ?: 250.0).coerceAtLeast(0.0)
                            val convertedMain = if (densityModeGToMl) dVal / selectedDensity.third else dVal * selectedDensity.third
                            val cupsVal = (if (densityModeGToMl) convertedMain else dVal) / 240.0
                            val tbspVal = (if (densityModeGToMl) convertedMain else dVal) / 15.0

                            val bWater = (brineWaterGStr.replace(',', '.').toDoubleOrNull() ?: 1000.0).coerceAtLeast(1.0)
                            val bPct = (brineTargetPctStr.replace(',', '.').toDoubleOrNull() ?: 10.0).coerceIn(0.5, 85.0)
                            val soluteDirectG = bWater * (bPct / 100.0)
                            val soluteTrueBrixG = (bWater * (bPct / 100.0)) / (1.0 - (bPct / 100.0))

                            Text(
                                text = "🧪 Densità Specifica Ingrediente (Grammi ⇄ ml / Cup)",
                                color = RicetteGreenPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                densityMap.forEach { (key, label, dens) ->
                                    val sel = densityIngKey == key
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) RicetteGreenTint else RicetteSurfaceHighlight)
                                            .border(1.dp, if (sel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { densityIngKey = key }
                                            .padding(horizontal = 9.dp, vertical = 6.dp)
                                    ) {
                                        Text("$label ($dens)", color = if (sel) RicetteGreenPrimary else RicetteTextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(RicetteSurfaceHighlight)
                                        .border(1.dp, RicetteGreenPrimary, RoundedCornerShape(10.dp))
                                        .clickable { densityModeGToMl = !densityModeGToMl }
                                        .padding(horizontal = 10.dp, vertical = 12.dp)
                                ) {
                                    Text(if (densityModeGToMl) "g → ml" else "ml → g", color = RicetteGreenPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                OutlinedTextField(
                                    value = densityInputVal,
                                    onValueChange = { densityInputVal = it },
                                    label = { Text(if (densityModeGToMl) "Peso (g)" else "Volume (ml)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RicetteGreenTint)
                                    .border(1.dp, RicetteGreenPrimary, RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = if (densityModeGToMl)
                                        "Risultato: ${convertedMain.toInt()} ml (${String.format(Locale.US, "%.2f", cupsVal)} cup • ${String.format(Locale.US, "%.1f", tbspVal)} tbsp)"
                                    else
                                        "Risultato: ${convertedMain.toInt()} g (da ${String.format(Locale.US, "%.2f", cupsVal)} cup)",
                                    fontFamily = JetBrainsMono,
                                    color = RicetteGreenPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "🧂 Salamoia & Sciroppo Zuccherino (% / Gradi Brix)",
                                color = RicetteGreenPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = brineWaterGStr,
                                    onValueChange = { brineWaterGStr = it },
                                    label = { Text("Acqua Base (g / ml)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = brineTargetPctStr,
                                    onValueChange = { brineTargetPctStr = it },
                                    label = { Text("Concentrazione (% / °Bx)", fontSize = 10.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RicetteSurfaceHighlight)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("• Metodo Diretto (% su acqua): ${soluteDirectG.toInt()} g di sale/zucchero", fontFamily = JetBrainsMono, color = RicetteTextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text("• Soluzione Reale (${bPct.toInt()}° Brix su totale): ${soluteTrueBrixG.toInt()} g", fontFamily = JetBrainsMono, color = RicetteGreenPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RicetteGreenPrimary)
                            .clickable { showAdvancedCalcModal = false }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✓ Chiudi Studio Calcolatori", color = RicetteDarkBg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
