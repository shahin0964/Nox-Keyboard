package com.nox.keyboard.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nox.keyboard.data.NoxPreferencesRepository
import com.nox.keyboard.data.NoxSettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FontsScreen(
    settings: NoxSettings,
    prefsRepo: NoxPreferencesRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    data class FontOption(
        val id: String,
        val title: String,
        val sample: String,
        val family: FontFamily,
        val weight: FontWeight = FontWeight.Normal,
        val style: FontStyle = FontStyle.Normal
    )

    val options = listOf(
        FontOption("default", "Classic Sans", "Aa Bb Cc • ক খ গ ঘ ঙ", FontFamily.SansSerif),
        FontOption("bold", "Bold Clean", "Aa Bb Cc • ক খ গ ঘ ঙ", FontFamily.SansSerif, FontWeight.Bold),
        FontOption("serif", "Elegant Serif", "Aa Bb Cc • ক খ গ ঘ ঙ", FontFamily.Serif),
        FontOption("monospace", "Tech Mono", "Aa Bb Cc • ক খ গ ঘ ঙ", FontFamily.Monospace),
        FontOption("italic", "Stylish Italic", "Aa Bb Cc • ক খ গ ঘ ঙ", FontFamily.Serif, FontWeight.Normal, FontStyle.Italic)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Keyboard Fonts", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Choose a keycap font style. Changes apply immediately to your live keyboard.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            options.forEach { opt ->
                val selected = settings.fontStyle == opt.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            scope.launch {
                                prefsRepo.updateString(NoxPreferencesRepository.Keys.FONT_STYLE, opt.id)
                            }
                        }
                        .then(
                            if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                            else Modifier
                        ),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(opt.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = opt.sample,
                                style = MaterialTheme.typography.bodyLarge,
                                fontFamily = opt.family,
                                fontWeight = opt.weight,
                                fontStyle = opt.style
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
