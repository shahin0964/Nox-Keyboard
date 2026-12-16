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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderAll
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.engine.BengaliLayouts
import com.nox.keyboard.ime.NoxCanvasKeyboardView
import kotlinx.coroutines.launch

@Composable
fun ThemeStudioScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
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

    data class PresetChoice(val id: String, val label: String, val swatch: Color, val cardGrad: List<Color>)
    val presetChoices = listOf(
        PresetChoice("system", "System Auto", Color(0xFF6366F1), NoxPalette.Lavender),
        PresetChoice("material_you", "Material You", Color(0xFF0D9488), NoxPalette.Mint),
        PresetChoice("light", "Classic Light", Color(0xFFCBD5E1), NoxPalette.Sky),
        PresetChoice("dark", "Ridmik Dark", Color(0xFF1B1E23), NoxPalette.Peach),
        PresetChoice("amoled", "AMOLED Black", Color(0xFF000000), NoxPalette.Lavender),
        PresetChoice("nox_teal", "Nox Teal", Color(0xFF14B8A6), NoxPalette.Mint),
        PresetChoice("ocean", "Ocean Blue", Color(0xFF1D4ED8), NoxPalette.Sky),
        PresetChoice("custom", "Custom", Color(settings.customAccentColor), NoxPalette.Rose)
    )

    NoxSubScreenScaffold(
        title = "Theme Studio",
        subtitle = "Beautiful themes for every mood",
        headerIcon = Icons.Rounded.Palette,
        onBack = onBack,
        activeTab = AppScreen.THEMES,
        onSelectTab = onNavigate
    ) {
        NoxSectionTitle("Live Keyboard Preview", Icons.Rounded.Visibility)

        // Glowing Indigo Frame around Live Mini Canvas Keyboard
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x444F46E5), spotColor = Color(0x444F46E5))
                .clip(RoundedCornerShape(22.dp))
                .background(NoxPalette.HeaderGradient)
                .padding(8.dp)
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
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp)),
                factory = { ctx -> NoxCanvasKeyboardView(ctx) },
                update = { view ->
                    view.updateState(
                        newRows = previewRows,
                        newPalette = resolvedPalette,
                        newSettings = settings.copy(heightScalePercent = 76),
                        isCapsLocked = false,
                        backgroundBitmap = previewBitmap
                    )
                }
            )
        }

        // Key Borders Pill Toggle
        NoxPillToggleCard(
            title = "Key Borders",
            subtitle = "Elevated pill/rounded keycap borders",
            checked = settings.keyBorders,
            gradientColors = NoxPalette.Lavender,
            badgeColor = Color(0xFFDAB6FC),
            iconTint = Color(0xFF7E22CE),
            icon = Icons.Rounded.BorderAll,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.KEY_BORDERS, it) } }
        )

        NoxSectionTitle("Theme Presets", Icons.Rounded.AutoAwesome, Color(0xFF7C3AED))

        presetChoices.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { item ->
                    val selected = settings.themeId == item.id
                    val pillShape = RoundedCornerShape(24.dp)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .shadow(3.dp, pillShape, ambientColor = Color(0x18000000), spotColor = Color(0x18000000))
                            .clip(pillShape)
                            .background(Brush.linearGradient(item.cardGrad))
                            .then(
                                if (selected) Modifier.border(2.dp, NoxPalette.AccentPurple, pillShape)
                                else Modifier
                            )
                            .clickable { scope.launch { prefsRepo.updateString(NoxPreferencesRepository.Keys.THEME_ID, item.id) } }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(item.swatch)
                                .border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = item.label,
                            color = NoxPalette.TextDark,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        NoxSectionTitle("Custom Color & Photo", Icons.Rounded.Image, Color(0xFF2563EB))

        NoxPastelCard(gradientColors = NoxPalette.Sky) {
            Text("Accent Color", color = NoxPalette.TextDark, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            val accents = listOf(0xFF0D9488, 0xFF6D28D9, 0xFF2563EB, 0xFFE11D48, 0xFFEA580C, 0xFF16A34A)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                accents.forEach { hex ->
                    val c = hex.toInt()
                    val active = settings.themeId == "custom" && settings.customAccentColor == c
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(if (active) 3.dp else 2.dp, Color.White, CircleShape)
                            .clickable {
                                scope.launch {
                                    prefsRepo.updateInt(NoxPreferencesRepository.Keys.CUSTOM_ACCENT_COLOR, c)
                                    prefsRepo.updateString(NoxPreferencesRepository.Keys.THEME_ID, "custom")
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (active) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                NoxGradientPillButton(
                    text = "Choose Photo Background",
                    onClick = { photoPicker.launch(arrayOf("image/*")) },
                    modifier = Modifier.weight(1f)
                )
                if (settings.customPhotoUri.isNotBlank()) {
                    NoxPillChip(
                        label = "Clear",
                        selected = false,
                        onClick = { scope.launch { prefsRepo.updateString(NoxPreferencesRepository.Keys.CUSTOM_PHOTO_URI, "") } }
                    )
                }
            }

            if (settings.customPhotoUri.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text("Photo Brightness: ${settings.customPhotoAlpha}%", color = NoxPalette.TextDark, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Slider(
                    value = settings.customPhotoAlpha.toFloat(),
                    onValueChange = { v ->
                        scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.CUSTOM_PHOTO_ALPHA, v.toInt()) }
                    },
                    valueRange = 15f..100f,
                    colors = SliderDefaults.colors(thumbColor = NoxPalette.AccentPurple, activeTrackColor = NoxPalette.AccentPurple)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}
