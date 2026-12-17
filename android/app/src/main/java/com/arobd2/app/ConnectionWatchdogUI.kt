package com.arobd2.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ConnectionWatchdogUI.kt — v3.3.0
 *
 * Canlı uyarı banner'ı (Alert Banner) ve detay ekranı:
 * • Banner: açılan ekranın en üstünde sesli/dokunulabilir kırmızı/turuncu canlı uyarı.
 * • Detay ekranı: sorunun yeri/sistemi, aciliyet seviyesi,
 *   seçili araç marka/model + DTC koduyla tek dokunuşla
 *   YouTube Video Çözümleri ve Google Teknik Rehberler aramaları.
 */
@Composable
fun ConnectionAlertBanner(
    alert: ConnectionWatchdog.AlertBannerData,
    onClick: () -> Unit,
) {
    val palette = ThemeState.palette
    val color = when (alert.severity) {
        ConnectionWatchdog.Severity.CRITICAL -> Color(0xFFF44336)
        ConnectionWatchdog.Severity.WARNING -> Color(0xFFFFA726)
        else -> Color(0xFF2196F3)
    }
    Surface(
        onClick = onClick,
        color = color,
        contentColor = Color.White,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clickable { onClick() },
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = alert.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = alert.message,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    maxLines = 2
                )
            }
            Text("👆", fontSize = 16.sp)
        }
    }
}

@Composable
fun WatchdogDetailScreen(
    onBack: () -> Unit,
    alert: ConnectionWatchdog.AlertBannerData?,
) {
    val palette = ThemeState.palette
    val vehicle = Prefs.selectedVehicle
    val modelClean = vehicle.model.replace(Regex("\\s*\\(.*?\\)"), "").trim()
    val vehicleText = "${vehicle.brand} $modelClean"
    val context = LocalContext.current

    Box(Modifier.fillMaxSize().background(palette.background)) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) {
                    Text("← " + L8("Geri", "Zurück").get(), color = palette.primary)
                }
                val titleText = alert?.title ?: L8("Arıza Durumu", "Fehlerstatus").get()
                Text(
                    text = titleText,
                    color = palette.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(12.dp))
            alert?.let { a ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(a.message, color = palette.textPrimary, fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(L8("Sorun yeri/sistemi:", "Ort des Problems/System:").get(),
                            color = palette.textSecondary, fontSize = 12.sp)
                        val systemText = a.dtcCode?.let { "DTC $it" }
                            ?: a.sensorName?.let { "Sensör: $it" }
                            ?: "Bilinmiyor"
                        Text("• " + systemText, color = palette.textPrimary, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(L8("Aciliyet seviyesi:", "Dringelage:").get(),
                            color = palette.textSecondary, fontSize = 12.sp)
                        val levelText = when (a.severity) {
                            ConnectionWatchdog.Severity.CRITICAL -> if (Lang.isDE) "KRİTİK" else "KRİTİK"
                            ConnectionWatchdog.Severity.WARNING -> if (Lang.isDE) "DİKKAT" else "ACHTUNG"
                            else -> if (Lang.isDE) "BİLİNMİYOR" else "UNBEKANNT"
                        }
                        Text("• " + levelText, color = palette.textPrimary, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(L8("Seçili araç:", "Ausgewähltes Fahrzeug:").get(),
                            color = palette.textSecondary, fontSize = 12.sp)
                        Text("• $vehicleText", color = palette.textPrimary, fontSize = 12.sp)
                        a.dtcCode?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(L8("DTC kodu:", "Fehlercode:").get(), color = palette.textSecondary, fontSize = 12.sp)
                            Text("• $it", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(L8("Çözüm aramaları (tek dokunuş):", "Lösungs-Suche (ein Klick):").get(),
                color = palette.textSecondary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { openWatchdogSearch(context, "YouTube Video Çözümleri", vehicleText, alert) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF0000)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("▶ YouTube Video Çözümleri", fontSize = 12.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = { openWatchdogSearch(context, "Google Teknik Rehberler", vehicleText, alert) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("▶ Google Teknik Rehberler", fontSize = 12.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** YouTube / Google arama Intent'i açar. */
fun openWatchdogSearch(context: Context, label: String, vehicleText: String, alert: ConnectionWatchdog.AlertBannerData?) {
    val query = buildString {
        append("AR-OBD2")
        if (vehicleText.isNotBlank()) append(" $vehicleText")
        alert?.dtcCode?.let { append(" $it") }
    }
    val ytUrl = "https://www.youtube.com/results?search_query=" + Uri.encode(query)
    val googleUrl = "https://www.google.com/search?q=" + Uri.encode(query)
    val url = if (label.startsWith("YouTube")) ytUrl else googleUrl
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    intent.addCategory(Intent.CATEGORY_BROWSABLE)
    // Context bul
    context.startActivity(intent)
}
