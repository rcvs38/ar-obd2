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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngineDiagnosticsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(0) }
    var isScanning by remember { mutableStateOf(false) }
    var scanResults by remember { mutableStateOf<EngineScanResult?>(null) }
    val scope = rememberCoroutineScope()

    val vehicle = Prefs.selectedVehicle
    val fuelType = vehicle.fuel.lowercase()
    val isDiesel = fuelType.contains("dizel") || fuelType.contains("diesel")
    val isHybrid = fuelType.contains("hibrit") || fuelType.contains("hybrid")

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            ProHeader("⛽ Motor & Enjeksiyon Teşhisi", onBack)

            Surface(color = if (isDiesel) Color(0xFF1B5E20) else if (isHybrid) Color(0xFF6A1B9A) else Color(0xFF1A237E), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (isDiesel) Icons.Default.LocalGasStation else if (isHybrid) Icons.Default.EvStation else Icons.Default.DirectionsCar, null, tint = Color.White, modifier = Modifier.size(28.dp).padding(end = 12.dp)); Column { Text(if (isDiesel) "🔧 DİZEL MOTOR" else if (isHybrid) "⚡ HİBRİT MOTOR" else "⛽ BENZİNLİ MOTOR", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp); Text("${vehicle.brand} ${vehicle.model} · ${vehicle.engine} · ${vehicle.year}", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp) } }
                    Box(modifier = Modifier.size(12.dp).background(if (ObdRuntime.elmConnected) CockpitColors.green else CockpitColors.ledRed, RoundedCornerShape(6.dp)))
                }
            }

            val tabs = listOf("⛽ Benzinli", "🔧 Dizel", "⚡ Hibrit", "📊 Tümü")
            Row(Modifier.fillMaxWidth().background(CockpitColors.panel), horizontalArrangement = Arrangement.spacedBy(4.dp)) { tabs.forEachIndexed { index, label -> val selected = activeTab == index; Text(text = label, modifier = Modifier.fillMaxWidth().height(40.dp).background(if (selected) CockpitColors.header else Color.Transparent).clickable { activeTab = index }.padding(horizontal = 8.dp), color = if (selected) CockpitColors.onHeader else CockpitColors.sub, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis) } }

            Spacer(Modifier.height(8.dp))

            Button(onClick = { if (!ObdRuntime.elmConnected) { Toast.makeText(context, "ELM327 bağlayın", Toast.LENGTH_SHORT).show(); return@Button }; isScanning = true; scanResults = null; scope.launch { scanResults = EngineScanResult(listOf(), listOf(), listOf()); isScanning = false } }, enabled = !isScanning && ObdRuntime.elmConnected, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)) { if (isScanning) { Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(color = CockpitColors.onHeader, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("Taranıyor...", fontWeight = FontWeight.Bold, color = CockpitColors.onHeader) } } else { Text("🔍 MOTOR TEŞHİSİ BAŞLAT", fontWeight = FontWeight.Black, fontSize = 14.sp, color = CockpitColors.onHeader) } }

            Spacer(Modifier.height(8.dp))

            if (scanResults != null) { LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) { if (activeTab == 0 || activeTab == 3) items(scanResults!!.gasolineChecks) { DiagnosticCard(it) }; if (activeTab == 1 || activeTab == 3) items(scanResults!!.dieselChecks) { DiagnosticCard(it) }; if (activeTab == 2 || activeTab == 3) items(scanResults!!.hybridChecks) { DiagnosticCard(it) } } } else if (ObdRuntime.elmConnected) { Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("📊", fontSize = 48.sp); Spacer(Modifier.height(8.dp)); Text("'BAŞLAT' butonuna basın", color = CockpitColors.sub, fontSize = 13.sp, textAlign = TextAlign.Center) } } } else { Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.BluetoothDisabled, null, tint = CockpitColors.ledRed, modifier = Modifier.size(48.dp)); Spacer(Modifier.height(8.dp)); Text("ELM327 bağlı değil", color = CockpitColors.ledRed, fontWeight = FontWeight.Bold, fontSize = 14.sp); Text("Bağlantı Merkezi'nden bağlayın", color = CockpitColors.sub, fontSize = 11.sp) } } }
        }
    }
}

