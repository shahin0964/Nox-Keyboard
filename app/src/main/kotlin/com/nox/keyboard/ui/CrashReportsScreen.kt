package com.nox.keyboard.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nox.keyboard.diag.CrashReport
import com.nox.keyboard.diag.NoxCrashReporter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CrashReportsScreen(
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val context = LocalContext.current
    var reports by remember { mutableStateOf(NoxCrashReporter.reports(context)) }
    var expanded by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    fun allText(): String = reports.joinToString("\n\n==========\n\n") { it.body }

    NoxSubScreenScaffold(
        title = "Crash Reports",
        subtitle = "Problems saved on this phone",
        headerIcon = Icons.Rounded.BugReport,
        onBack = onBack,
        activeTab = AppScreen.CRASH_REPORTS,
        onSelectTab = onNavigate
    ) {
        NoxPastelCard(gradientColors = NoxPalette.Sky) {
            Text("How it works", color = NoxPalette.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "If the keyboard or app crashes, details are saved here (only on your phone). Tap Copy or Share and send it to the developer to get it fixed fast.",
                color = NoxPalette.TextMuted,
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                NoxPillChip(
                    label = "Copy all",
                    selected = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (reports.isEmpty()) {
                            notice = "Nothing to copy."
                        } else {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Nox crash reports", allText()))
                            notice = "Copied ${reports.size} report(s)."
                        }
                    }
                )
                NoxPillChip(
                    label = "Share",
                    selected = false,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (reports.isNotEmpty()) {
                            runCatching {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Nox Keyboard crash report")
                                    putExtra(Intent.EXTRA_TEXT, allText().take(90_000))
                                }
                                context.startActivity(Intent.createChooser(send, "Share crash report").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        } else {
                            notice = "Nothing to share."
                        }
                    }
                )
                NoxPillChip(
                    label = "Clear",
                    selected = false,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        NoxCrashReporter.clear(context)
                        reports = emptyList()
                        notice = "Cleared."
                    }
                )
            }
            if (notice.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(notice, color = NoxPalette.AccentCyan, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (reports.isEmpty()) {
            NoxPastelCard(gradientColors = NoxPalette.Mint) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("No crashes recorded. Everything looks healthy!", color = NoxPalette.TextDark, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        reports.forEach { r: CrashReport ->
            val open = expanded == r.file.name
            NoxPastelCard(
                gradientColors = if (r.fatal) NoxPalette.Rose else NoxPalette.SoftWhite,
                onClick = { expanded = if (open) null else r.file.name }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (r.fatal) Color(0x33F43F5E) else Color(0x33F59E0B))
                            .border(1.dp, if (r.fatal) Color(0x66F43F5E) else Color(0x66F59E0B), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            if (r.fatal) "CRASH" else "HANDLED",
                            color = if (r.fatal) Color(0xFFFDA4AF) else Color(0xFFFCD34D),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(fmt.format(Date(r.timeMs)), color = NoxPalette.TextMuted, fontSize = 12.sp)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    r.title.ifBlank { "Unknown error" },
                    color = NoxPalette.TextDark,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = if (open) 6 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (open) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x55000000))
                            .padding(10.dp)
                    ) {
                        Text(
                            r.body.take(6000),
                            color = Color(0xFFCBD5E1),
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}
