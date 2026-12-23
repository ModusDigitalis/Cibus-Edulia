package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.Recipe
import com.example.model.ShoppingCategory
import com.example.model.ShoppingItem
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DragPayload
import com.example.ui.components.GmailSwipeContainer
import com.example.ui.components.LocalGlobalDragController
import com.example.ui.components.RicetteDangerRed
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

private enum class ShoppingFilter(val label: String) {
    TUTTE("Tutte"),
    DA_COMPRARE("Da comprare"),
    PRESI("Presi")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShoppingListScreen(
    items: List<ShoppingItem>,
    recipes: List<Recipe>,
    onAddItem: (name: String, quantity: String, category: String, note: String) -> Unit,
    onUpdateItem: (ShoppingItem) -> Unit,
    onToggleItem: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onReorderItems: (String, String) -> Unit = { _, _ -> },
    onMoveItemToCategory: (String, String) -> Unit = { _, _ -> },
    onClearChecked: () -> Unit,
    onClearAll: () -> Unit,
    onImportFromRecipe: (Recipe, Int) -> Int,
    onImportFromPlanner: (onlyPending: Boolean) -> Int,
    onExportTxt: () -> String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dragController = LocalGlobalDragController.current

    var quickName by remember { mutableStateOf("") }
    var quickQty by remember { mutableStateOf("") }
    var quickCategory by remember { mutableStateOf(ShoppingCategory.ORTOFRUTTA) }

    var activeFilter by remember { mutableStateOf(ShoppingFilter.TUTTE) }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showQuickCatDialog by remember { mutableStateOf(false) }
    var showImportRecipeDialog by remember { mutableStateOf(false) }
    var showConfirmClearAll by remember { mutableStateOf(false) }
    var itemToEdit by remember { mutableStateOf<ShoppingItem?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<ShoppingItem?>(null) }

    val deptDropBounds = remember { mutableStateMapOf<String, Rect>() }
    val itemDropBounds = remember { mutableStateMapOf<String, Rect>() }
    var hoveredDept by remember { mutableStateOf<String?>(null) }
    var hoveredItemId by remember { mutableStateOf<String?>(null) }

    val activeShopDrag = dragController.activePayload as? DragPayload.ShoppingDrag

    val checkedCount = remember(items) { items.count { it.checked } }
    val availableCategories = remember(items) {
        items.map { it.category }.distinct().sorted()
    }

    val filteredItems = remember(items, activeFilter, selectedCategoryFilter) {
        items.filter { item ->
            val matchStatus = when (activeFilter) {
                ShoppingFilter.TUTTE -> true
                ShoppingFilter.DA_COMPRARE -> !item.checked
                ShoppingFilter.PRESI -> item.checked
            }
            val matchCat = selectedCategoryFilter == null || item.category == selectedCategoryFilter
            matchStatus && matchCat
        }
    }

    val pendingGrouped = remember(filteredItems) {
        filteredItems.filterNot { it.checked }.groupBy { it.category }
    }
    val doneItems = remember(filteredItems) {
        filteredItems.filter { it.checked }
    }

    fun submitQuickAdd() {
        val clean = quickName.trim()
        if (clean.isEmpty()) return
        onAddItem(clean, quickQty.trim(), quickCategory.displayName, "")
        quickName = ""
        quickQty = ""
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RicetteDarkBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(RicetteAmbientHeaderBrush)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal Header: ONLY "Lista spesa" + ONE unified MoreVert menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lista spesa",
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.testTag("shopping_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Menu lista spesa",
                            tint = RicetteTextPrimary,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        modifier = Modifier
                            .background(RicetteSurfaceHighlight)
                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(14.dp))
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = RicetteGreenPrimary) },
                            text = { Text("Filtri & Reparti", color = RicetteTextPrimary, fontWeight = FontWeight.SemiBold) },
                            onClick = { showMoreMenu = false; showFilterDialog = true }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = RicetteGreenPrimary) },
                            text = { Text("Reparto: ${quickCategory.shortLabel}", color = RicetteTextPrimary) },
                            onClick = { showMoreMenu = false; showQuickCatDialog = true }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = RicetteGreenPrimary) },
                            text = { Text("Importa da Ricetta", color = RicetteTextPrimary) },
                            onClick = { showMoreMenu = false; showImportRecipeDialog = true }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = RicetteGreenPrimary) },
                            text = { Text("Importa dal To-Do", color = RicetteTextPrimary) },
                            onClick = {
                                showMoreMenu = false
                                val count = onImportFromPlanner(true)
                                val msg = if (count > 0) "Aggiunti $count ingredienti" else "Nessun ingrediente da ricette nel To-Do"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        )
                        if (items.isNotEmpty()) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = RicetteTextSecondary) },
                                text = { Text("Condividi", color = RicetteTextPrimary) },
                                onClick = {
                                    showMoreMenu = false
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        putExtra(Intent.EXTRA_TEXT, onExportTxt())
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Condividi Lista spesa"))
                                }
                            )
                        }
                        if (checkedCount > 0) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = RicetteTextSecondary) },
                                text = { Text("Rimuovi presi ($checkedCount)", color = RicetteTextPrimary) },
                                onClick = { showMoreMenu = false; onClearChecked() }
                            )
                        }
                        if (items.isNotEmpty()) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = RicetteDangerRed) },
                                text = { Text("Svuota lista", color = RicetteDangerRed) },
                                onClick = { showMoreMenu = false; showConfirmClearAll = true }
                            )
                        }
                    }
                }
            }

            // Minimal quick-add bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = quickName,
                    onValueChange = { quickName = it },
                    placeholder = { Text("Prodotto...", color = RicetteTextMuted, fontSize = 14.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitQuickAdd() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary,
                        cursorColor = RicetteGreenPrimary,
                        focusedContainerColor = RicetteSurfaceHighlight,
                        unfocusedContainerColor = RicetteSurfaceHighlight
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shopping_quick_name_input")
                )

                OutlinedTextField(
                    value = quickQty,
                    onValueChange = { quickQty = it },
                    placeholder = { Text("Q.tà", color = RicetteTextMuted, fontSize = 12.5.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitQuickAdd() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RicetteGreenPrimary,
                        unfocusedBorderColor = RicetteCardBorder,
                        focusedTextColor = RicetteTextPrimary,
                        unfocusedTextColor = RicetteTextPrimary,
                        cursorColor = RicetteGreenPrimary,
                        focusedContainerColor = RicetteSurfaceHighlight,
                        unfocusedContainerColor = RicetteSurfaceHighlight
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .width(78.dp)
                        .testTag("shopping_quick_qty_input")
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(RicetteGreenPrimary)
                        .clickable { submitQuickAdd() }
                        .testTag("shopping_quick_add_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Aggiungi prodotto",
                        tint = RicetteOnPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Dismissible pill ONLY when a filter is active
            if (activeFilter != ShoppingFilter.TUTTE || selectedCategoryFilter != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val label = selectedCategoryFilter ?: activeFilter.label
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .background(RicetteGreenTint)
                            .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                            .clickable {
                                activeFilter = ShoppingFilter.TUTTE
                                selectedCategoryFilter = null
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(label, color = RicetteGreenPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.Clear, contentDescription = "Azzera filtro", tint = RicetteGreenPrimary, modifier = Modifier.size(14.dp))
                    }
                }
            }

            // Department drop-zone strip shown ONLY while dragging a shopping item
            AnimatedVisibility(visible = activeShopDrag != null, enter = fadeIn(), exit = fadeOut()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(ShoppingCategory.values()) { cat ->
                        val isHover = hoveredDept == cat.displayName
                        Box(
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    deptDropBounds["pill:${cat.displayName}"] = coords.boundsInRoot()
                                }
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isHover) RicetteGreenPrimary else RicetteGreenTint)
                                .border(
                                    width = if (isHover) 2.dp else 1.dp,
                                    color = RicetteGreenPrimary,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = cat.shortLabel,
                                color = if (isHover) Color.Black else RicetteGreenPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Lista vuota",
                        color = RicetteTextMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (filteredItems.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Nessuna voce", color = RicetteTextMuted, fontSize = 13.5.sp)
                            }
                        }
                    } else {
                        pendingGrouped.forEach { (category, catItems) ->
                            item(key = "hdr_$category") {
                                val isDeptHover = hoveredDept == category
                                Text(
                                    text = category.uppercase(),
                                    fontFamily = PlusJakartaSans,
                                    color = if (isDeptHover) Color.Black else RicetteGreenPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onGloballyPositioned { coords ->
                                            deptDropBounds["hdr:$category"] = coords.boundsInRoot()
                                        }
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isDeptHover) RicetteGreenPrimary else Color.Transparent)
                                        .padding(horizontal = if (isDeptHover) 8.dp else 2.dp, vertical = 4.dp)
                                )
                            }
                            items(catItems, key = { it.id }) { item ->
                                ShoppingSwipeRow(
                                    item = item,
                                    isDragged = activeShopDrag?.item?.id == item.id,
                                    isDropTarget = hoveredItemId == item.id && activeShopDrag?.item?.id != item.id,
                                    onPositioned = { rect -> itemDropBounds[item.id] = rect },
                                    onToggle = { onToggleItem(item.id) },
                                    onEdit = { itemToEdit = item },
                                    onDeleteRequest = { pendingDeleteItem = item },
                                    onDragUpdate = { rootPt ->
                                        if (dragController.hoveredTab != null) {
                                            hoveredDept = null
                                            hoveredItemId = null
                                        } else {
                                            val deptHit = deptDropBounds.entries.firstOrNull { (_, rect) ->
                                                rect.contains(rootPt)
                                            }?.key?.substringAfter(":")
                                            hoveredDept = deptHit
                                            hoveredItemId = if (deptHit == null) {
                                                itemDropBounds.entries.firstOrNull { (id, rect) ->
                                                    id != item.id && rect.contains(rootPt)
                                                }?.key
                                            } else null
                                        }
                                    },
                                    onDragFinished = {
                                        val deptTarget = hoveredDept
                                        val itemTarget = hoveredItemId
                                        val handledByTab = dragController.end()
                                        if (!handledByTab) {
                                            when {
                                                deptTarget != null && deptTarget != item.category -> {
                                                    onMoveItemToCategory(item.id, deptTarget)
                                                    Toast.makeText(context, "Spostato in $deptTarget", Toast.LENGTH_SHORT).show()
                                                }
                                                itemTarget != null -> onReorderItems(item.id, itemTarget)
                                            }
                                        }
                                        hoveredDept = null
                                        hoveredItemId = null
                                    }
                                )
                            }
                        }

                        if (doneItems.isNotEmpty()) {
                            item(key = "hdr_done") {
                                Text(
                                    text = "PRESI",
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteTextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 2.dp)
                                )
                            }
                            items(doneItems, key = { it.id }) { item ->
                                ShoppingSwipeRow(
                                    item = item,
                                    isDragged = activeShopDrag?.item?.id == item.id,
                                    isDropTarget = hoveredItemId == item.id && activeShopDrag?.item?.id != item.id,
                                    onPositioned = { rect -> itemDropBounds[item.id] = rect },
                                    onToggle = { onToggleItem(item.id) },
                                    onEdit = { itemToEdit = item },
                                    onDeleteRequest = { pendingDeleteItem = item },
                                    onDragUpdate = { rootPt ->
                                        if (dragController.hoveredTab != null) {
                                            hoveredDept = null
                                            hoveredItemId = null
                                        } else {
                                            val deptHit = deptDropBounds.entries.firstOrNull { (_, rect) ->
                                                rect.contains(rootPt)
                                            }?.key?.substringAfter(":")
                                            hoveredDept = deptHit
                                            hoveredItemId = if (deptHit == null) {
                                                itemDropBounds.entries.firstOrNull { (id, rect) ->
                                                    id != item.id && rect.contains(rootPt)
                                                }?.key
                                            } else null
                                        }
                                    },
                                    onDragFinished = {
                                        val deptTarget = hoveredDept
                                        val itemTarget = hoveredItemId
                                        val handledByTab = dragController.end()
                                        if (!handledByTab) {
                                            when {
                                                deptTarget != null && deptTarget != item.category -> {
                                                    onMoveItemToCategory(item.id, deptTarget)
                                                }
                                                itemTarget != null -> onReorderItems(item.id, itemTarget)
                                            }
                                        }
                                        hoveredDept = null
                                        hoveredItemId = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Filter Dialog (consolidated inside the single ⋮ menu)
    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            containerColor = RicetteCardBg,
            title = { Text("Filtri", color = RicetteTextPrimary, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShoppingFilter.values().forEach { f ->
                        val isSel = activeFilter == f && selectedCategoryFilter == null
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) RicetteGreenTint else RicetteSurfaceHighlight)
                                .clickable {
                                    activeFilter = f
                                    selectedCategoryFilter = null
                                    showFilterDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                f.label,
                                color = if (isSel) RicetteGreenPrimary else RicetteTextPrimary,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                    if (availableCategories.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("REPARTI", color = RicetteTextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        availableCategories.forEach { cat ->
                            val isSel = selectedCategoryFilter == cat
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) RicetteGreenTint else RicetteSurfaceHighlight)
                                    .clickable {
                                        selectedCategoryFilter = if (isSel) null else cat
                                        showFilterDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    cat,
                                    color = if (isSel) RicetteGreenPrimary else RicetteTextPrimary,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilterDialog = false }) {
                    Text("Chiudi", color = RicetteTextSecondary)
                }
            }
        )
    }

    // Quick add department selector dialog
    if (showQuickCatDialog) {
        AlertDialog(
            onDismissRequest = { showQuickCatDialog = false },
            containerColor = RicetteCardBg,
            title = { Text("Reparto rapido", color = RicetteTextPrimary, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShoppingCategory.values().forEach { cat ->
                        val isSel = cat == quickCategory
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) RicetteGreenTint else RicetteSurfaceHighlight)
                                .clickable {
                                    quickCategory = cat
                                    showQuickCatDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                cat.displayName,
                                color = if (isSel) RicetteGreenPrimary else RicetteTextPrimary,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQuickCatDialog = false }) {
                    Text("Chiudi", color = RicetteTextSecondary)
                }
            }
        )
    }

    // Edit Item Dialog (opened by Gmail-style swipe right)
    itemToEdit?.let { editing ->
        var name by remember(editing.id) { mutableStateOf(editing.name) }
        var qty by remember(editing.id) { mutableStateOf(editing.quantity) }
        var note by remember(editing.id) { mutableStateOf(editing.note) }
        var cat by remember(editing.id) { mutableStateOf(ShoppingCategory.fromKeyOrLabel(editing.category)) }

        Dialog(onDismissRequest = { itemToEdit = null }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Modifica", color = RicetteTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        IconButton(onClick = { itemToEdit = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = RicetteTextSecondary)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Prodotto") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { qty = it },
                        label = { Text("Quantità") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RicetteGreenPrimary,
                            unfocusedBorderColor = RicetteCardBorder,
                            focusedTextColor = RicetteTextPrimary,
                            unfocusedTextColor = RicetteTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShoppingCategory.values().forEach { c ->
                            val isSel = c == cat
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (isSel) RicetteGreenPrimary else RicetteSurfaceHighlight)
                                    .border(1.dp, if (isSel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(999.dp))
                                    .clickable { cat = c }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = c.shortLabel,
                                    color = if (isSel) RicetteOnPrimary else RicetteTextSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { itemToEdit = null },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Annulla", color = RicetteTextPrimary)
                        }
                        Button(
                            onClick = {
                                if (name.isNotBlank()) {
                                    onUpdateItem(
                                        editing.copy(
                                            name = name.trim(),
                                            quantity = qty.trim(),
                                            note = note.trim(),
                                            category = cat.displayName
                                        )
                                    )
                                    itemToEdit = null
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Salva", color = RicetteOnPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Import from Recipe Dialog
    if (showImportRecipeDialog) {
        var selectedRecipe by remember { mutableStateOf(recipes.firstOrNull()) }
        var targetServings by remember(selectedRecipe?.id) {
            mutableIntStateOf((selectedRecipe?.servings ?: 4).coerceAtLeast(1))
        }

        Dialog(onDismissRequest = { showImportRecipeDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Importa da Ricetta", color = RicetteTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        IconButton(onClick = { showImportRecipeDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = RicetteTextSecondary)
                        }
                    }

                    if (recipes.isEmpty()) {
                        Text("Nessuna ricetta.", color = RicetteTextSecondary, modifier = Modifier.padding(vertical = 20.dp))
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(recipes, key = { it.id }) { recipe ->
                                val isSel = selectedRecipe?.id == recipe.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSel) RicetteGreenTint else RicetteSurfaceHighlight)
                                        .border(1.dp, if (isSel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedRecipe = recipe
                                            targetServings = recipe.servings.coerceAtLeast(1)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = recipe.title,
                                        color = RicetteTextPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSel) {
                                        Icon(Icons.Default.Check, contentDescription = "Selezionata", tint = RicetteGreenPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Porzioni", color = RicetteTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(RicetteSurfaceHighlight)
                                        .clickable { if (targetServings > 1) targetServings-- },
                                    contentAlignment = Alignment.Center
                                ) { Text("-", color = RicetteTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                                Text(
                                    text = "$targetServings",
                                    fontFamily = JetBrainsMono,
                                    color = RicetteGreenPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(RicetteSurfaceHighlight)
                                        .clickable { targetServings++ },
                                    contentAlignment = Alignment.Center
                                ) { Text("+", color = RicetteTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                val r = selectedRecipe ?: return@Button
                                val added = onImportFromRecipe(r, targetServings)
                                showImportRecipeDialog = false
                                val msg = if (added > 0) "Aggiunti $added ingredienti" else "Già presenti / uniti"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Aggiungi", color = RicetteOnPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    pendingDeleteItem?.let { target ->
        ConfirmDeleteDialog(
            title = "Eliminare?",
            message = "Eliminare \"${target.name}\"?",
            onDismiss = { pendingDeleteItem = null },
            onConfirm = {
                onDeleteItem(target.id)
                pendingDeleteItem = null
            }
        )
    }

    if (showConfirmClearAll) {
        ConfirmDeleteDialog(
            title = "Svuotare la lista?",
            message = "Eliminare tutti i ${items.size} prodotti?",
            confirmLabel = "Svuota",
            onDismiss = { showConfirmClearAll = false },
            onConfirm = {
                onClearAll()
                showConfirmClearAll = false
            }
        )
    }
}

@Composable
private fun ShoppingSwipeRow(
    item: ShoppingItem,
    isDragged: Boolean,
    isDropTarget: Boolean,
    onPositioned: (Rect) -> Unit,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit,
    onDragUpdate: (Offset) -> Unit,
    onDragFinished: () -> Unit
) {
    val dragController = LocalGlobalDragController.current
    var rowRootOrigin by remember(item.id) { mutableStateOf(Offset.Zero) }
    var pointerInRow by remember(item.id) { mutableStateOf(Offset.Zero) }

    GmailSwipeContainer(
        itemKey = item.id,
        cornerRadius = 16.dp,
        onSwipeEdit = onEdit,
        onSwipeDeleteRequest = onDeleteRequest,
        modifier = Modifier.onGloballyPositioned { coords ->
            rowRootOrigin = coords.positionInRoot()
            onPositioned(coords.boundsInRoot())
        }
    ) { swipeMod ->
        Row(
            modifier = swipeMod
                .fillMaxWidth()
                .alpha(if (isDragged) 0.32f else if (item.checked) 0.55f else 1f)
                .clip(RoundedCornerShape(16.dp))
                .background(RicetteCardBg)
                .border(
                    width = if (isDropTarget) 2.dp else 1.dp,
                    color = if (isDropTarget) RicetteGreenPrimary else RicetteCardBorder,
                    shape = RoundedCornerShape(16.dp)
                )
                .pointerInput(item.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { startOffset ->
                            pointerInRow = startOffset
                            dragController.start(DragPayload.ShoppingDrag(item), rowRootOrigin + startOffset)
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            pointerInRow += dragAmount
                            val rootPt = rowRootOrigin + pointerInRow
                            dragController.move(rootPt)
                            onDragUpdate(rootPt)
                        },
                        onDragEnd = { onDragFinished() },
                        onDragCancel = {
                            dragController.cancel()
                            onDragFinished()
                        }
                    )
                }
                .clickable { onToggle() }
                .padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (item.checked) RicetteGreenPrimary else Color.Transparent)
                        .border(
                            width = 2.dp,
                            color = if (item.checked) RicetteGreenPrimary else RicetteTextMuted,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.checked) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Preso",
                            tint = RicetteOnPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Text(
                text = item.name,
                fontFamily = PlusJakartaSans,
                color = if (item.checked) RicetteTextMuted else RicetteTextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
            )

            if (item.quantity.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.quantity,
                    fontFamily = JetBrainsMono,
                    color = RicetteGreenPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
