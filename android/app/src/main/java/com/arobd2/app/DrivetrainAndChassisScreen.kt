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
    var crankingSamples by remember { mutableStateOf(0) }
    var alternatorTestActive by remember { mutableStateOf(false) }
    var alternatorVoltage by remember { mutableStateOf<Double?>(null) }
    var alternatorSamples by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val obdbVehicle = Prefs.obdbVehicleName

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            ProHeader("⚙️ Şanzıman, Fren/ABS/ESP & Start-Stop", onBack)

            val tabs = listOf("Şanzıman", "Fren/ABS/ESP", "Start-Stop", "Tümü")
            Row(Modifier.fillMaxWidth().background(CockpitColors.panel), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                tabs.forEachIndexed { index, label ->
                    val selected = activeTab == index
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f).height(40.dp).background(if (selected) CockpitColors.header else Color.Transparent).clickable { activeTab = index }.padding(horizontal = 4.dp),
                        color = if (selected) CockpitColors.onHeader else CockpitColors.sub,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.sp,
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
                        val trans = readTransmissionChecks(context, obdbVehicle)
                        val brake = readBrakeChecks(context, obdbVehicle)
                        val startStop = buildStartStopChecks(crankingMinVoltage, alternatorVoltage)
                        scanResults = DrivetrainScanResult(trans, brake, startStop, trans + brake + startStop)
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
                    Text("🔍 TEŞHİS BAŞLAT (CANLI)", fontWeight = FontWeight.Black, fontSize = 14.sp, color = CockpitColors.onHeader)
                }
            }

            Spacer(Modifier.height(8.dp))

            if (activeTab == 2) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel), border = androidx.compose.foundation.BorderStroke(1.5.dp, if (crankingTestActive) CockpitColors.header else CockpitColors.line), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("⚡ Marş Motoru (Anlasser) Cranking Testi", fontWeight = FontWeight.Black, fontSize = 14.sp, color = CockpitColors.txt)
                            Text("Gerçek AT RV / 01 42 voltaj akışı ölçülür (5 sn). Sahte değer yok.", fontSize = 10.sp, color = CockpitColors.sub)
                            Spacer(Modifier.height(8.dp))
                            if (crankingMinVoltage != null) {
                                val v = crankingMinVoltage!!
                                val label = if (v > 10.2) "✅ SAĞLIKLI" else if (v >= 9.5) "⚠️ ZAYIF" else "🔴 KRİTİK"
                                val color = if (v > 10.2) CockpitColors.green else if (v >= 9.5) CockpitColors.amber else CockpitColors.ledRed
                                val desc = if (v > 10.2) "Akü/Marş sağlam (>10.2V)" else if (v >= 9.5) "Akü zayıflamış (9.5-10.2V)" else "Akü bitik/Marş aşırı akım (<9.5V)"
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("${"%.2f".format(v)} V", fontSize = 28.sp, fontWeight = FontWeight.Black, color = color)
                                        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
                                    }
                                    Text(desc, fontSize = 11.sp, color = CockpitColors.txt, modifier = Modifier.weight(1f).padding(start = 8.dp))
                                }
                                Text("Örnek sayısı: $crankingSamples", fontSize = 9.sp, color = CockpitColors.sub)
                            } else {
                                Text("Henüz ölçüm yok. Motoru çalıştırırken teste basın.", fontSize = 11.sp, color = CockpitColors.sub)
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    if (!crankingTestActive) {
                                        if (!ObdRuntime.isConnected) {
                                            Toast.makeText(context, "ECU Bağlı Değil", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        crankingTestActive = true
                                        crankingMinVoltage = null
                                        crankingSamples = 0
                                        scope.launch {
                                            val sample = withContext(Dispatchers.IO) { LiveDiag.sampleVoltage(durationMs = 5000L, intervalMs = 200L) }
                                            crankingMinVoltage = sample.min.takeIf { it.isFinite() }
                                            crankingSamples = sample.samples.size
                                            crankingTestActive = false
                                        }
                                    }
                                }, enabled = !crankingTestActive && ObdRuntime.isConnected, modifier = Modifier.weight(1f).height(44.dp), colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)) {
                                    Text(if (crankingTestActive) "Ölçülüyor (5 sn)..." else "▶ CRANKING TESTİ", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CockpitColors.onHeader)
                                }
                                OutlinedButton(onClick = { crankingMinVoltage = null; crankingSamples = 0 }, modifier = Modifier.weight(1f).height(44.dp)) {
                                    Text("Sıfırla", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                            Text("Talimat: Kontak AÇIK, motor KAPALI → Testi başlat → Motoru çalıştır (5 sn içinde)", fontSize = 9.sp, color = CockpitColors.sub)
                        }
                    }

                    Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel), border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("⚡ Alternatör Şarj Testi (Motor Çalışırken)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CockpitColors.txt)
                            Text("Gerçek AT RV / 01 42 voltaj akışı ölçülür (5 sn).", fontSize = 10.sp, color = CockpitColors.sub)
                            Spacer(Modifier.height(8.dp))
                            val volt = alternatorVoltage
                            if (volt != null) {
                                val label = if (volt in 13.8..14.6) "✅ NORMAL" else if (volt < 13.5) "🔴 ŞARJ YOK" else if (volt > 14.9) "🔴 AŞIRI ŞARJ" else "⚠️ SINIRDA"
                                val color = if (volt in 13.8..14.6) CockpitColors.green else if (volt < 13.5 || volt > 14.9) CockpitColors.ledRed else CockpitColors.amber
                                val desc = if (volt in 13.8..14.6) "Şarj sağlıklı (13.8-14.6V)" else if (volt < 13.5) "Alternatör şarj etmiyor (<13.5V)" else if (volt > 14.9) "Regülatör arızalı (>14.9V)" else "Sınırda, kontrol edin"
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("${"%.2f".format(volt)} V", fontSize = 28.sp, fontWeight = FontWeight.Black, color = color)
                                        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
                                    }
                                    Text(desc, fontSize = 11.sp, color = CockpitColors.txt, modifier = Modifier.weight(1f).padding(start = 8.dp))
                                }
                                Text("Örnek sayısı: $alternatorSamples (ortalama)", fontSize = 9.sp, color = CockpitColors.sub)
                            } else {
                                Text("Henüz ölçüm yok.", fontSize = 11.sp, color = CockpitColors.sub)
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = {
                                if (!alternatorTestActive) {
                                    if (!ObdRuntime.isConnected) {
                                        Toast.makeText(context, "ECU Bağlı Değil", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    alternatorTestActive = true
                                    alternatorVoltage = null
                                    alternatorSamples = 0
                                    scope.launch {
                                        val sample = withContext(Dispatchers.IO) { LiveDiag.sampleVoltage(durationMs = 5000L, intervalMs = 250L) }
                                        val avg = if (sample.samples.isNotEmpty()) sample.samples.average() else Double.NaN
                                        alternatorVoltage = avg.takeIf { it.isFinite() }
                                        alternatorSamples = sample.samples.size
                                        alternatorTestActive = false
                                    }
                                }
                            }, enabled = !alternatorTestActive && ObdRuntime.isConnected, modifier = Modifier.fillMaxWidth().height(44.dp), colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)) {
                                Text(if (alternatorTestActive) "Ölçülüyor (5 sn)..." else "▶ ALTERNATÖR TESTİ", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CockpitColors.onHeader)
                            }
                            Text("Ölçüm: Motor çalışırken, farlar/klima KAPALI, 2000 rpm civarı", fontSize = 9.sp, color = CockpitColors.sub)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (scanResults != null) {
                val list = when (activeTab) {
                    0 -> scanResults!!.transmissionChecks
                    1 -> scanResults!!.brakeChecks
                    2 -> scanResults!!.startStopChecks
                    else -> scanResults!!.allChecks
                }
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(list) { DiagnosticCard(it) }
                }
            } else if (ObdRuntime.isConnected && activeTab != 2) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔍", fontSize = 48.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Canlı ECU taraması için 'BAŞLAT' butonuna basın", color = CockpitColors.sub, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                }
            } else if (!ObdRuntime.isConnected) {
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
private fun ddc(id: String, titleTr: String, titleDe: String, category: String,
                status: DiagnosticStatus, value: String,
                detailTr: String, detailDe: String,
                pids: List<String> = emptyList(),
                warn: String = "", crit: String = "",
                recTr: String = "", recDe: String = "") =
    DrivetrainDiagnosticCheck(id, titleTr, titleDe, category, status, value, detailTr, detailDe, pids, warn, crit, recTr, recDe)

private fun dtcNa(id: String, tr: String, de: String, cat: String, pids: List<String> = emptyList(), reasonTr: String = "ECU Bağlı Değil veya bu modül desteklenmiyor (N/A).", reasonDe: String = "ECU nicht verbunden oder Modul nicht unterstützt (N/A).") =
    ddc(id, tr, de, cat, DiagnosticStatus.UNKNOWN, "N/A", reasonTr, reasonDe, pids, "", "", "Bağlantı/modül desteğini kontrol edin.", "Verbindung/Modulunterstützung prüfen.")

private suspend fun readTransmissionChecks(context: android.content.Context, obdbVehicle: String): List<DrivetrainDiagnosticCheck> {
    if (!ObdRuntime.isConnected) return listOf(dtcNa("TRANS_NA", "Şanzıman Teşhisi", "Getriebe-Diagnose", "transmission"))
    val out = mutableListOf<DrivetrainDiagnosticCheck>()
    LiveDiag.ensureObdb(context)
    val std = com.arobd2.app.data.obdb.ObdbRepository.standardSet(context)
    val veh = if (obdbVehicle.isNotBlank()) com.arobd2.app.data.obdb.ObdbRepository.vehicleSet(context, obdbVehicle) else null
    val vehItems = com.arobd2.app.data.obdb.ObdbRepository.sensorsOf(veh, com.arobd2.app.data.obdb.ObdbSource.VEHICLE, "veh:$obdbVehicle")
    val stdItems = com.arobd2.app.data.obdb.ObdbRepository.sensorsOf(std, com.arobd2.app.data.obdb.ObdbSource.STANDARD, "std:SAEJ1979")
    val all = vehItems + stdItems

    fun find(vararg kws: String, header: String? = null): com.arobd2.app.data.obdb.ObdbSensorItem? {
        val kw = kws.map { it.lowercase() }
        return all.firstOrNull { item ->
            (header == null || item.hdr.equals(header, true)) && run {
                val hay = (item.id + " " + item.name + " " + item.category + " " + item.command.parameter).lowercase()
                kw.all { hay.contains(it) }
            }
        } ?: all.firstOrNull { item ->
            (header == null || item.hdr.equals(header, true)) && run {
                val hay = (item.id + " " + item.name + " " + item.category).lowercase()
                kw.any { hay.contains(it) }
            }
        }
    }

    // TCM module probe
    val tcmOnline = ObdRuntime.modules["TCM"] ?: try {
        val raw = ObdRuntime.queryRaw("ATSH7E1", 800)
        val probe = ObdRuntime.queryRaw("0100", 1500)
        probe.contains("41 00", true) || probe.contains("7E9", true)
    } catch (_: Exception) { false }

    val atfItem = find("trans", "temp", header = "7E1") ?: find("atf", "temp") ?: find("transmission", "fluid")
    val atfVal = atfItem?.let { LiveDiag.readSignal(context, it) }
    out += if (atfVal != null) {
        val st = when {
            atfVal >= 130.0 -> DiagnosticStatus.CRITICAL
            atfVal >= 110.0 -> DiagnosticStatus.WARNING
            atfVal < 30.0 -> DiagnosticStatus.WARNING
            else -> DiagnosticStatus.HEALTHY
        }
        ddc("ATF_TEMP", "Şanzıman Yağı (ATF) Sıcaklığı / TCM 7E1", "Getriebeöl (ATF) Temperatur / TCM 7E1", "transmission", st,
            "%.1f °C".format(atfVal),
            "Canlı ATF sıcaklığı (7E1/OBDb).", "Live ATF-Temperatur (7E1/OBDb).",
            listOf("7E1", atfItem.command.toElmCommand()), "110 °C", "130 °C",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "ATF soğutma/seviye kontrol edin.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "ATF-Kühlung/Stand prüfen.")
    } else {
        dtcNa("ATF_TEMP", "Şanzıman Yağı (ATF) Sıcaklığı / TCM 7E1", "Getriebeöl (ATF) Temperatur / TCM 7E1", "transmission", listOf("7E1", "ATF temp"),
            "ATF sıcaklığı okunamadı. TCM (7E1) yanıt vermedi veya bu araç desteklemiyor (N/A).",
            "ATF-Temperatur nicht lesbar. TCM (7E1) keine Antwort oder nicht unterstützt (N/A).")
    }

    out += ddc("TCM_HEALTH", "TCM Sağlık / Modül Durumu", "TCM Gesundheit / Modul-Status", "transmission",
        if (tcmOnline) DiagnosticStatus.HEALTHY else DiagnosticStatus.WARNING,
        if (tcmOnline) "Çevrimiçi" else "Cevap Yok / N/A",
        if (tcmOnline) "TCM (7E1) canlı sorguya yanıt verdi." else "TCM (7E1) yanıt vermedi. Sigorta/kablo/modül kontrol edin.",
        if (tcmOnline) "TCM (7E1) antwortet." else "TCM (7E1) keine Antwort.",
        listOf("7E1"), "", "Cevap yok",
        if (tcmOnline) "TCM sağlıklı." else "TCM besleme ve CAN hattını kontrol edin.",
        if (tcmOnline) "TCM OK." else "TCM-Versorgung und CAN prüfen.")

    val gearItem = find("gear", header = "7E1") ?: find("gear")
    val gearVal = gearItem?.let { LiveDiag.readSignal(context, it) }
    out += if (gearVal != null) {
        ddc("GEAR_TCM", "Vites / TCM Verisi", "Gang / TCM-Daten", "transmission", DiagnosticStatus.HEALTHY,
            "Vites: ${"%.0f".format(gearVal)}",
            "Canlı vites/TCM verisi (7E1/OBDb).", "Live Gang-/TCM-Daten (7E1/OBDb).",
            listOf("7E1", gearItem.command.toElmCommand()), "", "", "Canlı veri okundu.", "Live-Daten gelesen.")
    } else {
        dtcNa("GEAR_TCM", "Vites / TCM Verisi", "Gang / TCM-Daten", "transmission", listOf("7E1"),
            "Vites/TCM verisi okunamadı (N/A).", "Gang-/TCM-Daten nicht lesbar (N/A).")
    }

    return out
}
private suspend fun readBrakeChecks(context: android.content.Context, obdbVehicle: String): List<DrivetrainDiagnosticCheck> {
    if (!ObdRuntime.isConnected) return listOf(dtcNa("BRAKE_NA", "ABS/ESP Teşhisi", "ABS/ESP-Diagnose", "brake"))
    val out = mutableListOf<DrivetrainDiagnosticCheck>()
    LiveDiag.ensureObdb(context)
    val std = com.arobd2.app.data.obdb.ObdbRepository.standardSet(context)
    val veh = if (obdbVehicle.isNotBlank()) com.arobd2.app.data.obdb.ObdbRepository.vehicleSet(context, obdbVehicle) else null
    val vehItems = com.arobd2.app.data.obdb.ObdbRepository.sensorsOf(veh, com.arobd2.app.data.obdb.ObdbSource.VEHICLE, "veh:$obdbVehicle")
    val stdItems = com.arobd2.app.data.obdb.ObdbRepository.sensorsOf(std, com.arobd2.app.data.obdb.ObdbSource.STANDARD, "std:SAEJ1979")
    val all = vehItems + stdItems

    fun find(vararg kws: String): com.arobd2.app.data.obdb.ObdbSensorItem? {
        val kw = kws.map { it.lowercase() }
        return all.firstOrNull { item ->
            val hay = (item.id + " " + item.name + " " + item.category + " " + item.command.parameter).lowercase()
            kw.all { hay.contains(it) }
        } ?: all.firstOrNull { item ->
            val hay = (item.id + " " + item.name + " " + item.category).lowercase()
            kw.any { hay.contains(it) }
        }
    }

    val absOnline = ObdRuntime.modules["ABS"] ?: false
    // Try a direct probe if modules not scanned
    val absProbe = if (!absOnline) {
        val raw = try { ObdRuntime.queryRaw("ATSH760", 600); ObdRuntime.queryRaw("0100", 1200) } catch (_: Exception) { "" }
        raw.contains("41 00", true) || raw.contains("768", true)
    } else true

    out += ddc("ABS_MODULE", "ABS/ESP Modül Durumu (760)", "ABS/ESP-Modul-Status (760)", "brake",
        if (absProbe) DiagnosticStatus.HEALTHY else DiagnosticStatus.WARNING,
        if (absProbe) "Çevrimiçi" else "Cevap Yok / N/A",
        if (absProbe) "ABS/ESP modülü (760) canlı sorguya yanıt verdi." else "ABS/ESP modülü (760) yanıt vermedi.",
        if (absProbe) "ABS/ESP-Modul (760) antwortet." else "ABS/ESP-Modul (760) keine Antwort.",
        listOf("760"), "", "Cevap yok",
        if (absProbe) "Modül sağlıklı." else "ABS sigortası/CAN hattını kontrol edin.",
        if (absProbe) "Modul OK." else "ABS-Sicherung/CAN prüfen.")

    suspend fun wheelCheck(id: String, tr: String, de: String, vararg kws: String): DrivetrainDiagnosticCheck {
        val item = find(*kws)
        val v = item?.let { LiveDiag.readSignal(context, it) }
        return if (v != null) {
            val st = if (v < 0) DiagnosticStatus.WARNING else DiagnosticStatus.HEALTHY
            ddc(id, tr, de, "brake", st, "%.1f km/h".format(v),
                "Canlı tekerlek hız sensörü değeri (760/OBDb).", "Live Raddrehzahlsensor (760/OBDb).",
                listOf("760", item.command.toElmCommand()), "Düzensiz", "Yok",
                "Canlı veri okundu.", "Live-Daten gelesen.")
        } else {
            dtcNa(id, tr, de, "brake", listOf("760"),
                "Tekerlek hız sensörü bu araçta desteklenmiyor veya okunamadı (N/A).",
                "Raddrehzahlsensor nicht unterstützt oder nicht lesbar (N/A).")
        }
    }

    out += wheelCheck("WHEEL_SPEED_FL", "Ön Sol Tekerlek Hız Sensörü", "Vorderes linkes Rad-Drehzahlsensor", "wheel", "front", "left")
    out += wheelCheck("WHEEL_SPEED_FR", "Ön Sağ Tekerlek Hız Sensörü", "Vorderes rechtes Rad-Drehzahlsensor", "wheel", "front", "right")
    out += wheelCheck("WHEEL_SPEED_RL", "Arka Sol Tekerlek Hız Sensörü", "Hinteres linkes Rad-Drehzahlsensor", "wheel", "rear", "left")
    out += wheelCheck("WHEEL_SPEED_RR", "Arka Sağ Tekerlek Hız Sensörü", "Hinteres rechtes Rad-Drehzahlsensor", "wheel", "rear", "right")

    // ABS C0xxx DTCs
    val absDtcs = try { LiveDiag.readDtcsForHeader("760") } catch (_: Exception) { emptyList() }
    val cCodes = absDtcs.filter { it.startsWith("C", true) }
    out += if (absDtcs.isNotEmpty()) {
        ddc("ABS_DTCS", "ABS/ESP Arıza Kodları (760)", "ABS/ESP-Fehlercodes (760)", "brake",
            if (cCodes.isNotEmpty()) DiagnosticStatus.WARNING else DiagnosticStatus.WARNING,
            absDtcs.joinToString(", "),
            "ABS/ESP modülünden canlı DTC okundu: ${absDtcs.joinToString(", ")}",
            "Live DTCs vom ABS/ESP-Modul: ${absDtcs.joinToString(", ")}",
            listOf("760", "Mode 03"), "", "",
            "Kodların nedenini giderin ve silip tekrar test edin.", "Ursache beheben, löschen und erneut testen.")
    } else {
        ddc("ABS_DTCS", "ABS/ESP Arıza Kodları (760)", "ABS/ESP-Fehlercodes (760)", "brake",
            if (absProbe) DiagnosticStatus.HEALTHY else DiagnosticStatus.UNKNOWN,
            if (absProbe) "Kod yok" else "N/A",
            if (absProbe) "ABS/ESP modülünde kayıtlı C0xxx/DTC bulunamadı (canlı sorgu)." else "ABS modülü yanıt vermediği için DTC okunamadı (N/A).",
            if (absProbe) "Keine gespeicherten DTCs im ABS/ESP-Modul." else "ABS-Modul keine Antwort, DTC nicht lesbar (N/A).",
            listOf("760", "Mode 03"), "", "", if (absProbe) "Normal." else "ABS bağlantısını kontrol edin.", if (absProbe) "Normal." else "ABS-Verbindung prüfen.")
    }

    return out
}

private fun buildStartStopChecks(crankingMin: Double?, alternatorAvg: Double?): List<DrivetrainDiagnosticCheck> {
    val out = mutableListOf<DrivetrainDiagnosticCheck>()
    out += if (crankingMin != null) {
        val st = when {
            crankingMin < 9.5 -> DiagnosticStatus.CRITICAL
            crankingMin < 10.2 -> DiagnosticStatus.WARNING
            else -> DiagnosticStatus.HEALTHY
        }
        ddc("CRANKING_VOLTAGE", "Marş (Anlasser) Voltaj Çökmesi", "Anlasser-Spannungseinbruch", "startstop", st,
            "Min %.2f V".format(crankingMin),
            "Canlı AT RV/01 42 ölçümü ile minimum marş voltajı.", "Live AT RV/01 42 Mindestspannung beim Anlassen.",
            listOf("AT RV", "01 42"), "9.5 V", "9.0 V",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Akü/marş motoru/kablo kontrol edin.",
            if (st == DiagnosticStatus.HEALTHY) "Normal." else "Batterie/Anlasser/Leitungen prüfen.")
    } else {
        ddc("CRANKING_VOLTAGE", "Marş (Anlasser) Voltaj Çökmesi", "Anlasser-Spannungseinbruch", "startstop", DiagnosticStatus.UNKNOWN,
            "N/A", "Henüz canlı ölçüm yapılmadı. Cranking testini çalıştırın.", "Noch keine Live-Messung. Cranking-Test starten.",
            listOf("AT RV", "01 42"), "9.5 V", "9.0 V", "Testi başlatın.", "Test starten.")
    }

    out += if (alternatorAvg != null) {
        val st = when {
            alternatorAvg < 13.5 || alternatorAvg > 14.9 -> DiagnosticStatus.CRITICAL
            alternatorAvg < 13.8 || alternatorAvg > 14.6 -> DiagnosticStatus.WARNING
            else -> DiagnosticStatus.HEALTHY
        }
        ddc("ALTERNATOR_CHARGE", "Alternatör Şarj Testi", "Lichtmaschine-Ladetest", "startstop", st,
            "%.2f V".format(alternatorAvg),
            "Canlı AT RV/01 42 ölçümü ile şarj voltajı (ortalama).", "Live AT RV/01 42 Ladespannung (Mittelwert).",
            listOf("AT RV", "01 42"), "<13.5 V", ">14.9 V",
            if (st == DiagnosticStatus.HEALTHY) "Şarj sağlıklı." else "Alternatör/regülatör/kayış kontrol edin.",
            if (st == DiagnosticStatus.HEALTHY) "Ladung in Ordnung." else "Lichtmaschine/Regler/Riemen prüfen.")
    } else {
        ddc("ALTERNATOR_CHARGE", "Alternatör Şarj Testi", "Lichtmaschine-Ladetest", "startstop", DiagnosticStatus.UNKNOWN,
            "N/A", "Henüz canlı ölçüm yapılmadı. Alternatör testini çalıştırın.", "Noch keine Live-Messung. Alternator-Test starten.",
            listOf("AT RV", "01 42"), "<13.5 V", ">14.9 V", "Testi başlatın.", "Test starten.")
    }
    return out
}

@Composable
fun DiagnosticCard(check: DrivetrainDiagnosticCheck) {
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

data class DrivetrainDiagnosticCheck(val id: String, val titleTr: String, val titleDe: String, val category: String, val status: DiagnosticStatus, val value: String, val detailTr: String, val detailDe: String, val relatedPids: List<String>, val thresholdWarn: String, val thresholdCritical: String, val recommendationTr: String, val recommendationDe: String) {
    val title: L8 get() = L8(titleTr, titleDe)
    val detail: L8 get() = L8(detailTr, detailDe)
    val recommendation: L8 get() = L8(recommendationTr, recommendationDe)
}
data class DrivetrainScanResult(val transmissionChecks: List<DrivetrainDiagnosticCheck>, val brakeChecks: List<DrivetrainDiagnosticCheck>, val startStopChecks: List<DrivetrainDiagnosticCheck>, val allChecks: List<DrivetrainDiagnosticCheck> = emptyList(), val timestamp: Long = System.currentTimeMillis())
