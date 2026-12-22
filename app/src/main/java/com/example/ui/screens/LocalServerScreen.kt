package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.KitchenSettings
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LocalServerScreen(
    isServerRunning: Boolean,
    serverIp: String,
    port: Int,
    onToggleServer: (Boolean) -> Unit,
    settings: KitchenSettings,
    onUpdateSettings: (KitchenSettings) -> Unit,
    onSyncRemoteServer: (String, (Int, () -> Unit) -> Unit, (String) -> Unit) -> Unit,
    onScanSubnet: ((List<String>) -> Unit) -> Unit,
    isScanningSubnet: Boolean,
    onOpenTxtDialog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val defaultGithubUrl = "https://modusdigitalis.github.io/cibusedulia/"
    var githubUrlInput by remember(settings.remoteServerIp) {
        val saved = settings.remoteServerIp.trim()
        mutableStateOf(
            if (saved.startsWith("http://") || saved.startsWith("https://")) saved
            else defaultGithubUrl
        )
    }

    val initialGhMatch = remember(githubUrlInput) {
        Regex("^https?://([^.]+)\\.github\\.io/([^/]*)", RegexOption.IGNORE_CASE).find(githubUrlInput)
    }
    var githubAccountInput by remember(settings.remoteServerIp) {
        mutableStateOf(initialGhMatch?.groupValues?.getOrNull(1) ?: "ModusDigitalis")
    }
    var githubRepoInput by remember(settings.remoteServerIp) {
        mutableStateOf(initialGhMatch?.groupValues?.getOrNull(2)?.ifBlank { "cibusedulia" } ?: "cibusedulia")
    }

    val effectiveGithubUrl = githubUrlInput.trim().ifBlank { defaultGithubUrl }

    val exportIndexHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val htmlBytes = context.assets.open("index.html").use { it.readBytes() }
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(htmlBytes)
                }
                Toast.makeText(
                    context,
                    "Progetto Web (index.html) salvato con successo!",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "Errore esportazione index.html: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onToggleServer(true)
    }

    val localServerUrl = "http://$serverIp:$port"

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
                text = "Server Android, iOS & GitHub",
                fontFamily = PlusJakartaSans,
                color = RicetteTextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Server Android permanente (attivo anche a schermo spento o app chiusa) e Web App GitHub Pages per iOS",
                color = RicetteTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(16.dp))

            // SEZIONE 1: SERVER ANDROID LOCALE PERMANENTE (BACKGROUND + SCHERMO SPENTO)
            Text(
                text = "SERVER ANDROID IN BACKGROUND (WIFI / SCHERMO SPENTO)",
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
                    .clip(RoundedCornerShape(20.dp))
                    .background(RicetteCardBg)
                    .border(
                        width = 1.5.dp,
                        color = if (isServerRunning) RicetteGreenPrimary else RicetteCardBorder,
                        shape = RoundedCornerShape(20.dp)
                    )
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (isServerRunning) RicetteGreenTint else RicetteSurfaceHighlight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wifi,
                                contentDescription = null,
                                tint = if (isServerRunning) RicetteGreenPrimary else RicetteTextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (isServerRunning) "Server Android Attivo (24/7)" else "Server Android Spento",
                                fontFamily = PlusJakartaSans,
                                color = RicetteTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isServerRunning) {
                                    "WakeLock CPU + Wi-Fi Lock attivi anche a schermo spento o app chiusa"
                                } else {
                                    "Attiva l'interruttore per mantenere il server acceso in background"
                                },
                                color = if (isServerRunning) RicetteGreenPrimary else RicetteTextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Switch(
                        checked = isServerRunning,
                        onCheckedChange = { shouldStart ->
                            if (shouldStart && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleServer(shouldStart)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = RicetteOnPrimary,
                            checkedTrackColor = RicetteGreenPrimary,
                            uncheckedThumbColor = RicetteTextMuted,
                            uncheckedTrackColor = RicetteSurfaceHighlight
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(RicetteSurfaceHighlight)
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = "https://api.qrserver.com/v1/create-qr-code/?size=200x200&margin=4&data=${Uri.encode(localServerUrl)}",
                            contentDescription = "QR Server Locale Android",
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Indirizzo Rete Locale Wi-Fi (iPhone / iPad / ESP32):",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextSecondary,
                            fontSize = 11.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = localServerUrl,
                            fontFamily = JetBrainsMono,
                            color = RicetteGreenPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RicetteGreenTint)
                                    .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Server Locale URL", localServerUrl))
                                        Toast.makeText(context, "IP Server copiato: $localServerUrl", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    tint = RicetteGreenPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Copia IP",
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteGreenPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RicetteCardBg)
                                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(localServerUrl)))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "Impossibile aprire il browser", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInBrowser,
                                    contentDescription = null,
                                    tint = RicetteTextPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Apri Locale",
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteTextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        try {
                            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                            val pkg = context.packageName
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && pm?.isIgnoringBatteryOptimizations(pkg) == false) {
                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                Toast.makeText(
                                    context,
                                    "Seleziona 'Cibus Edulia' e imposta 'Senza restrizioni' per il server in background",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Ottimizzazione batteria già disattivata: il server rimane acceso anche a schermo spento!",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        } catch (_: Exception) {
                            try {
                                val fallbackIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(fallbackIntent)
                            } catch (_: Exception) {}
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RicetteSurfaceHighlight),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "⚡ Disattiva Risparmio Batteria (Non spegnere a schermo spento)",
                        color = RicetteGreenPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // SEZIONE 2: GITHUB PAGES PER BROWSER iOS / SAFARI
            Text(
                text = "ACCESSO BROWSER iOS (SAFARI / GITHUB PAGES)",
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
                    .clip(RoundedCornerShape(20.dp))
                    .background(RicetteCardBg)
                    .border(
                        width = 1.5.dp,
                        color = RicetteGreenPrimary,
                        shape = RoundedCornerShape(20.dp)
                    )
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(RicetteGreenTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInBrowser,
                                contentDescription = null,
                                tint = RicetteGreenPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "GitHub Pages Web App Attiva",
                                fontFamily = PlusJakartaSans,
                                color = RicetteTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Sempre online per iPhone, iPad e computer (senza server locale)",
                                color = RicetteGreenPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(RicetteSurfaceHighlight)
                        .border(1.dp, RicetteCardBorder, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = "https://api.qrserver.com/v1/create-qr-code/?size=220x220&margin=4&data=${Uri.encode(effectiveGithubUrl)}",
                            contentDescription = "QR Code GitHub Pages iOS",
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Inquadra su iPhone/Android e tocca «Aggiungi a schermata Home» per installare la PWA offline:",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextSecondary,
                            fontSize = 11.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = effectiveGithubUrl,
                            fontFamily = JetBrainsMono,
                            color = RicetteGreenPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RicetteGreenTint)
                                    .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("GitHub Pages iOS URL", effectiveGithubUrl))
                                        Toast.makeText(context, "Link GitHub Pages copiato!", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    tint = RicetteGreenPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Copia Link",
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteGreenPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RicetteCardBg)
                                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(effectiveGithubUrl)))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "Impossibile aprire il browser", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInBrowser,
                                    contentDescription = null,
                                    tint = RicetteTextPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Apri WebApp",
                                    fontFamily = PlusJakartaSans,
                                    color = RicetteTextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "👤 Cambia Account GitHub / Repository:",
                    color = RicetteGreenPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = githubAccountInput,
                        onValueChange = { acc ->
                            val cleanAcc = acc.trim().removePrefix("@")
                            githubAccountInput = cleanAcc
                            if (cleanAcc.isNotEmpty()) {
                                val cleanRepo = githubRepoInput.trim().trim('/')
                                val built = if (cleanRepo.isNotEmpty()) {
                                    "https://${cleanAcc.lowercase()}.github.io/$cleanRepo/"
                                } else {
                                    "https://${cleanAcc.lowercase()}.github.io/"
                                }
                                githubUrlInput = built
                                onUpdateSettings(settings.copy(remoteServerIp = built))
                            }
                        },
                        label = { Text("Account GitHub", fontSize = 11.sp) },
                        placeholder = { Text("es. ModusDigitalis", color = RicetteTextMuted, fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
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
                    OutlinedTextField(
                        value = githubRepoInput,
                        onValueChange = { repo ->
                            val cleanRepo = repo.trim().trim('/')
                            githubRepoInput = cleanRepo
                            val cleanAcc = githubAccountInput.trim().removePrefix("@")
                            if (cleanAcc.isNotEmpty()) {
                                val built = if (cleanRepo.isNotEmpty()) {
                                    "https://${cleanAcc.lowercase()}.github.io/$cleanRepo/"
                                } else {
                                    "https://${cleanAcc.lowercase()}.github.io/"
                                }
                                githubUrlInput = built
                                onUpdateSettings(settings.copy(remoteServerIp = built))
                            }
                        },
                        label = { Text("Repository", fontSize = 11.sp) },
                        placeholder = { Text("es. cibusedulia", color = RicetteTextMuted, fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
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
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "URL Completo GitHub Pages:",
                    color = RicetteTextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = githubUrlInput,
                    onValueChange = {
                        githubUrlInput = it
                        onUpdateSettings(settings.copy(remoteServerIp = it))
                    },
                    placeholder = { Text(defaultGithubUrl, color = RicetteTextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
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
            }

            Spacer(modifier = Modifier.height(18.dp))

            // SEZIONE 2: CONDIVISIONE INSTAGRAM / SITI WEB & BACKUP .TXT
            Text(
                text = "IMPORTAZIONE SOCIAL / WEB E BACKUP (.TXT)",
                fontFamily = PlusJakartaSans,
                color = RicetteTextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicetteCardBg)
                    .border(1.dp, RicetteCardBorder, RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenTxtDialog)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFF38BDF8).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Importa da Instagram / Web o Backup .TXT",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Estrai ricette da link Instagram/siti o esporta l'archivio per iOS",
                            color = RicetteTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Text(
                    text = "Apri →",
                    fontFamily = PlusJakartaSans,
                    color = Color(0xFF38BDF8),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicetteCardBg)
                    .border(1.dp, RicetteGreenPrimary.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .clickable { exportIndexHtmlLauncher.launch("index.html") }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(RicetteGreenTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = RicetteGreenPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Esporta Progetto Web (index.html)",
                            fontFamily = PlusJakartaSans,
                            color = RicetteTextPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Salva il file index.html completo pronto per essere pubblicato su GitHub Pages",
                            color = RicetteTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Text(
                    text = "Scarica →",
                    fontFamily = PlusJakartaSans,
                    color = RicetteGreenPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

