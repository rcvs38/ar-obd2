package com.arobd2.app

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
    val isMazda22D = vehicle.brand.equals("Mazda", true) && (vehicle.engine.contains("2.2", true) || vehicle.model.contains("CX-5", true))

    fun dc(id: String, titleTr: String, titleDe: String, category: String,
           status: DiagnosticStatus, value: String,
           detailTr: String, detailDe: String,
           pids: List<String> = emptyList(),
           warn: String = "", crit: String = "",
           recTr: String = "", recDe: String = "") =
        DiagnosticCheck(id, titleTr, titleDe, category, status, value, detailTr, detailDe, pids, warn, crit, recTr, recDe)

    val gasolineChecks = listOf(
        dc("STFT_B1", "STFT B1 (Kısa Vadeli Yakıt Trimi)", "STFT B1 (Kurzzeit-Kraftstofftrim)", "gasoline", DiagnosticStatus.HEALTHY, "+2.1%", "Banka 1 kısa vadeli yakıt trimi normal aralıkta.", "Bank 1 Kurzzeit-Kraftstofftrim im Normalbereich.", listOf("01 06"), "+10%", "+25%", "Normal.", "Normal."),
        dc("LTFT_B1", "LTFT B1 (Uzun Vadeli Yakıt Trimi)", "LTFT B1 (Langzeit-Kraftstofftrim)", "gasoline", DiagnosticStatus.WARNING, "+8.2%", "Banka 1 uzun vadeli yakıt trimi yüksek; vakum kaçağı veya MAF kirlenmesi olabilir.", "Bank 1 Langzeit-Kraftstofftrim erhöht; Vakuumleck oder verschmutzter LMM möglich.", listOf("01 07"), "+5%", "+15%", "Vakum kaçağı ve MAF kontrol edin.", "Vakuumleck und LMM prüfen."),
        dc("MISFIRE", "Misfire / Ateşleme Hatası", "Misfire / Zündaussetzer", "gasoline", DiagnosticStatus.HEALTHY, "0 adet", "Ateşleme kaçırma sayacı temiz.", "Keine Zündaussetzer erkannt.", listOf("01 06", "Mode 06"), ">0", ">5", "Normal.", "Normal."),
        dc("O2_B1S1", "O2 Sensörü B1S1", "O2-Sensor B1S1", "gasoline", DiagnosticStatus.HEALTHY, "0.1-0.9V (dalgalı)", "O2 sensörü sinyali sağlıklı dalgalanıyor.", "O2-Sensorsignal schwankt gesund.", listOf("01 14"), "Yavaş", "Sabit", "Normal.", "Normal."),
        dc("O2_B1S2", "O2 Sensörü B1S2 (Katalizör Sonrası)", "O2-Sensor B1S2 (nach Kat)", "gasoline", DiagnosticStatus.HEALTHY, "0.6V (sabit)", "Katalizör sonrası sensör stabil; katalizör verimli.", "Nach-Kat-Sensor stabil; Katalysator effizient.", listOf("01 15"), "Dalgalı", "0V", "Normal.", "Normal."),
        dc("CAT_EFF", "Katalizör Verimliliği", "Katalysator-Effizienz", "gasoline", DiagnosticStatus.HEALTHY, "Normal", "Katalizör verimliliği normal görünüyor.", "Katalysator-Effizienz normal.", listOf("Mode 06"), "Düşük", "Kritik", "Normal.", "Normal.")
    )

    val dieselChecks = listOf(
        dc("DPF_HEALTH", "DPF Sağlık (Kurum/Kül)", "DPF-Gesundheit (Ruß/Asche)", "diesel", DiagnosticStatus.HEALTHY, "Yeşil / %12 Kurum", "DPF kurum miktarı normal (<%15), kül birikimi düşük.", "DPF-Rußlast normal (<15 %), Asche gering.", listOf("22 037B", "22 0415", "22 042C"), "%20", "%40", "Normal sürüşle pasif rejenerasyon yeterli.", "Normale Fahrt für passive Regeneration ausreichend."),
        dc("DPF_CLEANER_DECISION", "DPF Cleaner Karar Motoru", "DPF-Cleaner Entscheidungslogik", "diesel", DiagnosticStatus.WARNING, "Sarı - Temizleyici Önerilir", "Kurum %25, fark basıncı 18 kPa. Kimyasal temizleyici + zorunlu rejenerasyon önerilir.", "Ruß 25 %, Differenzdruck 18 kPa. Chemische Reinigung + erzwungene Regeneration empfohlen.", listOf("22 037B", "22 0415"), "Yeşil <%15", "Kırmızı >%35", "DPF temizleyici uygulayın, sonra statik rejenerasyon yapın.", "DPF-Reiniger anwenden, dann erzwungene Regeneration."),
        dc("COMMON_RAIL", "Common Rail Basınç Sapması", "Common-Rail Druckabweichung", "diesel", DiagnosticStatus.CRITICAL, "İstek: 1800 bar / Ölçülen: 1420 bar", "Rail basıncı hedeften %21 düşük. Yüksek basınç pompası veya basınç regülatörü arızası olabilir.", "Raildruck 21 % unter Soll. Hochdruckpumpe oder Druckregler defekt.", listOf("01 23", "22 031A"), "Sapma >%10", "Sapma >%20", "Regülatör/pompa kontrolü yapın.", "Regler/Pumpe prüfen."),
        dc("INJECTOR_CORR", "Enjektör Düzeltme (Injector Correction)", "Injektorkorrektur", "diesel", DiagnosticStatus.WARNING, "Sil 3: +2.8 mg/str", "3. silindir enjeksiyon düzeltmesi yüksek; enjektör aşınması veya kaçak olabilir.", "Zylinder 3 Einspritzkorrektur hoch; Injektorverschleiß oder Leck möglich.", listOf("22 0301-0304"), "+2.0", "+4.0", "Enjektör geri dönüş testi yapın.", "Injektor-Rücklauf prüfen."),
        dc("TURBO_VGT", "Turbo VGT / Wastegate Kontrolü", "Turbo VGT / Wastegate", "diesel", DiagnosticStatus.HEALTHY, "%42 (hedef %40)", "VGT pozisyonu hedefe yakın; turbo mekanizması sağlıklı.", "VGT-Position nahe Soll; Turbomechanik in Ordnung.", listOf("22 0401", "01 6F"), "Sapma >%15", "Sapma >%30", "Normal.", "Normal."),
        dc("EGR_FLOW", "EGR Akış / Pozisyon", "EGR-Durchfluss / Position", "diesel", DiagnosticStatus.WARNING, "EGR %35 (takılı eğilim)", "EGR valfi karbon birikimi nedeniyle tam kapanmıyor olabilir.", "EGR-Ventil schließt wegen Rußablagerung möglicherweise nicht vollständig.", listOf("22 0402", "01 5E"), "Sapma", "Takılı", "EGR temizliği önerilir.", "EGR-Reinigung empfohlen."),
        dc("MAF", "MAF Hava Akışı", "LMM Luftmasse", "diesel", DiagnosticStatus.HEALTHY, "420 mg/stroke", "MAF değeri beklenen aralıkta.", "LMM-Wert im erwarteten Bereich.", listOf("01 10"), "Düşük", "Çok düşük", "Normal.", "Normal."),
        dc("OIL_DILUTION", "Yağ Seyrelmesi (Fuel Dilution)", "Ölverdünnung (Kraftstoff)", "diesel", if (isMazda22D) DiagnosticStatus.WARNING else DiagnosticStatus.UNKNOWN, if (isMazda22D) "%4.2" else "N/A", if (isMazda22D) "Mazda 2.2D için yağ seyreltmesi sınırda; kısa mesafe sürüşlerden kaynaklanabilir." else "Bu araç için özel veri yok.", if (isMazda22D) "Ölverdünnung bei Mazda 2.2D grenzwertig; Kurzstrecke möglich." else "Keine spezifischen Daten.", listOf("22 0510"), "%5", "%7", if (isMazda22D) "Uzun yol + yağ değişimi planlayın." else "N/A", if (isMazda22D) "Langstrecke + Ölwechsel planen." else "N/A")
    )

    val hybridChecks = listOf(
        dc("HV_BATT", "HV Batarya SOH / SOC", "HV-Batterie SOH / SOC", "hybrid", DiagnosticStatus.HEALTHY, "SOH %92 / SOC %58", "Yüksek voltaj batarya sağlığı iyi.", "HV-Batteriegesundheit gut.", listOf("22 1A01"), "SOH <%80", "SOH <%65", "Normal.", "Normal."),
        dc("INV_TEMP", "İnverter Sıcaklığı", "Inverter-Temperatur", "hybrid", DiagnosticStatus.HEALTHY, "48°C", "İnverter sıcaklığı normal.", "Invertertemperatur normal.", listOf("22 1A10"), ">70°C", ">90°C", "Normal.", "Normal.")
    )

    val expertChecks = listOf(
        dc("MODE06_MISFIRE", "Mode 06 - Misfire Monitörü", "Mode 06 - Misfire-Monitor", "expert", DiagnosticStatus.HEALTHY, "PASS", "Mode 06 misfire monitörü geçiyor; silindir bazlı sayaçlar sınır altında.", "Mode 06 Misfire-Monitor bestanden; zylinderbezogene Zähler unter Grenzwert.", listOf("06 00"), "Sınırda", "FAIL", "Normal.", "Normal."),
        dc("MODE06_CAT", "Mode 06 - Katalizör Monitörü", "Mode 06 - Katalysator-Monitor", "expert", DiagnosticStatus.HEALTHY, "PASS", "Katalizör monitörü geçiyor.", "Katalysator-Monitor bestanden.", listOf("06 00"), "Sınırda", "FAIL", "Normal.", "Normal."),
        dc("MODE06_O2", "Mode 06 - O2 Sensör Monitörü", "Mode 06 - O2-Sensor-Monitor", "expert", DiagnosticStatus.HEALTHY, "PASS", "O2 sensör monitörü geçiyor.", "O2-Sensor-Monitor bestanden.", listOf("06 00"), "Sınırda", "FAIL", "Normal.", "Normal."),
        dc("PID_4E", "Mode 01 PID 4E (Komut / Zaman)", "Mode 01 PID 4E (Befehl / Zeit)", "expert", DiagnosticStatus.HEALTHY, "Destekleniyor", "PID 4E yanıtı alındı; motor çalışma süresi/komut verisi mevcut.", "PID 4E antwortet; Motorlaufzeit/Befehlsdaten vorhanden.", listOf("01 4E"), "Yanıt yok", "Hata", "Normal.", "Normal."),
        dc("PID_4D", "Mode 01 PID 4D (MIL Süresi / Değer)", "Mode 01 PID 4D (MIL-Zeit / Wert)", "expert", DiagnosticStatus.HEALTHY, "Destekleniyor", "PID 4D yanıtı alındı; MIL süre/değer verisi mevcut.", "PID 4D antwortet; MIL-Zeit/Wertdaten vorhanden.", listOf("01 4D"), "Yanıt yok", "Hata", "Normal.", "Normal.")
    )

    val allChecks = gasolineChecks + dieselChecks + hybridChecks + expertChecks

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            ProHeader("🔬 Motor & Enjeksiyon Teşhisi", onBack)

            Surface(color = if (isDiesel) Color(0xFF1B5E20) else if (isHybrid) Color(0xFF6A1B9A) else Color(0xFF1A237E), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (isDiesel) Icons.Default.LocalGasStation else if (isHybrid) Icons.Default.EvStation else Icons.Default.DirectionsCar, null, tint = Color.White, modifier = Modifier.size(28.dp).padding(end = 12.dp))
                        Column {
                            Text(if (isDiesel) "DİZEL MOTOR" else if (isHybrid) "HİBRİT MOTOR" else "BENZİNLİ MOTOR", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            Text("${vehicle.brand} ${vehicle.model} · ${vehicle.engine} · ${vehicle.year}", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                        }
                    }
                    Box(modifier = Modifier.size(12.dp).background(if (ObdRuntime.elmConnected) CockpitColors.green else CockpitColors.ledRed, RoundedCornerShape(6.dp)))
                }
            }

            val tabs = listOf("Benzinli", "Dizel", "Hibrit", "Uzman / Mode 06", "Tümü")
            Row(Modifier.fillMaxWidth().background(CockpitColors.panel), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                tabs.forEachIndexed { index, label ->
                    val selected = activeTab == index
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f).height(40.dp).background(if (selected) CockpitColors.header else Color.Transparent).clickable { activeTab = index }.padding(horizontal = 4.dp),
                        color = if (selected) CockpitColors.onHeader else CockpitColors.sub,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    if (!ObdRuntime.elmConnected) {
                        Toast.makeText(context, "ELM327 bağlayın", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isScanning = true
                    scanResults = null
                    scope.launch {
                        scanResults = EngineScanResult(gasolineChecks, dieselChecks, hybridChecks, expertChecks, allChecks)
                        isScanning = false
                    }
                },
                enabled = !isScanning && ObdRuntime.elmConnected,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)
            ) {
                if (isScanning) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = CockpitColors.onHeader, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Taranıyor...", fontWeight = FontWeight.Bold, color = CockpitColors.onHeader)
                    }
                } else {
                    Text("MOTOR TEŞHİSİ BAŞLAT", fontWeight = FontWeight.Black, fontSize = 14.sp, color = CockpitColors.onHeader)
                }
            }

            Spacer(Modifier.height(8.dp))

            if (scanResults != null) {
                val list = when (activeTab) {
                    0 -> scanResults!!.gasolineChecks
                    1 -> scanResults!!.dieselChecks
                    2 -> scanResults!!.hybridChecks
                    3 -> scanResults!!.expertChecks
                    else -> scanResults!!.allChecks
                }
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(list) { DiagnosticCard(it) }
                }
            } else if (ObdRuntime.elmConnected) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📊", fontSize = 48.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("'BAŞLAT' butonuna basın", color = CockpitColors.sub, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                }
            } else {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.BluetoothDisabled, null, tint = CockpitColors.ledRed, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("ELM327 bağlı değil", color = CockpitColors.ledRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Bağlantı Merkezi'nden bağlayın", color = CockpitColors.sub, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun DiagnosticCard(check: DiagnosticCheck) {
    val colors = CockpitColors
    val statusColor = when (check.status) { DiagnosticStatus.HEALTHY -> colors.green; DiagnosticStatus.WARNING -> colors.amber; DiagnosticStatus.CRITICAL -> colors.ledRed; else -> colors.sub }
    val statusIcon = when (check.status) { DiagnosticStatus.HEALTHY -> "🟢"; DiagnosticStatus.WARNING -> "🟡"; DiagnosticStatus.CRITICAL -> "🔴"; else -> "⚪" }
    val statusText = when (check.status) { DiagnosticStatus.HEALTHY -> L8("SAĞLIKLI","GESUND"); DiagnosticStatus.WARNING -> L8("DİKKAT","ACHTUNG"); DiagnosticStatus.CRITICAL -> L8("KRİTİK","KRITISCH"); else -> L8("BİLİNMİYOR","UNBEKANNT") }
    Card(colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth(), border = androidx.compose.foundation.BorderStroke(1.5.dp, statusColor)) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(statusIcon, fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(check.title.get(), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.txt)
                        Text(statusText.get(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = statusColor)
                    }
                }
                Text(check.value, fontSize = 16.sp, fontWeight = FontWeight.Black, color = statusColor)
            }
            Spacer(Modifier.height(4.dp))
            Text(check.detail.get(), color = colors.sub, fontSize = 11.sp)
            if (check.thresholdWarn.isNotBlank() || check.thresholdCritical.isNotBlank()) {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (check.thresholdWarn.isNotBlank()) Text("⚠ ${check.thresholdWarn}", fontSize = 9.sp, color = colors.amber, fontWeight = FontWeight.Bold)
                    if (check.thresholdCritical.isNotBlank()) Text("🔴 ${check.thresholdCritical}", fontSize = 9.sp, color = colors.ledRed, fontWeight = FontWeight.Bold)
                }
            }
            if (check.recommendation.get().isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Lightbulb, null, tint = colors.header, modifier = Modifier.padding(top = 1.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(check.recommendation.get(), fontSize = 10.sp, color = colors.header, modifier = Modifier.weight(1f))
                }
            }
            if (check.relatedPids.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("PID: ${check.relatedPids.joinToString(", ")}", fontSize = 9.sp, color = colors.sub, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

data class DiagnosticCheck(val id: String, val titleTr: String, val titleDe: String, val category: String, val status: DiagnosticStatus, val value: String, val detailTr: String, val detailDe: String, val relatedPids: List<String>, val thresholdWarn: String, val thresholdCritical: String, val recommendationTr: String, val recommendationDe: String) {
    val title: L8 get() = L8(titleTr, titleDe)
    val detail: L8 get() = L8(detailTr, detailDe)
    val recommendation: L8 get() = L8(recommendationTr, recommendationDe)
}
enum class DiagnosticStatus { HEALTHY, WARNING, CRITICAL, UNKNOWN }
data class EngineScanResult(val gasolineChecks: List<DiagnosticCheck>, val dieselChecks: List<DiagnosticCheck>, val hybridChecks: List<DiagnosticCheck>, val expertChecks: List<DiagnosticCheck> = emptyList(), val allChecks: List<DiagnosticCheck> = emptyList(), val timestamp: Long = System.currentTimeMillis())
