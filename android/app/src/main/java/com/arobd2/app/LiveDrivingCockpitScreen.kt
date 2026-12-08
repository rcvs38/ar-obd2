package com.arobd2.app

import android.app.Activity
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * LiveDrivingCockpitScreen.kt — TEK EKRANDA 11 CANLI GÖSTERGE.
 *
 * • Arka plan: Açık Turkuaz #BEEBF2
 * • 11 kart: Açık Turuncu #FFE0B2 / #FFD180, turuncu çerçeve #F57C00, koyu yazı #1A202C
 * • Dikey kaydırma YOK: 5 satır x 2 kart (weight 1f) + 6. satır tam genişlik
 * • Her kartta 🟢 / 🔴 LED, karta dokun → tam detay penceresi
 * • FLAG_KEEP_SCREEN_ON + kırmızı durumda sesli uyarı (🔊/🔇)
 */
object CockpitColors {
    val bg = Color(0xFFBEEBF2)        // açık turkuaz zemin
    val bg2 = Color(0xFFCCF2F7)       // ikinci turkuaz ton
    val panel = Color(0xFFFFE0B2)     // açık turuncu kart
    val panel2 = Color(0xFFFFD180)    // koyu açık turuncu (kart içi satır)
    val card = Color(0xFFFFE0B2)      // menü kartı
    val line = Color(0xFFF57C00)      // turuncu çerçeve
    val txt = Color(0xFF1A202C)       // yüksek kontrast koyu yazı
    val sub = Color(0xFF5D4037)       // koyu kahve alt yazı
    val acc = Color(0xFFD32F2F)       // kırmızı alarm
    val green = Color(0xFF2E7D32)     // yeşil OK
    val amber = Color(0xFFEF6C00)     // turuncu uyarı
    val orange = Color(0xFFFF9800)    // turuncu (Pro Edition)
    val blue = Color(0xFF177F99)      // petrol turkuazı vurgu
    val header = Color(0xFF177F99)    // üst bar
}

data class GaugeValue(val voltage: Double, val current: Double, val soc: Int, val soh: Double,
                      val battDays: Int, val activeDtc: Int, val pendingDtc: Int, val mil: Boolean,
                      val speedKmh: Int, val rpm: Int, val gear: Int, val avgSpeed: Double, val maxSpeed: Double,
                      val l100: Double, val lph: Double, val litersUsed: Double, val fuelPct: Int,
                      val range: Double, val maf: Double, val map: Double, val dpfDiff: Double,
                      val egt1: Double, val egt2: Double, val egt3: Double, val egrA: Double, val egrB: Double,
                      val railBar: Double, val brakePress: Double, val brakePedal: Boolean,
                      val absOnline: Boolean, val vacPump: Boolean, val driveMin: Int, val driveKm: Double,
                      val restMin: Int, val transTemp: Double, val oilTemp: Double, val coolTemp: Double,
                      val dpfsTemp: Double, val oilPress: Double, val boostPress: Double,
                      val overall: Int, val engineH: Int, val dpfH: Int, val battH: Int,
                      val transH: Int, val brakeH: Int, val sensorH: Int)

/** Kokpit durumunu tutan basit ViewModel benzeri holder. */
class CockpitState {
    var data by mutableStateOf(GaugeValue(
        12.7, -2.0, 80, 79.0, 410, 1, 2, true,
        0, 0, 3, 0.0, 0.0,
        0.0, 0.0, 0.0, 58, 0.0,
        0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0,
        0.0, false, true, true, 0, 0.0, 120, 0.0, 0.0, 0.0, 0.0,
        0.0, 0.0, 88, 100, 85, 80, 95, 98, 92))

