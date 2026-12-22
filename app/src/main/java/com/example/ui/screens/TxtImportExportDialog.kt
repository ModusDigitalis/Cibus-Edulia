package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ai.RecipeAIEngine
import com.example.data.TxtRecipeParser
import com.example.model.Recipe
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteDarkBg
import com.example.ui.theme.RicetteGreenDark
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextMuted
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.theme.RicetteTextSecondary
import kotlinx.coroutines.launch
import java.util.UUID

enum class TxtDialogMode {
    SOCIAL_WEB,
    IMPORT,
    EXPORT
}

@Composable
fun TxtImportExportDialog(
    initialMode: TxtDialogMode = TxtDialogMode.IMPORT,
    initialSharedText: String? = null,
    recipesToExport: List<Recipe>,
    onImportRecipe: (Recipe) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var mode by remember(initialMode, initialSharedText) {
        mutableStateOf(
            if (!initialSharedText.isNullOrBlank()) TxtDialogMode.SOCIAL_WEB else initialMode
        )
    }
    var socialInput by remember(initialSharedText) {
        mutableStateOf(initialSharedText?.trim() ?: "")
    }
    var extractedSocialRecipe by remember { mutableStateOf<Recipe?>(null) }
    var isExtractingSocial by remember { mutableStateOf(false) }

    var textContent by remember {
        mutableStateOf(
            if (initialMode == TxtDialogMode.EXPORT) {
                recipesToExport.joinToString("\n\n") { TxtRecipeParser.toTxt(it) }
            } else ""
        )
    }
    var isAnalyzingPhoto by remember { mutableStateOf(false) }
    var photoAnalysisNotice by remember { mutableStateOf<String?>(null) }
    var lastImportedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    fun runSocialWebExtraction(inputToParse: String) {
        val raw = inputToParse.trim()
        if (raw.isBlank()) {
            Toast.makeText(context, "Incolla un link di Instagram o di un sito di ricette", Toast.LENGTH_SHORT).show()
            return
        }
        isExtractingSocial = true
        photoAnalysisNotice = null
        coroutineScope.launch {
            try {
                val res = RecipeAIEngine.extractRecipeFromUrlOrSocial(raw)
                val enh = res.enhancement
                val built = Recipe(
                    id = UUID.randomUUID().toString(),
                    title = enh.title,
                    category = enh.category,
                    station = enh.station,
                    prepTimeMinutes = enh.prepTimeMinutes,
                    servings = enh.servings,
                    description = "",
                    miseEnPlace = enh.miseEnPlace,
                    ingredients = enh.ingredients,
                    steps = enh.steps,
                    allergens = enh.allergens,
                    imageUrl = res.imageUrl,
                    notes = enh.notes,
                    createdAt = System.currentTimeMillis()
                )
                extractedSocialRecipe = built
                textContent = res.essentialText
                photoAnalysisNotice = "✓ Estratti ${built.ingredients.size} ingredienti e ${built.steps.size} passaggi da '${built.title}'"
            } catch (e: Exception) {
                Toast.makeText(context, "Errore lettura link: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                isExtractingSocial = false
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(initialSharedText) {
        if (!initialSharedText.isNullOrBlank()) {
            mode = TxtDialogMode.SOCIAL_WEB
            socialInput = initialSharedText.trim()
            runSocialWebExtraction(initialSharedText.trim())
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                isAnalyzingPhoto = true
                coroutineScope.launch {
                    try {
                        val privateUriStr = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            RecipeAIEngine.saveUriToPrivateStorage(context, uri)
                        } ?: uri.toString()
                        lastImportedPhotoUri = Uri.parse(privateUriStr)
                        val enhanced = RecipeAIEngine.extractRecipeFromPhoto(context, uri)
                        val recipe = Recipe(
                            id = UUID.randomUUID().toString(),
                            title = enhanced.title,
                            category = enhanced.category,
                            station = enhanced.station,
                            prepTimeMinutes = enhanced.prepTimeMinutes,
                            servings = enhanced.servings,
                            description = "",
                            miseEnPlace = enhanced.miseEnPlace,
                            ingredients = enhanced.ingredients,
                            steps = enhanced.steps,
                            allergens = enhanced.allergens,
                            imageUrl = privateUriStr,
                            notes = enhanced.notes,
                            createdAt = System.currentTimeMillis()
                        )
                        textContent = RecipeAIEngine.formatStructuredAsEssentialText(enhanced)
                        mode = TxtDialogMode.IMPORT
                        photoAnalysisNotice = "Foto salvata in archivio privato e analizzata: '${recipe.title}' pronta!"
                        Toast.makeText(context, "Foto ricetta analizzata e salvata privatamente!", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Errore analisi immagine: ${e.message}", Toast.LENGTH_SHORT).show()
                    } finally {
                        isAnalyzingPhoto = false
                    }
                }
            }
        }
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Header with Mode Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (mode == TxtDialogMode.SOCIAL_WEB) RicetteGreenTint else RicetteSurfaceHighlight)
                                .border(1.dp, if (mode == TxtDialogMode.SOCIAL_WEB) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(8.dp))
                                .clickable { mode = TxtDialogMode.SOCIAL_WEB }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text("🔗 Instagram / Web", color = if (mode == TxtDialogMode.SOCIAL_WEB) RicetteGreenPrimary else RicetteTextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (mode == TxtDialogMode.IMPORT) RicetteGreenTint else RicetteSurfaceHighlight)
                                .border(1.dp, if (mode == TxtDialogMode.IMPORT) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    mode = TxtDialogMode.IMPORT
                                    if (textContent.contains("=== SCHEDA")) textContent = ""
                                }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text("📥 .TXT", color = if (mode == TxtDialogMode.IMPORT) RicetteGreenPrimary else RicetteTextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (mode == TxtDialogMode.EXPORT) RicetteGreenTint else RicetteSurfaceHighlight)
                                .border(1.dp, if (mode == TxtDialogMode.EXPORT) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    mode = TxtDialogMode.EXPORT
                                    textContent = recipesToExport.joinToString("\n\n") { TxtRecipeParser.toTxt(it) }
                                }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text("📤 Esporta", color = if (mode == TxtDialogMode.EXPORT) RicetteGreenPrimary else RicetteTextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(RicetteSurfaceHighlight)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = RicetteTextMuted, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (mode) {
                    TxtDialogMode.SOCIAL_WEB -> {
                        Text(
                            text = "Condividi o incolla il link di un post/reel Instagram o di qualsiasi sito di ricette (GialloZafferano, blog, ecc.):",
                            color = RicetteTextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = socialInput,
                                onValueChange = { socialInput = it },
                                placeholder = {
                                    Text(
                                        "https://www.instagram.com/p/... o link sito ricetta",
                                        color = RicetteTextMuted,
                                        fontSize = 12.sp
                                    )
                                },
                                singleLine = false,
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = RicetteSurfaceHighlight,
                                    unfocusedContainerColor = RicetteSurfaceHighlight,
                                    focusedBorderColor = RicetteGreenPrimary,
                                    unfocusedBorderColor = RicetteCardBorder,
                                    focusedTextColor = RicetteTextPrimary,
                                    unfocusedTextColor = RicetteTextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RicetteSurfaceHighlight)
                                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clipText = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString() ?: ""
                                        if (clipText.isNotBlank()) {
                                            socialInput = clipText
                                            runSocialWebExtraction(clipText)
                                        } else {
                                            Toast.makeText(context, "Appunti vuoti", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 14.dp)
                            ) {
                                Text("📋 Incolla", color = RicetteGreenPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = { runSocialWebExtraction(socialInput) },
                            enabled = !isExtractingSocial && socialInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenTint),
                            border = androidx.compose.foundation.BorderStroke(1.dp, RicetteGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isExtractingSocial) {
                                CircularProgressIndicator(color = RicetteGreenPrimary, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Estrazione ingredienti e passaggi in corso...", color = RicetteGreenPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("⚡ Estrai Dosi e Passaggi dal Link / Post", color = RicetteGreenPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                        }

                        if (photoAnalysisNotice != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(RicetteGreenTint)
                                    .border(1.dp, RicetteGreenDark, RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Text(photoAnalysisNotice!!, color = RicetteGreenPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = textContent,
                            onValueChange = { textContent = it },
                            placeholder = {
                                Text(
                                    "Qui appariranno solo i dati strutturati essenziali:\n- Ingredienti con dosi precise\n- Passaggi numerati sintetici",
                                    color = RicetteTextMuted,
                                    fontSize = 11.5.sp
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = RicetteSurfaceHighlight,
                                unfocusedContainerColor = RicetteSurfaceHighlight,
                                focusedBorderColor = RicetteGreenPrimary,
                                unfocusedBorderColor = RicetteCardBorder,
                                focusedTextColor = RicetteTextPrimary,
                                unfocusedTextColor = RicetteTextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val sourceText = textContent.ifBlank { socialInput }
                                    if (sourceText.isBlank()) {
                                        Toast.makeText(context, "Inserisci un link o testo ricetta", Toast.LENGTH_SHORT).show()
                                        return@launch
                                    }
                                    val recipeToSave = if (extractedSocialRecipe != null && textContent.isNotBlank()) {
                                        val reparsed = RecipeAIEngine.enhanceRecipe(textContent)
                                        extractedSocialRecipe!!.copy(
                                            title = reparsed.title.ifBlank { extractedSocialRecipe!!.title },
                                            servings = reparsed.servings,
                                            prepTimeMinutes = reparsed.prepTimeMinutes,
                                            ingredients = reparsed.ingredients.ifEmpty { extractedSocialRecipe!!.ingredients },
                                            steps = reparsed.steps.ifEmpty { extractedSocialRecipe!!.steps }
                                        )
                                    } else {
                                        val res = RecipeAIEngine.extractRecipeFromUrlOrSocial(sourceText)
                                        val enh = res.enhancement
                                        Recipe(
                                            id = UUID.randomUUID().toString(),
                                            title = enh.title,
                                            category = enh.category,
                                            station = enh.station,
                                            prepTimeMinutes = enh.prepTimeMinutes,
                                            servings = enh.servings,
                                            description = "",
                                            miseEnPlace = enh.miseEnPlace,
                                            ingredients = enh.ingredients,
                                            steps = enh.steps,
                                            allergens = enh.allergens,
                                            imageUrl = res.imageUrl,
                                            notes = enh.notes,
                                            createdAt = System.currentTimeMillis()
                                        )
                                    }
                                    onImportRecipe(recipeToSave)
                                    Toast.makeText(context, "✓ Ricetta '${recipeToSave.title}' salvata!", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("✓ Salva e Apri Ricetta nell'App", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        }
                    }

                    TxtDialogMode.IMPORT -> {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenTint),
                            border = androidx.compose.foundation.BorderStroke(1.dp, RicetteGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("🖼️ Scegli Foto da Galleria (Importa OCR / AI)", color = RicetteGreenPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        if (isAnalyzingPhoto) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(RicetteSurfaceHighlight)
                                    .padding(10.dp)
                            ) {
                                CircularProgressIndicator(color = RicetteGreenPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Analisi foto ricetta in corso con AI / OCR...", color = RicetteTextPrimary, fontSize = 12.sp)
                            }
                        }

                        if (photoAnalysisNotice != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(RicetteGreenTint)
                                    .border(1.dp, RicetteGreenDark, RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Text(photoAnalysisNotice!!, color = RicetteGreenPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Oppure incolla il testo della ricetta (.txt, note o appunti):",
                            color = RicetteTextSecondary,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = textContent,
                            onValueChange = { textContent = it },
                            placeholder = {
                                Text(
                                    "TITOLO: Risotto ai Funghi\nPORZIONI: 4\nINGREDIENTI:\n- 320 g Riso Carnaroli\n- 250 g Funghi porcini\nPROCEDIMENTO:\n1. Tostare il riso...",
                                    color = RicetteTextMuted,
                                    fontSize = 12.sp
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = RicetteSurfaceHighlight,
                                unfocusedContainerColor = RicetteSurfaceHighlight,
                                focusedBorderColor = RicetteGreenPrimary,
                                unfocusedBorderColor = RicetteCardBorder,
                                focusedTextColor = RicetteTextPrimary,
                                unfocusedTextColor = RicetteTextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "💡 Modello Esempio",
                                color = RicetteGreenPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable {
                                    textContent = TxtRecipeParser.getSampleTemplateTxt()
                                }
                            )

                            Button(
                                onClick = {
                                    if (textContent.isNotBlank()) {
                                        val parsed = TxtRecipeParser.parseTxt(textContent)
                                        val recipeToImport = if (lastImportedPhotoUri != null && parsed.imageUrl.isNullOrBlank()) {
                                            parsed.copy(imageUrl = lastImportedPhotoUri.toString())
                                        } else parsed

                                        onImportRecipe(recipeToImport)
                                        Toast.makeText(context, "Ricetta '${recipeToImport.title}' importata in archivio!", Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    } else {
                                        Toast.makeText(context, "Inserisci o scansiona una ricetta prima di importare", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.FileUpload, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Importa Ricetta", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    TxtDialogMode.EXPORT -> {
                        Text(
                            text = "Formato testo strutturato essenziale pronto per essere condiviso o salvato:",
                            color = RicetteTextSecondary,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = textContent,
                            onValueChange = {},
                            readOnly = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = RicetteSurfaceHighlight,
                                unfocusedContainerColor = RicetteSurfaceHighlight,
                                focusedBorderColor = RicetteGreenPrimary,
                                unfocusedBorderColor = RicetteCardBorder,
                                focusedTextColor = RicetteTextPrimary,
                                unfocusedTextColor = RicetteTextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("Ricette Brigata", textContent)
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Testo ricette copiato negli appunti!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenTint),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copia", color = RicetteGreenPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, textContent)
                                        type = "text/plain"
                                    }
                                    val shareIntent = Intent.createChooser(sendIntent, "Condividi Ricette Cucina")
                                    context.startActivity(shareIntent)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Condividi", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

