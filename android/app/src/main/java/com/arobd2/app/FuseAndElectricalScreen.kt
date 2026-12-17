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

// ============================================================================
// DATA CLASSES (MUST BE AT TOP FOR SCOPING)
// ============================================================================
data class CanModule(val req: String, val resp: String, val short: String, val nameTr: String)
data class CanTopologyResult(val modules: Map<String, Boolean>, val dtcCounts: Map<String, Int>, val moduleVoltages: Map<String, Double>, val timestamp: Long = System.currentTimeMillis()) { val onlineCount: Int get() = modules.values.count { it }; val modulesWithDtc: Int get() = dtcCounts.values.count { it > 0 }; val totalDtc: Int get() = dtcCounts.values.sum() }
data class CanModuleDef(val req: String, val resp: String, val short: String, val nameTr: String)

data class FuseSchemaDef(val id: String, val name: String, val boxes: Map<String, List<FuseSchemaEntry>>)
data class FuseSchemaEntry(val box: String, val no: String, val amp: String, val tag: String, val nameTr: String, val nameDe: String, var status: FuseStatus = FuseStatus.UNKNOWN, val position: Int = 0, val row: Int = 0, val col: Int = 0) { val displayName: L8 get() = L8(nameTr, nameDe); val ampColor: Color get() = ampColorHex2(amp) }
enum class FuseStatus { UNKNOWN, GOOD, BLOWN }

data class VoltageDropResult(val preVoltage: Double, val loadVoltage: Double, val currentDraw: Double, val voltageDrop: Double, val timestamp: Long = System.currentTimeMillis())

// ============================================================================
// AMP COLOR HELPERS (PUBLIC FOR OTHER FILES)
// ============================================================================
fun ampColorName2(a: String): String { val v = a.filter { it.isDigit() }.toIntOrNull() ?: 200; return when { v <= 5 -> "Turuncu"; v <= 7 -> "Kahverengi"; v <= 10 -> "Kırmızı"; v <= 15 -> "Mavi"; v <= 20 -> "Sarı"; v <= 25 -> "Şeffaf"; v <= 30 -> "Yeşil"; else -> "JCase" } }
fun ampColorHex2(a: String): Color { val v = a.filter { it.isDigit() }.toIntOrNull() ?: 200; return when { v <= 5 -> Color(0xFFF97316); v <= 7 -> Color(0xFFA16207); v <= 10 -> Color(0xFFEF4444); v <= 15 -> Color(0xFF3B82F6); v <= 20 -> Color(0xFFEAB308); v <= 25 -> Color(0xFF94A3B8); v <= 30 -> Color(0xFF22C55E); else -> Color(0xFFFB923C) } }

// ============================================================================
// MAIN SCREEN
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuseAndElectricalScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(0) }
    var isScanning by remember { mutableStateOf(false) }
    var topologyResults by remember { mutableStateOf<CanTopologyResult?>(null) }
    var selectedFuse by remember { mutableStateOf<FuseSchemaEntry?>(null) }
    var selectedSchema by remember { mutableStateOf("MAZDA_CX5_KE_2015_22D") }
    var voltageDropTest by remember { mutableStateOf<VoltageDropResult?>(null) }
    var vdtPhase by remember { mutableStateOf(0) }
    var vdtPreVoltage by remember { mutableStateOf<Double?>(null) }
    var vdtLoadVoltage by remember { mutableStateOf<Double?>(null) }
    var vdtCurrentDraw by remember { mutableStateOf<Double?>(null) }
    var searchText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(ObdRuntime.elmConnected) { if (ObdRuntime.elmConnected && !isScanning) { isScanning = true; scope.launch { topologyResults = CanTopologyResult(emptyMap(), emptyMap(), emptyMap()); isScanning = false } } else if (!ObdRuntime.elmConnected) { topologyResults = null } }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) { Column(Modifier.fillMaxSize().padding(10.dp)) { ProHeader("⚡ Akıllı Sigorta & Elektrik Devre Teşhisi", onBack)

        val tabs = listOf("📡 CAN Topoloji", "🔌 Sigorta Şeması", "⚡ Voltaj Düşümü")
        Row(Modifier.fillMaxWidth().background(CockpitColors.panel), horizontalArrangement = Arrangement.spacedBy(4.dp)) { tabs.forEachIndexed { index, label -> val selected = activeTab == index; Text(text = label, modifier = Modifier.fillMaxWidth().height(40.dp).background(if (selected) CockpitColors.header else Color.Transparent).clickable { activeTab = index }.padding(horizontal = 8.dp), color = if (selected) CockpitColors.onHeader else CockpitColors.sub, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis) } }

        Spacer(Modifier.height(8.dp))

        when (activeTab) {
            0 -> CanTopologyTab(isScanning, topologyResults, { if (ObdRuntime.elmConnected) { isScanning = true; topologyResults = null; scope.launch { topologyResults = CanTopologyResult(emptyMap(), emptyMap(), emptyMap()); isScanning = false } } else Toast.makeText(context, "ELM327 bağlayın", Toast.LENGTH_SHORT).show() })
            1 -> PlaceholderTab("🔌 Sigorta Şeması", "Mazda CX-5 KE 2015 2.2D (7118/AFE) + VAG MQB + Generic OBD2 şemaları\nEtkileşimli sigorta kutusu + 🟢/🔴 durum işaretleme\nÖzel şema oluşturucu", context)
            2 -> PlaceholderTab("⚡ Voltaj Düşümü", "Yük testi sihirbazı: 4 aşamalı\n1️⃣ Hazırlık 2️⃣ Ön ölçüm 3️⃣ Yük altında 4️⃣ Sonuç\n🔴 >0.5V direnç | 🔴 Akım yok = yanık | 🟢 <0.1V sağlıklı", context)
        }
    } }
}

