package com.nox.keyboard.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.engine.BengaliLayouts
import com.nox.keyboard.ime.NoxCanvasKeyboardView
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeStudioScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val resolvedPalette = remember(settings) { NoxThemeCatalog.resolve(context, settings) }

    val previewBitmap: Bitmap? = remember(settings.customPhotoUri, settings.themeId) {
        if (settings.themeId != "custom" || settings.customPhotoUri.isBlank()) null
        else runCatching {
            context.contentResolver.openInputStream(Uri.parse(settings.customPhotoUri))?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 4 })
            }
        }.getOrNull()
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            scope.launch {
                prefsRepo.updateString(NoxPreferencesRepository.Keys.CUSTOM_PHOTO_URI, uri.toString())
                prefsRepo.updateString(NoxPreferencesRepository.Keys.THEME_ID, "custom")
            }
        }
    }

    val presetChoices = listOf(
        Triple("system", "System Auto", 0xFF64748B.toInt()),
        Triple("material_you", "Material You", 0xFF0D9488.toInt()),
        Triple("light", "Classic Light", 0xFFEAECEF.toInt()),
        Triple("dark", "Ridmik Dark", 0xFF1B1E23.toInt()),
        Triple("amoled", "AMOLED Black", 0xFF000000.toInt()),
        Triple("nox_teal", "Nox Teal", 0xFF0F1F24.toInt()),
        Triple("ocean", "Ocean Blue", 0xFF1D4ED8.toInt()),
        Triple("custom", "Custom", settings.customAccentColor)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Theme Studio", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Mini Keyboard Preview
            Text("Live Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                val previewRows = remember(settings.activeLayout, settings.numberRow) {
                    BengaliLayouts.buildRows(
                        layoutId = settings.activeLayout,
                        shifted = false,
                        symbolPage = 0,
                        showNumberRow = settings.numberRow,
                        actionLabel = "↵"
                    )
                }
                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx -> NoxCanvasKeyboardView(ctx) },
                    update = { view ->
                        view.updateState(
                            newRows = previewRows,
                            newPalette = resolvedPalette,
                            newSettings = settings.copy(heightScalePercent = 82),
                            isCapsLocked = false,
                            backgroundBitmap = previewBitmap
                        )
                    }
                )
            }

            // Key Borders toggle
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Key Borders", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("Show elevated keycap borders (Ridmik / Gboard style)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.keyBorders,
                        onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.KEY_BORDERS, it) } }
                    )
                }
            }

            // Preset Theme Grid
            Text("Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            presetChoices.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { (id, label, swatch) ->
                        val selected = settings.themeId == id
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { scope.launch { prefsRepo.updateString(NoxPreferencesRepository.Keys.THEME_ID, id) } }
                                .then(
                                    if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                    else Modifier
                                ),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(swatch)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            // Custom Color & Background Photo
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Custom Theme & Photo Background", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    val accents = listOf(0xFF0D9488, 0xFF2563EB, 0xFF7C3AED, 0xFFE11D48, 0xFFD97706, 0xFF16A34A)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        accents.forEach { hex ->
                            val c = hex.toInt()
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(c))
                                    .clickable {
                                        scope.launch {
                                            prefsRepo.updateInt(NoxPreferencesRepository.Keys.CUSTOM_ACCENT_COLOR, c)
                                            prefsRepo.updateString(NoxPreferencesRepository.Keys.THEME_ID, "custom")
                                        }
                                    }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(
                            onClick = { photoPicker.launch(arrayOf("image/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Choose Photo")
                        }
                        if (settings.customPhotoUri.isNotBlank()) {
                            OutlinedButton(
                                onClick = { scope.launch { prefsRepo.updateString(NoxPreferencesRepository.Keys.CUSTOM_PHOTO_URI, "") } }
                            ) {
                                Text("Clear")
                            }
                        }
                    }

                    if (settings.customPhotoUri.isNotBlank()) {
                        Text("Photo Brightness: ${settings.customPhotoAlpha}%", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = settings.customPhotoAlpha.toFloat(),
                            onValueChange = { v ->
                                scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.CUSTOM_PHOTO_ALPHA, v.toInt()) }
                            },
                            valueRange = 15f..100f
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
