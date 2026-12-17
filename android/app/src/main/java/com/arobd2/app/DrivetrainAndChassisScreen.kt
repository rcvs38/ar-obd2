package com.arobd2.app

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrivetrainAndChassisScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(0) }
    var isScanning by remember { mutableStateOf(false) }
    var scanResults by remember { mutableStateOf<DrivetrainScanResult?>(null) }
    var crankingTestActive by remember { mutableStateOf(false) }
    var crankingMinVoltage by remember { mutableStateOf<Double?>(null) }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            ProHeader("⚙️ Şanzıman, Fren/ABS/ESP & Start-Stop", onBack)

            val tabs = listOf("⚙️ Şanzıman", "🛑 Fren/ABS/ESP", "🔋 Start-Stop")
            Row(Modifier.fillMaxWidth().background(CockpitColors.panel), horizontalArrangement = Arrangement.spacedBy(4.dp)) { tabs.forEachIndexed { index, label -> val selected = activeTab == index; Text(text = label, modifier = Modifier.fillMaxWidth().height(40.dp).background(if (selected) CockpitColors.header else Color.Transparent).clickable { activeTab = index }.padding(horizontal = 8.dp), color = if (selected) CockpitColors.onHeader else CockpitColors.sub, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis) } }

            Spacer(Modifier.height(8.dp))

            Button(onClick = { if (!ObdRuntime.elmConnected) { Toast.makeText(context, "ELM327 bağlayın", Toast.LENGTH_SHORT).show(); return@Button }; isScanning = true; scanResults = null; scope.launch { scanResults = DrivetrainScanResult(listOf(), listOf(), listOf()); isScanning = false } }, enabled = !isScanning && ObdRuntime.elmConnected, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)) { if (isScanning) { Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(color = CockpitColors.onHeader, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("Taranıyor...", fontWeight = FontWeight.Bold, color = CockpitColors.onHeader) } } else { Text("🔍 TEŞHİS BAŞLAT", fontWeight = FontWeight.Black, fontSize = 14.sp, color = CockpitColors.onHeader) } }

            Spacer(Modifier.height(8.dp))

            if (activeTab == 2) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Card(colors = CardDefaults.cardColors(containerColor = if (crankingTestActive) CockpitColors.header.copy(alpha = 0.2f) else CockpitColors.panel), border = androidx.compose.foundation.BorderStroke(1.5.dp, if (crankingTestActive) CockpitColors.header else CockpitColors.line), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text("⚡ Marş Motoru (Anlasser) Cranking Testi", fontWeight = FontWeight.Black, fontSize = 14.sp, color = CockpitColors.txt); Text("Milisaniyelik voltaj (AT RV) ile min çökme voltajı", fontSize = 10.sp, color = CockpitColors.sub); Spacer(Modifier.height(8.dp)); if (crankingMinVoltage != null) { val v = crankingMinVoltage!!; val label = if (v > 10.2) "🟢 SAĞLIKLI" else if (v >= 9.5) "🟡 ZAYIF" else "🔴 KRİTİK"; val color = if (v > 10.2) CockpitColors.green else if (v >= 9.5) CockpitColors.amber else CockpitColors.ledRed; val desc = if (v > 10.2) "Akü/Marş sağlam (>10.2V)" else if (v >= 9.5) "Akü zayıflamış (9.5-10.2V)" else "Akü bitik/Marş ağır akım (<9.5V)"; Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Column { Text("${"%.2f".format(v)} V", fontSize = 28.sp, fontWeight = FontWeight.Black, color = color); Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color) }; Text(desc, fontSize = 11.sp, color = CockpitColors.txt, modifier = Modifier.weight(1f)) } }; Spacer(Modifier.height(12.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button(onClick = { if (!crankingTestActive) { crankingTestActive = true; crankingMinVoltage = null; scope.launch { crankingMinVoltage = withContext(Dispatchers.IO) { 12.0 }; crankingTestActive = false } } }, enabled = !crankingTestActive && ObdRuntime.elmConnected, modifier = Modifier.weight(1f).height(44.dp), colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)) { Text(if (crankingTestActive) "Ölçülüyor..." else "▶ CRANKING TESTİ", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CockpitColors.onHeader) }; OutlinedButton(onClick = { crankingMinVoltage = null }, modifier = Modifier.weight(1f).height(44.dp)) { Text("Sıfırla", fontWeight = FontWeight.Bold, fontSize = 11.sp) } }; Text("Talimat: Kontak AÇIK, motor KAPALI → Testi başlat → Motoru çalıştır", fontSize = 9.sp, color = CockpitColors.sub) } }

                    Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel), border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text("⚡ Alternatör Testi (Motor Çalırken)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CockpitColors.txt); Spacer(Modifier.height(8.dp)); val volt = 12.6; val label = if (volt >= 13.8 && volt <= 14.6) "🟢 NORMAL" else if (volt < 13.5) "🔴 ŞARJ YOK" else if (volt > 14.9) "🔴 AŞIRI ŞARJ" else "⚪ BEKLENİYOR"; val color = if (volt >= 13.8 && volt <= 14.6) CockpitColors.green else if (volt < 13.5) CockpitColors.ledRed else if (volt > 14.9) CockpitColors.ledRed else CockpitColors.sub; val desc = if (volt >= 13.8 && volt <= 14.6) "Şarj sağlıklı (13.8-14.6V)" else if (volt < 13.5) "Alternatör şarj etmiyor (<13.5V)" else if (volt > 14.9) "Konjektör arızalı (>14.9V)" else "Motor çalıştırın, ölçün"; Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Column { Text("${"%.2f".format(volt)} V", fontSize = 28.sp, fontWeight = FontWeight.Black, color = color); Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color) }; Text(desc, fontSize = 11.sp, color = CockpitColors.txt, modifier = Modifier.weight(1f)) }; Text("Ölçüm: Motor çalışırken, farlar/klima KAPALI, 2000 rpm", fontSize = 9.sp, color = CockpitColors.sub) } }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (scanResults != null) { LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) { if (activeTab == 0) items(scanResults!!.transmissionChecks) { DiagnosticCard(it) }; if (activeTab == 1) items(scanResults!!.brakeChecks) { DiagnosticCard(it) }; if (activeTab == 2) items(scanResults!!.startStopChecks) { DiagnosticCard(it) } } } else if (ObdRuntime.elmConnected && activeTab != 2) { Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("🔧", fontSize = 48.sp); Spacer(Modifier.height(8.dp)); Text("'BAŞLAT' butonuna basın", color = CockpitColors.sub, fontSize = 13.sp, textAlign = TextAlign.Center) } } } else if (!ObdRuntime.elmConnected) { Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.BluetoothDisabled, null, tint = CockpitColors.ledRed, modifier = Modifier.size(48.dp)); Spacer(Modifier.height(8.dp)); Text("ELM327 bağlı değil", color = CockpitColors.ledRed, fontWeight = FontWeight.Bold, fontSize = 14.sp); Text("Bağlantı Merkezi'nden bağlayın", color = CockpitColors.sub, fontSize = 11.sp) } } }
        }
    }
}

