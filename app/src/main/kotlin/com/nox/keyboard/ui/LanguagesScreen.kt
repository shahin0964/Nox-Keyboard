package com.nox.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import kotlinx.coroutines.launch

@Composable
fun LanguagesScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val scope = rememberCoroutineScope()

    NoxSubScreenScaffold(
        title = "Languages & Layouts",
        subtitle = "Swipe Spacebar to switch instantly",
        headerIcon = Icons.Rounded.Translate,
        onBack = onBack,
        activeTab = AppScreen.LANGUAGES,
        onSelectTab = onNavigate
    ) {
        NoxPillToggleCard(
            title = "English (QWERTY)",
            subtitle = "Standard English with corner hints",
            checked = settings.enableEnglish,
            gradientColors = NoxPalette.Sky,
            badgeColor = Color(0xFFB3DBFF),
            iconTint = Color(0xFF1D4ED8),
            badgeText = "EN",
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.ENABLE_ENGLISH, it) } }
        )

        NoxPillToggleCard(
            title = "বাংলা — অভ্র ফোনেটিক (Avro)",
            subtitle = "ami → আমি, bangla → বাংলা, shikkha → শিক্ষা",
            checked = settings.enableAvro,
            gradientColors = NoxPalette.Mint,
            badgeColor = Color(0xFFA7ECCB),
            iconTint = Color(0xFF15803D),
            badgeText = "অ",
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.ENABLE_AVRO, it) } }
        )

        NoxPillToggleCard(
            title = "বাংলা — প্রভাত (Probhat)",
            subtitle = "Fixed Bengali layout with direct হসন্ত (্)",
            checked = settings.enableProbhat,
            gradientColors = NoxPalette.Lavender,
            badgeColor = Color(0xFFDAB6FC),
            iconTint = Color(0xFF7E22CE),
            badgeText = "প্র",
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.ENABLE_PROBHAT, it) } }
        )

        NoxPillToggleCard(
            title = "বাংলা — জাতীয় (Jatiyo)",
            subtitle = "National layout with smart pre-kar (ি, ে, ৈ)",
            checked = settings.enableJatiyo,
            gradientColors = NoxPalette.Peach,
            badgeColor = Color(0xFFFFD0B0),
            iconTint = Color(0xFFEA580C),
            badgeText = "জা",
            onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.ENABLE_JATIYO, it) } }
        )

        Spacer(Modifier.height(4.dp))
        NoxSectionTitle("Avro Phonetic Quick Guide", Icons.Rounded.AutoStories, Color(0xFF6D28D9))

        // Glowing Indigo-Purple Guide Card matching Home Pro banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x446D28D9), spotColor = Color(0x446D28D9))
                .clip(RoundedCornerShape(22.dp))
                .background(NoxPalette.ProBannerGradient)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Common Shortcuts", color = Color(0xFF67E8F9), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("• ami → আমি   • amar → আমার   • bangla → বাংলা", color = Color.White, fontSize = 12.5.sp)
                Text("• kkh / kSh → ক্ষ   • gy → জ্ঞ   • ng → ং   • Ng → ঙ", color = Color.White, fontSize = 12.5.sp)
                Text("• shikkha → শিক্ষা   • dhonnobad → ধন্যবাদ", color = Color.White, fontSize = 12.5.sp)
                Text("• ^ → ঁ (চন্দ্রবিন্দু)   • : → ঃ   • . → ।   • .. → .", color = Color(0xFFE0E7FF), fontSize = 12.5.sp)
                Text("• ,, → ্ (explicit hasanta)   • ` → break conjunct", color = Color(0xFFE0E7FF), fontSize = 12.5.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
