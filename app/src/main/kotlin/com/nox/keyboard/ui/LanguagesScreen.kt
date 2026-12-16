package com.nox.keyboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagesScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Languages & Layouts", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Swipe left or right on the Spacebar to switch between enabled layouts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LayoutToggleCard(
                title = "English (QWERTY)",
                subtitle = "Standard English keyboard with number/symbol hints",
                checked = settings.enableEnglish,
                onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.ENABLE_ENGLISH, it) } }
            )
            LayoutToggleCard(
                title = "বাংলা — অভ্র ফোনেটিক (Avro)",
                subtitle = "Type in English letters to get Bangla (e.g. ami → আমি, bangla → বাংলা)",
                checked = settings.enableAvro,
                onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.ENABLE_AVRO, it) } }
            )
            LayoutToggleCard(
                title = "বাংলা — প্রভাত (Probhat)",
                subtitle = "Fixed Bengali keyboard layout with direct hasanta (্) key",
                checked = settings.enableProbhat,
                onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.ENABLE_PROBHAT, it) } }
            )
            LayoutToggleCard(
                title = "বাংলা — জাতীয় (Jatiyo)",
                subtitle = "National Bengali layout with smart pre-kar (ি, ে, ৈ) reordering",
                checked = settings.enableJatiyo,
                onCheckedChange = { scope.launch { prefsRepo.updateBoolean(NoxPreferencesRepository.Keys.ENABLE_JATIYO, it) } }
            )

            Spacer(Modifier.height(6.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Avro Phonetic Quick Guide", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("• ami → আমি   • amar → আমার   • bangla → বাংলা", style = MaterialTheme.typography.bodySmall)
                    Text("• kkh / kSh → ক্ষ   • gy → জ্ঞ   • ng → ং   • Ng → ঙ", style = MaterialTheme.typography.bodySmall)
                    Text("• shikkha → শিক্ষা   • dhonnobad → ধন্যবাদ", style = MaterialTheme.typography.bodySmall)
                    Text("• ^ → ঁ (চন্দ্রবিন্দু)   • : → ঃ   • . → ।   • .. → .", style = MaterialTheme.typography.bodySmall)
                    Text("• ,, → ্ (explicit hasanta)   • ` → break conjunct", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun LayoutToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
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
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