    suspend fun runDemo(scope: kotlinx.coroutines.CoroutineScope, onTick: (GaugeValue) -> Unit) {
        var frame = 0
        var sumKmh = 0.0
        var samples = 0
        scope.launch {
            while (true) {
                delay(600)
                frame++
                val wave = (frame % 7) / 7.0
                val prev = data
                sumKmh += prev.speedKmh
                samples++
                val avg = sumKmh / samples.coerceAtLeast(1)
                val newData = prev.copy(
                    speedKmh = (62 + 62 * wave).toInt(),
                    rpm = (850 + 2200 * wave).toInt(),
                    voltage = 12.6 + 0.3 * kotlin.math.sin(frame / 14.0),
                    current = (-3 + 14 * wave),
                    maf = 2 + 22 * wave,
                    map = 80 + 160 * wave,
                    railBar = 30 + 90 * wave,
                    dpfDiff = 9 + 8 * wave,
                    egt1 = 300 + 300 * wave, egt2 = 280 + 280 * wave, egt3 = 210 + 220 * wave,
                    oilTemp = 92 + 3 * wave, coolTemp = 88 + 4 * wave, transTemp = 80 + 6 * wave,
                    dpfsTemp = 280 + 280 * wave,
                    oilPress = 120 + 240 * wave, boostPress = 95 + 130 * wave,
                    brakePedal = frame % 9 == 0,
                    brakePress = if (frame % 9 == 0) (18 + (frame % 4)).toDouble() else 0.8,
                    lph = (0.8 + 2.6 * wave),
                    l100 = if ((60 + 60 * wave) > 2) (((0.8 + 2.6 * wave) / (60 + 60 * wave)) * 100) else 0.0,
                    maxSpeed = if ((60 + 60 * wave) > prev.maxSpeed) (60 + 60 * wave) else prev.maxSpeed,
                    avgSpeed = avg,
                    range = if ((0.8 + 2.6 * wave) > 0.05)
                        ((58.0 * 0.58) / ((0.8 + 2.6 * wave) / (60 + 60 * wave) * 100)) * 100 else 0.0,
                    fuelPct = if (frame % 50 == 0) (prev.fuelPct - 1).coerceAtLeast(20) else prev.fuelPct,
                    driveMin = (frame / 60).toInt(),
                    driveKm = prev.driveKm + (if ((60 + 60 * wave) > 0) (60 + 60 * wave) / 3600.0 else 0.0),
                    restMin = (120 - (frame / 60)).coerceAtLeast(0),
                    overall = (55 + 34 * wave).toInt(),
                )
                data = newData
                onTick(newData)
            }
        }
    }
}

data class GaugeCardSpec(
    val id: String,
    val emoji: String,
    val title: L8,
    val detailKey: String,
    val detailTitle: L8,
)

val COCKPIT_CARDS = listOf(
    GaugeCardSpec("BatteryStatus", "🔋", L8("AKÜ DURUMU", "BATTERIESTATUS"), "battery", L8("Akü Tam Açıklaması", "Batterie-Erklärung")),
    GaugeCardSpec("LiveFault", "🚨", L8("CANLI ARIZA GÖSTERGESİ", "LIVE-FEHLERANZEIGE"), "fault", L8("Arıza Tam Açıklaması", "Fehler-Erklärung")),
    GaugeCardSpec("FuseMonitor", "⚡", L8("SİGORTA & ELEKTRİK DEVRE DURUMU", "SICHERUNGS- & STROMKREISSTATUS"), "fuse", L8("Sigorta Tam Açıklaması", "Sicherungs-Erklärung")),
    GaugeCardSpec("SpeedRpm", "🚗", L8("HIZ & DEVİR", "GESCHWINDIGKEIT & DREHZAHL"), "speed", L8("Sürüş & Vites Açıklaması", "Fahr- & Gang-Erklärung")),
    GaugeCardSpec("FuelRange", "⛽", L8("YAKIT DURUMU & MENZİL", "KRAFTSTOFF & REICHWEITE"), "fuel", L8("Yakıt & Menzil Açıklaması", "Kraftstoff-Erklärung")),
    GaugeCardSpec("SensorsHealth", "🌡️", L8("SENSÖRLER DURUMU", "SENSORSTATUS"), "sensors", L8("Tüm Sensörler Raporu", "Sensoren-Report")),
    GaugeCardSpec("BrakeSystem", "🛑", L8("FREN DURUMU", "BREMSZUSTAND"), "brake", L8("Fren Sistemi Açıklaması", "Brems-Erklärung")),
    GaugeCardSpec("TripRest", "⏱️", L8("YOLCULUK & MOLA ZAMANI", "FAHRTZEIT & PAUSENEMPFEHLUNG"), "trip", L8("Mola Açıklaması", "Pausen-Erklärung")),
    GaugeCardSpec("EngineBoost", "🌀", L8("MOTOR & TURBO BASINCI", "MOTOR- & LADEDRUCK"), "boost", L8("Basınç Açıklaması", "Druck-Erklärung")),
    GaugeCardSpec("Temperatures", "🌡️", L8("HARARET / SICAKLIKLAR", "MOTORTEMPERATUR"), "temp", L8("Hararet Açıklaması", "Temperaturen-Erklärung")),
    GaugeCardSpec("OverallHealth", "🏁", L8("GENEL DURUM BİLDİRİMİ", "GESAMTZUSTAND"), "overall", L8("Genel Durum Tam Açıklaması", "Gesamtzustand-Erklärung")),
)

