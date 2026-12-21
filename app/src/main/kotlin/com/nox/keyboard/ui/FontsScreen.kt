package com.nox.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import com.nox.keyboard.engine.StylishFontEngine
import kotlinx.coroutines.launch

@Composable
fun FontsScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val scope = rememberCoroutineScope()

    data class KeycapFontOption(
        val id: String,
        val title: String,
        val sample: String,
        val family: FontFamily,
        val gradient: List<Color>,
        val badgeColor: Color,
        val badgeTint: Color,
        val weight: FontWeight = FontWeight.Normal,
        val style: FontStyle = FontStyle.Normal
    )

    val keycapOptions = listOf(
        KeycapFontOption("default", "Classic Sans", "Aa Bb Cc • ক খ গ ঘ ঙ", FontFamily.SansSerif, NoxPalette.Mint, Color(0xFFA7ECCB), Color(0xFF15803D)),
        KeycapFontOption("bold", "Bold Clean", "Aa Bb Cc • ক খ গ ঘ ঙ", FontFamily.SansSerif, NoxPalette.Lavender, Color(0xFFDAB6FC), Color(0xFF7E22CE), FontWeight.Bold),
        KeycapFontOption("serif", "Elegant Serif", "Aa Bb Cc • ক খ গ ঘ ঙ", FontFamily.Serif, NoxPalette.Sky, Color(0xFFB3DBFF), Color(0xFF1D4ED8)),
        KeycapFontOption("monospace", "Tech Mono", "Aa Bb Cc • ক খ গ ঘ ঙ", FontFamily.Monospace, NoxPalette.Peach, Color(0xFFFFD0B0), Color(0xFFEA580C)),
        KeycapFontOption("italic", "Stylish Italic", "Aa Bb Cc • ক খ গ ঘ ঙ", FontFamily.Serif, NoxPalette.Rose, Color(0xFFF9A8D4), Color(0xFFBE185D), FontWeight.Normal, FontStyle.Italic)
    )

    val pastelCycle = listOf(
        Triple(NoxPalette.Lavender, Color(0xFFDAB6FC), Color(0xFF7E22CE)),
        Triple(NoxPalette.Sky, Color(0xFFB3DBFF), Color(0xFF1D4ED8)),
        Triple(NoxPalette.Mint, Color(0xFFA7ECCB), Color(0xFF15803D)),
        Triple(NoxPalette.Peach, Color(0xFFFFD0B0), Color(0xFFEA580C)),
        Triple(NoxPalette.Rose, Color(0xFFF9A8D4), Color(0xFFBE185D))
    )

    NoxSubScreenScaffold(
        title = "Stylish Fonts",
        subtitle = "37 Unicode fonts + keycap styles (synced with ⊞ menu)",
        headerIcon = Icons.Rounded.FontDownload,
        onBack = onBack,
        activeTab = AppScreen.FONTS,
        onSelectTab = onNavigate
    ) {
        NoxSectionTitle("Stylish Typing Fonts (Works in All Apps)", Icons.Rounded.AutoAwesome, Color(0xFF6D28D9))

        StylishFontEngine.fonts.forEachIndexed { idx, fontSpec ->
            val selected = settings.typingFontId == fontSpec.id
            val (grad, badgeBg, badgeTint) = pastelCycle[idx % pastelCycle.size]
            NoxPastelCard(
                gradientColors = grad,
                selected = selected,
                onClick = {
                    scope.launch { prefsRepo.updateString(NoxPreferencesRepository.Keys.TYPING_FONT_ID, fontSpec.id) }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = StylishFontEngine.transform("Aa", fontSpec.id),
                            color = badgeTint,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(fontSpec.name, color = NoxPalette.TextDark, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        Text(fontSpec.preview, color = NoxPalette.TextMuted, fontSize = 14.sp)
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = NoxPalette.AccentPurple,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        NoxSectionTitle("Keyboard Keycap Font", Icons.Rounded.Keyboard, Color(0xFF1D4ED8))

        keycapOptions.forEach { opt ->
            val selected = settings.fontStyle == opt.id
            NoxPastelCard(
                gradientColors = opt.gradient,
                selected = selected,
                onClick = {
                    scope.launch { prefsRepo.updateString(NoxPreferencesRepository.Keys.FONT_STYLE, opt.id) }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(opt.badgeColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Aa",
                            color = opt.badgeTint,
                            fontSize = 17.sp,
                            fontFamily = opt.family,
                            fontWeight = FontWeight.Bold,
                            fontStyle = opt.style
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(opt.title, color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = opt.sample,
                            color = NoxPalette.TextMuted,
                            fontSize = 13.5.sp,
                            fontFamily = opt.family,
                            fontWeight = opt.weight,
                            fontStyle = opt.style
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = NoxPalette.AccentPurple,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
