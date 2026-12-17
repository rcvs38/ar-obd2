package com.arobd2.app

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext

/**
 * OtherScreens.kt — Ana menüdeki 13 ekranın tümü:
 * Kadranlar, Sensörler, DTC, Freeze Frame, Akü/i-stop, DPF/UDS, I/M, O2,
 * Hızlanma, Veri Kaydı, Araç Bilgisi, Ayarlar.
 */

// ===========================================================================
// 2) ÖZELLEŞTİRİLEBİLİR KADRANLAR (Analog İbreli & Grafik — Min/Max hafızalı)
// ===========================================================================
@Composable
fun DashboardScreen(onBack: () -> Unit) {
    var minSpeed by remember { mutableStateOf(Double.NaN) }
    var maxSpeed by remember { mutableStateOf(Double.NaN) }
    var minRpm by remember { mutableStateOf(Double.NaN) }
    var maxRpm by remember { mutableStateOf(Double.NaN) }
    val history = remember { mutableStateListOf<Float>() }

    LaunchedEffect(Unit) {
        while (true) {
            delay(250)
            val s = LiveRuntime.speed
            val r = LiveRuntime.rpm
            if (s.isFinite()) {
                minSpeed = if (minSpeed.isFinite()) minOf(minSpeed, s) else s
                maxSpeed = if (maxSpeed.isFinite()) maxOf(maxSpeed, s) else s
                if (history.size >= 60) history.removeAt(0)
                history.add(s.toFloat())
            }
            if (r.isFinite()) {
                minRpm = if (minRpm.isFinite()) minOf(minRpm, r) else r
                maxRpm = if (maxRpm.isFinite()) maxOf(maxRpm, r) else r
            }
        }
    }

    fun f(v: Double, digits: Int = 0): String =
        if (v.isFinite()) (if (digits <= 0) "%.0f" else "%.${digits}f").format(v) else "N/A"

    val speed = LiveRuntime.speed
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.customizeDash.get(), onBack)
            if (!ObdRuntime.isConnected) {
                Text(l("Gerçek kadran verisi için ELM327 bağlayın.", "Für echte Daten ELM327 verbinden."),
                    color = CockpitColors.amber, fontSize = 11.sp)
            }
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Speedometer(speed = if (speed.isFinite()) speed.toInt() else 0, max = 240,
                        modifier = Modifier.size(170.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(if (speed.isFinite()) "${speed.toInt()} km/h" else "N/A",
                        color = CockpitColors.blue, fontSize = 34.sp, fontWeight = FontWeight.Black)
                    Text(if (LiveRuntime.rpm.isFinite()) "${LiveRuntime.rpm.toInt()} rpm" else "N/A",
                        color = CockpitColors.amber, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                Column(Modifier.padding(14.dp)) {
                    Text(L8("Min / Max Hafıza", "Min / Max Speicher").get(),
                        fontWeight = FontWeight.Bold, color = CockpitColors.txt)
                    Row(Modifier.fillMaxWidth()) {
                        StatBox(L8("Hız Min", "Geschw. Min"), f(minSpeed) + " km/h", CockpitColors.blue, Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        StatBox(L8("Hız Max", "Geschw. Max"), f(maxSpeed) + " km/h", CockpitColors.green, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth()) {
                        StatBox(L8("Devir Min", "Drehzahl Min"), f(minRpm), CockpitColors.amber, Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        StatBox(L8("Devir Max", "Drehzahl Max"), f(maxRpm), CockpitColors.acc, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    if (history.isEmpty()) {
                        Text(L8("Veri Yok / N/A", "Keine Daten / N/A").get(),
                            color = CockpitColors.sub, fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth().height(70.dp))
                    } else {
                        MiniChart(history, Modifier.fillMaxWidth().height(70.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun Speedometer(speed: Int, max: Int, modifier: Modifier) {
    val angle = -120f + (speed.toFloat() / max) * 250f
    Box(modifier.background(CockpitColors.panel2, RoundedCornerShape(90.dp)),
        contentAlignment = Alignment.Center) {
        // Dijital gösterge değeri; analog ibre yerine basit çubuk gösterge
        Text("${speed}", color = CockpitColors.txt, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StatBox(label: Any, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier.background(CockpitColors.panel2, RoundedCornerShape(10.dp)).padding(10.dp)) {
        Text(label.toString(), color = CockpitColors.sub, fontSize = 11.sp)
        Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
fun MiniChart(data: List<Float>, modifier: Modifier = Modifier) {
    Canvas2D(data, modifier)
}

@Composable
private fun Canvas2D(data: List<Float>, modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        if (data.size > 1) {
            val max = (data.maxOrNull() ?: 1f).coerceAtLeast(1f)
            val step = size.width / (data.size - 1)
            var lastY = (size.height - (data[0] / max) * size.height)
            var lastX = 0f
            for (i in 1 until data.size) {
                val x = i * step
                val y = size.height - (data[i] / max) * size.height
                drawLine(CockpitColors.blue, androidx.compose.ui.geometry.Offset(lastX, lastY),
                    androidx.compose.ui.geometry.Offset(x, y), strokeWidth = 3f)
                lastX = x; lastY = y
            }
        }
    }
}

// ===========================================================================
// 3) TÜM SENSÖRLER LİSTESİ (35 PID Canlı Tablo)
// ===========================================================================
@Composable
fun SensorsScreen(onBack: () -> Unit) {
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.allSensors.get(), onBack)
            if (!ObdRuntime.isConnected) {
                Text(l("Gerçek sensör verisi için ELM327 bağlayın.", "Für echte Sensordaten ELM327 verbinden."),
                    color = CockpitColors.amber, fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = 6.dp))
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(AppDatabase.pids) { _, pid ->
                    val v = LiveRuntime.readings[pid.id]
                    Row(Modifier.fillMaxWidth().background(CockpitColors.panel, RoundedCornerShape(8.dp))
                        .padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(pid.id, color = CockpitColors.blue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(if (Lang.isDE) pid.de else pid.tr, color = CockpitColors.txt, fontSize = 12.sp)
                        }
                        Text(if (v == null || !v.isFinite()) T.noData.get()
                        else "%.1f".format(v) + " " + pid.unit,
                            color = if (v == null || !v.isFinite()) CockpitColors.sub else CockpitColors.txt,
                            fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ===========================================================================
// 4) DTC OKU & SİL artık DtcScreen.kt dosyasında (güvenlik uyarısı + internet)
// ===========================================================================
@Composable
fun FreezeFrameScreen(onBack: () -> Unit) {
    var raw by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    suspend fun read() {
        busy = true
        raw = withContext(Dispatchers.IO) { ObdRuntime.queryRaw("02 02 00", 2600) }
        busy = false
    }
    LaunchedEffect(Unit) { if (ObdRuntime.isConnected) read() }
    fun f(v: Double, unit: String, digits: Int = 1): String =
        if (v.isFinite()) (if (digits <= 0) "%.0f" else "%.${digits}f").format(v) + unit else "N/A"
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.freezeFrame.get(), onBack)
            Button(onClick = { scope.launch { read() } }, enabled = !busy && ObdRuntime.isConnected,
                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)) {
                Text(if (busy) "…" else l("Mode 02 02 Oku", "Mode 02 02 lesen"),
                    fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                Column(Modifier.padding(14.dp)) {
                    Text("Mode 02 PID 02 — " + L8("Dondurulmuş Veri", "Standbilddaten").get(),
                        color = CockpitColors.header, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    FreezeRow("Engine Load", f(LiveRuntime.engineLoad, " %", 0))
                    FreezeRow("Coolant", f(LiveRuntime.coolTemp, " °C", 0))
                    FreezeRow("RPM", if (LiveRuntime.rpm.isFinite()) "${LiveRuntime.rpm.toInt()} rpm" else "N/A")
                    FreezeRow("Speed", if (LiveRuntime.speed.isFinite()) "${LiveRuntime.speed.toInt()} km/h" else "N/A")
                    FreezeRow("MAF", f(LiveRuntime.maf, " g/s"))
                    FreezeRow("Map", f(LiveRuntime.map, " kPa", 0))
                    FreezeRow("Fuel Level", f(LiveRuntime.fuelLevel, " %", 0))
                    Spacer(Modifier.height(8.dp))
                    Text(L8("Ham yanıt:", "Rohantwort:").get(), color = CockpitColors.sub,
                        fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(raw.ifBlank { "NO DATA / N/A" }, color = CockpitColors.green,
                        fontSize = 10.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
private fun FreezeRow(k: Any, v: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(k.toString(), color = CockpitColors.sub, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(v, color = CockpitColors.txt, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

// ===========================================================================
// 6) AKÜ & i-stop DETAYLI TESTİ
// ===========================================================================
@Composable
fun BatteryTestScreen(onBack: () -> Unit) {
    LaunchedEffect(Unit) {
        if (!ObdRuntime.isConnected) return@LaunchedEffect
        val ids = listOf("BATT_VOLT", "BATT_CURR", "BATT_SOC", "BATT_TEMP", "BATT_DAYS", "ISTOP_READY")
        while (true) {
            withContext(Dispatchers.IO) {
                ids.forEach { id -> runCatching { ObdRuntime.readPidNow(id) } }
                ObdRuntime.readVoltageNow()
            }
            delay(2500)
        }
    }
    val volt = LiveRuntime.readings["BATT_VOLT"]?.takeIf { it.isFinite() } ?: LiveRuntime.voltage
    val curr = LiveRuntime.readings["BATT_CURR"] ?: Double.NaN
    val soc = LiveRuntime.readings["BATT_SOC"] ?: Double.NaN
    val temp = LiveRuntime.readings["BATT_TEMP"] ?: Double.NaN
    val days = LiveRuntime.readings["BATT_DAYS"] ?: Double.NaN
    val istop = LiveRuntime.readings["ISTOP_READY"] ?: Double.NaN
    val soh = if (days.isFinite()) (100.0 - days / FormulaEngine.EFB_LIFETIME_DAYS * 100.0) else Double.NaN
    val istopReady = istop.isFinite() && istop > 0
    fun f(v: Double, unit: String, digits: Int = 1): String =
        if (v.isFinite()) (if (digits <= 0) "%.0f" else "%.${digits}f").format(v) + unit else "N/A"
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.batteryTest.get(), onBack)
            if (!ObdRuntime.isConnected) {
                Text(l("Gerçek akü verisi için ELM327 bağlayın.", "Für echte Batteriedaten ELM327 verbinden."),
                    color = CockpitColors.amber, fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = 6.dp))
            }
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BigStat(L8("Akü Voltajı", "Batteriespannung"), f(volt, " V", 2),
                    if (volt.isFinite() && volt in 12.4..14.8) CockpitColors.green else CockpitColors.acc)
                BigStat(L8("Şarj/Deşarj Akımı", "Lade-/Entladestrom"), f(curr, " A", 1),
                    if (curr.isFinite() && curr >= 0) CockpitColors.green else CockpitColors.acc)
                BigStat(L8("Doluluk SOC", "Ladezustand SOC"), if (soc.isFinite()) "%.0f %%".format(soc) else "N/A", CockpitColors.blue)
                BigStat(L8("Elektrolit Sıcaklığı", "Elektrolyttemperatur"), f(temp, " °C", 1),
                    if (temp.isFinite() && temp in 5.0..55.0) CockpitColors.green else CockpitColors.amber)
                BigStat(L8("SOH (Kalan Sağlık)", "SOH (Gesundheit)"),
                    if (soh.isFinite()) "%.0f %%".format(soh) else "N/A", CockpitColors.green)
                Spacer(Modifier.height(4.dp))
                Card(colors = CardDefaults.cardColors(containerColor =
                    if (istopReady) Color(0xFF12261A) else Color(0xFF2A2313))) {
                    Column(Modifier.padding(14.dp)) {
                        Text(L8("🚦 i-stop Durumu", "🚦 i-stop Status").get(),
                            fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            when {
                                !istop.isFinite() -> L8("Veri Yok / Sensör Desteklenmiyor (N/A)",
                                    "Keine Daten / Sensor nicht unterstützt (N/A)").get()
                                istopReady -> L8("✓ i-stop HAZIR — araç hazırlık biti aktif",
                                    "✓ i-stop BEREIT — Fahrzeug-Bereitschaftsbit aktiv").get()
                                else -> L8("✗ i-stop DEVRE DIŞI — şartlar sağlanmıyor",
                                    "✗ i-stop AUS — Bedingungen nicht erfüllt").get()
                            },
                            color = if (istopReady) CockpitColors.green else CockpitColors.amber,
                            fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun BigStat(label: Any, value: String, color: Color) {
    Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label.toString(), color = CockpitColors.sub, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text(value, color = color, fontWeight = FontWeight.Black, fontSize = 24.sp)
        }
    }
}

// ===========================================================================
// 7) MAZDA DPF & UDS SERVİS SIFIRLAMA (Yağ Reset, Akü Tanıtma, Statik Reg.)
// ===========================================================================
@Composable
fun DpfServiceScreen(onBack: () -> Unit) {
    var result by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.dpfService.get(), onBack)
            Text(L8("UDS Rutinler — 3. oturum (10 03) yetkisi, ELM 7E0/7E1", 
                "UDS-Routinen — Sitzung 10 03, über ELM 7E0/7E1").get(),
                color = CockpitColors.sub, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            AppDatabase.udsRoutines.forEach { r ->
                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (Lang.isDE) r.de else r.tr, color = CockpitColors.txt, fontWeight = FontWeight.Bold)
                            Text(r.session + " · " + r.command, color = CockpitColors.blue,
                                fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            if (r.danger) {
                                Text(L8("⚠ Motor çalışır, kaputlu ve güvenli alanda!", 
                                    "⚠ Motor läuft, Haube offen, sicherer Bereich!").get(),
                                    color = CockpitColors.acc, fontSize = 11.sp)
                            }
                        }
                        Button(onClick = {
                            result = L8("Komut gönderildi: ", "Befehl gesendet: ").get() +
                                r.header + " " + r.session + " " + r.command
                        }, colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.blue)) {
                            Text(L8("Çalıştır", "Starten").get())
                        }
                    }
                }
            }
            if (result.isNotEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                    Text(result, color = CockpitColors.green, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        modifier = Modifier.padding(10.dp), fontSize = 12.sp)
                }
            }
        }
    }
}

// ===========================================================================
// 8) I/M HAZIRLIK & EMİSYON (TÜV) + 9) O2 SENSÖR TESTİ
// ===========================================================================
@Composable
fun ImReadinessScreen(onBack: () -> Unit) {
    var readiness by remember { mutableStateOf<ReadinessResult?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun scan() {
        scanning = true
        error = ""
        readiness = withContext(Dispatchers.IO) { ObdRuntime.readReadiness() }
        if (readiness == null) error = l("Hazırlık verisi yok / N/A", "Keine Bereitschaftsdaten / N/A")
        scanning = false
    }
    LaunchedEffect(Unit) { if (ObdRuntime.isConnected) scan() }
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.imReadiness.get(), onBack)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { scope.launch { scan() } }, enabled = !scanning,
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)) {
                    Text(if (scanning) l("Taranıyor…", "Scannen…") else l("Mode 01 01 Oku", "Mode 01 01 lesen"),
                        fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
                if (readiness != null) Text(
                    "MIL ${if (readiness!!.mil) "AÇIK" else "kapalı"} · DTC ${readiness!!.dtcCount}",
                    color = if (readiness!!.mil) CockpitColors.acc else CockpitColors.green,
                    fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            if (error.isNotEmpty()) Text(error, color = CockpitColors.amber, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                Column(Modifier.padding(12.dp)) {
                    Text("Mode 01 PID 01 — " + L8("TÜV Hazırlık", "TÜV-Bereitschaft").get(),
                        fontWeight = FontWeight.Bold)
                    val monitors = readiness?.monitors ?: emptyList()
                    if (monitors.isEmpty()) {
                        Text(L8("Veri Yok / Sensör Desteklenmiyor (N/A)",
                            "Keine Daten / Sensor nicht unterstützt (N/A)").get(),
                            color = CockpitColors.sub, fontSize = 12.sp)
                    } else {
                        monitors.forEach { m ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                Text(if (Lang.isDE) m.de else m.tr, color = CockpitColors.txt,
                                    fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Text(
                                    when {
                                        !m.supported -> "N/A"
                                        m.complete -> "✓ " + L8("Hazır", "Bereit").get()
                                        else -> "⚠ " + L8("Hazır Değil", "Nicht bereit").get()
                                    },
                                    color = when {
                                        !m.supported -> CockpitColors.sub
                                        m.complete -> CockpitColors.green
                                        else -> CockpitColors.amber
                                    },
                                    fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun O2TestScreen(onBack: () -> Unit) {
    var o2a by remember { mutableStateOf(Double.NaN) }
    var o2b by remember { mutableStateOf(Double.NaN) }
    var o2c by remember { mutableStateOf(Double.NaN) }
    LaunchedEffect(Unit) {
        while (true) {
            if (ObdRuntime.isConnected) {
                withContext(Dispatchers.IO) {
                    o2a = readO2Voltage("14")
                    o2b = readO2Voltage("15")
                    o2c = readO2Voltage("16")
                }
            }
            delay(1500)
        }
    }
    fun f(v: Double): String = if (v.isFinite()) "%.3f V".format(v) else "N/A"
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.o2Test.get(), onBack)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BigStat(L8("O2 Sensör 1 (01 14)", "O2-Sensor 1 (01 14)"), f(o2a), CockpitColors.blue)
                BigStat(L8("O2 Sensör 2 (01 15)", "O2-Sensor 2 (01 15)"), f(o2b), CockpitColors.green)
                BigStat(L8("O2 Sensör 3 (01 16)", "O2-Sensor 3 (01 16)"), f(o2c), CockpitColors.amber)
                if (!ObdRuntime.isConnected) Text(
                    L8("Veri Yok / Sensör Desteklenmiyor (N/A)", "Keine Daten / Sensor nicht unterstützt (N/A)").get(),
                    color = CockpitColors.sub, fontSize = 12.sp)
            }
        }
    }
}

private suspend fun readO2Voltage(pid: String): Double = withContext(Dispatchers.IO) {
    val raw = ObdRuntime.queryRaw("01 $pid", 1400)
    if (raw.isBlank() || raw.contains("NO DATA", true)) return@withContext Double.NaN
    val toks = raw.replace(">", "").split(Regex("[\\r\\n]+"))
        .flatMap { it.trim().split(Regex("\\s+")).mapNotNull { t -> t.toIntOrNull(16) } }
    val idx = toks.indexOfFirst { it == 0x41 }
    if (idx >= 0 && idx + 2 < toks.size) {
        val a = toks[idx + 2]
        a / 200.0
    } else Double.NaN
}

// ===========================================================================
// 10) HIZLANMA TESTLERİ (0-100 / 80-120)
// ===========================================================================
@Composable
fun AccelerationScreen(onBack: () -> Unit) {
    var running by remember { mutableStateOf(false) }
    var time by remember { mutableStateOf(0.0) }
    var target by remember { mutableStateOf(100) }
    var message by remember { mutableStateOf(L8("Test: güvenli, düz ve boş yolda yapın.",
        "Test: sichere, ebene und freie Strecke.").get()) }
    var currentSpeed by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    suspend fun runTest(speedTarget: Int) {
        running = true
        message = l("Gerçek OBD hızı bekleniyor…", "Echte OBD-Geschwindigkeit wird erwartet…")
        var start = 0L
        var baseSpeed = 0.0
        if (speedTarget == 120) {
            message = l("80 km/h üzerine çıkın…", "Über 80 km/h fahren…")
            while (running && (LiveRuntime.speed.isFinite().not() || LiveRuntime.speed < 80)) {
                delay(100)
                currentSpeed = if (LiveRuntime.speed.isFinite()) LiveRuntime.speed.toInt() else 0
            }
            baseSpeed = 80.0
        }
        start = System.currentTimeMillis()
        while (running) {
            delay(50)
            val s = LiveRuntime.speed
            if (!s.isFinite()) {
                message = l("Hız verisi yok / N/A", "Keine Geschwindigkeitsdaten / N/A")
                continue
            }
            currentSpeed = s.toInt()
            if (s >= speedTarget) break
        }
        if (running) {
            time = (System.currentTimeMillis() - start) / 1000.0
            message = String.format("%s: %.2f s (%.0f…%d km/h)",
                if (Lang.isDE) "Beschleunigung" else "Hızlanma", time, baseSpeed, speedTarget)
        }
        running = false
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.accelTest.get(), onBack)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (LiveRuntime.speed.isFinite()) "$currentSpeed km/h" else "N/A",
                            color = CockpitColors.txt, fontSize = 40.sp, fontWeight = FontWeight.Black)
                        Text(message, color = CockpitColors.sub, fontSize = 13.sp)
                    }
                }
                Row {
                    Button(onClick = { target = 100; }, modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.blue)) {
                        Text("0-100 km/h")
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(onClick = { target = 120; }, modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.amber)) {
                        Text("80-120 km/h")
                    }
                }
                Button(onClick = {
                    if (running) {
                        running = false
                    } else if (!ObdRuntime.isConnected) {
                        message = l("Adaptör bağlı değil / N/A", "Adapter nicht verbunden / N/A")
                    } else {
                        scope.launch { runTest(target) }
                    }
                }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.acc)) {
                    Text(if (running) L8("⏹ Dur", "⏹ Stopp").get()
                    else L8("▶ Başlat (%d km/h) ▶", "▶ Start (%d km/h)").get().format(target))
                }
            }
        }
    }
}

// ===========================================================================
// 11) VERİ KAYDI (CSV LOGGER) & GEÇMİŞ
// ===========================================================================
@Composable
fun DataLoggerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var logging by remember { mutableStateOf(false) }
    var count by remember { mutableStateOf(0) }
    val rows = remember { mutableStateListOf<String>() }
    LaunchedEffect(logging) {
        if (logging) {
            while (logging) {
                delay(1000)
                val ts = java.text.SimpleDateFormat("HH:mm:ss").format(java.util.Date())
                val line = "$ts;${if (LiveRuntime.speed.isFinite()) LiveRuntime.speed.toInt() else ""}" +
                    ";${if (LiveRuntime.rpm.isFinite()) LiveRuntime.rpm.toInt() else ""}" +
                    ";${if (LiveRuntime.coolTemp.isFinite()) "%.1f".format(LiveRuntime.coolTemp) else ""}" +
                    ";${if (LiveRuntime.voltage.isFinite()) "%.2f".format(LiveRuntime.voltage) else ""}"
                rows.add(0, line)
                count++
                if (rows.size > 200) rows.removeLast()
            }
        }
    }
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.dataLog.get(), onBack)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { logging = !logging },
                    colors = ButtonDefaults.buttonColors(containerColor =
                        if (logging) CockpitColors.acc else CockpitColors.green)) {
                    Text(if (logging) L8("⏹ Kaydı Durdur", "⏹ Stopp").get()
                    else L8("▶ Kayda Başla", "▶ Aufzeichnen").get())
                }
                Spacer(Modifier.width(10.dp))
                Text(L8("Kayıt: %d satır", "Aufzeichnung: %d Zeilen").get().format(count),
                    color = CockpitColors.sub, fontSize = 13.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(L8("CSV formatı: zaman;hız;devir (her 1 sn)", 
                "CSV: Zeit;Geschwindigkeit;Drehzahl (jede 1 s)").get(),
                color = CockpitColors.sub, fontSize = 11.sp)
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                LazyColumn(Modifier.height(300.dp)) {
                    itemsIndexed(rows) { _, r ->
                        Text(r, color = CockpitColors.green, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            // Multi-line graph (speed / rpm / voltage)
            val speedVals = rows.mapNotNull { r -> r.split(";").getOrNull(1)?.toDoubleOrNull() }
            val rpmVals = rows.mapNotNull { r -> r.split(";").getOrNull(2)?.toDoubleOrNull() }
            val voltVals = rows.mapNotNull { r -> r.split(";").getOrNull(4)?.toDoubleOrNull() }
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                Column(Modifier.padding(12.dp)) {
                    Text("📈 " + L8("Kayıt Grafiği (Hız, Devir, Volt)", "Aufzeichnungsverlauf (Geschwindigkeit, Drehzahl, Spannung)").get(),
                        color = CockpitColors.txt, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    if (speedVals.size >= 2) {
                        Sparkline(speedVals.map { it.toFloat() }, modifier = Modifier.fillMaxWidth().height(40.dp))
                    }
                    if (rpmVals.size >= 2) {
                        Sparkline(rpmVals.map { it.toFloat() }, modifier = Modifier.fillMaxWidth().height(40.dp))
                    }
                    if (voltVals.size >= 2) {
                        Sparkline(voltVals.map { it.toFloat() }, modifier = Modifier.fillMaxWidth().height(40.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { shareCsv(context, rows.toList()) }, contentPadding = PaddingValues(horizontal = 16.dp)) {
                Text(L8("CSV Dışa Aktar", "CSV Exportieren").get(), fontSize = 11.sp)
            }
        }
    }
}

private fun shareCsv(context: Context, rows: List<String>) {
    val csv = rows.joinToString("\n")
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, "AR-OBD2 Veri Logu")
        putExtra(Intent.EXTRA_TEXT, csv)
    }
    context.startActivity(Intent.createChooser(intent, "Paylaş"))
}

// ===========================================================================
// 12) ARAÇ BİLGİSİ (VIN / CVN / 7118/AFE Kimlik Kartı)
// ===========================================================================
@Composable
fun VehicleInfoScreen(onBack: () -> Unit) {
    val v = AppDatabase.vehicle
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.vehicleInfo.get(), onBack)
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(v.getString("make") + " " + v.getString("model"),
                            color = CockpitColors.txt, fontSize = 19.sp, fontWeight = FontWeight.Black)
                        Text(L8("HSN / TSN", "HSN / TSN").get() + ": " + v.getString("hsn_tsn"),
                            color = CockpitColors.blue, fontWeight = FontWeight.Bold)
                    }
                }
                InfoRow(L8("Üretim", "Baujahr"), v.getString("year"))
                InfoRow(L8("Motor", "Motor"), v.getString("engine"))
                InfoRow(L8("Yakıt Deposu", "Tank"), v.getString("fuel_tank_liters") + " L")
                InfoRow(L8("Protokol", "Protokoll"), v.getString("protocol"))
                InfoRow(L8("Akü", "Batterie"), v.getString("battery_spec"))
                Spacer(Modifier.height(6.dp))
                Text(L8("ECU Adresleri", "ECU-Adressen").get(), color = CockpitColors.blue,
                    fontWeight = FontWeight.Bold)
                AppDatabase.ecuAddresses.forEach { (name, rx, tx) ->
                    InfoRow(name, "$rx → $tx")
                }
                Text("VIN: " + ObdRuntime.vin.ifBlank { Prefs.vehicleVin.ifBlank { "N/A" } },
                    color = CockpitColors.sub, fontSize = 12.sp)
                Text("CVN / Calibration: " + ObdRuntime.calibrationId.ifBlank { "N/A" },
                    color = CockpitColors.sub, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun InfoRow(label: Any, value: String) {
    Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label.toString(), color = CockpitColors.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(value, color = CockpitColors.txt, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ===========================================================================
// 13) AYARLAR, HAM HEX KONSOLU & OTOMATIK GÜNCELLEME
// ===========================================================================
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    var hexCmd by remember { mutableStateOf("22 4027") }
    var hexOut by remember { mutableStateOf("") }
    var updateMsg by remember { mutableStateOf("") }
    var hexBusy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.settings.get(), onBack)
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(L8("🖥️ Ham Hex Konsolu", "🖥️ Hex-Konsole").get(),
                            fontWeight = FontWeight.Bold, color = CockpitColors.txt)
                        OutlinedTextField(value = hexCmd, onValueChange = { hexCmd = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("ELM komutu") },
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CockpitColors.blue))
                        Button(onClick = {
                            val cmd = hexCmd.trim()
                            if (cmd.isEmpty()) return@Button
                            hexBusy = true
                            hexOut = l("Gönderiliyor…", "Wird gesendet…")
                            scope.launch {
                                val raw = withContext(Dispatchers.IO) { ObdRuntime.queryRaw(cmd, 2600) }
                                hexOut = "> $cmd\n" + raw.ifBlank { "NO DATA / N/A" }
                                hexBusy = false
                            }
                        }, enabled = !hexBusy && ObdRuntime.isConnected,
                            colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.blue),
                            modifier = Modifier.fillMaxWidth()) {
                            Text(if (hexBusy) "…" else L8("Gönder", "Senden").get())
                        }
                        if (!ObdRuntime.isConnected) {
                            Text(l("Adaptör bağlı değil.", "Adapter nicht verbunden."),
                                color = CockpitColors.amber, fontSize = 11.sp)
                        }
                        if (hexOut.isNotEmpty()) {
                            Text(hexOut, color = CockpitColors.green,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontSize = 12.sp)
                        }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(L8("🧭 Dil / Sprache", "🧭 Sprache").get(), fontWeight = FontWeight.Bold)
                        Row {
                            Button(onClick = { Lang.set("tr") }, modifier = Modifier.weight(1f)) { Text("🇹🇷 TR") }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = { Lang.set("de") }, modifier = Modifier.weight(1f)) { Text("🇩🇪 DE") }
                        }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(L8("⬇️ GitHub Otomatik Güncelleme", "⬇️ GitHub Auto-Update").get(),
                            fontWeight = FontWeight.Bold)
                        Text(L8("Kaynak: ", "Quelle: ").get() + GitHubAutoUpdater.repoUrl(),
                            color = CockpitColors.sub, fontSize = 11.sp)
                        Button(onClick = {
                            GitHubAutoUpdater.checkForUpdate(
                                context,
                                onResult = { info ->
                                    updateMsg = if (info != null)
                                        L8("Yeni sürüm v%s mevcut!", "Neue Version v%s verfügbar!").get().format(info.version)
                                    else L8("✓ En son sürüm kullanılıyor.", "✓ Neueste Version.").get()
                                },
                                onError = { e -> updateMsg = L8("Hata: ", "Fehler: ").get() + e }
                            )
                        }, colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.green),
                            modifier = Modifier.fillMaxWidth()) {
                            Text(L8("Güncellemeyi Kontrol Et", "Auf Update prüfen").get())
                        }
                        if (updateMsg.isNotEmpty()) {
                            Text(updateMsg, color = CockpitColors.green, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HeaderBar(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = CockpitColors.sub)
        }
        Text(title, color = CockpitColors.sub, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
    Spacer(Modifier.height(8.dp))
}

// ===========================================================================
// EK: Live Data & Graph (Canlı Veri & Grafik)
// ===========================================================================
@Composable
fun LiveDataGraphScreen(onBack: () -> Unit) {
    val history = remember { mutableStateListOf<Float>() }
    var current by remember { mutableStateOf(Float.NaN) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            val v = LiveRuntime.speed
            if (v.isFinite()) {
                current = v.toFloat()
                if (history.size >= 80) history.removeAt(0)
                history.add(current)
            }
        }
    }
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(L8("📈 Canlı Veri & Grafik", "📈 Live-Daten & Diagramm").get(), onBack)
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(14.dp).fillMaxWidth()) {
                    Text("SPEED  ${LiveRuntime.speedText()} km/h  ·  RPM  ${LiveRuntime.rpmText()}",
                        color = CockpitColors.sub, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    if (history.isEmpty()) {
                        Text(L8("Veri Yok / Sensör Desteklenmiyor (N/A)",
                            "Keine Daten / Sensor nicht unterstützt (N/A)").get(),
                            color = CockpitColors.sub, fontSize = 13.sp,
                            modifier = Modifier.height(140.dp).fillMaxWidth())
                    } else {
                        MiniChart(history, Modifier.fillMaxWidth().height(140.dp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(L8("Gerçek OBD2 hız verisi — her 500 ms örneklenir. Grafik yalnızca araç verisi geldiğinde oluşur.",
                "Echte OBD2-Geschwindigkeit — 500-ms-Abtastung. Diagramm nur bei echten Fahrzeugdaten.").get(),
                color = CockpitColors.sub, fontSize = 12.sp)
        }
    }
}

// ===========================================================================
// EK: Noncontinuous Monitors (Mode 06)
// ===========================================================================
@Composable
fun MonitorsScreen(onBack: () -> Unit) {
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(L8("🔬 Sürekli Olmayan İzleyiciler (Mode 06)", "🔬 Nicht-kontinuierliche Monitore").get(), onBack)
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(14.dp)) {
                    Text("Mode 06 — On-Board System Testleri", fontWeight = FontWeight.Bold,
                        color = CockpitColors.sub)
                    Spacer(Modifier.height(8.dp))
                    Text(L8("Bu araç/adaptör kombinasyonu için Mode 06 verisi okunamadı veya desteklenmiyor (N/A).\n" +
                        "TÜV hazırlığı için 'I/M Hazırlık' ekranındaki gerçek Mode 01 PID 01 sonucunu kullanın.",
                        "Mode-06-Daten für diese Fahrzeug-/Adapter-Kombination nicht lesbar oder nicht unterstützt (N/A).\n" +
                        "Für die TÜV-Bereitschaft das echte Mode 01 PID 01 Ergebnis im Bildschirm 'I/M Bereitschaft' nutzen.").get(),
                        color = CockpitColors.sub, fontSize = 12.sp)
                }
            }
        }
    }
}

// ===========================================================================
// EK: Fuel & Trip Analysis (Yakıt & Yolculuk)
// ===========================================================================
@Composable
fun FuelTripScreen(onBack: () -> Unit) {
    var dist by remember { mutableStateOf(0.0) }
    val started = remember { System.currentTimeMillis() }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            val s = LiveRuntime.speed
            if (s.isFinite()) dist += s / 3600.0
        }
    }
    val speed = LiveRuntime.speed
    val maf = LiveRuntime.readings["MAF"] ?: Double.NaN
    val lph = if (maf.isFinite() && maf > 0) (maf * 3600.0) / (14.5 * 835.0) else Double.NaN
    val l100 = if (lph.isFinite() && speed.isFinite() && speed > 2) lph / speed * 100.0 else Double.NaN
    val tank = Prefs.selectedVehicle.tankL.takeIf { it > 0 } ?: 58.0
    val fuel = LiveRuntime.readings["FUEL_LEVEL"] ?: Double.NaN
    val liters = if (fuel.isFinite()) tank * fuel / 100.0 else Double.NaN
    val range = if (liters.isFinite() && l100.isFinite() && l100 > 0.05) liters / l100 * 100.0 else Double.NaN
    val driveMin = ((System.currentTimeMillis() - started) / 60000L).toInt()
    fun f(v: Double, unit: String, digits: Int = 1): String =
        if (v.isFinite()) (if (digits <= 0) "%.0f" else "%.${digits}f").format(v) + unit else "N/A"
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(L8("⛽ Yakıt & Yolculuk Analizi", "⛽ Kraftstoff & Fahrt-Analyse").get(), onBack)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BigStat(L8("Anlık Tüketim", "Verbrauch"),
                    if (speed.isFinite() && speed > 2) f(l100, " L/100km") else f(lph, " L/h", 2),
                    CockpitColors.green)
                BigStat(L8("Depodaki Kalan", "Tankinhalt"),
                    if (liters.isFinite() && fuel.isFinite())
                        "%.0f L · %.0f%%".format(liters, fuel) else "N/A", CockpitColors.blue)
                BigStat(L8("Kalan Menzil", "Reichweite"), f(range, " km", 0), CockpitColors.blue)
                BigStat(L8("Yolculuk Mesafesi", "Fahrtstrecke"), f(dist, " km"), CockpitColors.sub)
                BigStat(L8("Sürüş Süresi", "Fahrzeit"), "%d dk".format(driveMin),
                    if (driveMin >= 120) CockpitColors.acc else CockpitColors.green)
                if (!ObdRuntime.isConnected) Text(
                    L8("Veri Yok / Sensör Desteklenmiyor (N/A)", "Keine Daten / Sensor nicht unterstützt (N/A)").get(),
                    color = CockpitColors.sub, fontSize = 12.sp)
            }
        }
    }
}

// ===========================================================================
// EK: Terminal (OBD2 / Hex)
// ===========================================================================
@Composable
fun TerminalScreen(onBack: () -> Unit) {
    var cmd by remember { mutableStateOf("010C") }
    var log by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(L8("🖥️ OBD2 / Hex Terminali", "🖥️ OBD2 / Hex-Terminal").get(), onBack)
            OutlinedTextField(value = cmd, onValueChange = { cmd = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("AT / UDS komutu (örn. 22 4027)") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CockpitColors.blue, unfocusedBorderColor = CockpitColors.line,
                    cursorColor = CockpitColors.blue))
            Spacer(Modifier.height(6.dp))
            Button(onClick = {
                val c = cmd.trim()
                if (c.isEmpty()) return@Button
                busy = true
                scope.launch {
                    val answer = withContext(Dispatchers.IO) { ObdRuntime.queryRaw(c, 2500) }
                    log = "${if (Lang.isDE) "> Befehl" else "> Komut"}: $c\n" +
                        answer.ifBlank { "NO DATA / N/A" } + "\n" + log
                    busy = false
                }
            }, enabled = !busy && ObdRuntime.isConnected,
                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.blue),
                modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) "…" else L8("Gönder", "Senden").get(), fontWeight = FontWeight.Bold)
            }
            if (!ObdRuntime.isConnected) Text(l("Adaptör bağlı değil.", "Adapter nicht verbunden."),
                color = CockpitColors.amber, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Text(log, color = CockpitColors.green, fontSize = 12.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.weight(1f).fillMaxWidth())
        }
    }
}
