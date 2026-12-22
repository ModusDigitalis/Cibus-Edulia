package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.RecipeAIEngine
import com.example.ai.RecipeEnhancementResult
import com.example.model.Recipe
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteCardBg
import com.example.ui.theme.RicetteCardBorder
import com.example.ui.theme.RicetteDarkBg
import com.example.ui.theme.RicetteGreenPrimary
import com.example.ui.theme.RicetteGreenTint
import com.example.ui.theme.RicetteSurfaceHighlight
import com.example.ui.theme.RicetteTextMuted
import com.example.ui.theme.RicetteTextPrimary
import com.example.ui.theme.RicetteTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class CropDragMode {
    NONE, MOVE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, TOP, BOTTOM, LEFT, RIGHT, NEW_FREE_RECT, PAN_IMAGE, PINCH_ZOOM
}

/**
 * Interactive Touch/Drag + Pinch-to-Zoom Crop Overlay component with aspect ratio presets
 * (Free / Libero, 16:9 Cover, 4:3 Dish, 1:1 Square), Zoom (1.0x..5.0x), Pan, and 90° rotation.
 * Fixes stale pointerInput closures so Free Crop ("Taglio Libero") and handle/corner dragging work smoothly.
 */
@Composable
fun InteractiveCropCanvasBox(
    bitmap: Bitmap,
    cropLeft: Float,
    cropTop: Float,
    cropRight: Float,
    cropBottom: Float,
    onCropChange: (Float, Float, Float, Float) -> Unit,
    lockedAspectRatio: Float? = null,
    onFreeModeActivated: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    var zoomScale by remember(bitmap) { mutableFloatStateOf(1f) }
    var panX by remember(bitmap) { mutableFloatStateOf(0f) }
    var panY by remember(bitmap) { mutableFloatStateOf(0f) }
    var isPanPhotoMode by remember { mutableStateOf(false) }

    val currentCropLeft by rememberUpdatedState(cropLeft)
    val currentCropTop by rememberUpdatedState(cropTop)
    val currentCropRight by rememberUpdatedState(cropRight)
    val currentCropBottom by rememberUpdatedState(cropBottom)
    val currentOnCropChange by rememberUpdatedState(onCropChange)
    val currentLockedAspect by rememberUpdatedState(lockedAspectRatio)
    val currentOnFreeModeActivated by rememberUpdatedState(onFreeModeActivated)

    var lastBoxW by remember { mutableFloatStateOf(300f) }
    var lastBoxH by remember { mutableFloatStateOf(240f) }

    val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
    val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)

    fun clampPan(newScale: Float, rawPanX: Float, rawPanY: Float, boxW: Float, boxH: Float): Pair<Float, Float> {
        val baseScale = min(boxW / bmpW, boxH / bmpH)
        val dispW = bmpW * baseScale * newScale
        val dispH = bmpH * baseScale * newScale
        val maxPX = max(0f, (dispW - boxW) / 2f + boxW * 0.22f)
        val maxPY = max(0f, (dispH - boxH) / 2f + boxH * 0.22f)
        return rawPanX.coerceIn(-maxPX, maxPX) to rawPanY.coerceIn(-maxPY, maxPY)
    }

    fun snapCropToVisibleZoomedArea() {
        val boxW = lastBoxW.coerceAtLeast(1f)
        val boxH = lastBoxH.coerceAtLeast(1f)
        val baseScale = min(boxW / bmpW, boxH / bmpH)
        val dispW = (bmpW * baseScale * zoomScale).coerceAtLeast(1f)
        val dispH = (bmpH * baseScale * zoomScale).coerceAtLeast(1f)
        val imgLeft = (boxW - dispW) / 2f + panX
        val imgTop = (boxH - dispH) / 2f + panY

        val visL = ((0f - imgLeft) / dispW).coerceIn(0f, 1f)
        val visT = ((0f - imgTop) / dispH).coerceIn(0f, 1f)
        val visR = ((boxW - imgLeft) / dispW).coerceIn(0f, 1f)
        val visB = ((boxH - imgTop) / dispH).coerceIn(0f, 1f)

        val spanW = (visR - visL).coerceAtLeast(0.06f)
        val spanH = (visB - visT).coerceAtLeast(0.06f)
        val insetX = spanW * 0.06f
        val insetY = spanH * 0.06f
        val nl = (visL + insetX).coerceIn(0f, 0.94f)
        val nr = (visR - insetX).coerceIn(nl + 0.05f, 1f)
        val nt = (visT + insetY).coerceIn(0f, 0.94f)
        val nb = (visB - insetY).coerceIn(nt + 0.05f, 1f)
        currentOnFreeModeActivated()
        currentOnCropChange(nl, nt, nr, nb)
    }

    Column(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF070B0E))
                .border(1.dp, RicetteCardBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            val boxW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val boxH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            lastBoxW = boxW
            lastBoxH = boxH

            val baseScale = min(boxW / bmpW, boxH / bmpH)

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(bitmap, boxW, boxH, isPanPhotoMode) {
                        val cornerTouchRadius = 42.dp.toPx()
                        val edgeTouchRadius = 30.dp.toPx()

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()

                            val curDispW0 = (bmpW * baseScale * zoomScale).coerceAtLeast(1f)
                            val curDispH0 = (bmpH * baseScale * zoomScale).coerceAtLeast(1f)
                            val curImgLeft0 = (boxW - curDispW0) / 2f + panX
                            val curImgTop0 = (boxH - curDispH0) / 2f + panY

                            var liveL = currentCropLeft
                            var liveT = currentCropTop
                            var liveR = currentCropRight
                            var liveB = currentCropBottom

                            val rectL0 = curImgLeft0 + liveL * curDispW0
                            val rectT0 = curImgTop0 + liveT * curDispH0
                            val rectR0 = curImgLeft0 + liveR * curDispW0
                            val rectB0 = curImgTop0 + liveB * curDispH0

                            val p0 = down.position
                            val anchorNormX = ((p0.x - curImgLeft0) / curDispW0).coerceIn(0f, 1f)
                            val anchorNormY = ((p0.y - curImgTop0) / curDispH0).coerceIn(0f, 1f)

                            var activeMode = when {
                                hypot(p0.x - rectL0, p0.y - rectT0) <= cornerTouchRadius -> CropDragMode.TOP_LEFT
                                hypot(p0.x - rectR0, p0.y - rectT0) <= cornerTouchRadius -> CropDragMode.TOP_RIGHT
                                hypot(p0.x - rectL0, p0.y - rectB0) <= cornerTouchRadius -> CropDragMode.BOTTOM_LEFT
                                hypot(p0.x - rectR0, p0.y - rectB0) <= cornerTouchRadius -> CropDragMode.BOTTOM_RIGHT
                                abs(p0.y - rectT0) <= edgeTouchRadius && p0.x in (rectL0 - edgeTouchRadius)..(rectR0 + edgeTouchRadius) -> CropDragMode.TOP
                                abs(p0.y - rectB0) <= edgeTouchRadius && p0.x in (rectL0 - edgeTouchRadius)..(rectR0 + edgeTouchRadius) -> CropDragMode.BOTTOM
                                abs(p0.x - rectL0) <= edgeTouchRadius && p0.y in (rectT0 - edgeTouchRadius)..(rectB0 + edgeTouchRadius) -> CropDragMode.LEFT
                                abs(p0.x - rectR0) <= edgeTouchRadius && p0.y in (rectT0 - edgeTouchRadius)..(rectB0 + edgeTouchRadius) -> CropDragMode.RIGHT
                                isPanPhotoMode -> CropDragMode.PAN_IMAGE
                                p0.x in rectL0..rectR0 && p0.y in rectT0..rectB0 -> CropDragMode.MOVE
                                currentLockedAspect == null && zoomScale <= 1.05f -> CropDragMode.NEW_FREE_RECT
                                zoomScale > 1.05f -> CropDragMode.PAN_IMAGE
                                else -> CropDragMode.MOVE
                            }

                            // If dragging a single edge while an aspect ratio preset was locked, automatically unlock to Free Crop
                            if (activeMode in listOf(CropDragMode.TOP, CropDragMode.BOTTOM, CropDragMode.LEFT, CropDragMode.RIGHT) &&
                                currentLockedAspect != null
                            ) {
                                currentOnFreeModeActivated()
                            }

                            do {
                                val event = awaitPointerEvent()
                                val pressedChanges = event.changes.filter { it.pressed }
                                if (pressedChanges.isEmpty()) break

                                if (pressedChanges.size >= 2) {
                                    activeMode = CropDragMode.PINCH_ZOOM
                                    val zoomDelta = event.calculateZoom()
                                    val panDelta = event.calculatePan()
                                    val newScale = (zoomScale * zoomDelta).coerceIn(1f, 5f)
                                    val (clampedX, clampedY) = clampPan(
                                        newScale = newScale,
                                        rawPanX = panX + panDelta.x,
                                        rawPanY = panY + panDelta.y,
                                        boxW = boxW,
                                        boxH = boxH
                                    )
                                    zoomScale = newScale
                                    panX = clampedX
                                    panY = clampedY
                                    event.changes.forEach { it.consume() }
                                } else if (activeMode != CropDragMode.PINCH_ZOOM) {
                                    val change = pressedChanges.first()
                                    val delta = change.position - change.previousPosition
                                    change.consume()
                                    if (delta.x == 0f && delta.y == 0f) continue

                                    val curDispW = (bmpW * baseScale * zoomScale).coerceAtLeast(1f)
                                    val curDispH = (bmpH * baseScale * zoomScale).coerceAtLeast(1f)
                                    val curImgLeft = (boxW - curDispW) / 2f + panX
                                    val curImgTop = (boxH - curDispH) / 2f + panY

                                    val dx = delta.x / curDispW
                                    val dy = delta.y / curDispH
                                    val minSpan = 0.04f

                                    when (activeMode) {
                                        CropDragMode.PAN_IMAGE -> {
                                            val (cx, cy) = clampPan(
                                                newScale = zoomScale,
                                                rawPanX = panX + delta.x,
                                                rawPanY = panY + delta.y,
                                                boxW = boxW,
                                                boxH = boxH
                                            )
                                            panX = cx
                                            panY = cy
                                        }
                                        CropDragMode.MOVE -> {
                                            val w = (liveR - liveL).coerceIn(minSpan, 1f)
                                            val h = (liveB - liveT).coerceIn(minSpan, 1f)
                                            liveL = (liveL + dx).coerceIn(0f, 1f - w)
                                            liveT = (liveT + dy).coerceIn(0f, 1f - h)
                                            liveR = liveL + w
                                            liveB = liveT + h
                                            currentOnCropChange(liveL, liveT, liveR, liveB)
                                        }
                                        CropDragMode.NEW_FREE_RECT -> {
                                            val curNormX = ((change.position.x - curImgLeft) / curDispW).coerceIn(0f, 1f)
                                            val curNormY = ((change.position.y - curImgTop) / curDispH).coerceIn(0f, 1f)
                                            if (abs(curNormX - anchorNormX) > 0.02f || abs(curNormY - anchorNormY) > 0.02f) {
                                                liveL = min(anchorNormX, curNormX).coerceIn(0f, 1f - minSpan)
                                                liveR = max(anchorNormX, curNormX).coerceIn(liveL + minSpan, 1f)
                                                liveT = min(anchorNormY, curNormY).coerceIn(0f, 1f - minSpan)
                                                liveB = max(anchorNormY, curNormY).coerceIn(liveT + minSpan, 1f)
                                                currentOnCropChange(liveL, liveT, liveR, liveB)
                                            }
                                        }
                                        CropDragMode.TOP_LEFT -> {
                                            liveL = (liveL + dx).coerceIn(0f, liveR - minSpan)
                                            liveT = (liveT + dy).coerceIn(0f, liveB - minSpan)
                                            val locked = currentLockedAspect
                                            if (locked != null) {
                                                val normAspect = locked / (bmpW / bmpH)
                                                val targetH = ((liveR - liveL) / normAspect).coerceIn(minSpan, liveB)
                                                liveT = (liveB - targetH).coerceIn(0f, liveB - minSpan)
                                            }
                                            currentOnCropChange(liveL, liveT, liveR, liveB)
                                        }
                                        CropDragMode.TOP_RIGHT -> {
                                            liveR = (liveR + dx).coerceIn(liveL + minSpan, 1f)
                                            liveT = (liveT + dy).coerceIn(0f, liveB - minSpan)
                                            val locked = currentLockedAspect
                                            if (locked != null) {
                                                val normAspect = locked / (bmpW / bmpH)
                                                val targetH = ((liveR - liveL) / normAspect).coerceIn(minSpan, liveB)
                                                liveT = (liveB - targetH).coerceIn(0f, liveB - minSpan)
                                            }
                                            currentOnCropChange(liveL, liveT, liveR, liveB)
                                        }
                                        CropDragMode.BOTTOM_LEFT -> {
                                            liveL = (liveL + dx).coerceIn(0f, liveR - minSpan)
                                            liveB = (liveB + dy).coerceIn(liveT + minSpan, 1f)
                                            val locked = currentLockedAspect
                                            if (locked != null) {
                                                val normAspect = locked / (bmpW / bmpH)
                                                val targetH = ((liveR - liveL) / normAspect).coerceIn(minSpan, 1f - liveT)
                                                liveB = (liveT + targetH).coerceIn(liveT + minSpan, 1f)
                                            }
                                            currentOnCropChange(liveL, liveT, liveR, liveB)
                                        }
                                        CropDragMode.BOTTOM_RIGHT -> {
                                            liveR = (liveR + dx).coerceIn(liveL + minSpan, 1f)
                                            liveB = (liveB + dy).coerceIn(liveT + minSpan, 1f)
                                            val locked = currentLockedAspect
                                            if (locked != null) {
                                                val normAspect = locked / (bmpW / bmpH)
                                                val targetH = ((liveR - liveL) / normAspect).coerceIn(minSpan, 1f - liveT)
                                                liveB = (liveT + targetH).coerceIn(liveT + minSpan, 1f)
                                            }
                                            currentOnCropChange(liveL, liveT, liveR, liveB)
                                        }
                                        CropDragMode.TOP -> {
                                            liveT = (liveT + dy).coerceIn(0f, liveB - minSpan)
                                            currentOnCropChange(liveL, liveT, liveR, liveB)
                                        }
                                        CropDragMode.BOTTOM -> {
                                            liveB = (liveB + dy).coerceIn(liveT + minSpan, 1f)
                                            currentOnCropChange(liveL, liveT, liveR, liveB)
                                        }
                                        CropDragMode.LEFT -> {
                                            liveL = (liveL + dx).coerceIn(0f, liveR - minSpan)
                                            currentOnCropChange(liveL, liveT, liveR, liveB)
                                        }
                                        CropDragMode.RIGHT -> {
                                            liveR = (liveR + dx).coerceIn(liveL + minSpan, 1f)
                                            currentOnCropChange(liveL, liveT, liveR, liveB)
                                        }
                                        else -> {}
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
            ) {
                clipRect {
                    val dispW = bmpW * baseScale * zoomScale
                    val dispH = bmpH * baseScale * zoomScale
                    val imgLeft = (size.width - dispW) / 2f + panX
                    val imgTop = (size.height - dispH) / 2f + panY

                    drawImage(
                        image = imageBitmap,
                        dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                        dstSize = IntSize(dispW.roundToInt().coerceAtLeast(1), dispH.roundToInt().coerceAtLeast(1))
                    )

                    val rectL = imgLeft + cropLeft * dispW
                    val rectT = imgTop + cropTop * dispH
                    val rectR = imgLeft + cropRight * dispW
                    val rectB = imgTop + cropBottom * dispH
                    val rectW = (rectR - rectL).coerceAtLeast(4f)
                    val rectH = (rectB - rectT).coerceAtLeast(4f)

                    // Scrim outside crop rectangle
                    val dimPath = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(0f, 0f, size.width, size.height))
                        addRect(Rect(rectL, rectT, rectR, rectB))
                    }
                    drawPath(dimPath, color = Color.Black.copy(alpha = 0.65f))

                    // Outer border of crop rectangle
                    drawRect(
                        color = RicetteGreenPrimary,
                        topLeft = Offset(rectL, rectT),
                        size = Size(rectW, rectH),
                        style = Stroke(width = 2.5.dp.toPx())
                    )

                    // Rule of thirds grid lines
                    val thirdW = rectW / 3f
                    val thirdH = rectH / 3f
                    for (i in 1..2) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.35f),
                            start = Offset(rectL + thirdW * i, rectT),
                            end = Offset(rectL + thirdW * i, rectB),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.35f),
                            start = Offset(rectL, rectT + thirdH * i),
                            end = Offset(rectR, rectT + thirdH * i),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Corner & edge grab handles
                    val handleRadius = 8.5.dp.toPx()
                    val handles = listOf(
                        Offset(rectL, rectT),
                        Offset(rectR, rectT),
                        Offset(rectL, rectB),
                        Offset(rectR, rectB),
                        Offset((rectL + rectR) / 2f, rectT),
                        Offset((rectL + rectR) / 2f, rectB),
                        Offset(rectL, (rectT + rectB) / 2f),
                        Offset(rectR, (rectT + rectB) / 2f)
                    )
                    handles.forEach { pt ->
                        drawCircle(color = Color.Black, radius = handleRadius + 2.dp.toPx(), center = pt)
                        drawCircle(color = RicetteGreenPrimary, radius = handleRadius, center = pt)
                    }
                }
            }

            // Floating Zoom Badge on top-right of canvas
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = String.format(Locale.US, "🔍 %.1fx", zoomScale),
                    color = RicetteGreenPrimary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Interactive Zoom & Pan / Free-Crop Control Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(RicetteCardBg)
                .border(1.dp, RicetteCardBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Mode Toggle: Muovi Ritaglio vs Sposta Foto (Symbol only)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (!isPanPhotoMode) RicetteGreenPrimary else RicetteSurfaceHighlight)
                    .clickable { isPanPhotoMode = !isPanPhotoMode }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .testTag("crop_toggle_pan_mode_button")
            ) {
                Text(
                    text = if (!isPanPhotoMode) "✂️" else "🖐️",
                    color = if (!isPanPhotoMode) Color.Black else RicetteTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Zoom Out (-)
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(RicetteSurfaceHighlight)
                    .clickable {
                        val next = (zoomScale - 0.5f).coerceIn(1f, 5f)
                        val (cx, cy) = clampPan(next, panX, panY, lastBoxW, lastBoxH)
                        zoomScale = next
                        panX = cx
                        panY = cy
                    }
                    .testTag("crop_zoom_out_button"),
                contentAlignment = Alignment.Center
            ) {
                Text("−", color = RicetteTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }

            Slider(
                value = zoomScale,
                onValueChange = { next ->
                    val clamped = next.coerceIn(1f, 5f)
                    val (cx, cy) = clampPan(clamped, panX, panY, lastBoxW, lastBoxH)
                    zoomScale = clamped
                    panX = cx
                    panY = cy
                },
                valueRange = 1f..5f,
                colors = SliderDefaults.colors(
                    thumbColor = RicetteGreenPrimary,
                    activeTrackColor = RicetteGreenPrimary,
                    inactiveTrackColor = RicetteSurfaceHighlight
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .testTag("crop_zoom_slider")
            )

            // Zoom In (+)
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(RicetteSurfaceHighlight)
                    .clickable {
                        val next = (zoomScale + 0.5f).coerceIn(1f, 5f)
                        val (cx, cy) = clampPan(next, panX, panY, lastBoxW, lastBoxH)
                        zoomScale = next
                        panX = cx
                        panY = cy
                    }
                    .testTag("crop_zoom_in_button"),
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = RicetteTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }

            if (zoomScale > 1.05f) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(RicetteGreenTint)
                        .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                        .clickable { snapCropToVisibleZoomedArea() }
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                        .testTag("crop_snap_to_zoom_button")
                ) {
                    Text("🎯", color = RicetteGreenPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(RicetteSurfaceHighlight)
                        .clickable {
                            zoomScale = 1f
                            panX = 0f
                            panY = 0f
                            isPanPhotoMode = false
                        }
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                ) {
                    Text("1x", color = RicetteTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun hypot(dx: Float, dy: Float): Float = kotlin.math.sqrt(dx * dx + dy * dy)

/**
 * Interactive "Live Text" Word/Line Selector directly overlaid on top of the photo,
 * now with Pinch-to-Zoom (1.0x..4.0x), Pan, and Zoom Controls so small handwritten text can be magnified.
 */
@Composable
fun InteractivePhotoTextSelectorBox(
    bitmap: Bitmap,
    boxes: List<RecipeAIEngine.OcrDetectedBox>,
    onToggleBox: (Int) -> Unit,
    onLassoSelect: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    var zoomScale by remember(bitmap) { mutableFloatStateOf(1f) }
    var panX by remember(bitmap) { mutableFloatStateOf(0f) }
    var panY by remember(bitmap) { mutableFloatStateOf(0f) }
    var isPanPhotoMode by remember { mutableStateOf(false) }

    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }

    val currentBoxes by rememberUpdatedState(boxes)
    val currentOnToggleBox by rememberUpdatedState(onToggleBox)
    val currentOnLassoSelect by rememberUpdatedState(onLassoSelect)

    var lastBoxW by remember { mutableFloatStateOf(300f) }
    var lastBoxH by remember { mutableFloatStateOf(240f) }

    val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
    val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)

    fun clampPan(newScale: Float, rawPanX: Float, rawPanY: Float, boxW: Float, boxH: Float): Pair<Float, Float> {
        val baseScale = min(boxW / bmpW, boxH / bmpH)
        val dispW = bmpW * baseScale * newScale
        val dispH = bmpH * baseScale * newScale
        val maxPX = max(0f, (dispW - boxW) / 2f + boxW * 0.2f)
        val maxPY = max(0f, (dispH - boxH) / 2f + boxH * 0.2f)
        return rawPanX.coerceIn(-maxPX, maxPX) to rawPanY.coerceIn(-maxPY, maxPY)
    }

    Column(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF070B0E))
                .border(1.dp, RicetteCardBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            val boxW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val boxH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            lastBoxW = boxW
            lastBoxH = boxH

            val baseScale = min(boxW / bmpW, boxH / bmpH)

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(bitmap, boxW, boxH, isPanPhotoMode) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val startPos = down.position
                            var totalMoveDist = 0f
                            var wasMultiTouch = false

                            if (!isPanPhotoMode) {
                                dragStart = startPos
                                dragCurrent = startPos
                            }

                            do {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break

                                if (pressed.size >= 2) {
                                    wasMultiTouch = true
                                    dragStart = null
                                    dragCurrent = null
                                    val zoomDelta = event.calculateZoom()
                                    val panDelta = event.calculatePan()
                                    val newScale = (zoomScale * zoomDelta).coerceIn(1f, 4f)
                                    val (cx, cy) = clampPan(newScale, panX + panDelta.x, panY + panDelta.y, boxW, boxH)
                                    zoomScale = newScale
                                    panX = cx
                                    panY = cy
                                    event.changes.forEach { it.consume() }
                                } else if (!wasMultiTouch) {
                                    val chg = pressed.first()
                                    val delta = chg.position - chg.previousPosition
                                    totalMoveDist += hypot(delta.x, delta.y)
                                    chg.consume()
                                    if (isPanPhotoMode) {
                                        val (cx, cy) = clampPan(zoomScale, panX + delta.x, panY + delta.y, boxW, boxH)
                                        panX = cx
                                        panY = cy
                                    } else {
                                        dragCurrent = chg.position
                                    }
                                }
                            } while (event.changes.any { it.pressed })

                            val curDispW = (bmpW * baseScale * zoomScale).coerceAtLeast(1f)
                            val curDispH = (bmpH * baseScale * zoomScale).coerceAtLeast(1f)
                            val curImgLeft = (boxW - curDispW) / 2f + panX
                            val curImgTop = (boxH - curDispH) / 2f + panY

                            if (!wasMultiTouch) {
                                if (totalMoveDist < 18.dp.toPx()) {
                                    val normX = (startPos.x - curImgLeft) / curDispW
                                    val normY = (startPos.y - curImgTop) / curDispH
                                    val hit = currentBoxes.firstOrNull { b ->
                                        normX in (b.leftRatio - 0.02f)..(b.rightRatio + 0.02f) &&
                                            normY in (b.topRatio - 0.015f)..(b.bottomRatio + 0.015f)
                                    }
                                    if (hit != null) {
                                        currentOnToggleBox(hit.id)
                                    }
                                } else if (!isPanPhotoMode) {
                                    val s = dragStart
                                    val c = dragCurrent
                                    if (s != null && c != null) {
                                        val minX = ((min(s.x, c.x) - curImgLeft) / curDispW).coerceIn(0f, 1f)
                                        val maxX = ((max(s.x, c.x) - curImgLeft) / curDispW).coerceIn(0f, 1f)
                                        val minY = ((min(s.y, c.y) - curImgTop) / curDispH).coerceIn(0f, 1f)
                                        val maxY = ((max(s.y, c.y) - curImgTop) / curDispH).coerceIn(0f, 1f)
                                        if (maxX - minX > 0.03f || maxY - minY > 0.02f) {
                                            currentOnLassoSelect(Rect(minX, minY, maxX, maxY))
                                        }
                                    }
                                }
                            }
                            dragStart = null
                            dragCurrent = null
                        }
                    }
            ) {
                clipRect {
                    val dispW = bmpW * baseScale * zoomScale
                    val dispH = bmpH * baseScale * zoomScale
                    val imgLeft = (size.width - dispW) / 2f + panX
                    val imgTop = (size.height - dispH) / 2f + panY

                    drawImage(
                        image = imageBitmap,
                        dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                        dstSize = IntSize(dispW.roundToInt().coerceAtLeast(1), dispH.roundToInt().coerceAtLeast(1))
                    )

                    drawRect(color = Color.Black.copy(alpha = 0.25f))

                    boxes.forEach { b ->
                        val l = imgLeft + b.leftRatio * dispW
                        val t = imgTop + b.topRatio * dispH
                        val r = imgLeft + b.rightRatio * dispW
                        val bot = imgTop + b.bottomRatio * dispH
                        val w = (r - l).coerceAtLeast(8f)
                        val h = (bot - t).coerceAtLeast(8f)

                        if (b.isSelected) {
                            drawRoundRect(
                                color = RicetteGreenPrimary.copy(alpha = 0.30f),
                                topLeft = Offset(l, t),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                            drawRoundRect(
                                color = RicetteGreenPrimary,
                                topLeft = Offset(l, t),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        } else {
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.45f),
                                topLeft = Offset(l, t),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.40f),
                                topLeft = Offset(l, t),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                    }

                    val s = dragStart
                    val c = dragCurrent
                    if (s != null && c != null && hypot(c.x - s.x, c.y - s.y) > 15f) {
                        val l = min(s.x, c.x)
                        val t = min(s.y, c.y)
                        val w = abs(c.x - s.x)
                        val h = abs(c.y - s.y)
                        drawRect(
                            color = RicetteGreenPrimary.copy(alpha = 0.22f),
                            topLeft = Offset(l, t),
                            size = Size(w, h)
                        )
                        drawRect(
                            color = RicetteGreenPrimary,
                            topLeft = Offset(l, t),
                            size = Size(w, h),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Compact Zoom & Pan Bar for Photo Text Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(RicetteCardBg)
                .border(1.dp, RicetteCardBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (!isPanPhotoMode) RicetteGreenPrimary else RicetteSurfaceHighlight)
                    .clickable { isPanPhotoMode = !isPanPhotoMode }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (!isPanPhotoMode) "👆" else "🖐️",
                    color = if (!isPanPhotoMode) Color.Black else RicetteTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(RicetteSurfaceHighlight)
                    .clickable {
                        val next = (zoomScale - 0.5f).coerceIn(1f, 4f)
                        val (cx, cy) = clampPan(next, panX, panY, lastBoxW, lastBoxH)
                        zoomScale = next
                        panX = cx
                        panY = cy
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("−", color = RicetteTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }

            Slider(
                value = zoomScale,
                onValueChange = { next ->
                    val clamped = next.coerceIn(1f, 4f)
                    val (cx, cy) = clampPan(clamped, panX, panY, lastBoxW, lastBoxH)
                    zoomScale = clamped
                    panX = cx
                    panY = cy
                },
                valueRange = 1f..4f,
                colors = SliderDefaults.colors(
                    thumbColor = RicetteGreenPrimary,
                    activeTrackColor = RicetteGreenPrimary,
                    inactiveTrackColor = RicetteSurfaceHighlight
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
            )

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(RicetteSurfaceHighlight)
                    .clickable {
                        val next = (zoomScale + 0.5f).coerceIn(1f, 4f)
                        val (cx, cy) = clampPan(next, panX, panY, lastBoxW, lastBoxH)
                        zoomScale = next
                        panX = cx
                        panY = cy
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = RicetteTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }

            Text(
                text = String.format(Locale.US, "%.1fx", zoomScale),
                color = RicetteGreenPrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold
            )

            if (zoomScale > 1.05f) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(RicetteSurfaceHighlight)
                        .clickable {
                            zoomScale = 1f
                            panX = 0f
                            panY = 0f
                            isPanPhotoMode = false
                        }
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                ) {
                    Text("1x", color = RicetteTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Standalone Dialog for cropping and framing the Recipe Cover Photo ("Ritaglia Immagine Copertina")
 * with interactive drag handles, aspect-ratio presets (16:9 Copertina, 4:3 Piatto, 1:1 Quadrato, Libero),
 * and 90° rotation.
 */
@Composable
fun CoverPhotoCropDialog(
    imageUri: Uri,
    onDismiss: () -> Unit,
    onCroppedUriSaved: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var cropLeft by remember { mutableFloatStateOf(0.04f) }
    var cropTop by remember { mutableFloatStateOf(0.08f) }
    var cropRight by remember { mutableFloatStateOf(0.96f) }
    var cropBottom by remember { mutableFloatStateOf(0.92f) }
    var activePreset by remember { mutableStateOf("16:9") }

    fun applyAspectRatioPreset(preset: String, bmp: Bitmap?) {
        activePreset = preset
        if (bmp == null) return
        val imgAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
        val targetRatio = when (preset) {
            "16:9" -> 16f / 9f
            "4:3" -> 4f / 3f
            "1:1" -> 1f
            else -> null
        }
        if (targetRatio == null) {
            if (cropRight - cropLeft > 0.94f && cropBottom - cropTop > 0.94f) {
                cropLeft = 0.06f
                cropTop = 0.06f
                cropRight = 0.94f
                cropBottom = 0.94f
            }
            return
        }
        // Fit target aspect ratio centered inside [0.05..0.95]
        val normRatio = targetRatio / imgAspect
        val w: Float
        val h: Float
        if (normRatio >= 1f) {
            w = 0.90f
            h = (0.90f / normRatio).coerceIn(0.15f, 0.90f)
        } else {
            h = 0.90f
            w = (0.90f * normRatio).coerceIn(0.15f, 0.90f)
        }
        cropLeft = (1f - w) / 2f
        cropRight = 1f - cropLeft
        cropTop = (1f - h) / 2f
        cropBottom = 1f - cropTop
    }

    LaunchedEffect(imageUri) {
        isLoading = true
        withContext(Dispatchers.IO) {
            val bmp = RecipeAIEngine.loadOrientedBitmap(context, imageUri, maxDimension = 1600)
            currentBitmap = bmp
            if (bmp != null) {
                applyAspectRatioPreset("16:9", bmp)
            }
        }
        isLoading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = RicetteDarkBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RicetteGreenTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Crop, contentDescription = null, tint = RicetteGreenPrimary, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Ritaglia Immagine Copertina",
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteTextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.5.sp
                                )
                                Text(
                                    text = "Trascina gli angoli o il riquadro sulla foto del piatto",
                                    color = RicetteTextSecondary,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(RicetteCardBg)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = RicetteTextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Aspect Ratio Presets + Rotate 90°
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "16:9" to "16:9",
                            "4:3" to "4:3",
                            "1:1" to "1:1",
                            "FREE" to "✥"
                        ).forEach { (id, label) ->
                            val isSel = activePreset == id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) RicetteGreenPrimary else RicetteCardBg)
                                    .border(1.dp, if (isSel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(10.dp))
                                    .clickable { applyAspectRatioPreset(id, currentBitmap) }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSel) Color.Black else RicetteTextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(RicetteCardBg)
                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    currentBitmap?.let { bmp ->
                                        val rotated = RecipeAIEngine.rotateBitmap(bmp, 90f)
                                        currentBitmap = rotated
                                        applyAspectRatioPreset(activePreset, rotated)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.RotateRight, contentDescription = "Ruota 90°", tint = RicetteGreenPrimary, modifier = Modifier.size(16.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = RicetteGreenPrimary)
                        }
                    } else if (currentBitmap != null) {
                        val lockedRatio = when (activePreset) {
                            "16:9" -> 16f / 9f
                            "4:3" -> 4f / 3f
                            "1:1" -> 1f
                            else -> null
                        }
                        InteractiveCropCanvasBox(
                            bitmap = currentBitmap!!,
                            cropLeft = cropLeft,
                            cropTop = cropTop,
                            cropRight = cropRight,
                            cropBottom = cropBottom,
                            onCropChange = { l, t, r, b ->
                                cropLeft = l
                                cropTop = t
                                cropRight = r
                                cropBottom = b
                            },
                            lockedAspectRatio = lockedRatio,
                            onFreeModeActivated = { activePreset = "FREE" },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(325.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Annulla", tint = RicetteTextSecondary, modifier = Modifier.size(18.dp))
                        }
                        Button(
                            onClick = {
                                val bmp = currentBitmap ?: return@Button
                                isSaving = true
                                coroutineScope.launch {
                                    val savedUri = withContext(Dispatchers.IO) {
                                        val cropped = RecipeAIEngine.cropBitmap(bmp, cropLeft, cropTop, cropRight, cropBottom)
                                        RecipeAIEngine.saveBitmapToPrivateStorage(context, cropped)
                                    }
                                    isSaving = false
                                    if (savedUri != null) {
                                        onCroppedUriSaved(savedUri)
                                    }
                                }
                            },
                            enabled = !isLoading && !isSaving && currentBitmap != null,
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.6f)
                                .height(42.dp)
                                .testTag("save_cropped_cover_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Salva", tint = Color.Black, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean, modern Studio Dialog for scanned photos & recipe text:
 * 1. Interactive "Testo su Foto" Selector: tap or drag directly over words in the photo to select/deselect lines.
 * 2. Interactive Drag-Handle Cropping with dual target: crop for OCR Text OR crop as Recipe Cover Photo.
 * 3. Automatic Smart OCR Cleaning (fixes "tUTte" mixed case, broken lines, OCR digit/unit errors).
 * 4. One-tap Multi-Language Culinary Translation (IT, EN, FR, ES, DE) with metric unit conversion.
 */
@Composable
fun PhotoCropOcrStudioDialog(
    imageUri: Uri?,
    onDismiss: () -> Unit,
    onRecipeConfirmed: (Recipe) -> Unit,
    initialRawText: String = ""
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var originalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var displayedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var enhancedInkBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var customCoverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoadingImage by remember { mutableStateOf(imageUri != null) }
    var isRunningOcr by remember { mutableStateOf(false) }
    var isTranslating by remember { mutableStateOf(false) }
    var statusBannerText by remember { mutableStateOf<String?>(null) }
    var isHandwritingAiEnabled by remember { mutableStateOf(true) }
    var showEnhancedInkPreview by remember { mutableStateOf(false) }

    // Interactive Crop Rect normalized coordinates (0f..1f)
    var cropLeft by remember { mutableFloatStateOf(0.03f) }
    var cropTop by remember { mutableFloatStateOf(0.03f) }
    var cropRight by remember { mutableFloatStateOf(0.97f) }
    var cropBottom by remember { mutableFloatStateOf(0.97f) }
    var activeCropPreset by remember { mutableStateOf("FREE") }

    // Interactive OCR Word/Line Boxes detected directly on the photo
    var ocrBoxes by remember { mutableStateOf<List<RecipeAIEngine.OcrDetectedBox>>(emptyList()) }

    // Text editor & translation state
    var rawOcrBackup by remember { mutableStateOf(initialRawText) }
    var recognizedText by remember { mutableStateOf(initialRawText) }
    var structuredResult by remember {
        mutableStateOf<RecipeEnhancementResult?>(
            if (initialRawText.isNotBlank()) RecipeAIEngine.enhanceRecipeOffline(initialRawText) else null
        )
    }
    var selectedTargetLang by remember { mutableStateOf("IT") }
    // Tabs: "PHOTO_TEXT" (if image has boxes), "TEXT", "CROP", "PREVIEW"
    var activeTab by remember { mutableStateOf(if (imageUri != null) "PHOTO_TEXT" else "TEXT") }

    val supportedLangs = remember {
        listOf(
            "IT" to "🇮🇹 IT",
            "EN" to "🇬🇧 EN",
            "FR" to "🇫🇷 FR",
            "ES" to "🇪🇸 ES",
            "DE" to "🇩🇪 DE"
        )
    }

    fun syncTextFromSelectedBoxes(boxes: List<RecipeAIEngine.OcrDetectedBox>) {
        val reconstructed = RecipeAIEngine.reconstructTextFromOcrBoxes(boxes)
        rawOcrBackup = reconstructed
        if (reconstructed.isNotBlank()) {
            val structured = RecipeAIEngine.enhanceRecipeOffline(reconstructed)
            structuredResult = structured
            recognizedText = RecipeAIEngine.formatStructuredAsEssentialText(structured)
        } else {
            recognizedText = ""
            structuredResult = null
        }
    }

    // Load original bitmap, extract interactive word/line boxes + structured text with Offline Handwriting AI
    LaunchedEffect(imageUri) {
        if (imageUri == null) {
            isLoadingImage = false
            return@LaunchedEffect
        }
        isLoadingImage = true
        withContext(Dispatchers.IO) {
            val bmp = RecipeAIEngine.loadOrientedBitmap(context, imageUri, maxDimension = 1800)
            originalBitmap = bmp
            displayedBitmap = bmp
            if (bmp != null) {
                isRunningOcr = true
                statusBannerText = "✍️ AI Scrittura a Mano 4-Pass: contrasto inchiostro e lettura corsivo..."
                enhancedInkBitmap = RecipeAIEngine.enhanceHandwritingBitmapForOcr(bmp)
                val boxes = RecipeAIEngine.extractOcrBoxesFromBitmap(bmp, handwritingMode = isHandwritingAiEnabled)
                ocrBoxes = boxes
                val extractedNormalized = RecipeAIEngine.reconstructTextFromOcrBoxes(boxes)
                rawOcrBackup = extractedNormalized
                val structured = RecipeAIEngine.enhanceRecipeOffline(extractedNormalized)
                structuredResult = structured
                recognizedText = if (extractedNormalized.isNotBlank()) {
                    RecipeAIEngine.formatStructuredAsEssentialText(structured)
                } else {
                    ""
                }
                isRunningOcr = false
                if (boxes.isNotEmpty()) {
                    statusBannerText = "✍️ AI Manoscritto 4-Pass attiva • ${boxes.size} righe lette sulla foto"
                    activeTab = "PHOTO_TEXT"
                } else {
                    statusBannerText = "Nessun testo rilevato: puoi ritagliare la foto o incollare il testo"
                    activeTab = "CROP"
                }
            }
        }
        isLoadingImage = false
    }

    fun rescanWithHandwritingAi(enableHandwriting: Boolean) {
        val targetBmp = displayedBitmap ?: originalBitmap ?: return
        isHandwritingAiEnabled = enableHandwriting
        coroutineScope.launch {
            isRunningOcr = true
            statusBannerText = if (enableHandwriting) {
                "✍️ Rilettura 4-Pass con AI Scrittura a Mano Offline..."
            } else {
                "Rilettura OCR standard..."
            }
            withContext(Dispatchers.IO) {
                if (enhancedInkBitmap == null) {
                    enhancedInkBitmap = RecipeAIEngine.enhanceHandwritingBitmapForOcr(targetBmp)
                }
                val boxes = RecipeAIEngine.extractOcrBoxesFromBitmap(targetBmp, handwritingMode = enableHandwriting)
                ocrBoxes = boxes
                val extractedNormalized = RecipeAIEngine.reconstructTextFromOcrBoxes(boxes)
                rawOcrBackup = extractedNormalized
                val structured = RecipeAIEngine.enhanceRecipeOffline(extractedNormalized)
                structuredResult = structured
                recognizedText = if (extractedNormalized.isNotBlank()) {
                    RecipeAIEngine.formatStructuredAsEssentialText(structured)
                } else {
                    ""
                }
            }
            isRunningOcr = false
            statusBannerText = if (enableHandwriting) {
                "✍️ AI Scrittura a Mano Offline completata (${ocrBoxes.size} righe)"
            } else {
                "OCR standard completato (${ocrBoxes.size} righe)"
            }
        }
    }

    fun applyCropPreset(preset: String) {
        activeCropPreset = preset
        val bmp = displayedBitmap ?: originalBitmap ?: return
        val imgAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
        val targetRatio = when (preset) {
            "16:9" -> 16f / 9f
            "4:3" -> 4f / 3f
            "1:1" -> 1f
            else -> null
        }
        if (targetRatio == null) {
            if (cropRight - cropLeft > 0.94f && cropBottom - cropTop > 0.94f) {
                cropLeft = 0.06f
                cropTop = 0.06f
                cropRight = 0.94f
                cropBottom = 0.94f
            }
            return
        }
        val normRatio = targetRatio / imgAspect
        val w: Float
        val h: Float
        if (normRatio >= 1f) {
            w = 0.90f
            h = (0.90f / normRatio).coerceIn(0.15f, 0.90f)
        } else {
            h = 0.90f
            w = (0.90f * normRatio).coerceIn(0.15f, 0.90f)
        }
        cropLeft = (1f - w) / 2f
        cropRight = 1f - cropLeft
        cropTop = (1f - h) / 2f
        cropBottom = 1f - cropTop
    }

    fun applyCropForOcrText() {
        val sourceBmp = displayedBitmap ?: originalBitmap ?: return
        coroutineScope.launch {
            isRunningOcr = true
            statusBannerText = "Ritaglio area testo e rilettura parole sulla foto..."
            withContext(Dispatchers.IO) {
                val cropped = RecipeAIEngine.cropBitmap(
                    sourceBmp,
                    leftRatio = cropLeft,
                    topRatio = cropTop,
                    rightRatio = cropRight,
                    bottomRatio = cropBottom
                )
                displayedBitmap = cropped
                enhancedInkBitmap = RecipeAIEngine.enhanceHandwritingBitmapForOcr(cropped)
                cropLeft = 0.02f
                cropTop = 0.02f
                cropRight = 0.98f
                cropBottom = 0.98f
                val boxes = RecipeAIEngine.extractOcrBoxesFromBitmap(cropped, handwritingMode = isHandwritingAiEnabled)
                ocrBoxes = boxes
                val extractedNormalized = RecipeAIEngine.reconstructTextFromOcrBoxes(boxes)
                rawOcrBackup = extractedNormalized
                val structured = RecipeAIEngine.enhanceRecipeOffline(extractedNormalized)
                structuredResult = structured
                recognizedText = if (extractedNormalized.isNotBlank()) {
                    RecipeAIEngine.formatStructuredAsEssentialText(structured)
                } else {
                    ""
                }
            }
            isRunningOcr = false
            activeTab = if (ocrBoxes.isNotEmpty()) "PHOTO_TEXT" else "TEXT"
            statusBannerText = "✂️ Foto ritagliata! ${ocrBoxes.size} righe lette con AI Manoscritto Offline."
        }
    }

    fun applyCropForCoverImage() {
        val sourceBmp = displayedBitmap ?: originalBitmap ?: return
        val croppedCover = RecipeAIEngine.cropBitmap(
            sourceBmp,
            leftRatio = cropLeft,
            topRatio = cropTop,
            rightRatio = cropRight,
            bottomRatio = cropBottom
        )
        customCoverBitmap = croppedCover
        statusBannerText = "🖼️ Immagine di copertina ritagliata e salvata per la ricetta!"
        Toast.makeText(context, "Copertina ritagliata pronta!", Toast.LENGTH_SHORT).show()
    }

    fun updateStructuredFromManualText(newText: String) {
        recognizedText = newText
        structuredResult = RecipeAIEngine.enhanceRecipeOffline(newText)
    }

    fun runSmartCleanAndStructure() {
        if (recognizedText.isBlank()) return
        coroutineScope.launch {
            isRunningOcr = true
            statusBannerText = "Sistemazione maiuscole, dosi e struttura..."
            val enhanced = RecipeAIEngine.enhanceRecipe(recognizedText)
            structuredResult = enhanced
            recognizedText = RecipeAIEngine.formatStructuredAsEssentialText(enhanced)
            isRunningOcr = false
            statusBannerText = "✨ Testo pulito: solo ingredienti con dosi e passaggi numerati!"
        }
    }

    fun runOfflineHandwritingReconstruction() {
        if (recognizedText.isBlank()) return
        coroutineScope.launch {
            isRunningOcr = true
            statusBannerText = "✍️ Ricostruzione AI Scrittura a Mano Offline (lessico culinario + dosi)..."
            withContext(Dispatchers.Default) {
                val reconstructed = RecipeAIEngine.reconstructHandwrittenTextOffline(recognizedText)
                val normalized = RecipeAIEngine.normalizeOcrNoiseAndCase(reconstructed)
                val enhanced = RecipeAIEngine.enhanceRecipeOffline(normalized)
                structuredResult = enhanced
                recognizedText = RecipeAIEngine.formatStructuredAsEssentialText(enhanced)
            }
            isRunningOcr = false
            statusBannerText = "✍️ Testo manoscritto ricostruito offline con dizionario di cucina!"
        }
    }

    fun runTranslateRecipe(langCode: String) {
        if (recognizedText.isBlank()) {
            Toast.makeText(context, "Inserisci o seleziona prima il testo della ricetta", Toast.LENGTH_SHORT).show()
            return
        }
        selectedTargetLang = langCode
        coroutineScope.launch {
            isTranslating = true
            statusBannerText = "🌐 Traduzione ricetta in $langCode e conversione dosi..."
            val (translatedFormatted, translatedStructured) = RecipeAIEngine.translateRecipeText(
                rawInput = recognizedText,
                targetLang = langCode
            )
            recognizedText = translatedFormatted
            structuredResult = translatedStructured
            isTranslating = false
            statusBannerText = "🌐 Ricetta tradotta in $langCode e formattata!"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .padding(horizontal = 10.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = RicetteDarkBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(15.dp)
                ) {
                    // Dynamic Section Header showing active section name on top when buttons/tabs are clicked
                    val currentSectionTitle = when (activeTab) {
                        "PHOTO_TEXT" -> "👆 Seleziona Testo su Foto (${ocrBoxes.count { it.isSelected }}/${ocrBoxes.size})"
                        "TEXT" -> "📝 Testo & Traduzione ($selectedTargetLang)"
                        "CROP" -> "✂️ Ritaglia Foto & Copertina ($activeCropPreset)"
                        else -> "📋 Anteprima Scheda (${structuredResult?.ingredients?.size ?: 0} ingr. • ${structuredResult?.steps?.size ?: 0} pass.)"
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(RicetteGreenTint)
                                    .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.35f), RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = RicetteGreenPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = currentSectionTitle,
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteTextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = statusBannerText ?: "Tocca un simbolo per cambiare strumento o sezione",
                                    color = RicetteGreenPrimary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (isRunningOcr || isTranslating) {
                            CircularProgressIndicator(
                                color = RicetteGreenPrimary,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(16.dp),
                                strokeWidth = 2.dp
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(RicetteCardBg)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = RicetteTextSecondary, modifier = Modifier.size(15.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(7.dp))

                    // Minimal Symbol-Only Segmented Control Tabs
                    val tabs = buildList {
                        if (imageUri != null) {
                            add("PHOTO_TEXT" to "👆")
                        }
                        add("TEXT" to "📝")
                        if (imageUri != null) {
                            add("CROP" to "✂️")
                        }
                        add("PREVIEW" to "📋")
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(RicetteCardBg)
                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(11.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEach { (tabId, symbol) ->
                            val isSel = activeTab == tabId
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) RicetteGreenTint else Color.Transparent)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSel) RicetteGreenPrimary.copy(alpha = 0.45f) else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        activeTab = tabId
                                        statusBannerText = when (tabId) {
                                            "PHOTO_TEXT" -> "Seleziona parole direttamente sulla foto"
                                            "TEXT" -> "Modifica testo, AI corsivo e traduzione"
                                            "CROP" -> "Ritaglia area testo o foto copertina"
                                            else -> "Anteprima ingredienti e passaggi"
                                        }
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = symbol,
                                    color = if (isSel) RicetteGreenPrimary else RicetteTextSecondary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Main Tab Content
                    Box(modifier = Modifier.weight(1f)) {
                        when (activeTab) {
                            // TAB 0: INTERACTIVE LIVE TEXT SELECTOR DIRECTLY ON PHOTO
                            "PHOTO_TEXT" -> {
                                val bmp = displayedBitmap ?: originalBitmap
                                Column(
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    // Minimal Symbol / AI Toolbar (no long text labels)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isHandwritingAiEnabled) RicetteGreenPrimary else RicetteCardBg)
                                                .border(
                                                    1.dp,
                                                    if (isHandwritingAiEnabled) RicetteGreenPrimary else RicetteCardBorder,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable { rescanWithHandwritingAi(!isHandwritingAiEnabled) }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                                .testTag("toggle_handwriting_ai_button")
                                        ) {
                                            Text(
                                                text = "✍️ AI",
                                                color = if (isHandwritingAiEnabled) Color.Black else RicetteTextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (showEnhancedInkPreview) RicetteGreenTint else RicetteCardBg)
                                                .border(
                                                    1.dp,
                                                    if (showEnhancedInkPreview) RicetteGreenPrimary else RicetteCardBorder,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable {
                                                    if (!showEnhancedInkPreview && enhancedInkBitmap == null && bmp != null) {
                                                        enhancedInkBitmap = RecipeAIEngine.enhanceHandwritingBitmapForOcr(bmp)
                                                    }
                                                    showEnhancedInkPreview = !showEnhancedInkPreview
                                                    statusBannerText = if (showEnhancedInkPreview) "🖋️ Filtro Inchiostro Nitido: ON" else "🖋️ Foto Originale"
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                                .testTag("toggle_ink_filter_preview_button")
                                        ) {
                                            Text(
                                                text = "🖋️",
                                                color = if (showEnhancedInkPreview) RicetteGreenPrimary else RicetteTextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(RicetteGreenTint)
                                                .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val updated = ocrBoxes.map { it.copy(isSelected = true) }
                                                    ocrBoxes = updated
                                                    syncTextFromSelectedBoxes(updated)
                                                    statusBannerText = "✓ Tutte le righe selezionate (${updated.size})"
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Text("✓", color = RicetteGreenPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(RicetteCardBg)
                                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val updated = ocrBoxes.map { it.copy(isSelected = false) }
                                                    ocrBoxes = updated
                                                    syncTextFromSelectedBoxes(updated)
                                                    statusBannerText = "✕ Selezione righe azzerata"
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Text("✕", color = RicetteTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(RicetteCardBg)
                                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val updated = ocrBoxes.map { it.copy(isSelected = !it.isSelected) }
                                                    ocrBoxes = updated
                                                    syncTextFromSelectedBoxes(updated)
                                                    statusBannerText = "⇄ Selezione righe invertita"
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Text("⇄", color = RicetteTextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }

                                        Spacer(modifier = Modifier.weight(1f))

                                        Text(
                                            text = "${ocrBoxes.count { it.isSelected }}/${ocrBoxes.size}",
                                            color = RicetteGreenPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    val activePhotoBmp = if (showEnhancedInkPreview && enhancedInkBitmap != null) enhancedInkBitmap else bmp
                                    if (activePhotoBmp != null) {
                                        InteractivePhotoTextSelectorBox(
                                            bitmap = activePhotoBmp,
                                            boxes = ocrBoxes,
                                            onToggleBox = { id ->
                                                val updated = ocrBoxes.map {
                                                    if (it.id == id) it.copy(isSelected = !it.isSelected) else it
                                                }
                                                ocrBoxes = updated
                                                syncTextFromSelectedBoxes(updated)
                                            },
                                            onLassoSelect = { lassoRect ->
                                                val updated = ocrBoxes.map { b ->
                                                    val cx = (b.leftRatio + b.rightRatio) / 2f
                                                    val cy = (b.topRatio + b.bottomRatio) / 2f
                                                    if (cx in lassoRect.left..lassoRect.right && cy in lassoRect.top..lassoRect.bottom) {
                                                        b.copy(isSelected = !b.isSelected)
                                                    } else b
                                                }
                                                ocrBoxes = updated
                                                syncTextFromSelectedBoxes(updated)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                                .testTag("interactive_photo_text_selector")
                                        )
                                    } else if (isLoadingImage) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(260.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(color = RicetteGreenPrimary)
                                        }
                                    }
                                }
                            }

                            // TAB 1: TESTO & TRADUCI
                            "TEXT" -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    // Single Compact Symbol / AI Row for Text & Translation
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = { runOfflineHandwritingReconstruction() },
                                            enabled = !isRunningOcr && !isTranslating,
                                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .height(34.dp)
                                                .testTag("ocr_offline_handwriting_button")
                                        ) {
                                            Text(
                                                text = "✍️ AI",
                                                color = Color.Black,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.5.sp
                                            )
                                        }

                                        Button(
                                            onClick = { runSmartCleanAndStructure() },
                                            enabled = !isRunningOcr && !isTranslating,
                                            colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f)),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .height(34.dp)
                                                .testTag("ocr_fix_text_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = RicetteGreenPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "AI",
                                                color = RicetteTextPrimary,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.5.sp
                                            )
                                        }

                                        Button(
                                            onClick = { runTranslateRecipe(selectedTargetLang) },
                                            enabled = !isRunningOcr && !isTranslating,
                                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenTint),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f)),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .height(34.dp)
                                                .testTag("ocr_translate_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Translate,
                                                contentDescription = "Traduci",
                                                tint = RicetteGreenPrimary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }

                                        supportedLangs.forEach { (code, _) ->
                                            val isSel = selectedTargetLang == code
                                            val flagOnly = when (code) {
                                                "IT" -> "🇮🇹"
                                                "EN" -> "🇬🇧"
                                                "FR" -> "🇫🇷"
                                                "ES" -> "🇪🇸"
                                                else -> "🇩🇪"
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .height(34.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isSel) RicetteGreenPrimary else RicetteCardBg)
                                                    .border(
                                                        1.dp,
                                                        if (isSel) RicetteGreenPrimary else RicetteCardBorder,
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable { runTranslateRecipe(code) }
                                                    .padding(horizontal = 9.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = flagOnly,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = recognizedText,
                                        onValueChange = { updateStructuredFromManualText(it) },
                                        placeholder = {
                                            Text(
                                                "Il testo pulito e strutturato (Ingredienti con dosi e Passaggi numerati) apparirà qui...",
                                                color = RicetteTextMuted,
                                                fontSize = 13.sp
                                            )
                                        },
                                        textStyle = TextStyle(
                                            fontFamily = JetBrainsMono,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            color = RicetteTextPrimary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(240.dp)
                                            .testTag("ocr_recognized_text_input"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = RicetteCardBg,
                                            unfocusedContainerColor = RicetteCardBg,
                                            focusedBorderColor = RicetteGreenPrimary,
                                            unfocusedBorderColor = RicetteCardBorder,
                                            focusedTextColor = RicetteTextPrimary,
                                            unfocusedTextColor = RicetteTextPrimary
                                        ),
                                        shape = RoundedCornerShape(16.dp)
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    structuredResult?.let { res ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(RicetteCardBg)
                                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(14.dp))
                                                .clickable { activeTab = "PREVIEW" }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = res.title,
                                                    color = RicetteTextPrimary,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 13.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${res.ingredients.size} ingredienti con dosi • ${res.steps.size} passaggi • ${res.servings} porz.",
                                                    color = RicetteTextSecondary,
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(RicetteGreenTint)
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "Vedi Scheda →",
                                                    color = RicetteGreenPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // TAB 2: INTERACTIVE DRAG CROP (FOR OCR TEXT OR COVER PHOTO)
                            "CROP" -> {
                                val bmp = displayedBitmap ?: originalBitmap
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // Aspect Ratio Presets + Rotate + Reset
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        listOf(
                                            "FREE" to "✥",
                                            "16:9" to "16:9",
                                            "4:3" to "4:3",
                                            "1:1" to "1:1"
                                        ).forEach { (id, label) ->
                                            val isSel = activeCropPreset == id
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isSel) RicetteGreenPrimary else RicetteCardBg)
                                                    .border(1.dp, if (isSel) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        applyCropPreset(id)
                                                        statusBannerText = "Formato ritaglio: $id"
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = if (isSel) Color.Black else RicetteTextSecondary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(RicetteCardBg)
                                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    bmp?.let { current ->
                                                        val rotated = RecipeAIEngine.rotateBitmap(current, 90f)
                                                        displayedBitmap = rotated
                                                        applyCropPreset(activeCropPreset)
                                                        statusBannerText = "↻ Foto ruotata di 90°"
                                                    }
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Icon(Icons.Default.RotateRight, contentDescription = "Ruota 90°", tint = RicetteGreenPrimary, modifier = Modifier.size(15.dp))
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(RicetteSurfaceHighlight)
                                                .clickable {
                                                    displayedBitmap = originalBitmap
                                                    cropLeft = 0.06f
                                                    cropTop = 0.06f
                                                    cropRight = 0.94f
                                                    cropBottom = 0.94f
                                                    activeCropPreset = "FREE"
                                                    statusBannerText = "↺ Foto ripristinata"
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Text("↺", color = RicetteTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    if (bmp != null) {
                                        val lockedRatio = when (activeCropPreset) {
                                            "16:9" -> 16f / 9f
                                            "4:3" -> 4f / 3f
                                            "1:1" -> 1f
                                            else -> null
                                        }
                                        InteractiveCropCanvasBox(
                                            bitmap = bmp,
                                            cropLeft = cropLeft,
                                            cropTop = cropTop,
                                            cropRight = cropRight,
                                            cropBottom = cropBottom,
                                            onCropChange = { l, t, r, b ->
                                                cropLeft = l
                                                cropTop = t
                                                cropRight = r
                                                cropBottom = b
                                            },
                                            lockedAspectRatio = lockedRatio,
                                            onFreeModeActivated = { activeCropPreset = "FREE" },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                                .testTag("studio_interactive_crop_box")
                                        )
                                    } else if (isLoadingImage) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(color = RicetteGreenPrimary)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Minimal Dual Crop Actions: ✂️ AI (OCR) vs 🖼️ (Cover)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { applyCropForOcrText() },
                                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                                .testTag("crop_for_ocr_button")
                                        ) {
                                            Icon(Icons.Default.ContentCut, contentDescription = "Ritaglia per OCR AI", tint = Color.Black, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("AI", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                        }

                                        Button(
                                            onClick = { applyCropForCoverImage() },
                                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenTint),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, RicetteGreenPrimary),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                                .testTag("crop_for_cover_button")
                                        ) {
                                            Icon(Icons.Default.Image, contentDescription = "Usa come Copertina", tint = RicetteGreenPrimary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            // TAB 3: ANTEPRIMA SCHEDA ESSENZIALE
                            "PREVIEW" -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    val res = structuredResult
                                    if (res == null || (res.ingredients.isEmpty() && res.steps.isEmpty())) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(200.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Nessun dato estratto. Controlla il testo nella scheda Testo.", color = RicetteTextMuted)
                                        }
                                    } else {
                                        Card(
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(16.dp))
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = res.title,
                                                        color = RicetteTextPrimary,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 18.sp,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(RicetteGreenTint)
                                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = res.category.displayName,
                                                            color = RicetteGreenPrimary,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 11.sp
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "${res.servings} porzioni • ${res.prepTimeMinutes} min • Partita ${res.station.displayName}",
                                                    color = RicetteTextSecondary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Text(
                                            text = "INGREDIENTI CON DOSI (${res.ingredients.size})",
                                            color = RicetteTextSecondary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            letterSpacing = 0.6.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Card(
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, RicetteCardBorder, RoundedCornerShape(16.dp))
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                res.ingredients.forEachIndexed { idx, ing ->
                                                    val amtFormatted = if (ing.amount % 1.0 == 0.0) {
                                                        ing.amount.toInt().toString()
                                                    } else {
                                                        ing.amount.toString()
                                                    }
                                                    val doseLabel = if (ing.unit.equals("q.b.", true)) "q.b." else "$amtFormatted ${ing.unit}"
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 5.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = ing.name,
                                                            color = RicetteTextPrimary,
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(RicetteGreenTint)
                                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                                        ) {
                                                            Text(
                                                                text = doseLabel,
                                                                fontFamily = JetBrainsMono,
                                                                color = RicetteGreenPrimary,
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                    if (idx < res.ingredients.lastIndex) {
                                                        HorizontalDivider(color = RicetteCardBorder.copy(alpha = 0.5f))
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(14.dp))

                                        Text(
                                            text = "PASSAGGI NUMERATI (${res.steps.size})",
                                            color = RicetteTextSecondary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            letterSpacing = 0.6.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        res.steps.forEach { step ->
                                            Card(
                                                shape = RoundedCornerShape(14.dp),
                                                colors = CardDefaults.cardColors(containerColor = RicetteCardBg),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 8.dp)
                                                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(14.dp))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(RicetteGreenTint),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "${step.stepNumber}",
                                                            color = RicetteGreenPrimary,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 12.sp
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                        text = step.instruction,
                                                        color = RicetteTextPrimary,
                                                        fontSize = 13.sp,
                                                        lineHeight = 18.sp,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = RicetteCardBorder)
                    Spacer(modifier = Modifier.height(10.dp))

                    // Minimal Symbol-Only Bottom Action Buttons (✕ | ✓)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Annulla", tint = RicetteTextSecondary, modifier = Modifier.size(18.dp))
                        }

                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val savedInternalUri = withContext(Dispatchers.IO) {
                                        val bmpToSave = customCoverBitmap ?: displayedBitmap ?: originalBitmap
                                        if (bmpToSave != null) {
                                            RecipeAIEngine.saveBitmapToPrivateStorage(context, bmpToSave)
                                        } else if (imageUri != null) {
                                            RecipeAIEngine.saveUriToPrivateStorage(context, imageUri)
                                        } else {
                                            null
                                        }
                                    }

                                    val res = structuredResult ?: RecipeAIEngine.enhanceRecipeOffline(recognizedText.ifBlank { "Nuova Ricetta" })
                                    val finalRecipe = Recipe(
                                        id = UUID.randomUUID().toString(),
                                        title = res.title.ifBlank { "Nuova Ricetta" },
                                        category = res.category,
                                        station = res.station,
                                        prepTimeMinutes = res.prepTimeMinutes,
                                        servings = res.servings,
                                        description = res.description,
                                        miseEnPlace = res.miseEnPlace,
                                        ingredients = res.ingredients,
                                        steps = res.steps,
                                        allergens = res.allergens,
                                        imageUrl = savedInternalUri,
                                        notes = res.notes,
                                        createdAt = System.currentTimeMillis()
                                    )
                                    onRecipeConfirmed(finalRecipe)
                                }
                            },
                            enabled = !isLoadingImage && !isRunningOcr && !isTranslating,
                            colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.6f)
                                .height(40.dp)
                                .testTag("confirm_ocr_recipe_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Salva & Usa Ricetta", tint = Color.Black, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}
