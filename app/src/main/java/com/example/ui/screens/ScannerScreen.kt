package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.Recipe
import com.example.ui.components.PhotoCropOcrStudioDialog
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.RicetteAmbientHeaderBrush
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
import java.io.File

@Composable
fun ScannerScreen(
    onImportRecipe: (Recipe) -> Unit,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasCameraPermission = granted
        }
    )

    var isFlashOn by remember { mutableStateOf(false) }
    var scanSuccessMessage by remember { mutableStateOf<String?>(null) }
    var isCapturingPhoto by remember { mutableStateOf(false) }
    var studioImageUri by remember { mutableStateOf<Uri?>(null) }
    var isTextOnlyStudioOpen by remember { mutableStateOf(false) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                studioImageUri = uri
            }
        }
    )

    val infiniteTransition = rememberInfiniteTransition(label = "scanner_laser")
    val laserOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_offset"
    )

    val scrollState = rememberScrollState()

    fun takeCameraPhoto() {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            return
        }
        val photoFile = File(context.cacheDir, "scan_recipe_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        isCapturingPhoto = true

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    isCapturingPhoto = false
                    studioImageUri = Uri.fromFile(photoFile)
                }

                override fun onError(exception: ImageCaptureException) {
                    isCapturingPhoto = false
                    Toast.makeText(context, "Errore scatto fotocamera: ${exception.message}", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    var activeScannerSection by remember { mutableStateOf("📷 Scatta Foto Ricetta") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RicetteDarkBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(RicetteAmbientHeaderBrush)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 80.dp)
        ) {
            // Minimal Top Header with Dynamic Section Title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(RicetteCardBg)
                            .border(1.dp, RicetteCardBorder, RoundedCornerShape(11.dp))
                            .clickable(onClick = onBackClick)
                            .testTag("scanner_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Indietro",
                            tint = RicetteTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Scanner OCR",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeScannerSection,
                            color = RicetteGreenPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isFlashOn) RicetteGreenPrimary else RicetteCardBg)
                        .border(1.dp, if (isFlashOn) RicetteGreenPrimary else RicetteCardBorder, RoundedCornerShape(11.dp))
                        .clickable {
                            isFlashOn = !isFlashOn
                            activeScannerSection = if (isFlashOn) "⚡ Flash Attivo" else "⚡ Flash Spento"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FlashOn,
                        contentDescription = "Flash",
                        tint = if (isFlashOn) Color.Black else RicetteTextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Sleek Camera Viewfinder Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .aspectRatio(1.35f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black)
                    .border(1.5.dp, RicetteCardBorder, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (hasCameraPermission) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                try {
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.setSurfaceProvider(previewView.surfaceProvider)
                                    }
                                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                                    cameraProvider.unbindAll()
                                    val camera = cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageCapture)
                                    if (camera.cameraInfo.hasFlashUnit()) {
                                        camera.cameraControl.enableTorch(isFlashOn)
                                    }
                                } catch (_: Exception) {
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Subtle Inner Frame Border
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                )

                // Laser Scan Line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .align(Alignment.TopCenter)
                        .padding(top = (laserOffset * 165).dp, start = 18.dp, end = 18.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    RicetteGreenPrimary,
                                    Color.Transparent
                                )
                            )
                        )
                )

                if (!hasCameraPermission) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(RicetteGreenPrimary)
                            .clickable {
                                activeScannerSection = "📷 Abilita Fotocamera"
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Abilita Fotocamera",
                            tint = Color.Black,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Minimal Symbol / AI Action Dock (📷 | 🖼️ | ✨ AI)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        activeScannerSection = "📷 Scatta Foto Ricetta"
                        takeCameraPhoto()
                    },
                    enabled = !isCapturingPhoto,
                    colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("take_photo_scan_button")
                ) {
                    if (isCapturingPhoto) {
                        CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(imageVector = Icons.Default.CameraAlt, contentDescription = "Scatta Foto", tint = Color.Black, modifier = Modifier.size(20.dp))
                    }
                }

                Button(
                    onClick = {
                        activeScannerSection = "🖼️ Importa Foto da Galleria"
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RicetteCardBg),
                    border = androidx.compose.foundation.BorderStroke(1.dp, RicetteCardBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("choose_photo_import_button")
                ) {
                    Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = "Galleria", tint = RicetteGreenPrimary, modifier = Modifier.size(20.dp))
                }

                Button(
                    onClick = {
                        activeScannerSection = "✨ Studio Testo & Traduttore AI"
                        isTextOnlyStudioOpen = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RicetteGreenTint),
                    border = androidx.compose.foundation.BorderStroke(1.dp, RicetteGreenPrimary.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("open_text_studio_button")
                ) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "Testo AI", tint = RicetteGreenPrimary, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "AI", color = RicetteGreenPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            if (scanSuccessMessage != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(RicetteGreenTint)
                        .border(1.dp, RicetteGreenDark, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = RicetteGreenPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = scanSuccessMessage!!,
                            color = RicetteGreenPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Photo Crop, Smart OCR Clean & Translation Studio Dialog
    if (studioImageUri != null || isTextOnlyStudioOpen) {
        PhotoCropOcrStudioDialog(
            imageUri = studioImageUri,
            onDismiss = {
                studioImageUri = null
                isTextOnlyStudioOpen = false
            },
            onRecipeConfirmed = { recipe ->
                onImportRecipe(recipe)
                studioImageUri = null
                isTextOnlyStudioOpen = false
                scanSuccessMessage = "Ricetta '${recipe.title}' salvata in archivio!"
                Toast.makeText(context, "Ricetta '${recipe.title}' importata!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}
