package com.nox.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.data.SpaceSwipeMode
import com.nox.keyboard.engine.NoxSoundEngine
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreferencesScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val scope = rememberCoroutineScope()

    NoxSubScreenScaffold(
        title = "Sound & Preferences",
        subtitle = "Personalize height, feel & feedback",
        headerIcon = Icons.Rounded.Tune,
        onBack = onBack,
        activeTab = AppScreen.PREFERENCES,
        onSelectTab = onNavigate
    ) {
        // Keyboard Height Pill Card
        NoxPastelCard(gradientColors = NoxPalette.Lavender) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Keyboard Height", color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                ValuePill("${settings.heightScalePercent}%")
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

        // Layout Toggles
        NoxPillToggleCard(
            title = "Number Row",
            subtitle = "Always show 1–0 / ১–০ row above letters",
            checked = settings.numberRow,
            gradientColors = NoxPalette.Sky,
            badgeColor = Color(0xFFB3DBFF),
            iconTint = Color(0xFF1D4ED8),
            icon = Icons.Rounded.Dialpad,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.NUMBER_ROW, it) } }
        )

        NoxPillToggleCard(
            title = "Corner Hint Labels",
            subtitle = "Show secondary digits & symbols on key corners",
            checked = settings.showHintLabels,
            gradientColors = NoxPalette.Mint,
            badgeColor = Color(0xFFA7ECCB),
            iconTint = Color(0xFF15803D),
            icon = Icons.Rounded.Label,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.SHOW_HINTS, it) } }
        )

        NoxPillToggleCard(
            title = "Key Popup Preview",
            subtitle = "Show floating key bubble on tap",
            checked = settings.keyPopup,
            gradientColors = NoxPalette.Rose,
            badgeColor = Color(0xFFF9A8D4),
            iconTint = Color(0xFFBE185D),
            icon = Icons.Rounded.TouchApp,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.KEY_POPUP, it) } }
        )

        NoxPillToggleCard(
            title = "Glide / Swipe Typing",
            subtitle = "Slide your finger across English keys with neon trail",
            checked = settings.glideTyping,
            gradientColors = NoxPalette.Lavender,
            badgeColor = Color(0xFFDAB6FC),
            iconTint = Color(0xFF7E22CE),
            icon = Icons.Rounded.TouchApp,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.GLIDE_TYPING, it) } }
        )

        // Spacebar Swipe Pill Card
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

        // Haptic Vibration
        NoxPillToggleCard(
            title = "Haptic Vibration",
            subtitle = "Feel tactile feedback on every tap",
            checked = settings.vibrationEnabled,
            gradientColors = NoxPalette.Peach,
            badgeColor = Color(0xFFFFD0B0),
            iconTint = Color(0xFFEA580C),
            icon = Icons.Rounded.Vibration,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.VIBRATION_ENABLED, it) } }
        )
        if (settings.vibrationEnabled) {
            NoxPastelCard(gradientColors = NoxPalette.Peach) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Vibration Strength", color = NoxPalette.TextDark, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    ValuePill("${settings.vibrationMs} ms")
                }
                Slider(
                    value = settings.vibrationMs.toFloat(),
                    onValueChange = { v ->
                        scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.VIBRATION_MS, v.toInt()) }
                    },
                    valueRange = 5f..45f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFEA580C), activeTrackColor = Color(0xFFEA580C))
                )
            }
        }

        // Keypress Sound
        NoxPillToggleCard(
            title = "Keypress Sound",
            subtitle = "Play crisp click sound while typing",
            checked = settings.soundEnabled,
            gradientColors = NoxPalette.Lavender,
            badgeColor = Color(0xFFDAB6FC),
            iconTint = Color(0xFF7E22CE),
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.SOUND_ENABLED, it) } }
        )
        if (settings.soundEnabled) {
            NoxPastelCard(gradientColors = NoxPalette.Lavender) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Sound Volume", color = NoxPalette.TextDark, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    ValuePill("${settings.soundVolumePercent}%")
                }
                Slider(
                    value = settings.soundVolumePercent.toFloat(),
                    onValueChange = { v ->
                        scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.SOUND_VOLUME, v.toInt()) }
                    },
                    valueRange = 10f..100f,
                    colors = SliderDefaults.colors(thumbColor = NoxPalette.AccentPurple, activeTrackColor = NoxPalette.AccentPurple)
                )
                Spacer(Modifier.height(8.dp))
                Text("Key Sound Pack (Tap to preview)", color = NoxPalette.TextDark, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoxSoundEngine.packs.forEach { pack ->
                        NoxPillChip(
                            label = pack.label,
                            selected = settings.soundPack == pack.id,
                            onClick = {
                                scope.launch { prefsRepo.updateString(NoxPreferencesRepository.Keys.SOUND_PACK, pack.id) }
                                if (pack.id != "system") {
                                    NoxSoundEngine.play(pack.id, settings.soundVolumePercent, isFunctional = false)
                                }
                            }
                        )
                    }
                }
            }
        }

        // Long-press Delay
        NoxPastelCard(gradientColors = NoxPalette.Mint) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Long-Press Delay", color = NoxPalette.TextDark, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                ValuePill("${settings.longPressDelayMs} ms")
            }
            Slider(
                value = settings.longPressDelayMs.toFloat(),
                onValueChange = { v ->
                    scope.launch { prefsRepo.updateInt(NoxPreferencesRepository.Keys.LONG_PRESS_DELAY, v.toInt()) }
                },
                valueRange = 180f..550f,
                colors = SliderDefaults.colors(thumbColor = Color(0xFF15803D), activeTrackColor = Color(0xFF15803D))
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun ValuePill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(NoxPalette.AccentPurple.copy(alpha = 0.18f))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(text, color = NoxPalette.AccentPurple, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}