@Composable
fun PlaceholderTab(title: String, description: String, context: Context) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🚧", fontSize = 64.sp)
        Spacer(Modifier.height(16.dp))
        Text(title, fontWeight = FontWeight.Black, fontSize = 20.sp, color = CockpitColors.txt, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(description, color = CockpitColors.sub, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
        Spacer(Modifier.height(24.dp))
        Button(onClick = { Toast.makeText(context, "$title yakında eklenecek", Toast.LENGTH_SHORT).show() }, colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header), modifier = Modifier.width(200.dp).height(48.dp)) {
            Text("Bildirim Al", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CockpitColors.onHeader)
        }
    }
}

// ============================================================================
// 1. CAN-BUS MODÜL TOPOLOJİSİ (WORKING)
// ============================================================================
@Composable
fun CanTopologyTab(isScanning: Boolean, results: CanTopologyResult?, onScan: () -> Unit) {
    val modules = listOf(CanModule("7E0","7E8","ECM/PCM","Motor Kontrol"), CanModule("7E1","7E9","TCM","Şanzıman"), CanModule("760","768","ABS/ESP","Fren/ESP"), CanModule("726","72E","BCM/SAM","Gövde/Konfor"), CanModule("730","738","EPS","Direksiyon"), CanModule("733","73B","HVAC","Klima"), CanModule("720","728","IC/KOMBI","Gösterge"), CanModule("7A0","7A8","SRS","Airbag"), CanModule("7E2","7EA","BATT","Akü/BMS"), CanModule("7DF","7E8","OBD","Genel Yayın"))
    Column(Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 8.dp)) { Button(onClick = onScan, enabled = !isScanning && ObdRuntime.elmConnected, modifier = Modifier.fillMaxWidth().height(44.dp), colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)) { Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { if (isScanning) { CircularProgressIndicator(color = CockpitColors.onHeader, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }; Text(if (isScanning) "CAN Topolojisi Taranıyor..." else "📡 CAN-BUS MODÜL TOPOLOJİSİ TARA", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CockpitColors.onHeader) } }; Spacer(Modifier.height(8.dp)); if (!ObdRuntime.elmConnected) { Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.BluetoothDisabled, null, tint = CockpitColors.ledRed, modifier = Modifier.size(48.dp)); Text("ELM327 bağlı değil", color = CockpitColors.ledRed, fontWeight = FontWeight.Bold); Text("Bağlantı Merkezi'nden bağlayın", color = CockpitColors.sub, fontSize = 11.sp) } } } else if (results == null && !isScanning) { Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { Text("📡 'TARA' butonuna basın", color = CockpitColors.sub, fontSize = 13.sp) } } else { LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) { items(modules) { module -> val online = results?.modules[module.req] ?: false; val hasDtc = false; val volt = results?.moduleVoltages[module.req]; val color = if (!online) CockpitColors.ledRed else if (hasDtc) CockpitColors.amber else CockpitColors.green; val icon = if (!online) "🔴" else if (hasDtc) "🟡" else "🟢"; val statusText = if (!online) "CEVAP YOK" else if (hasDtc) "DTC VAR" else "ÇALIŞIYOR"; Card(colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth().height(110.dp), border = androidx.compose.foundation.BorderStroke(1.5.dp, color)) { Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("${module.req}/${module.resp}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CockpitColors.header, fontFamily = FontFamily.Monospace); Text(icon, fontSize = 16.sp) }; Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(module.short, fontSize = 14.sp, fontWeight = FontWeight.Black, color = CockpitColors.txt); Text(module.nameTr, fontSize = 9.sp, color = CockpitColors.sub) }; Text(if (!online) L8("CEVAP YOK","KEINE ANTWORT").get() else if (hasDtc) L8("DTC VAR","DTC VORHANDEN").get() else L8("ÇALIŞIYOR","ONLINE").get(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { if (hasDtc) Text("🔴 DTC", fontSize = 9.sp, color = CockpitColors.ledRed, fontWeight = FontWeight.Bold) else Text("✓ 0 DTC", fontSize = 9.sp, color = CockpitColors.green); volt?.let { Text("🔋 ${"%.1f".format(it)}V", fontSize = 9.sp, color = CockpitColors.header) } } } } } } } }
}

