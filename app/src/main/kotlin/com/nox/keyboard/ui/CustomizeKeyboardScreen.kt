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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BorderAll
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.NoxThemeCatalog
import com.nox.keyboard.data.SpaceSwipeMode
import com.nox.keyboard.engine.BengaliLayouts
import com.nox.keyboard.ime.NoxCanvasKeyboardView
import kotlinx.coroutines.launch

@Composable
fun CustomizeKeyboardScreen(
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

    NoxSubScreenScaffold(
        title = "Customize Keyboard",
        subtitle = "Personalize size, keys, colors & photo",
        headerIcon = Icons.Rounded.AutoFixHigh,
        onBack = onBack,
        activeTab = AppScreen.CUSTOMIZE,
        onSelectTab = onNavigate
    ) {
        // Live Keyboard Preview
        NoxSectionTitle("Live Keyboard Preview", Icons.Rounded.Visibility)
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
                        newSettings = settings.copy(heightScalePercent = (settings.heightScalePercent * 0.78f).toInt()),
                        isCapsLocked = false,
                        backgroundBitmap = previewBitmap
                    )
                }
            )
        }

        // Keyboard Height Slider
        NoxPastelCard(gradientColors = NoxPalette.Lavender) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Keyboard Height", color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(NoxPalette.AccentPurple.copy(alpha = 0.18f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("${settings.heightScalePercent}%", color = NoxPalette.AccentPurple, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Slider(
                value = settings.heightScalePercent.toFloat(),
                onValueChange = { v ->
                    scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.HEIGHT_SCALE, v.toInt()) }
                },
                valueRange = 85f..130f,
                steps = 8,
                colors = SliderDefaults.colors(thumbColor = NoxPalette.AccentPurple, activeTrackColor = NoxPalette.AccentPurple)
            )
        }

        // Key Style Toggles
        NoxPillToggleCard(
            title = "Key Borders",
            subtitle = "Show elevated rounded keycap borders",
            checked = settings.keyBorders,
            gradientColors = NoxPalette.Sky,
            badgeColor = Color(0xFFB3DBFF),
            iconTint = Color(0xFF1D4ED8),
            icon = Icons.Rounded.BorderAll,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.KEY_BORDERS, it) } }
        )

        NoxPillToggleCard(
            title = "Number Row",
            subtitle = "Always show 1–0 / ১–০ row above letters",
            checked = settings.numberRow,
            gradientColors = NoxPalette.Mint,
            badgeColor = Color(0xFFA7ECCB),
            iconTint = Color(0xFF15803D),
            icon = Icons.Rounded.Dialpad,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.NUMBER_ROW, it) } }
        )

        NoxPillToggleCard(
            title = "Corner Hint Labels",
            subtitle = "Show secondary digits & symbols in key corners",
            checked = settings.showHintLabels,
            gradientColors = NoxPalette.Peach,
            badgeColor = Color(0xFFFFD0B0),
            iconTint = Color(0xFFEA580C),
            icon = Icons.Rounded.Label,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.SHOW_HINTS, it) } }
        )

        NoxPillToggleCard(
            title = "Key Popup Preview",
            subtitle = "Show enlarged character bubble on tap",
            checked = settings.keyPopup,
            gradientColors = NoxPalette.Rose,
            badgeColor = Color(0xFFF9A8D4),
            iconTint = Color(0xFFBE185D),
            icon = Icons.Rounded.TouchApp,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.KEY_POPUP, it) } }
        )

        // Spacebar Swipe Action
        NoxPastelCard(gradientColors = NoxPalette.Sky) {
            NoxSectionTitle("Spacebar Swipe Action", Icons.Rounded.SpaceBar, Color(0xFF1D4ED8))
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NoxPillChip(
                    label = "Switch Language",
                    selected = settings.spaceSwipeMode == SpaceSwipeMode.SWITCH_LANGUAGE,
                    onClick = { scope.launch { prefsRepo.updateString(NoxPreferencesRepository.Keys.SPACE_SWIPE_MODE, SpaceSwipeMode.SWITCH_LANGUAGE.id) } },
                    modifier = Modifier.weight(1f)
                )
                NoxPillChip(
                    label = "Move Cursor",
                    selected = settings.spaceSwipeMode == SpaceSwipeMode.MOVE_CURSOR,
                    onClick = { scope.launch { prefsRepo.updateString(NoxPreferencesRepository.Keys.SPACE_SWIPE_MODE, SpaceSwipeMode.MOVE_CURSOR.id) } },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Custom Accent & Gallery Photo
        NoxSectionTitle("Custom Color & Photo", Icons.Rounded.Image, Color(0xFF6D28D9))
        NoxPastelCard(gradientColors = NoxPalette.Lavender) {
            val accents = listOf(0xFF0EA5E9, 0xFF6D28D9, 0xFF14B8A6, 0xFFE11D48, 0xFFEA580C, 0xFF16A34A)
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
                        if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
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
                Spacer(Modifier.height(8.dp))
                Text("Photo Brightness: ${settings.customPhotoAlpha}%", color = NoxPalette.TextDark, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Slider(
                    value = settings.customPhotoAlpha.toFloat(),
                    onValueChange = { v -> scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.CUSTOM_PHOTO_ALPHA, v.toInt()) } },
                    valueRange = 15f..100f,
                    colors = SliderDefaults.colors(thumbColor = NoxPalette.AccentPurple, activeTrackColor = NoxPalette.AccentPurple)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}