/** 11 gösterge kartının alt açıklama metinleri (TR/DE). */
fun detailBody(key: String): L8 = when (key) {
    "battery" -> L8(
        "Voltaj 12.4V–14.8V arası NORMAL; <12.0V ZAYIF. Şarj akımı (+) yeşil (şarj), (−) kırmızı (deşarj). " +
            "EFB akü ömrü 1825 gün baz alınır: SOH = 100 − (Yaş×100/1825). i-stop yalnızca SOC ≥ %75 ve " +
            "elektrolit sıcaklığı 5–55°C ise devreye girer. Akıllı şarj dinamosu 12.4–14.8V hedefler.",
        "Spannung 12.4–14.8V NORMAL; <12.0V SCHWACH. Strom (+) grün (Laden), (−) rot (Entladen). " +
            "EFB-Lebensdauer 1825 Tage: SOH = 100 − (Alter×100/1825). i-stop nur bei SOC ≥ 75 % und 5–55°C. " +
            "Lichtmaschine zielt auf 12.4–14.8V.")
    "fault" -> L8(
        "Mode 03 = Aktif, Mode 07 = Bekleyen arıza. MIL kırmızı ise motor arızası var. Okunan P-kodunun " +
            "teknik açıklaması, arızalı parça ve ilgili sigorta kütüphaneden gösterilir. Güvenlik için " +
            "gerekirse yavaşça servise gidin.",
        "Mode 03 = aktive, Mode 07 = pendente Fehler. MIL rot = Motorfehler. DTC-Beschreibung, defektes Bauteil " +
            "und passende Sicherung aus der Bibliothek. Sicher zur Werkstatt fahren.")
    "fuse" -> L8(
        "ECU ping (7E0 PCM, 7E1 TCM, 760 ABS) ve aktif DTC'lere göre sigorta sağlığı: 'Tüm Devreler Sağlam' " +
            "veya 'Şüpheli Sigorta'. Şüpheli sigortanın kutusu, numarası, amper rengi ve testi listede açılır.",
        "ECU-Ping (7E0 PCM, 7E1 TCM, 760 ABS) und aktive DTC: 'Alle Stromkreise OK' oder 'Verdächtige Sicherung'. " +
            "Kasten, Nummer, Farbcode und Test werden angezeigt.")
    "speed" -> L8(
        "İdeal devir aralığı 1750–2500 RPM: hem DPF rejenerasyonu hem yakıt tasarrufu için optimum. " +
            "Aktif vites 22 1E12 ve ortalama/maksimum hız bu turda hesaplanır.",
        "Idealer Bereich 1750–2500 U/min: optimal für DPF-Regeneration und Verbrauch. " +
            "Gang aus 22 1E12; Ø und Max dieser Fahrt.")
    "fuel" -> L8(
        "Anlık tüketim: L/h = (MAF×3600)/(AFR_dizel×835); L/100km = L/h ÷ hız × 100. Aktif DPF " +
            "rejenerasyonu sırasında +2.0 L/100km artış normaldir. Depo 58 L; kalan menzil hesaplanır.",
        "L/h = (MAF×3600)/(AFR×835); L/100km = L/h ÷ V × 100. Bei DPF-Regeneration +2.0 L/100km normal. " +
            "Tank 58 L; Reichweite berechnet.")
    "sensors" -> L8(
        "MAF 2–150 g/s · MAP/Turbo 85–260 kPa · DPF fark <25 kPa · EGT ön turbo 150–750°C · " +
            "EGR A/B %0-80 · Rail 300–2000 bar. Aralık dışı sensörler 'Sapma Var' işaretlenir.",
        "MAF 2–150 g/s · MAP 85–260 kPa · DPF <25 kPa · EGT vor Turbo 150–750°C · AGR A/B %0-80 · " +
            "Rail 300–2000 bar. Außerhalb = 'Abweichung'.")
    "brake" -> L8(
        "760 (ABS/DSC) yanıtı ✓ = modül iletişimi sağlam. Pedal serbestken basınç ~1 bar, basılıyken " +
            "15–50 bar. 2.2 dizel vakum pompası servo desteği sağlar. Sigorta #16/#45 kontrol edilmeli.",
        "760 (ABS/DSC) ✓. Druck frei ~1 bar, getreten 15–50 bar. 2.2D Vakuumpumpe = Servo. " +
            "Sicherungen #16/#45 prüfen.")
    "trip" -> L8(
        "Sürücü: her 2 saatte bir mola (yorgunluk). Araba: çift turbo yağ soğutması için stop etmeden önce " +
            "2 dk rölanti; şanzıman yağı 60–95°C, motor yağı 80–110°C güvenli. DPF rejenerasyonu aktifse " +
            "sürüşe devam edin, kesmeyin!",
        "Fahrer: alle 2 Std. Pause. Fahrzeug: 2 Min. Leerlauf vor Abstellen (Turbo). Getriebeöl 60–95°C, " +
            "Motoröl 80–110°C. DPF-Regeneration nicht unterbrechen!")
    "boost" -> L8(
        "Yağ basıncı rölantide >80 kPa, yükte 250–500 kPa. Turbo/MAP 20–260 kPa. Common Rail 300–2000 bar. " +
            "DPF fark <25 kPa; >50 kPa tıkanma tehlikesi → P2463.",
        "Öldruck Leerlauf >80 kPa, Last 250–500 kPa. Ladedruck 20–260 kPa. Rail 300–2000 bar. " +
            "DPF <25 kPa; >50 kPa Gefahr → P2463.")
    "temp" -> L8(
        "Soğutma 60–105°C ideal; >115°C hararet riski. Motor yağı 80–110°C, şanzıman 60–95°C. " +
            "DPF giriş 400–650°C rejenerasyon seviyesi.",
        "Kühlmittel 60–105°C; >115°C Überhitzung. Motoröl 80–110°C, Getriebe 60–95°C. " +
            "DPF-Eingang 400–650°C Regeneration.")
    else -> L8(
        "Motor, DPF, Akü, Şanzıman, Fren ve Sensörlerin ağırlıklı ortalaması: ≥85 MÜKEMMEL, 60–84 DİKKAT, " +
            "<60 ACİL SERVİS (durmadan servise başvurun).",
        "Gewichtetes Mittel Motor, DPF, Batterie, Getriebe, Bremse, Sensoren: ≥85 AUSGEZEICHNET, " +
            "60–84 ACHTUNG, <60 WERKSTATT (sofort anhalten).")
}