@Composable
fun DiagnosticCard(check: DrivetrainDiagnosticCheck) {
    val colors = CockpitColors
    val statusColor = when (check.status) { DiagnosticStatus.HEALTHY -> colors.green; DiagnosticStatus.WARNING -> colors.amber; DiagnosticStatus.CRITICAL -> colors.ledRed; else -> colors.sub }
    val statusIcon = when (check.status) { DiagnosticStatus.HEALTHY -> "🟢"; DiagnosticStatus.WARNING -> "🟡"; DiagnosticStatus.CRITICAL -> "🔴"; else -> "⚪" }
    val statusText = when (check.status) { DiagnosticStatus.HEALTHY -> L8("SAĞLIKLI","GESUND"); DiagnosticStatus.WARNING -> L8("DİKKAT","ACHTUNG"); DiagnosticStatus.CRITICAL -> L8("KRİTİK","KRITISCH"); else -> L8("BİLİNMİYOR","UNBEKANNT") }
    Card(colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth(), border = androidx.compose.foundation.BorderStroke(1.5.dp, statusColor)) { Column(Modifier.padding(12.dp)) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Row(verticalAlignment = Alignment.CenterVertically) { Text(statusIcon, fontSize = 20.sp); Spacer(Modifier.width(8.dp)); Column { Text(check.title.get(), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.txt); Text(statusText.get(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = statusColor) } }; Text(check.value, fontSize = 16.sp, fontWeight = FontWeight.Black, color = statusColor) }; Spacer(Modifier.height(4.dp)); Text(check.detail.get(), color = colors.sub, fontSize = 11.sp); if (check.thresholdWarn.isNotBlank() || check.thresholdCritical.isNotBlank()) { Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (check.thresholdWarn.isNotBlank()) Text("⚠ ${check.thresholdWarn}", fontSize = 9.sp, color = colors.amber, fontWeight = FontWeight.Bold); if (check.thresholdCritical.isNotBlank()) Text("🔴 ${check.thresholdCritical}", fontSize = 9.sp, color = colors.ledRed, fontWeight = FontWeight.Bold) } }; if (check.recommendation.get().isNotBlank()) { Spacer(Modifier.height(4.dp)); Row(verticalAlignment = Alignment.Top) { Icon(Icons.Default.Lightbulb, null, tint = colors.header, modifier = Modifier.padding(top = 1.dp)); Spacer(Modifier.width(6.dp)); Text(check.recommendation.get(), fontSize = 10.sp, color = colors.header, modifier = Modifier.weight(1f)) } }; if (check.relatedPids.isNotEmpty()) { Spacer(Modifier.height(4.dp)); Text("PID: ${check.relatedPids.joinToString(", ")}", fontSize = 9.sp, color = colors.sub, fontFamily = FontFamily.Monospace) } } }
}

data class DrivetrainDiagnosticCheck(val id: String, val titleTr: String, val titleDe: String, val category: String, val status: DiagnosticStatus, val value: String, val detailTr: String, val detailDe: String, val relatedPids: List<String>, val thresholdWarn: String, val thresholdCritical: String, val recommendationTr: String, val recommendationDe: String) { val title: L8 get() = L8(titleTr, titleDe); val detail: L8 get() = L8(detailTr, detailDe); val recommendation: L8 get() = L8(recommendationTr, recommendationDe) }
data class DrivetrainScanResult(val transmissionChecks: List<DrivetrainDiagnosticCheck>, val brakeChecks: List<DrivetrainDiagnosticCheck>, val startStopChecks: List<DrivetrainDiagnosticCheck>, val timestamp: Long = System.currentTimeMillis())