@Composable
fun DiagnosticCard(check: DiagnosticCheck) {
    val colors = CockpitColors
    val statusColor = when (check.status) { DiagnosticStatus.HEALTHY -> colors.green; DiagnosticStatus.WARNING -> colors.amber; DiagnosticStatus.CRITICAL -> colors.ledRed; else -> colors.sub }
    val statusIcon = when (check.status) { DiagnosticStatus.HEALTHY -> "🟢"; DiagnosticStatus.WARNING -> "🟡"; DiagnosticStatus.CRITICAL -> "🔴"; else -> "⚪" }
    val statusText = when (check.status) { DiagnosticStatus.HEALTHY -> L8("SAĞLIKLI","GESUND"); DiagnosticStatus.WARNING -> L8("DİKKAT","ACHTUNG"); DiagnosticStatus.CRITICAL -> L8("KRİTİK","KRITISCH"); else -> L8("BİLİNMİYOR","UNBEKANNT") }
    Card(colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth(), border = androidx.compose.foundation.BorderStroke(1.5.dp, statusColor)) { Column(Modifier.padding(12.dp)) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Row(verticalAlignment = Alignment.CenterVertically) { Text(statusIcon, fontSize = 20.sp); Spacer(Modifier.width(8.dp)); Column { Text(check.title.get(), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.txt); Text(statusText.get(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = statusColor) } }; Text(check.value, fontSize = 16.sp, fontWeight = FontWeight.Black, color = statusColor) }; Spacer(Modifier.height(4.dp)); Text(check.detail.get(), color = colors.sub, fontSize = 11.sp); if (check.thresholdWarn.isNotBlank() || check.thresholdCritical.isNotBlank()) { Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (check.thresholdWarn.isNotBlank()) Text("⚠ ${check.thresholdWarn}", fontSize = 9.sp, color = colors.amber, fontWeight = FontWeight.Bold); if (check.thresholdCritical.isNotBlank()) Text("🔴 ${check.thresholdCritical}", fontSize = 9.sp, color = colors.ledRed, fontWeight = FontWeight.Bold) } }; if (check.recommendation.get().isNotBlank()) { Spacer(Modifier.height(4.dp)); Row(verticalAlignment = Alignment.Top) { Icon(Icons.Default.Lightbulb, null, tint = colors.header, modifier = Modifier.padding(top = 1.dp)); Spacer(Modifier.width(6.dp)); Text(check.recommendation.get(), fontSize = 10.sp, color = colors.header, modifier = Modifier.weight(1f)) } }; if (check.relatedPids.isNotEmpty()) { Spacer(Modifier.height(4.dp)); Text("PID: ${check.relatedPids.joinToString(", ")}", fontSize = 9.sp, color = colors.sub, fontFamily = FontFamily.Monospace) } } }
}

data class DiagnosticCheck(val id: String, val titleTr: String, val titleDe: String, val category: String, val status: DiagnosticStatus, val value: String, val detailTr: String, val detailDe: String, val relatedPids: List<String>, val thresholdWarn: String, val thresholdCritical: String, val recommendationTr: String, val recommendationDe: String) { val title: L8 get() = L8(titleTr, titleDe); val detail: L8 get() = L8(detailTr, detailDe); val recommendation: L8 get() = L8(recommendationTr, recommendationDe) }
enum class DiagnosticStatus { HEALTHY, WARNING, CRITICAL, UNKNOWN }
data class EngineScanResult(val gasolineChecks: List<DiagnosticCheck>, val dieselChecks: List<DiagnosticCheck>, val hybridChecks: List<DiagnosticCheck>, val timestamp: Long = System.currentTimeMillis())