private data class GaugeStatus(val red: Boolean, val reason: L8)

private fun statusOf(key: String, d: GaugeValue): GaugeStatus = when (key) {
    "battery" -> GaugeStatus(!(d.voltage in 12.0..15.0 && d.soc >= 75), T.alertBattery)
    "fault" -> GaugeStatus(d.activeDtc > 0 || d.mil, T.alertFault)
    "fuse" -> GaugeStatus(!d.absOnline, L8("Sigorta/ECU devresi", "Sicherung/ECU-Kreis"))
    "speed" -> GaugeStatus(d.rpm > 4300, L8("Aşırı devir", "Überdrehzahl"))
    "fuel" -> GaugeStatus(d.range < 80 || d.fuelPct < 15, T.alertFuel)
    "sensors" -> GaugeStatus(!(d.maf in 2.0..150.0), L8("Sensör sapması", "Sensorabweichung"))
    "brake" -> GaugeStatus(!d.absOnline, T.alertBrake)
    "trip" -> GaugeStatus(d.driveMin >= 120, L8("Mola zamanı", "Pausenzeit"))
    "boost" -> GaugeStatus(d.oilPress < 100, T.alertPressure)
    "temp" -> GaugeStatus(d.coolTemp > 102, T.alertTemp)
    else -> GaugeStatus(d.overall < 75, T.alertGeneral)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveDrivingCockpitScreen(onBack: () -> Unit) {
    val state = remember { CockpitState() }
    var selectedDetail by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // v2.7.0 Ultimate Cockpit - Tema yönetimi
    var currentTheme by remember { mutableStateOf(CockpitTheme.CARBON_AMBER) }
    val themeColors = getThemeColors(currentTheme)
    
    // Sesli asistan durumu
    var showVoiceAssistant by remember { mutableStateOf(false) }
    var isVoiceListening by remember { mutableStateOf(false) }
    
    // HUD modu
    var hudMode by remember { mutableStateOf(false) }

    // ---- EKRANI AÇIK TUT (FLAG_KEEP_SCREEN_ON) ----
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // ---- SESLİ UYARI ----
    val tone = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_ALARM, 85) }.getOrNull()
    }
    DisposableEffect(Unit) { onDispose { runCatching { tone?.release() } } }
    var lastAlert by remember { mutableStateOf(0L) }
    var alertText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        state.runDemo(scope) { d ->
            // DTC güvenlik uyarısı için canlı motor verisini paylaş
            LiveRuntime.rpm = d.rpm
            LiveRuntime.speed = d.speedKmh
            LiveRuntime.coolTemp = d.coolTemp
            LiveRuntime.absOnline = d.absOnline
            if (!Prefs.soundAlerts) return@runDemo
            val critical = listOf("battery", "fault", "brake", "temp", "boost")
                .map { it to statusOf(it, d) }
                .firstOrNull { it.second.red }
            if (critical != null) {
                val now = System.currentTimeMillis()
                if (now - lastAlert > 4000) {
                    lastAlert = now
                    alertText = critical.second.reason.get()
                    scope.launch {
                        runCatching { tone?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 350) }
                        delay(500)
                        runCatching { tone?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 250) }
                    }
                }
            } else {
                alertText = ""
            }
        }
    }

    val d = state.data

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize()) {
            // v2.7.0 Ultimate Cockpit - Üst Bar (Tema Seçici + Sesli Asistan)
            Surface(color = themeColors.let { androidx.compose.ui.graphics.Color(0xFF141B29) }, tonalElevation = 0.dp) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, null, tint = themeColors.let { androidx.compose.ui.graphics.Color(0xFFF8FAFC) })
                    }
                    Text("🏎️ " + T.liveCockpit.get() + " v2.7.0",
                        color = themeColors.let { androidx.compose.ui.graphics.Color(0xFFF8FAFC) }, fontSize = 13.sp, fontWeight = FontWeight.Black,
                        modifier = Modifier.weight(1f), maxLines = 2)
                    
                    // Tema Seçici
                    ThemeSelector(
                        currentTheme = currentTheme,
                        onThemeChange = { currentTheme = it }
                    )
                    
                    Spacer(Modifier.width(4.dp))
                    
                    // Sesli Asistan Butonu
                    IconButton(
                        onClick = { showVoiceAssistant = !showVoiceAssistant },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            androidx.compose.material.icons.Icons.Default.PlayArrow,
                            contentDescription = "Voice Assistant",
                            tint = if (isVoiceListening) themeColors.let { androidx.compose.ui.graphics.Color(0xFFFF9F1C) } else themeColors.let { androidx.compose.ui.graphics.Color(0xFF94A3B8) }
                        )
                    }
                    
                    Spacer(Modifier.width(4.dp))
                    
                    // HUD Modu Toggle
                    IconButton(
                        onClick = { hudMode = !hudMode },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Text(if (hudMode) "🎯" else "👁️", fontSize = 16.sp)
                    }
                    
                    Spacer(Modifier.width(4.dp))
                    
                    // Sesli Uyarı Toggle
                    Button(
                        onClick = { Prefs.setSound(!Prefs.soundAlerts) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (Prefs.soundAlerts) themeColors.let { androidx.compose.ui.graphics.Color(0xFFFF9F1C) } else Color(0xFFB0BEC5),
                            contentColor = Color.White)
                    ) {
                        Text(if (Prefs.soundAlerts) "🔊" else "🔇", fontSize = 13.sp)
                    }
                }
            }
            
            // v2.7.0 - Sesli Asistan Paneli
            if (showVoiceAssistant) {
                VoiceAssistantPanel(
                    colors = currentTheme,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Aktif alarm şeridi (varsa)
            if (alertText.isNotEmpty()) {
                Text(
                    "🔴 " + alertText,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.fillMaxWidth()
                        .background(CockpitColors.acc)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    maxLines = 2
                )
            }

            // 11 GÖSTERGE — KAYDIRMA YOK (Sıfır Scroll)
            CompactCockpitGrid(d, onDetail = { key -> selectedDetail = key })
        }

        selectedDetail?.let { key ->
            val spec = COCKPIT_CARDS.firstOrNull { it.detailKey == key }
            DetailSheet(
                title = spec?.detailTitle?.get() ?: T.dtcDetail.get(),
                body = detailBody(key).get(),
                onDismiss = { selectedDetail = null })
        }
    }
}

