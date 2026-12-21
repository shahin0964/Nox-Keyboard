package com.nox.keyboard.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nox.keyboard.engine.MyStickerStore
import com.nox.keyboard.engine.PhotoStickerEngine
import com.nox.keyboard.engine.StickerShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun StickerMakerScreen(
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var shape by remember { mutableStateOf(StickerShape.CIRCLE) }
    var caption by remember { mutableStateOf("") }
    var colorIndex by remember { mutableIntStateOf(0) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var notice by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(MyStickerStore.list(context)) }
    val captionColors = listOf(0xFFEC4899, 0xFF8B5CF6, 0xFF0EA5E9, 0xFF10B981, 0xFFF59E0B, 0xFFEF4444).map { it.toInt() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { PhotoStickerEngine.decodeSampled(context, uri) }
                if (bmp == null) notice = "Could not open that photo." else {
                    photo = bmp
                    notice = ""
                }
            }
        }
    }

    LaunchedEffect(photo, shape, caption, colorIndex) {
        val p = photo ?: return@LaunchedEffect
        preview = withContext(Dispatchers.Default) {
            runCatching { PhotoStickerEngine.render(p, shape, caption, captionColors[colorIndex], 384) }.getOrNull()
        }
    }

    NoxSubScreenScaffold(
        title = "Sticker Maker",
        subtitle = "Turn any photo into a WhatsApp sticker",
        headerIcon = Icons.Rounded.EmojiEmotions,
        onBack = onBack,
        activeTab = AppScreen.HOME,
        onSelectTab = onNavigate
    ) {
        // Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.25f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(Color(0xFF1B2140), Color(0xFF261B4D))
                    )
                )
                .border(1.dp, NoxPalette.GlassBorder, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            val bmp = preview
            if (photo != null && bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Sticker preview",
                    modifier = Modifier.fillMaxSize().padding(14.dp)
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🖼️", fontSize = 44.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Pick a photo to start", color = NoxPalette.TextMuted, fontSize = 13.sp)
                }
            }
        }

        NoxGradientPillButton(
            text = if (photo == null) "Choose Photo" else "Change Photo",
            onClick = { picker.launch("image/*") },
            modifier = Modifier.fillMaxWidth()
        )

        NoxPastelCard(gradientColors = NoxPalette.Lavender) {
            Text("Shape", color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StickerShape.entries.forEach { s ->
                    NoxPillChip(
                        label = when (s) {
                            StickerShape.CIRCLE -> "⚪ Circle"
                            StickerShape.ROUNDED -> "▢ Rounded"
                            StickerShape.HEART -> "❤ Heart"
                        },
                        selected = shape == s,
                        onClick = { shape = s },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Caption (Bangla or English)", color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(40) },
                singleLine = true,
                placeholder = { Text("যেমন: জোস! / Love you") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NoxPalette.AccentPurple,
                    unfocusedBorderColor = Color(0x33FFFFFF)
                )
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                captionColors.forEachIndexed { i, c ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(if (i == colorIndex) 3.dp else 1.dp, Color.White, CircleShape)
                            .noxPressable(onClick = { colorIndex = i }, pressedScale = 0.88f)
                    )
                }
            }
        }

        NoxGradientPillButton(
            text = "Save to Keyboard",
            onClick = {
                val p = photo
                if (p == null) {
                    notice = "Choose a photo first."
                } else {
                    scope.launch {
                        val file = withContext(Dispatchers.Default) {
                            runCatching {
                                val full = PhotoStickerEngine.render(p, shape, caption, captionColors[colorIndex])
                                MyStickerStore.save(context, full).also { full.recycle() }
                            }.getOrNull()
                        }
                        if (file != null) {
                            saved = MyStickerStore.list(context)
                            notice = "Saved! Open the keyboard → Stickers → আমার"
                        } else {
                            notice = "Could not save the sticker."
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (notice.isNotBlank()) {
            Text(notice, color = NoxPalette.AccentCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        if (saved.isNotEmpty()) {
            NoxSectionTitle("My Stickers (${saved.size})", Icons.Rounded.EmojiEmotions)
            saved.chunked(3).forEach { rowFiles ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    rowFiles.forEach { f ->
                        SavedStickerTile(f, Modifier.weight(1f)) {
                            MyStickerStore.delete(f)
                            saved = MyStickerStore.list(context)
                        }
                    }
                    repeat(3 - rowFiles.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun SavedStickerTile(file: File, modifier: Modifier, onDelete: () -> Unit) {
    val bmp by androidx.compose.runtime.produceState<Bitmap?>(initialValue = null, file) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                android.graphics.BitmapFactory.decodeFile(
                    file.absolutePath,
                    android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }
                )
            }.getOrNull()
        }
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
    ) {
        bmp?.let {
            Image(it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize().padding(6.dp))
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color(0xCC111530))
                .noxPressable(onClick = onDelete, pressedScale = 0.85f),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Delete", tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}
