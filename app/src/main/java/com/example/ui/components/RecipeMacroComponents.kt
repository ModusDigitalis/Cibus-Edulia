package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicetteOnPrimary
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextMuted
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.theme.RicetteTextSecondary

@Composable
fun MacroCategoryHeaderRow(
    name: String,
    count: Int,
    isExpanded: Boolean,
    isSearchOpen: Boolean,
    searchQuery: String,
    onToggleExpand: () -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddRecipeInMacro: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isExpanded) RicetteSurfaceHighlight else RicetteCardBg)
            .border(
                width = if (isExpanded) 1.5.dp else 1.dp,
                color = if (isExpanded) RicetteGreenPrimary.copy(alpha = 0.65f) else RicetteCardBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("macro_header_${name.lowercase().replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                contentDescription = if (isExpanded) "Chiudi categoria" else "Apri categoria",
                tint = if (isExpanded) RicetteGreenPrimary else RicetteTextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = name,
                fontFamily = PlusJakartaSans,
                color = if (isExpanded) RicetteGreenPrimary else RicetteTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(RicetteGreenTint)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "$count",
                    fontFamily = JetBrainsMono,
                    color = RicetteGreenPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (isExpanded) {
                IconButton(
                    onClick = onToggleSearch,
                    modifier = Modifier.testTag("macro_search_toggle_${name.lowercase().replace(" ", "_")}")
                ) {
                    Icon(
                        imageVector = if (isSearchOpen) Icons.Default.Clear else Icons.Default.Search,
                        contentDescription = "Cerca in $name",
                        tint = if (isSearchOpen) RicetteGreenPrimary else RicetteTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onAddRecipeInMacro,
                    modifier = Modifier.testTag("macro_add_recipe_${name.lowercase().replace(" ", "_")}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(RicetteGreenPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Nuova ricetta in $name",
                            tint = RicetteOnPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }
        }

        AnimatedVisibility(
            visible = isExpanded && isSearchOpen,
            enter = fadeIn(tween(150)) + expandVertically(tween(170)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "Cerca in $name...",
                        color = RicetteTextMuted,
                        fontSize = 13.5.sp
                    )
                },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = RicetteGreenPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Cancella", tint = RicetteTextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = RicetteCardBg,
                    unfocusedContainerColor = RicetteCardBg,
                    focusedBorderColor = RicetteGreenPrimary,
                    unfocusedBorderColor = RicetteCardBorder,
                    focusedTextColor = RicetteTextPrimary,
                    unfocusedTextColor = RicetteTextPrimary,
                    cursorColor = RicetteGreenPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                    .testTag("macro_search_input_${name.lowercase().replace(" ", "_")}")
            )
        }
    }
}

@Composable
fun CategoryManagerDialog(
    categories: List<String>,
    onDismiss: () -> Unit,
    onAddCategory: (String) -> Unit,
    onRenameCategory: (String, String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onMoveCategory: (Int, Int) -> Unit
) {
    var newCategoryName by remember { mutableStateOf("") }
    var editingCat by remember { mutableStateOf<String?>(null) }
    var editingCatText by remember { mutableStateOf("") }
    var pendingDeleteCat by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, RicetteCardBorder, RoundedCornerShape(22.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Categorie",
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        placeholder = { Text("Nuova categoria (es. Dolci al cucchiaio)", color = RicetteTextMuted, fontSize = 12.5.sp) },
                        singleLine = true,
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
                            .weight(1f)
                            .testTag("new_category_input")
                    )
                    Button(
                        onClick = {
                            val clean = newCategoryName.trim()
                            if (clean.isNotEmpty()) {
                                onAddCategory(clean)
                                newCategoryName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("add_category_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Aggiungi categoria", tint = RicetteOnPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(categories) { index, catName ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(RicetteSurfaceHighlight)
                                .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = catName,
                                color = RicetteTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { if (index > 0) onMoveCategory(index, index - 1) },
                                enabled = index > 0
                            ) {
                                Icon(
                                    Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Sposta su",
                                    tint = if (index > 0) RicetteGreenPrimary else RicetteTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { if (index < categories.lastIndex) onMoveCategory(index, index + 1) },
                                enabled = index < categories.lastIndex
                            ) {
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Sposta giù",
                                    tint = if (index < categories.lastIndex) RicetteGreenPrimary else RicetteTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingCat = catName
                                    editingCatText = catName
                                }
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Rinomina $catName",
                                    tint = RicetteTextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = { pendingDeleteCat = catName },
                                enabled = categories.size > 1
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Elimina $catName",
                                    tint = if (categories.size > 1) Color(0xFFEF4444) else RicetteTextMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Fine", color = RicetteOnPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    editingCat?.let { oldName ->
        AlertDialog(
            onDismissRequest = { editingCat = null },
            containerColor = RicetteCardBg,
            title = { Text("Rinomina categoria", color = RicetteTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editingCatText,
                    onValueChange = { editingCatText = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RicetteSurfaceHighlight,
                        unfocusedContainerColor = RicetteSurfaceHighlight,
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = editingCatText.trim()
                        if (clean.isNotEmpty()) onRenameCategory(oldName, clean)
                        editingCat = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary)
                ) {
                    Text("Salva", color = RicetteOnPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCat = null }) {
                    Text("Annulla", color = RicetteTextSecondary)
                }
            }
        )
    }

    pendingDeleteCat?.let { delName ->
        ConfirmDeleteDialog(
            title = "Elimina categoria",
            message = "Vuoi eliminare \"$delName\"? Le ricette verranno spostate nella prima categoria disponibile.",
            onDismiss = { pendingDeleteCat = null },
            onConfirm = {
                onDeleteCategory(delName)
                pendingDeleteCat = null
            }
        )
    }
}