@Composable
private fun CompactCockpitGrid(d: GaugeValue, onDetail: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {

        // ---- SATIR 1 ----
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GaugeTile(
                key = "battery", emoji = "🔋", title = L8("AKÜ DURUMU", "BATTERIESTATUS"),
                status = statusOf("battery", d),
                lines = listOf(
                    "%.1f V".format(d.voltage),
                    "SOC %${d.soc} · " + "%+.0f".format(d.current) + " A",
                    l("SOH %${d.soh.toInt()} · ${d.battDays} gün", "SOH %${d.soh.toInt()} · ${d.battDays} Tage")
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
            GaugeTile(
                key = "fault", emoji = "🚨", title = L8("CANLI ARIZA", "LIVE-FEHLER"),
                status = statusOf("fault", d),
                lines = listOf(
                    l("${d.activeDtc} Aktif", "${d.activeDtc} Aktiv"),
                    l("${d.pendingDtc} Bekleyen", "${d.pendingDtc} Pendente"),
                    if (d.mil) "MIL ⚠" else "MIL ✓"
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
        }

        // ---- SATIR 2 ----
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GaugeTile(
                key = "fuse", emoji = "⚡", title = L8("SİGORTA & DEVRE", "SICHERUNG & KREIS"),
                status = statusOf("fuse", d),
                lines = listOf("7E0 ✓  7E1 ✓", "760 " + if (d.absOnline) "✓" else "✗",
                    l("3 kutu · 75 sigorta", "3 Kästen · 75 Sicherungen")),
                modifier = Modifier.weight(1f), onDetail = onDetail)
            GaugeTile(
                key = "speed", emoji = "🚗", title = L8("HIZ & DEVİR", "TEMPO & DREHZAHL"),
                status = statusOf("speed", d),
                lines = listOf(
                    "${d.speedKmh} km/h",
                    "${d.rpm} rpm",
                    l("Vites ${LiveDict.gear(d.gear)} · Ø ${d.avgSpeed.toInt()}", "Gang ${LiveDict.gear(d.gear)} · Ø ${d.avgSpeed.toInt()}")
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
        }

        // ---- SATIR 3 ----
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GaugeTile(
                key = "fuel", emoji = "⛽", title = L8("YAKIT & MENZİL", "KRAFTSTOFF & REICHWEITE"),
                status = statusOf("fuel", d),
                lines = listOf(
                    if (d.speedKmh > 2) "%.1f L/100".format(d.l100) else "%.2f L/h".format(d.lph),
                    l("Depo %${d.fuelPct}", "Tank %${d.fuelPct}"),
                    "${d.range.toInt()} km"
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
            GaugeTile(
                key = "sensors", emoji = "🌡️", title = L8("SENSÖRLER", "SENSOREN"),
                status = statusOf("sensors", d),
                lines = listOf(
                    "MAF %.1f g/s".format(d.maf),
                    "MAP %.0f kPa".format(d.map),
                    "DPF %.1f kPa".format(d.dpfDiff)
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
        }

        // ---- SATIR 4 ----
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GaugeTile(
                key = "brake", emoji = "🛑", title = L8("FREN DURUMU", "BREMSZUSTAND"),
                status = statusOf("brake", d),
                lines = listOf(
                    if (d.brakePedal) l("BASILI", "GETRETEN") else l("SERBEST", "FREI"),
                    "%.1f bar".format(d.brakePress),
                    if (d.absOnline) "ABS ✓" else "ABS ✗"
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
            GaugeTile(
                key = "trip", emoji = "⏱️", title = L8("YOLCULUK & MOLA", "FAHRT & PAUSE"),
                status = statusOf("trip", d),
                lines = listOf(
                    "%02d:%02d".format(d.driveMin / 60, d.driveMin % 60),
                    "%.1f km".format(d.driveKm),
                    l("${d.restMin} dk mola", "${d.restMin} Min Pause")
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
        }

        // ---- SATIR 5 ----
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GaugeTile(
                key = "boost", emoji = "🌀", title = L8("MOTOR & TURBO", "MOTOR & LADEDRUCK"),
                status = statusOf("boost", d),
                lines = listOf(
                    "%.0f kPa".format(d.oilPress),
                    "%.0f kPa".format(d.boostPress),
                    "%.0f bar".format(d.railBar)
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
            GaugeTile(
                key = "temp", emoji = "🌡️", title = L8("HARARET / SICAKLIK", "TEMPERATUR"),
                status = statusOf("temp", d),
                lines = listOf(
                    "%.0f°C".format(d.coolTemp),
                    "%.0f°C".format(d.oilTemp),
                    "%.0f°C".format(d.transTemp)
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
        }

        // ---- SATIR 6: TAM GENİŞLİK — GENEL SAĞLIK ----
        GaugeTile(
            key = "overall", emoji = "🏁", title = L8("GENEL SAĞLIK SKORU", "GESAMTGESUNDHEIT"),
            status = statusOf("overall", d),
            lines = listOf(
                l("Skor %${d.overall} · Motor %${d.engineH} · DPF %${d.dpfH} · Akü %${d.battH}",
                    "Score %${d.overall} · Motor %${d.engineH} · DPF %${d.dpfH} · Batt. %${d.battH}"),
                l("Şanzıman %${d.transH} · Fren %${d.brakeH} · Sensör %${d.sensorH}",
                    "Getriebe %${d.transH} · Bremse %${d.brakeH} · Sensor %${d.sensorH}")
            ),
            modifier = Modifier.fillMaxWidth().weight(1f), onDetail = onDetail)
    }
}

@Composable
private fun GaugeTile(
    key: String,
    emoji: String,
    title: L8,
    status: GaugeStatus,
    lines: List<String>,
    modifier: Modifier = Modifier,
    onDetail: (String) -> Unit,
) {
    Card(
        onClick = { onDetail(key) },
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CockpitColors.panel),
        border = androidx.compose.foundation.BorderStroke(2.dp, CockpitColors.line)
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Başlık + LED
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("$emoji ${title.get()}",
                    color = CockpitColors.txt, fontSize = 9.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.weight(1f), maxLines = 2, lineHeight = 10.sp)
                Box(
                    Modifier.size(14.dp)
                        .background(if (status.red) CockpitColors.acc else CockpitColors.green, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (status.red) "!" else "✓", color = Color.White,
                        fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.height(2.dp))
            lines.forEachIndexed { i, line ->
                if (line.isNotBlank()) {
                    Text(
                        text = line,
                        color = if (i == 0) CockpitColors.txt else CockpitColors.sub,
                        fontSize = if (i == 0) 15.sp else 10.sp,
                        fontWeight = if (i == 0) FontWeight.Black else FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = if (key == "overall") 2 else 1,
                        lineHeight = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun CompactGaugeCard(
    title: String,
    icon: String,
    values: List<String>,
    ledColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CockpitColors.panel),
        border = androidx.compose.foundation.BorderStroke(2.dp, CockpitColors.line)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(ledColor, CircleShape)
                    .align(Alignment.TopEnd)
            ) {
                Text(
                    text = if (ledColor == CockpitColors.green) "✓" else "!",
                    color = Color.White, fontSize = 9.sp,
                    modifier = Modifier.align(Alignment.Center), fontWeight = FontWeight.Black
                )
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("$icon $title", fontSize = 12.sp, fontWeight = FontWeight.Black,
                    color = CockpitColors.txt, textAlign = TextAlign.Center, maxLines = 2)
                Spacer(Modifier.height(6.dp))
                values.forEachIndexed { index, value ->
                    if (value.isNotBlank()) {
                        Text(
                            text = value,
                            fontSize = if (index == 0) 17.sp else 12.sp,
                            fontWeight = if (index == 0) FontWeight.Black else FontWeight.SemiBold,
                            color = if (index == 0) CockpitColors.blue else CockpitColors.sub,
                            textAlign = TextAlign.Center, maxLines = 1
                        )
                        if (index < values.size - 1) Spacer(Modifier.height(1.dp))
                    }
                }
            }
        }
    }
}

/** 11 gösterge kartının alt açıklama panelleri (eski GaugePanel API'si korunur). */
@Composable
fun GaugePanel(title: String, rows: List<GaugeRow>, detailKey: String, onDetail: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .background(CockpitColors.panel, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Text(title, color = CockpitColors.txt, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { r ->
                Row(Modifier.fillMaxWidth().background(CockpitColors.panel2, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(r.label, color = CockpitColors.sub, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(r.value, color = r.color, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { onDetail(detailKey) },
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CockpitColors.blue)
        ) {
            Icon(Icons.Filled.Info, null, tint = CockpitColors.blue)
            Spacer(Modifier.width(6.dp))
            Text("ℹ️ " + T.detailBtn.get(), fontWeight = FontWeight.Bold)
        }
    }
}

data class GaugeRow(val label: String, val value: String, val color: Color = CockpitColors.txt)

fun GaugeRow(label: L8, value: String, color: Color = CockpitColors.txt): GaugeRow =
    GaugeRow(label.get(), value, color)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(title: String, body: String, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(20.dp).padding(bottom = 24.dp)) {
            Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = CockpitColors.txt)
            Spacer(Modifier.height(12.dp))
            Text(body, fontSize = 14.sp, lineHeight = 22.sp, color = CockpitColors.txt)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.acc)) {
                Text(T.back.get())
            }
        }
    }
}