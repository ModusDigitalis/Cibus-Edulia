package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.Recipe
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteCardGradientBrush
import com.example.ui.theme.RicetteDarkBg
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextPrimary

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RicetteListCard(
    recipe: Recipe,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .border(
                width = 1.dp,
                color = RicetteCardBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("recipe_card_${recipe.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(RicetteCardGradientBrush)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(RicetteSurfaceHighlight)
                    .border(1.dp, RicetteCardBorder.copy(alpha = 0.7f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                RecipeThumbnailContent(recipe = recipe, iconSize = 24.dp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = recipe.title,
                    fontFamily = PlusJakartaSans,
                    color = RicetteTextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(RicetteGreenTint)
                        .border(0.5.dp, RicetteGreenPrimary.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = recipe.effectiveCategoryName.uppercase(),
                        fontFamily = PlusJakartaSans,
                        color = RicetteGreenPrimary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RicetteGridCard(
    recipe: Recipe,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .border(
                width = 1.dp,
                color = RicetteCardBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("recipe_grid_card_${recipe.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.background(RicetteCardGradientBrush)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(RicetteSurfaceHighlight),
                contentAlignment = Alignment.Center
            ) {
                RecipeThumbnailContent(recipe = recipe, iconSize = 32.dp)

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(RicetteDarkBg.copy(alpha = 0.85f))
                        .border(0.5.dp, RicetteGreenPrimary.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = recipe.effectiveCategoryName.uppercase(),
                        fontFamily = PlusJakartaSans,
                        color = RicetteGreenPrimary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1
                    )
                }
            }

            Text(
                text = recipe.title,
                fontFamily = PlusJakartaSans,
                color = RicetteTextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun RecipeThumbnailContent(
    recipe: Recipe,
    iconSize: androidx.compose.ui.unit.Dp
) {
    val resId = recipe.drawableResId
    if (!recipe.imageUrl.isNullOrBlank()) {
        AsyncImage(
            model = recipe.imageUrl,
            contentDescription = recipe.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else if (resId != null) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = recipe.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(RicetteGreenTint, RicetteSurfaceHighlight)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.MenuBook,
                contentDescription = null,
                tint = RicetteGreenPrimary,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeContextMenuSheet(
    recipe: Recipe,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit = {},
    onPlanInLine: () -> Unit = {},
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onExportTxt: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = RicetteCardBg,
        contentColor = RicetteTextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = recipe.title,
                fontFamily = PlusJakartaSans,
                color = RicetteTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = recipe.effectiveCategoryName,
                color = RicetteGreenPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = RicetteCardBorder)
            Spacer(modifier = Modifier.height(8.dp))

            ContextMenuRow(
                icon = Icons.Default.Edit,
                title = "Modifica",
                tint = RicetteTextPrimary,
                onClick = { onDismiss(); onEdit() }
            )
            ContextMenuRow(
                icon = Icons.Default.ContentCopy,
                title = "Duplica",
                tint = RicetteTextPrimary,
                onClick = { onDismiss(); onDuplicate() }
            )

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = RicetteCardBorder)
            Spacer(modifier = Modifier.height(4.dp))

            ContextMenuRow(
                icon = Icons.Default.Delete,
                title = "Elimina",
                tint = Color(0xFFEF4444),
                onClick = { onDismiss(); onDelete() }
            )
        }
    }
}

@Composable
private fun ContextMenuRow(
    icon: ImageVector,
    title: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (tint == Color(0xFFEF4444)) Color(0xFFEF4444).copy(alpha = 0.14f) else RicetteSurfaceHighlight),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            color = tint,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun RecipeListCard(
    recipe: Recipe,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    RicetteListCard(
        recipe = recipe,
        onClick = onClick,
        onLongClick = onLongClick,
        onToggleFavorite = onToggleFavorite,
        modifier = modifier
    )
}

@Composable
fun RecipeGridCard(
    recipe: Recipe,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    RicetteGridCard(
        recipe = recipe,
        onClick = onClick,
        onLongClick = onLongClick,
        onToggleFavorite = onToggleFavorite,
        modifier = modifier
    )
}
