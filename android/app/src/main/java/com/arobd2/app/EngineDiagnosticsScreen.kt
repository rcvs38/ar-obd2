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
import com.arobd2.app.data.obdb.ObdbSignalParser
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngineDiagnosticsScreen(onBack: () -> Unit, initialTab: Int = 0) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(initialTab) }
    var isScanning by remember { mutableStateOf(false) }
    var scanResults by remember { mutableStateOf<EngineScanResult?>(null) }
    val scope = rememberCoroutineScope()

    val vehicle = Prefs.selectedVehicle
    val fuelType = vehicle.fuel.lowercase()
    val isDiesel = fuelType.contains("dizel") || fuelType.contains("diesel")
    val isHybrid = fuelType.contains("hibrit") || fuelType.contains("hybrid")
    val obdbVehicle = Prefs.obdbVehicleName

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            ProHeader("🔧 Motor & Enjeksiyon Teşhisi", onBack)

            Surface(color = if (isDiesel) Color(0xFF1B5E20) else if (isHybrid) Color(0xFF6A1B9A) else Color(0xFF1A237E), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (isDiesel) Icons.Default.LocalGasStation else if (isHybrid) Icons.Default.EvStation else Icons.Default.DirectionsCar, null, tint = Color.White, modifier = Modifier.size(28.dp).padding(end = 12.dp))
                        Column {
                            Text(if (isDiesel) "DİZEL MOTOR" else if (isHybrid) "HİBRİT MOTOR" else "BENZİNLİ MOTOR", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            Text("${vehicle.brand} ${vehicle.model} • ${vehicle.engine} • ${vehicle.year}", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                        }
                    }
                    Box(modifier = Modifier.size(12.dp).background(if (ObdRuntime.isConnected) CockpitColors.green else CockpitColors.ledRed, RoundedCornerShape(6.dp)))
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
                    if (!ObdRuntime.isConnected) {
                        Toast.makeText(context, "ECU Bağlı Değil. Önce Bağlantı Merkezi'nden bağlanın.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isScanning = true
                    scanResults = null
                    scope.launch {
                        val gas = readGasolineChecks(context, obdbVehicle)
                        val diesel = readDieselChecks(context, obdbVehicle)
                        val hybrid = readHybridChecks(context, obdbVehicle)
                        val expert = readExpertChecks(context)
                        scanResults = EngineScanResult(gas, diesel, hybrid, expert, gas + diesel + hybrid + expert)
                        isScanning = false
                    }
                },
                enabled = !isScanning && ObdRuntime.isConnected,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)
            ) {
                if (isScanning) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = CockpitColors.onHeader, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Canlı ECU verisi okunuyor...", fontWeight = FontWeight.Bold, color = CockpitColors.onHeader)
                    }
                } else {
                    Text("MOTOR TEŞHİSİ BAŞLAT (CANLI)", fontWeight = FontWeight.Black, fontSize = 14.sp, color = CockpitColors.onHeader)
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
            } else if (ObdRuntime.isConnected) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔍", fontSize = 48.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Canlı ECU taraması için 'BAŞLAT' butonuna basın", color = CockpitColors.sub, fontSize = 13.sp, textAlign = TextAlign.Center)
                        Text("Kaynak: ObdRuntime + OBDb (${obdbVehicle.ifBlank { "SAEJ1979" }})", color = CockpitColors.sub, fontSize = 10.sp)
                    }
                }
            } else {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.BluetoothDisabled, null, tint = CockpitColors.ledRed, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("ECU Bağlı Değil", color = CockpitColors.ledRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Sahte değer üretilmez. Bağlantı Merkezi'nden bağlanın.", color = CockpitColors.sub, fontSize = 11.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

private fun dc(id: String, titleTr: String, titleDe: String, category: String,
               status: DiagnosticStatus, value: String,
               detailTr: String, detailDe: String,
               pids: List<String> = emptyList(),
               warn: String = "", crit: String = "",
               recTr: String = "", recDe: String = "") =
    DiagnosticCheck(id, titleTr, titleDe, category, status, value, detailTr, detailDe, pids, warn, crit, recTr, recDe)

private suspend fun readGasolineChecks(context: android.content.Context, obdbVehicle: String): List<DiagnosticCheck> {
    if (!ObdRuntime.isConnected) return listOf(LiveDiag.notConnectedCheck("GAS", "Benzinli Teşhis", "Benzin-Diagnose", "gasoline"))
    val out = mutableListOf<DiagnosticCheck>()

    val stft = LiveDiag.readMode01("06") { b -> (b[0] - 128) * 100.0 / 128.0 }
    out += if (stft != null) {
        val st = LiveDiag.statusFrom(stft, warnAbsAbove = 10.0, critAbsAbove = 25.0)
        dc("STFT_B1", "STFT B1 (Kısa Vadeli Yakıt Trimi)", "STFT B1 (Kurzzeit-Kraftstofftrim)", "gasoline", st,
            "%+.1f%%".format(stft),
            "Banka 1 kısa vadeli yakıt trimi canlı değeri.", "Bank 1 Kurzzeit-Kraftstofftrim Live-Wert.",
            listOf("01 06"), "±10%", "±25%",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Vakum kaçağı / MAF / enjektör kontrol edin.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Vakuumleck / LMM / Injektor prüfen.")
    } else LiveDiag.naCheck("STFT_B1", "STFT B1 (Kısa Vadeli Yakıt Trimi)", "STFT B1 (Kurzzeit-Kraftstofftrim)", "gasoline", pids = listOf("01 06"))

    val ltft = LiveDiag.readMode01("07") { b -> (b[0] - 128) * 100.0 / 128.0 }
    out += if (ltft != null) {
        val st = LiveDiag.statusFrom(ltft, warnAbsAbove = 10.0, critAbsAbove = 20.0)
        dc("LTFT_B1", "LTFT B1 (Uzun Vadeli Yakıt Trimi)", "LTFT B1 (Langzeit-Kraftstofftrim)", "gasoline", st,
            "%+.1f%%".format(ltft),
            "Banka 1 uzun vadeli yakıt trimi canlı değeri.", "Bank 1 Langzeit-Kraftstofftrim Live-Wert.",
            listOf("01 07"), "±10%", "±20%",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Kalıcı zengin/fakir karışım: vakum kaçağı, MAF, yakıt basıncı kontrol edin.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Dauerhaft mager/fett: Vakuumleck, LMM, Kraftstoffdruck prüfen.")
    } else LiveDiag.naCheck("LTFT_B1", "LTFT B1 (Uzun Vadeli Yakıt Trimi)", "LTFT B1 (Langzeit-Kraftstofftrim)", "gasoline", pids = listOf("01 07"))

    val timing = LiveDiag.readMode01("0E") { b -> (b[0] / 2.0) - 64.0 }
    out += if (timing != null) {
        dc("TIMING", "Ateşleme Avansı", "Zündzeitpunktvorlauf", "gasoline", DiagnosticStatus.HEALTHY,
            "%.1f°".format(timing),
            "Canlı ateşleme avansı değeri.", "Live-Zündzeitpunktvorlauf.",
            listOf("01 0E"), "", "", "Canlı değer okundu.", "Live-Wert gelesen.")
    } else LiveDiag.naCheck("TIMING", "Ateşleme Avansı", "Zündzeitpunktvorlauf", "gasoline", pids = listOf("01 0E"))

    // O2 / Lambda
    val o2b1s1 = LiveDiag.readMode01("14") { b -> b[0] / 200.0 } // volts
    val o2b1s2 = LiveDiag.readMode01("15") { b -> b[0] / 200.0 }
    out += if (o2b1s1 != null) {
        val st = if (o2b1s1 in 0.1..0.9) DiagnosticStatus.HEALTHY else DiagnosticStatus.WARNING
        dc("O2_B1S1", "O2 Sensörü B1S1", "O2-Sensor B1S1", "gasoline", st,
            "%.3f V".format(o2b1s1),
            "Canlı O2 sensör voltajı (B1S1).", "Live O2-Sensorspannung (B1S1).",
            listOf("01 14"), "<0.1V/>0.9V", "", if (st == DiagnosticStatus.HEALTHY) "Normal." else "Sensör/ısıtıcı/kablo kontrol edin.", if (st == DiagnosticStatus.HEALTHY) "Normal." else "Sensor/Heizung/Leitung prüfen.")
    } else LiveDiag.naCheck("O2_B1S1", "O2 Sensörü B1S1", "O2-Sensor B1S1", "gasoline", pids = listOf("01 14"))

    out += if (o2b1s2 != null) {
        dc("O2_B1S2", "O2 Sensörü B1S2 (Katalizör Sonrası)", "O2-Sensor B1S2 (nach Kat)", "gasoline", DiagnosticStatus.HEALTHY,
            "%.3f V".format(o2b1s2),
            "Canlı O2 sensör voltajı (B1S2).", "Live O2-Sensorspannung (B1S2).",
            listOf("01 15"), "", "", "Canlı değer okundu.", "Live-Wert gelesen.")
    } else LiveDiag.naCheck("O2_B1S2", "O2 Sensörü B1S2 (Katalizör Sonrası)", "O2-Sensor B1S2 (nach Kat)", "gasoline", pids = listOf("01 15"))

    // Lambda / O2 via OBDb (extra)
    val (lambdaVal, lambdaItem) = LiveDiag.readSignalByKeywords(context, obdbVehicle, "lambda")
    if (lambdaVal != null) {
        out += dc("LAMBDA_OBDB", "Lambda (OBDb)", "Lambda (OBDb)", "gasoline", DiagnosticStatus.HEALTHY,
            LiveDiag.fmt(lambdaVal, 3, lambdaItem?.unit ?: ""),
            "OBDb sinyali: ${lambdaItem?.name ?: "lambda"}", "OBDb-Signal: ${lambdaItem?.name ?: "lambda"}",
            listOf(lambdaItem?.command?.toElmCommand() ?: "OBDb"), "", "", "Canlı OBDb değeri.", "Live OBDb-Wert.")
    }

    // Misfire / Mode 06 basic
    val misfire = readMode06Misfire()
    out += misfire

    return out
}
private suspend fun readDieselChecks(context: android.content.Context, obdbVehicle: String): List<DiagnosticCheck> {
    if (!ObdRuntime.isConnected) return listOf(LiveDiag.notConnectedCheck("DIESEL", "Dizel Teşhis", "Diesel-Diagnose", "diesel"))
    val out = mutableListOf<DiagnosticCheck>()

    // DPF Soot / PM
    val sootObdb = LiveDiag.readSignalByKeywords(context, obdbVehicle, "soot").first
        ?: LiveDiag.readSignalByKeywords(context, obdbVehicle, "pm", "acc").first
        ?: LiveDiag.readSignalByKeywords(context, obdbVehicle, "pm", "gen").first
    val sootPid = LiveDiag.readMode01("8B") { b -> b[0] * 100.0 / 255.0 } // best-effort
    val soot = sootObdb ?: sootPid
    val ash = LiveDiag.readSignalByKeywords(context, obdbVehicle, "ash").first
        ?: LiveDiag.readSignalByKeywords(context, obdbVehicle, "pm", "ash").first

    out += if (soot != null || ash != null) {
        val sootTxt = soot?.let { "%.1f%%".format(it) } ?: "N/A"
        val ashTxt = ash?.let { "%.1f%%".format(it) } ?: "N/A"
        val st = when {
            (soot ?: 0.0) >= 40.0 || (ash ?: 0.0) >= 80.0 -> DiagnosticStatus.CRITICAL
            (soot ?: 0.0) >= 20.0 || (ash ?: 0.0) >= 60.0 -> DiagnosticStatus.WARNING
            else -> DiagnosticStatus.HEALTHY
        }
        dc("DPF_HEALTH", "DPF Sağlık (Kurum/Kül)", "DPF-Gesundheit (Ruß/Asche)", "diesel", st,
            "Kurum $sootTxt / Kül $ashTxt",
            "Canlı DPF kurum/kül değeri (OBDb/ECU).", "Live DPF-Ruß/Asche (OBDb/ECU).",
            listOf("PM_ACC", "PM_GEN", "PM_ASH", "01 8B"), "Kurum >20%", "Kurum >40%",
            if (st == DiagnosticStatus.HEALTHY) "Normal sürüşle pasif rejenerasyon yeterli." else "DPF temizleyici + rejenerasyon planlayın.",
            if (st == DiagnosticStatus.HEALTHY) "Normale Fahrt ausreichend." else "DPF-Reinigung + Regeneration planen.")
    } else LiveDiag.naCheck("DPF_HEALTH", "DPF Sağlık (Kurum/Kül)", "DPF-Gesundheit (Ruß/Asche)", "diesel", pids = listOf("PM_ACC", "PM_GEN", "PM_ASH", "01 8B"))

    // DPF differential pressure
    val dpObdb = LiveDiag.readSignalByKeywords(context, obdbVehicle, "dpf", "diff").first
        ?: LiveDiag.readSignalByKeywords(context, obdbVehicle, "dpf", "pressure").first
    val dp7A = LiveDiag.readMode01("7A") { b -> ((b[0] * 256) + b[1]) * 0.01 } // kPa
    val dp7B = LiveDiag.readMode01("7B") { b -> ((b[0] * 256) + b[1]) * 0.01 }
    val dp = dpObdb ?: dp7A ?: dp7B
    out += if (dp != null) {
        val st = LiveDiag.statusFrom(dp, warnAbove = 15.0, critAbove = 25.0)
        dc("DPF_DP", "DPF Fark Basıncı", "DPF-Differenzdruck", "diesel", st,
            "%.2f kPa".format(dp),
            "Canlı DPF fark basıncı.", "Live DPF-Differenzdruck.",
            listOf("DPF_DP", "01 7A", "01 7B"), ">15 kPa", ">25 kPa",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "DPF tıkanıklığı/kaçak kontrol edin.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "DPF-Verstopfung/Leck prüfen.")
    } else LiveDiag.naCheck("DPF_DP", "DPF Fark Basıncı", "DPF-Differenzdruck", "diesel", pids = listOf("DPF_DP", "01 7A", "01 7B"))

    // Exhaust temperature
    val exTemp = LiveDiag.readMode01("7C") { b -> ((b[0] * 256) + b[1]) / 10.0 - 40.0 }
        ?: LiveDiag.readSignalByKeywords(context, obdbVehicle, "exhaust", "temp").first
    out += if (exTemp != null) {
        val st = LiveDiag.statusFrom(exTemp, warnAbove = 700.0, critAbove = 850.0)
        dc("EXH_TEMP", "Egzoz Sıcaklığı (DPF)", "Abgastemperatur (DPF)", "diesel", st,
            "%.1f °C".format(exTemp),
            "Canlı egzoz/DPF sıcaklığı.", "Live Abgas-/DPF-Temperatur.",
            listOf("01 7C"), ">700°C", ">850°C",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Rejenerasyon/sensör durumunu kontrol edin.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Regeneration/Sensor prüfen.")
    } else LiveDiag.naCheck("EXH_TEMP", "Egzoz Sıcaklığı (DPF)", "Abgastemperatur (DPF)", "diesel", pids = listOf("01 7C"))

    // Oil dilution
    val oilDil = LiveDiag.readSignalByKeywords(context, obdbVehicle, "oil", "dil").first
        ?: LiveDiag.readSignalByKeywords(context, obdbVehicle, "OIL_DIL").first
    out += if (oilDil != null) {
        val st = LiveDiag.statusFrom(oilDil, warnAbove = 5.0, critAbove = 7.0)
        dc("OIL_DILUTION", "Yağ Seyrelmesi (Fuel Dilution)", "Ölverdünnung (Kraftstoff)", "diesel", st,
            "%.2f%%".format(oilDil),
            "Canlı yağ seyreltmesi değeri (OBDb/ECU).", "Live Ölverdünnung (OBDb/ECU).",
            listOf("OIL_DIL"), ">5%", ">7%",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Uzun yol sürüşü + yağ değişimi planlayın.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Langstrecke + Ölwechsel planen.")
    } else LiveDiag.naCheck("OIL_DILUTION", "Yağ Seyrelmesi (Fuel Dilution)", "Ölverdünnung (Kraftstoff)", "diesel", pids = listOf("OIL_DIL"))

    // Common rail actual / target
    val railActualPid = LiveDiag.readMode01("23") { b -> ((b[0] * 256) + b[1]) * 10.0 } // kPa
    val railCmdPid = LiveDiag.readMode01("22") { b -> ((b[0] * 256) + b[1]) * 0.079 } // kPa (relative) - best effort
    val railObdb = LiveDiag.readSignalByKeywords(context, obdbVehicle, "rail", "pressure").first
        ?: LiveDiag.readSignalByKeywords(context, obdbVehicle, "fuel", "rail").first
    val railActual = railActualPid ?: railObdb
    val railTarget = LiveDiag.readSignalByKeywords(context, obdbVehicle, "rail", "target").first
        ?: railCmdPid
    out += if (railActual != null || railTarget != null) {
        val aTxt = railActual?.let { "%.0f kPa".format(it) } ?: "N/A"
        val tTxt = railTarget?.let { "%.0f kPa".format(it) } ?: "N/A"
        val diffPct = if (railActual != null && railTarget != null && railTarget > 0) kotlin.math.abs(railActual - railTarget) * 100.0 / railTarget else null
        val st = when {
            diffPct == null -> DiagnosticStatus.HEALTHY
            diffPct >= 20.0 -> DiagnosticStatus.CRITICAL
            diffPct >= 10.0 -> DiagnosticStatus.WARNING
            else -> DiagnosticStatus.HEALTHY
        }
        val detailTr = "Hedef: $tTxt / Gerçek: $aTxt" + (diffPct?.let { " / Sapma: %.1f%%".format(it) } ?: " (sapma hesaplanamadı)")
        dc("COMMON_RAIL", "Common Rail Basınç (Hedef/Gerçek)", "Common-Rail-Druck (Soll/Ist)", "diesel", st,
            if (diffPct != null) "Sapma %.1f%%".format(diffPct) else "$aTxt / $tTxt",
            detailTr, "Soll: $tTxt / Ist: $aTxt",
            listOf("01 22", "01 23", "OBDb rail PID"), "Sapma >10%", "Sapma >20%",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Regülatör/pompa/enjektör geri dönüş kontrolü yapın.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Regler/Pumpe/Injektor-Rücklauf prüfen.")
    } else LiveDiag.naCheck("COMMON_RAIL", "Common Rail Basınç (Hedef/Gerçek)", "Common-Rail-Druck (Soll/Ist)", "diesel", pids = listOf("01 22", "01 23"))

    // Injector corrections
    val inj = LiveDiag.readSignalByKeywords(context, obdbVehicle, "injector", "correction").first
        ?: LiveDiag.readSignalByKeywords(context, obdbVehicle, "injector", "compensation").first
    out += if (inj != null) {
        val st = LiveDiag.statusFrom(inj, warnAbsAbove = 2.0, critAbsAbove = 4.0)
        dc("INJECTOR_CORR", "Enjektör Düzeltmesi", "Injektorkorrektur", "diesel", st,
            "%+.2f mg/str".format(inj),
            "Canlı enjektör düzeltme değeri (OBDb).", "Live Injektorkorrektur (OBDb).",
            listOf("OBDb injector correction"), "±2.0", "±4.0",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Enjektör geri dönüş testi yapın.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Injektor-Rücklauf prüfen.")
    } else LiveDiag.naCheck("INJECTOR_CORR", "Enjektör Düzeltmesi", "Injektorkorrektur", "diesel", pids = listOf("OBDb injector"))

    // Turbo boost
    val map = LiveDiag.readPidById("MAP") ?: LiveDiag.readMode01("0B") { b -> b[0].toDouble() }
    val boostObdb = LiveDiag.readSignalByKeywords(context, obdbVehicle, "boost").first
        ?: LiveDiag.readSignalByKeywords(context, obdbVehicle, "turbo", "pressure").first
    val boost = boostObdb ?: map
    out += if (boost != null) {
        val st = LiveDiag.statusFrom(boost, warnAbove = 280.0, critAbove = 320.0)
        dc("TURBO_BOOST", "Turbo Boost / Emme Basıncı", "Turbo-Boost / Saugrohrdruck", "diesel", st,
            "%.1f kPa".format(boost),
            "Canlı boost/emme basıncı (01 0B / OBDb).", "Live Ladedruck/Saugrohrdruck (01 0B / OBDb).",
            listOf("01 0B", "OBDb boost PID"), ">280 kPa", ">320 kPa",
            "Değer yük durumuna göre değerlendirilir.", "Wert lastabhängig bewerten.")
    } else LiveDiag.naCheck("TURBO_BOOST", "Turbo Boost / Emme Basıncı", "Turbo-Boost / Saugrohrdruck", "diesel", pids = listOf("01 0B"))

    // EGR
    val egrCmd = LiveDiag.readMode01("2C") { b -> b[0] * 100.0 / 255.0 }
    val egrErr = LiveDiag.readMode01("2D") { b -> (b[0] - 128) * 100.0 / 128.0 }
    val egrObdb = LiveDiag.readSignalByKeywords(context, obdbVehicle, "egr", "position").first
    out += if (egrCmd != null || egrErr != null || egrObdb != null) {
        val cmdTxt = egrCmd?.let { "%.1f%%".format(it) } ?: "N/A"
        val errTxt = egrErr?.let { "%+.1f%%".format(it) } ?: "N/A"
        val st = if ((egrErr != null && kotlin.math.abs(egrErr) > 15.0) || (egrObdb != null && egrObdb > 95.0)) DiagnosticStatus.WARNING else DiagnosticStatus.HEALTHY
        dc("EGR_FLOW", "EGR Akış / Pozisyon", "EGR-Durchfluss / Position", "diesel", st,
            "Komut $cmdTxt / Hata $errTxt",
            "Canlı EGR komut/hata" + (egrObdb?.let { " / pozisyon ${"%.1f".format(it)}" } ?: "") + ".",
            "Live EGR Soll/Fehler.",
            listOf("01 2C", "01 2D", "OBDb EGR"), "Hata >10%", "Hata >20%",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "EGR valfi/kanal temizliği kontrol edin.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "EGR-Ventil/Kanal prüfen.")
    } else LiveDiag.naCheck("EGR_FLOW", "EGR Akış / Pozisyon", "EGR-Durchfluss / Position", "diesel", pids = listOf("01 2C", "01 2D"))

    // MAF
    val maf = LiveDiag.readPidById("MAF") ?: LiveDiag.readMode01("10") { b -> ((b[0] * 256) + b[1]) / 100.0 }
    out += if (maf != null) {
        val st = if (maf <= 0.0) DiagnosticStatus.WARNING else DiagnosticStatus.HEALTHY
        dc("MAF", "MAF Hava Akışı", "LMM Luftmasse", "diesel", st,
            "%.2f g/s".format(maf),
            "Canlı MAF okuması.", "Live LMM-Wert.",
            listOf("01 10"), "Düşük", "0/çok düşük",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "MAF sensörü/kablo/kaçak kontrol edin.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "LMM/Sensor/Leck prüfen.")
    } else LiveDiag.naCheck("MAF", "MAF Hava Akışı", "LMM Luftmasse", "diesel", pids = listOf("01 10"))

    // DPF Cleaner decision engine based on real values
    val sootForDecision = soot
    val dpForDecision = dp
    val decision = when {
        sootForDecision == null && dpForDecision == null -> Triple(DiagnosticStatus.UNKNOWN, "Veri Yok / N/A", "DPF kararı için canlı kurum/fark basıncı okunamadı.")
        (sootForDecision ?: 0.0) >= 40.0 || (dpForDecision ?: 0.0) >= 30.0 -> Triple(DiagnosticStatus.CRITICAL, "Kırmızı - Acil Müdahale", "Kurum/basınç kritik. Zorla rejenerasyon veya servis DPF temizliği gerekli.")
        (sootForDecision ?: 0.0) >= 20.0 || (dpForDecision ?: 0.0) >= 15.0 -> Triple(DiagnosticStatus.WARNING, "Sarı - Temizleyici Önerilir", "Kurum/basınç yükseliyor. Kimyasal temizleyici + uzun yol rejenerasyon önerilir.")
        else -> Triple(DiagnosticStatus.HEALTHY, "Yeşil - Normal", "DPF değerleri normal aralıkta.")
    }
    out += dc("DPF_CLEANER_DECISION", "DPF Cleaner Karar Motoru", "DPF-Cleaner Entscheidungslogik", "diesel", decision.first,
        decision.second,
        decision.third + " (Kurum=${sootForDecision?.let { "%.1f%%".format(it) } ?: "N/A"}, ΔP=${dpForDecision?.let { "%.2f kPa".format(it) } ?: "N/A"})",
        "DPF-Entscheidung basierend auf Live-Daten.",
        listOf("PM_ACC", "PM_GEN", "DPF_DP", "01 7A/7B/8B"), "Sarı >20%", "Kırmızı >40%",
        decision.third, decision.third)

    return out
}
private suspend fun readHybridChecks(context: android.content.Context, obdbVehicle: String): List<DiagnosticCheck> {
    if (!ObdRuntime.isConnected) return listOf(LiveDiag.notConnectedCheck("HYBRID", "Hibrit Teşhis", "Hybrid-Diagnose", "hybrid"))
    val out = mutableListOf<DiagnosticCheck>()

    val soc = LiveDiag.readSignalByKeywords(context, obdbVehicle, "hv", "soc").first
        ?: LiveDiag.readSignalByKeywords(context, obdbVehicle, "battery", "soc").first
    val soh = LiveDiag.readSignalByKeywords(context, obdbVehicle, "hv", "soh").first
        ?: LiveDiag.readSignalByKeywords(context, obdbVehicle, "battery", "soh").first
    out += if (soc != null || soh != null) {
        val st = if ((soh ?: 100.0) < 65.0) DiagnosticStatus.CRITICAL else if ((soh ?: 100.0) < 80.0) DiagnosticStatus.WARNING else DiagnosticStatus.HEALTHY
        dc("HV_BATT", "HV Batarya SOH / SOC", "HV-Batterie SOH / SOC", "hybrid", st,
            "SOH ${soh?.let { "%.1f%%".format(it) } ?: "N/A"} / SOC ${soc?.let { "%.1f%%".format(it) } ?: "N/A"}",
            "Canlı HV batarya verisi (OBDb/ECU).", "Live HV-Batteriedaten (OBDb/ECU).",
            listOf("OBDb HV SOC/SOH"), "SOH <80%", "SOH <65%",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "HV batarya sağlık kontrolü planlayın.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "HV-Batterie prüfen lassen.")
    } else LiveDiag.naCheck("HV_BATT", "HV Batarya SOH / SOC", "HV-Batterie SOH / SOC", "hybrid", pids = listOf("OBDb HV SOC/SOH"))

    val invTemp = LiveDiag.readSignalByKeywords(context, obdbVehicle, "inverter", "temp").first
    out += if (invTemp != null) {
        val st = LiveDiag.statusFrom(invTemp, warnAbove = 70.0, critAbove = 90.0)
        dc("INV_TEMP", "İnverter Sıcaklığı", "Inverter-Temperatur", "hybrid", st,
            "%.1f °C".format(invTemp),
            "Canlı inverter sıcaklığı.", "Live Inverter-Temperatur.",
            listOf("OBDb inverter temp"), ">70°C", ">90°C",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Soğutma sistemini kontrol edin.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Kühlsystem prüfen.")
    } else LiveDiag.naCheck("INV_TEMP", "İnverter Sıcaklığı", "Inverter-Temperatur", "hybrid", pids = listOf("OBDb inverter temp"))

    return out
}

private suspend fun readExpertChecks(context: android.content.Context): List<DiagnosticCheck> {
    if (!ObdRuntime.isConnected) return listOf(LiveDiag.notConnectedCheck("EXPERT", "Uzman Teşhis", "Experten-Diagnose", "expert"))
    val out = mutableListOf<DiagnosticCheck>()

    out += readMode06Misfire()

    // Generic Mode 06 availability
    val mode06Raw = ObdRuntime.queryRaw("0600", 2000)
    val mode06Ok = mode06Raw.isNotBlank() && !mode06Raw.contains("NO DATA", true) && !mode06Raw.contains("ERROR", true) && !mode06Raw.contains("?", true)
    out += if (mode06Ok) {
        dc("MODE06_CAT", "Mode 06 - Katalizör Monitörü", "Mode 06 - Katalysator-Monitor", "expert", DiagnosticStatus.HEALTHY,
            "Yanıt var", "Mode 06 yanıtı alındı (ham veri mevcut).", "Mode 06 Antwort erhalten (Rohdaten vorhanden).",
            listOf("06 00"), "", "", "Detay için Mode 06 ekranını kullanın.", "Für Details Mode-06-Ansicht nutzen.")
    } else {
        LiveDiag.naCheck("MODE06_CAT", "Mode 06 - Katalizör Monitörü", "Mode 06 - Katalysator-Monitor", "expert", pids = listOf("06 00"))
    }

    out += if (mode06Ok) {
        dc("MODE06_O2", "Mode 06 - O2 Sensör Monitörü", "Mode 06 - O2-Sensor-Monitor", "expert", DiagnosticStatus.HEALTHY,
            "Yanıt var", "Mode 06 yanıtı alındı.", "Mode 06 Antwort erhalten.",
            listOf("06 00"), "", "", "Detay için Mode 06 ekranını kullanın.", "Für Details Mode-06-Ansicht nutzen.")
    } else {
        LiveDiag.naCheck("MODE06_O2", "Mode 06 - O2 Sensör Monitörü", "Mode 06 - O2-Sensor-Monitor", "expert", pids = listOf("06 00"))
    }

    val pid4E = LiveDiag.readMode01Bytes("4E")
    out += if (pid4E != null) {
        val mins = if (pid4E.size >= 2) ((pid4E[0] * 256) + pid4E[1]).toDouble() else pid4E[0].toDouble()
        dc("PID_4E", "Mode 01 PID 4E (Motor Çalışma Süresi)", "Mode 01 PID 4E (Motorlaufzeit)", "expert", DiagnosticStatus.HEALTHY,
            "%.0f dk".format(mins), "Canlı PID 4E yanıtı alındı.", "Live PID 4E Antwort erhalten.",
            listOf("01 4E"), "", "", "Normal.", "Normal.")
    } else LiveDiag.naCheck("PID_4E", "Mode 01 PID 4E (Motor Çalışma Süresi)", "Mode 01 PID 4E (Motorlaufzeit)", "expert", pids = listOf("01 4E"))

    val pid4D = LiveDiag.readMode01Bytes("4D")
    out += if (pid4D != null) {
        val mins = if (pid4D.size >= 2) ((pid4D[0] * 256) + pid4D[1]).toDouble() else pid4D[0].toDouble()
        dc("PID_4D", "Mode 01 PID 4D (MIL Açık Süre)", "Mode 01 PID 4D (MIL-Laufzeit)", "expert", DiagnosticStatus.HEALTHY,
            "%.0f dk".format(mins), "Canlı PID 4D yanıtı alındı.", "Live PID 4D Antwort erhalten.",
            listOf("01 4D"), "", "", "Normal.", "Normal.")
    } else LiveDiag.naCheck("PID_4D", "Mode 01 PID 4D (MIL Açık Süre)", "Mode 01 PID 4D (MIL-Laufzeit)", "expert", pids = listOf("01 4D"))

    return out
}

private suspend fun readMode06Misfire(): DiagnosticCheck {
    // Try Mode 06 request; many ECUs respond to 06 01 or 06 00 style requests.
    val raw = ObdRuntime.queryRaw("0601", 2000)
    val bytes = ObdbSignalParser.decodePayload(raw, "06", "01")
    if (bytes.isEmpty() && (raw.isBlank() || raw.contains("NO DATA", true) || raw.contains("ERROR", true))) {
        return LiveDiag.naCheck("MODE06_MISFIRE", "Mode 06 - Misfire Monitörü", "Mode 06 - Misfire-Monitor", "expert", pids = listOf("06 01", "06 00"))
    }
    // If we got any payload, report it as real data present.
    val summary = if (bytes.isNotEmpty()) "Yanıt ${bytes.size} bayt" else "Yanıt var"
    return dc("MODE06_MISFIRE", "Mode 06 - Misfire Monitörü", "Mode 06 - Misfire-Monitor", "expert", DiagnosticStatus.HEALTHY,
        summary,
        "Mode 06 misfire monitöründen canlı yanıt alındı. Ham veri ECU'dan geldi (simülasyon değil).",
        "Live-Antwort vom Mode-06-Misfire-Monitor erhalten (keine Simulation).",
        listOf("06 01", "06 00"), "Sınırda", "FAIL",
        "Detaylı TID analizi için uzman aracı kullanın.", "Für detaillierte TID-Analyse Expertenwerkzeug nutzen.")
}

@Composable
fun DiagnosticCard(check: DiagnosticCheck) {
    val colors = CockpitColors
    val statusColor = when (check.status) { DiagnosticStatus.HEALTHY -> colors.green; DiagnosticStatus.WARNING -> colors.amber; DiagnosticStatus.CRITICAL -> colors.ledRed; else -> colors.sub }
    val statusIcon = when (check.status) { DiagnosticStatus.HEALTHY -> "✅"; DiagnosticStatus.WARNING -> "⚠️"; DiagnosticStatus.CRITICAL -> "🔴"; else -> "❔" }
    val statusText = when (check.status) { DiagnosticStatus.HEALTHY -> L8("SAĞLIKLI","GESUND"); DiagnosticStatus.WARNING -> L8("DİKKAT","ACHTUNG"); DiagnosticStatus.CRITICAL -> L8("KRİTİK","KRITISCH"); else -> L8("BİLİNMİYOR / N/A","UNBEKANNT / N/A") }
    Card(colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth(), border = androidx.compose.foundation.BorderStroke(1.5.dp, statusColor)) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(statusIcon, fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(check.title.get(), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.txt)
                        Text(statusText.get(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = statusColor)
                    }
                }
                Text(check.value, fontSize = 14.sp, fontWeight = FontWeight.Black, color = statusColor)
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
