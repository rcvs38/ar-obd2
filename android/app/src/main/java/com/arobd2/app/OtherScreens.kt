package com.arobd2.app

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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    var speed by remember { mutableStateOf(0) }
    var rpm by remember { mutableStateOf(0) }
    var minSpeed by remember { mutableStateOf(0) }
    var maxSpeed by remember { mutableStateOf(0) }
    var minRpm by remember { mutableStateOf(0) }
    var maxRpm by remember { mutableStateOf(0) }
    val history = remember { mutableStateListOf<Float>() }

    LaunchedEffect(Unit) {
        while (true) {
            delay(250)
            val wave = (System.currentTimeMillis() % 4000) / 4000.0
            speed = (60 + 100 * wave).toInt()
            rpm = (900 + 3600 * wave).toInt()
            minSpeed = minOf(minSpeed, speed); maxSpeed = maxOf(maxSpeed, speed)
            minRpm = minOf(minRpm, rpm); maxRpm = maxOf(maxRpm, rpm)
            if (history.size >= 60) history.removeAt(0)
            history.add(speed.toFloat())
        }
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.customizeDash.get(), onBack)
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Speedometer(speed = speed, max = 240, modifier = Modifier.size(170.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("${speed} km/h", color = CockpitColors.blue,
                        fontSize = 34.sp, fontWeight = FontWeight.Black)
                    Text("${rpm} rpm", color = CockpitColors.amber,
                        fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                Column(Modifier.padding(14.dp)) {
                    Text(L8("Min / Max Hafıza", "Min / Max Speicher").get(),
                        fontWeight = FontWeight.Bold, color = CockpitColors.txt)
                    Row(Modifier.fillMaxWidth()) {
                        StatBox(L8("Hız Min", "Geschw. Min"), "$minSpeed km/h", CockpitColors.blue, Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        StatBox(L8("Hız Max", "Geschw. Max"), "$maxSpeed km/h", CockpitColors.green, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth()) {
                        StatBox(L8("Devir Min", "Drehzahl Min"), "$minRpm", CockpitColors.amber, Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        StatBox(L8("Devir Max", "Drehzahl Max"), "$maxRpm", CockpitColors.acc, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    MiniChart(history, Modifier.fillMaxWidth().height(70.dp))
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
    val pidValues = remember { mutableStateMapOf<String, Double>() }
    LaunchedEffect(Unit) {
        while (true) {
            delay(600)
            val wave = (System.currentTimeMillis() % 4000) / 4000.0
            pidValues["MAF"] = 2 + 22 * wave
            pidValues["MAP/BOSST_PRESS"] = 80 + 160 * wave
            pidValues["DPF_DIFF_PRESS"] = 9 + 8 * wave
            pidValues["EGT_PRE_TURBO"] = 300 + 300 * wave
            pidValues["EGT_DPF_IN"] = 280 + 280 * wave
            pidValues["EGT_DPF_OUT"] = 210 + 220 * wave
            pidValues["EGR_A_POS"] = 14 + 8 * wave
            pidValues["EGR_B_POS"] = 8.0
            pidValues["FRP"] = 30000 + 90000 * wave
            pidValues["COOLANT_TEMP"] = 88 + 4 * wave
            pidValues["EOT"] = 92 + 3 * wave
            pidValues["TFT"] = 80 + 6 * wave
            pidValues["OIL_PRESS"] = 120 + 240 * wave
            pidValues["BATT_VOLT"] = 12.6 + 0.3 * kotlin.math.sin(System.currentTimeMillis() / 9000.0)
            pidValues["BATT_SOC"] = 78.0
            pidValues["BATT_CURR"] = (-4 + 12 * wave).toDouble()
            pidValues["FUEL_LEVEL"] = 56.0
            pidValues["SPEED"] = (60 + 100 * wave).toDouble()
            pidValues["RPM"] = (900 + 3000 * wave).toDouble()
        }
    }
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.allSensors.get(), onBack)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(AppDatabase.pids) { _, pid ->
                    val v = pidValues[pid.id]
                    Row(Modifier.fillMaxWidth().background(CockpitColors.panel, RoundedCornerShape(8.dp))
                        .padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(pid.id, color = CockpitColors.blue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(if (Lang.isDE) pid.de else pid.tr, color = CockpitColors.txt, fontSize = 12.sp)
                        }
                        Text(if (v == null) T.noData.get()
                        else "%.1f".format(v) + " " + pid.unit,
                            color = if (v == null) CockpitColors.sub else CockpitColors.txt,
                            fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ===========================================================================
// 4) DTC OKU & SİL (+ Sigorta Eşleştirme) ve 5) Freeze Frame
// ===========================================================================
@Composable
fun DtcScreen(onBack: () -> Unit, clear: Boolean = false) {
    val dtcActive = remember { mutableStateListOf("P242F", "P0299") }
    val dtcPending = remember { mutableStateListOf("P2463") }
    var actionMsg by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(if (clear) L8("🚽 Arıza Kodları Sil", "Fehlercodes Löschen").get()
            else T.dtcMenu.get(), onBack)

            if (!clear) {
                Text(L8("Aktif Arızalar (Mode 03)", "Aktive Fehler (Mode 03)").get(),
                    color = CockpitColors.acc, fontWeight = FontWeight.Bold)
                dtcActive.forEach { code ->
                    DtcCard(code, AppDatabase.dtcMap[code])
                }
                Spacer(Modifier.height(10.dp))
                Text(L8("Bekleyen Arızalar (Mode 07)", "Pendente Fehler (Mode 07)").get(),
                    color = CockpitColors.amber, fontWeight = FontWeight.Bold)
                dtcPending.forEach { code -> DtcCard(code, AppDatabase.dtcMap[code]) }
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    actionMsg = L8("Mode 04 (DTC Sil) gönderildi → PCM yanıtı bekleniyor…",
                        "Mode 04 (Fehler löschen) gesendet → warte auf PCM…").get()
                }, colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.acc),
                    modifier = Modifier.fillMaxWidth()) {
                    Text(L8("🗑️ Arıza Kodlarını Sil (Mode 04)", "🗑️ Fehlercodes Löschen (Mode 04)").get())
                }
                if (actionMsg.isNotEmpty()) {
                    Text(actionMsg, color = CockpitColors.green, fontSize = 13.sp,
                        modifier = Modifier.padding(top = 8.dp))
                }
            } else {
                // Silme ekranı
                dtcActive.forEach { code -> DtcCard(code, AppDatabase.dtcMap[code]) }
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    dtcActive.clear()
                    actionMsg = L8("✓ Tüm DTC'ler temizlendi (Mode 04)", "✓ Alle DTC gelöscht (Mode 04)").get()
                }, colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.green),
                    modifier = Modifier.fillMaxWidth()) {
                    Text(L8("✓ Silmeyi Onayla", "✓ Löschen Bestätigen").get())
                }
                if (actionMsg.isNotEmpty()) {
                    Text(actionMsg, color = CockpitColors.green, fontSize = 13.sp,
                        modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun DtcCard(code: String, def: DtcDef?) {
    val desc = def?.let { if (Lang.isDE) it.de else it.tr } ?: code
    val hint = def?.fuseHint ?: "-"
    Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel),
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Column(Modifier.padding(10.dp)) {
            Text(code, color = CockpitColors.acc, fontWeight = FontWeight.Black, fontSize = 16.sp)
            Text(desc, color = CockpitColors.txt, fontSize = 13.sp)
            if (hint != "-") {
                Text("⚡ " + hint, color = CockpitColors.amber, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun FreezeFrameScreen(onBack: () -> Unit) {
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.freezeFrame.get(), onBack)
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                Column(Modifier.padding(14.dp)) {
                    Text("P242F — " + L8("DPF Kül Birikimi (02 02)", "DPF-Asche (02 02)").get(),
                        color = CockpitColors.acc, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    FreezeRow("Engine Load", "42 %")
                    FreezeRow("Coolant", "92 °C")
                    FreezeRow("RPM", "2450 rpm")
                    FreezeRow("Speed", "118 km/h")
                    FreezeRow("MAF", "47.2 g/s")
                    FreezeRow("Rail Pressure", "142000 kPa")
                    FreezeRow("EGT DPF IN", "612 °C")
                    Spacer(Modifier.height(8.dp))
                    Text(L8("Mode 02 PID 02 ile dondurulmuş veri — kaza anı eşikleri.", 
                        "Standbild Mode 02 PID 02 — Schwellenwerte.").get(),
                        color = CockpitColors.sub, fontSize = 12.sp)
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
    var volt by remember { mutableStateOf(12.6) }
    var curr by remember { mutableStateOf(-1.5) }
    var soc by remember { mutableStateOf(78) }
    var temp by remember { mutableStateOf(24.0) }
    var istop by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(800)
            val wave = (System.currentTimeMillis() % 5000) / 5000.0
            volt = 12.4 + 2.0 * wave
            curr = -4 + 14 * wave
            soc = (70 + 25 * wave).toInt()
            temp = 18 + 20 * wave
            istop = soc >= 75 && temp in 5.0..55.0
        }
    }
    val soh = (100.0 - 410.0 / FormulaEngine.EFB_LIFETIME_DAYS * 100.0)
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.batteryTest.get(), onBack)
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BigStat(L8("Akü Voltajı", "Batteriespannung"), "%.2f V".format(volt),
                    if (volt in 12.4..14.8) CockpitColors.green else CockpitColors.acc)
                BigStat(L8("Şarj/Deşarj Akımı", "Lade-/Entladestrom"), "%+.1f A".format(curr),
                    if (curr >= 0) CockpitColors.green else CockpitColors.acc)
                BigStat(L8("Doluluk SOC", "Ladezustand SOC"), "%d %%".format(soc), CockpitColors.blue)
                BigStat(L8("Elektrolit Sıcaklığı", "Elektrolyttemperatur"), "%.1f °C".format(temp),
                    if (temp in 5.0..55.0) CockpitColors.green else CockpitColors.amber)
                BigStat(L8("SOH (Kalan Sağlık)", "SOH (Gesundheit)"), "%.0f %%".format(soh), CockpitColors.green)
                Spacer(Modifier.height(4.dp))
                Card(colors = CardDefaults.cardColors(containerColor =
                    if (istop) Color(0xFF12261A) else Color(0xFF2A2313))) {
                    Column(Modifier.padding(14.dp)) {
                        Text(L8("🚦 i-stop Durumu", "🚦 i-stop Status").get(),
                            fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(if (istop) L8("✓ i-stop HAZIR — SOC ≥ %75 ve sıcaklık 5–55°C",
                            "✓ i-stop BEREIT — SOC ≥ 75 % und 5–55°C").get()
                        else L8("✗ i-stop DEVRE DIŞI — şartlar sağlanmıyor (SOC ≥ %75 gerekli)",
                            "✗ i-stop AUS — Bedingungen nicht erfüllt (SOC ≥ 75 %)").get(),
                            color = if (istop) CockpitColors.green else CockpitColors.amber,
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
    val monitors = listOf(
        "Misfire Monitoring" to 0, "Fuel System" to 0, "Components" to 0,
        "Catalyst" to 1, "Heated Catalyst" to 0, "Evap System" to 0,
        "O2 Sensor" to 1, "EGR/VVT System" to 0,
    )
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.imReadiness.get(), onBack)
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                Column(Modifier.padding(12.dp)) {
                    Text("Mode 01 PID 01 — " + L8("TÜV Hazırlık", "TÜV-Bereitschaft").get(),
                        fontWeight = FontWeight.Bold)
                    monitors.forEach { (name, ready) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            Text(name, color = CockpitColors.txt, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(if (ready == 0) "✓ " + L8("Hazır", "Bereit").get()
                            else L8("⚠ Hazır Değil", "⚠ Nicht bereit").get(),
                                color = if (ready == 0) CockpitColors.green else CockpitColors.amber,
                                fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun O2TestScreen(onBack: () -> Unit) {
    var o2a by remember { mutableStateOf(0.0) }  // Pre-Turbo
    var o2b by remember { mutableStateOf(0.0) }  // DPF In
    var o2c by remember { mutableStateOf(0.0) }  // DPF Out
    LaunchedEffect(Unit) {
        while (true) {
            delay(700)
            val wave = (System.currentTimeMillis() % 3000) / 3000.0
            o2a = 0.2 + 0.7 * wave
            o2b = 0.3 + 0.6 * wave
            o2c = 0.35 + 0.5 * wave
        }
    }
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.o2Test.get(), onBack)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BigStat(L8("Pre-Turbo O2", "O2 vor Turbo"), "%.3f V".format(o2a), CockpitColors.blue)
                BigStat(L8("DPF Giriş O2", "O2 DPF-Eingang"), "%.3f V".format(o2b), CockpitColors.green)
                BigStat(L8("DPF Çıkış O2", "O2 DPF-Ausgang"), "%.3f V".format(o2c), CockpitColors.amber)
            }
        }
    }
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

    suspend fun runTest(speedTarget: Int) {
        running = true
        val start = System.currentTimeMillis()
        var s = 0
        while (s < speedTarget && running) {
            delay(50)
            s = (s + 4).coerceAtLeast((s * 1.08).toInt())
            s = minOf(s + 5, speedTarget)
            currentSpeed = s
        }
        time = (System.currentTimeMillis() - start) / 1000.0
        message = String.format("%s: %.2f s (0…%d km/h)", 
            if (Lang.isDE) "Beschleunigung" else "Hızlanma", time, speedTarget)
        running = false
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(T.accelTest.get(), onBack)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel)) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$currentSpeed km/h", color = CockpitColors.txt, fontSize = 40.sp,
                            fontWeight = FontWeight.Black)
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
                    } else {
                        // asıl başlatma
                        currentSpeed = 0
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main.immediate).launch { runTest(target) }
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
    var logging by remember { mutableStateOf(false) }
    var count by remember { mutableStateOf(0) }
    val rows = remember { mutableStateListOf<String>() }
    LaunchedEffect(logging) {
        if (logging) {
            while (logging) {
                delay(1000)
                val ts = java.text.SimpleDateFormat("HH:mm:ss").format(java.util.Date())
                val line = "$ts;${(60 + 100 * (System.currentTimeMillis() % 4000) / 4000.0).toInt()}" +
                    ";${(900 + 3000 * (System.currentTimeMillis() % 4000) / 4000.0).toInt()}"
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
        }
    }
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
                Text("VIN: " + L8("(Mode 09 PID 02 ile okunur / wird gelesen)", "(Mode 09 PID 02)").get(),
                    color = CockpitColors.sub, fontSize = 12.sp)
                Text("CVN: " + L8("(Mode 09 PID 04 ile okunur / wird gelesen)", "(Mode 09 PID 04)").get(),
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
    val context = LocalContext.current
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
                            hexOut = L8("Demo: ", "Demo: ").get() + hexCmd + " → OK (7E8 yanıtı)"
                        }, colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.blue),
                            modifier = Modifier.fillMaxWidth()) {
                            Text(L8("Gönder", "Senden").get())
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
                            Button(onClick = { Lang.current = "tr" }, modifier = Modifier.weight(1f)) { Text("🇹🇷 TR") }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = { Lang.current = "de" }, modifier = Modifier.weight(1f)) { Text("🇩🇪 DE") }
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
    var current by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(400)
            val v = (60 + 100 * (System.currentTimeMillis() % 4000) / 4000.0)
            current = v.toFloat()
            if (history.size >= 80) history.removeAt(0)
            history.add(current)
        }
    }
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(L8("📈 Canlı Veri & Grafik", "📈 Live-Daten & Diagramm").get(), onBack)
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(14.dp).fillMaxWidth()) {
                    Text("SPEED  %.0f km/h  ·  RPM  %.0f".format(current, current * 33),
                        color = CockpitColors.sub, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    MiniChart(history, Modifier.fillMaxWidth().height(140.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(L8("Canlı MAF/MAP/EGT/Rail akışı — her 400ms örneklenir (Demo veri).",
                "Live MAF/MAP/EGT/Rail — 400ms Abtastung (Demo).").get(),
                color = CockpitColors.sub, fontSize = 12.sp)
        }
    }
}

// ===========================================================================
// EK: Noncontinuous Monitors (Mode 06)
// ===========================================================================
@Composable
fun MonitorsScreen(onBack: () -> Unit) {
    val monitors = listOf(
        L8("Misfire Monitoring", "Fehlzündung").tr to "100%",
        L8("Fuel System", "Kraftstoffsystem").tr to "100%",
        L8("Components", "Komponenten").tr to "100%",
        L8("Catalyst", "Katalysator").tr to "✓",
        L8("EGR/VVT", "AGR/VVT").tr to "✓",
        L8("O2 Sensor", "O2-Sensor").tr to "✓",
    )
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(L8("🔬 Sürekli Olmayan İzleyiciler (Mode 06)", "🔬 Nicht-kontinuierliche Monitore").get(), onBack)
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(14.dp)) {
                    Text("Mode 06 — On-Board System Testleri (PID 00C0)", fontWeight = FontWeight.Bold,
                        color = CockpitColors.sub)
                    monitors.forEach { (n, v) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(n, color = CockpitColors.sub, modifier = Modifier.weight(1f))
                            Text(v, color = if (v == "✓") CockpitColors.green else CockpitColors.blue,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(L8("Sürekli olmayan izleyiciler sürüş döngüsünde TÜV hazırlığını belirler.",
                "Nicht-kontinuierliche Monitore bestimmen die TÜV-Bereitschaft.").get(),
                color = CockpitColors.sub, fontSize = 12.sp)
        }
    }
}

// ===========================================================================
// EK: Fuel & Trip Analysis (Yakıt & Yolculuk)
// ===========================================================================
@Composable
fun FuelTripScreen(onBack: () -> Unit) {
    var speed by remember { mutableStateOf(0) }
    var lph by remember { mutableStateOf(0.0) }
    var l100 by remember { mutableStateOf(0.0) }
    var dist by remember { mutableStateOf(0.0) }
    var restMin by remember { mutableStateOf(120) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(800)
            val wave = (System.currentTimeMillis() % 5000) / 5000.0
            speed = (60 + 100 * wave).toInt()
            lph = 0.8 + 2.6 * wave
            l100 = if (speed > 2) (lph / speed) * 100 else 0.0
            dist += speed / 3600.0
            restMin = (120 - (System.currentTimeMillis() / 60000)).toInt().coerceAtLeast(0)
        }
    }
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            HeaderBar(L8("⛽ Yakıt & Yolculuk Analizi", "⛽ Kraftstoff & Fahrt-Analyse").get(), onBack)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BigStat(L8("Anlık Tüketim", "Verbrauch"),
                    if (speed > 2) "%.1f L/100km".format(l100) else "%.2f L/h".format(lph),
                    CockpitColors.green)
                BigStat(L8("Depodaki Kalan (58L)", "Tankinhalt"), "%d L · %d%%".format((58 * 0.58).toInt(), 58),
                    CockpitColors.blue)
                BigStat(L8("Kalan Menzil", "Reichweite"),
                    if (l100 > 0.05) "%.0f km".format(33.6 / l100 * 100) else "—", CockpitColors.blue)
                BigStat(L8("Yolculuk Mesafesi", "Fahrtstrecke"), "%.1f km".format(dist), CockpitColors.sub)
                BigStat(L8("Mola Geri Sayım", "Pause Countdown"), "%d dk".format(restMin),
                    if (restMin < 30) CockpitColors.acc else CockpitColors.green)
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
                log = "${if (Lang.isDE) "> Befehl" else "> Komut"}: $cmd\n" +
                    L8("7E8 04 41 0C 1F 40  →  yanıt (demo)\n> 7F 22 31 12 → alt_pid geçişi (demo)",
                        "7E8 04 41 0C 1F 40  →  (demo)\n> 7F 22 31 12 → alt_pid (demo)").get() + "\n" + log
            }, colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.blue),
                modifier = Modifier.fillMaxWidth()) {
                Text(L8("Gönder", "Senden").get(), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Text(log, color = CockpitColors.green, fontSize = 12.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.weight(1f).fillMaxWidth())
        }
    }
}
