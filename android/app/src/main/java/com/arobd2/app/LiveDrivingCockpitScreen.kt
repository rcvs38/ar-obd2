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
/**
 * v2.7.1 — Global tema paletini okuyan dinamik renkler.
 * Getter'lar ThemeState.current'a bağlı olduğu için tema değiştiğinde
 * bu renkleri kullanan tüm ekranlar anında yeniden çizilir.
 */
object CockpitColors {
    private val p get() = ThemeState.palette

    val bg get() = p.background
    val bg2 get() = p.surfaceVariant
    val panel get() = p.surface
    val panel2 get() = p.surfaceVariant
    val card get() = p.surface
    val line get() = p.border
    val txt get() = p.textPrimary
    val sub get() = p.textSecondary
    val acc get() = p.warning
    val green get() = p.success
    val amber get() = p.primary
    val orange get() = p.primary
    val blue get() = p.secondary
    val header get() = p.header
    val onHeader get() = p.onHeader
}

data class GaugeValue(
    val voltage: Double, val current: Double, val soc: Int, val soh: Double,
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
    val transH: Int, val brakeH: Int, val sensorH: Int
)

/** Gerçek PID değerleriyle doldurulan kokpit durumu. NaN = veri yok / N/A. */
class CockpitState {
    var data by mutableStateOf(
        GaugeValue(
            Double.NaN, Double.NaN, -1, Double.NaN, -1, 0, 0, false,
            0, 0, -1, Double.NaN, Double.NaN,
            Double.NaN, Double.NaN, Double.NaN, -1, Double.NaN,
            Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN,
            Double.NaN, Double.NaN, false, false, false, 0, 0.0, 120,
            Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN,
            -1, -1, -1, -1, -1, -1, -1
        )
    )

    /** Gerçek LiveRuntime verilerini kokpite aktarır. Demo/simülasyon yoktur. */
    suspend fun runLive(scope: kotlinx.coroutines.CoroutineScope, onTick: (GaugeValue) -> Unit) {
        var sumKmh = 0.0
        var samples = 0
        var maxKmh = 0.0
        var driveKm = 0.0
        val started = System.currentTimeMillis()
        scope.launch {
            while (true) {
                delay(500)
                val r = LiveRuntime.readings
                val prev = data
                val speed = LiveRuntime.speed
                if (speed.isFinite() && speed >= 0) {
                    sumKmh += speed; samples++; if (speed > maxKmh) maxKmh = speed
                    driveKm += speed / 3600.0 * 0.5
                }
                val maf = r["MAF"] ?: Double.NaN
                val lph = if (maf.isFinite() && maf > 0) (maf * 3600.0) / (14.5 * 835.0) else Double.NaN
                val l100 = if (lph.isFinite() && speed.isFinite() && speed > 2) lph / speed * 100.0 else Double.NaN
                val fuel = r["FUEL_LEVEL"] ?: Double.NaN
                val tank = Prefs.selectedVehicle.tankL.takeIf { it > 0 } ?: 58.0
                val range = if (fuel.isFinite() && l100.isFinite() && l100 > 0.05)
                    (tank * fuel / 100.0) / l100 * 100.0 else Double.NaN
                val battDays = r["BATT_DAYS"] ?: Double.NaN
                val soh = if (battDays.isFinite()) 100.0 - battDays * 100.0 / FormulaEngine.EFB_LIFETIME_DAYS else Double.NaN
                val brake = r["BRAKE_PRESS"] ?: Double.NaN
                val oilPress = r["OIL_PRESS"] ?: Double.NaN
                val boost = r["BOOST_PRESS"] ?: (r["MAP"] ?: Double.NaN)
                val cool = LiveRuntime.coolTemp
                val egt1 = r["EGT_PRE_TURBO"] ?: Double.NaN
                val egt2 = r["EGT_DPF_IN"] ?: Double.NaN
                val egt3 = r["EGT_DPF_OUT"] ?: Double.NaN
                val active = LiveRuntime.activeDtc
                val mil = LiveRuntime.mil
                val knownHealth = listOf(
                    if (cool.isFinite() && cool in 60.0..105.0) 100 else if (cool.isFinite()) 40 else -1,
                    if (LiveRuntime.voltage.isFinite() && LiveRuntime.voltage in 12.2..14.7) 100 else if (LiveRuntime.voltage.isFinite()) 40 else -1,
                    if (active != null && active == 0) 100 else if (active != null) 50 else -1,
                )
                val overall = knownHealth.filter { it >= 0 }.let {
                    if (it.isEmpty()) -1 else it.average().toInt()
                }
                val newData = prev.copy(
                    voltage = LiveRuntime.voltage,
                    current = r["BATT_CURR"] ?: Double.NaN,
                    soc = (r["BATT_SOC"] ?: Double.NaN).let { if (it.isFinite()) it.toInt() else -1 },
                    soh = soh,
                    battDays = if (battDays.isFinite()) battDays.toInt() else -1,
                    activeDtc = active ?: 0,
                    pendingDtc = ObdRuntime.lastDtc?.pending?.size ?: 0,
                    mil = mil ?: false,
                    speedKmh = if (speed.isFinite()) speed.toInt() else 0,
                    rpm = if (LiveRuntime.rpm.isFinite()) LiveRuntime.rpm.toInt() else 0,
                    gear = (r["GEAR_POS"] ?: Double.NaN).let { if (it.isFinite()) it.toInt() else -1 },
                    avgSpeed = if (samples > 0) sumKmh / samples else Double.NaN,
                    maxSpeed = if (maxKmh > 0) maxKmh else Double.NaN,
                    l100 = l100,
                    lph = lph,
                    fuelPct = if (fuel.isFinite()) fuel.toInt() else -1,
                    range = range,
                    maf = maf,
                    map = r["MAP"] ?: Double.NaN,
                    dpfDiff = r["DPF_DIFF_PRESS"] ?: Double.NaN,
                    egt1 = egt1, egt2 = egt2, egt3 = egt3,
                    egrA = r["EGR_A_POS"] ?: Double.NaN,
                    egrB = r["EGR_B_POS"] ?: Double.NaN,
                    railBar = (r["FRP"] ?: Double.NaN).let { if (it.isFinite()) it / 100.0 else Double.NaN },
                    brakePress = brake,
                    brakePedal = brake.isFinite() && brake > 5.0,
                    absOnline = LiveRuntime.absOnline == true,
                    vacPump = false,
                    driveMin = ((System.currentTimeMillis() - started) / 60000L).toInt(),
                    driveKm = driveKm,
                    transTemp = r["TFT"] ?: Double.NaN,
                    oilTemp = r["EOT"] ?: Double.NaN,
                    coolTemp = cool,
                    dpfsTemp = egt2,
                    oilPress = oilPress,
                    boostPress = boost,
                    overall = overall,
                    engineH = knownHealth[0],
                    dpfH = if (r["DPF_DIFF_PRESS"]?.isFinite() == true) {
                        val d = r["DPF_DIFF_PRESS"]!!
                        if (d < 25) 100 else 50
                    } else -1,
                    battH = knownHealth[1],
                    transH = -1,
                    brakeH = if (LiveRuntime.absOnline == null) -1 else if (LiveRuntime.absOnline == true) 100 else 40,
                    sensorH = if (maf.isFinite() || cool.isFinite()) 90 else -1,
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
    "battery" -> GaugeStatus(d.voltage.isFinite() && !(d.voltage in 12.0..15.0 && (d.soc < 0 || d.soc >= 75)), T.alertBattery)
    "fault" -> GaugeStatus(LiveRuntime.activeDtc != null && (LiveRuntime.activeDtc!! > 0 || LiveRuntime.mil == true), T.alertFault)
    "fuse" -> GaugeStatus(LiveRuntime.absOnline == false, L8("Sigorta/ECU devresi", "Sicherung/ECU-Kreis"))
    "speed" -> GaugeStatus(d.rpm > 4300, L8("Aşırı devir", "Überdrehzahl"))
    "fuel" -> GaugeStatus(d.range.isFinite() && (d.range < 80 || (d.fuelPct in 0..14)), T.alertFuel)
    "sensors" -> GaugeStatus(d.maf.isFinite() && !(d.maf in 2.0..150.0), L8("Sensör sapması", "Sensorabweichung"))
    "brake" -> GaugeStatus(LiveRuntime.absOnline == false, T.alertBrake)
    "trip" -> GaugeStatus(d.driveMin >= 120, L8("Mola zamanı", "Pausenzeit"))
    "boost" -> GaugeStatus(d.oilPress.isFinite() && d.oilPress < 100, T.alertPressure)
    "temp" -> GaugeStatus(d.coolTemp.isFinite() && d.coolTemp > 102, T.alertTemp)
    else -> GaugeStatus(d.overall >= 0 && d.overall < 75, T.alertGeneral)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveDrivingCockpitScreen(onBack: () -> Unit) {
    val state = remember { CockpitState() }
    var selectedDetail by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // v2.7.1 — Global tema yönetimi (tüm ekranlarla paylaşılır)
    val currentTheme = ThemeState.current
    val themeColors = ThemeState.palette
    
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
        state.runLive(scope) { d ->
            if (!Prefs.soundAlerts) return@runLive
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
            Surface(color = themeColors.surface, tonalElevation = 0.dp) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, null, tint = themeColors.textPrimary)
                    }
                    Text("🏎️ " + T.liveCockpit.get() + " v2.7.1",
                        color = themeColors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Black,
                        modifier = Modifier.weight(1f), maxLines = 2)
                    
                    // Tema Seçici
                    ThemeSelector(
                        currentTheme = currentTheme,
                        onThemeChange = { ThemeState.set(it) }
                    )
                    
                    Spacer(Modifier.width(4.dp))
                    
                    // Sesli Asistan Butonu
                    IconButton(
                        onClick = { showVoiceAssistant = !showVoiceAssistant },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Text("🎤", fontSize = 18.sp)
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
                            containerColor = if (Prefs.soundAlerts) themeColors.primary else themeColors.surfaceVariant,
                            contentColor = if (Prefs.soundAlerts) themeColors.onHeader else themeColors.textSecondary)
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

private fun fmt(v: Double, unit: String = "", digits: Int = 1): String =
    if (v.isFinite()) (if (digits <= 0) "%.0f" else "%.${digits}f").format(v) + unit else "N/A"

private fun pct(v: Int): String = if (v >= 0) "%$v" else "N/A"

@Composable
private fun CompactCockpitGrid(d: GaugeValue, onDetail: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {

        // ---- SATIR 1 ----
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GaugeTile(
                key = "battery", emoji = "🔋", title = L8("AKÜ DURUMU", "BATTERIESTATUS"),
                status = statusOf("battery", d),
                lines = listOf(
                    fmt(d.voltage, " V", 1),
                    "SOC ${pct(d.soc)} · " + fmt(d.current, " A", 0),
                    l("SOH ${if (d.soh.isFinite()) pct(d.soh.toInt()) else "N/A"} · ${if (d.battDays >= 0) "${d.battDays} gün" else "N/A"}",
                        "SOH ${if (d.soh.isFinite()) pct(d.soh.toInt()) else "N/A"} · ${if (d.battDays >= 0) "${d.battDays} Tage" else "N/A"}")
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
            GaugeTile(
                key = "fault", emoji = "🚨", title = L8("CANLI ARIZA", "LIVE-FEHLER"),
                status = statusOf("fault", d),
                lines = listOf(
                    l("${LiveRuntime.activeDtc?.toString() ?: "N/A"} Aktif", "${LiveRuntime.activeDtc?.toString() ?: "N/A"} Aktiv"),
                    l("${ObdRuntime.lastDtc?.pending?.size?.toString() ?: "N/A"} Bekleyen",
                        "${ObdRuntime.lastDtc?.pending?.size?.toString() ?: "N/A"} Pendente"),
                    when (LiveRuntime.mil) { true -> "MIL ⚠"; false -> "MIL ✓"; null -> "MIL N/A" }
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
        }

        // ---- SATIR 2 ----
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val ecm = ObdRuntime.modules["ECM"]
            val tcm = ObdRuntime.modules["TCM"]
            GaugeTile(
                key = "fuse", emoji = "⚡", title = L8("SİGORTA & DEVRE", "SICHERUNG & KREIS"),
                status = statusOf("fuse", d),
                lines = listOf(
                    "7E0 ${if (ecm == true) "✓" else if (ecm == false) "✗" else "N/A"}  " +
                        "7E1 ${if (tcm == true) "✓" else if (tcm == false) "✗" else "N/A"}",
                    "760 " + when (LiveRuntime.absOnline) { true -> "✓"; false -> "✗"; null -> "N/A" },
                    l("Sigorta bulucu hazır", "Sicherungssuche bereit")
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
            GaugeTile(
                key = "speed", emoji = "🚗", title = L8("HIZ & DEVİR", "TEMPO & DREHZAHL"),
                status = statusOf("speed", d),
                lines = listOf(
                    if (LiveRuntime.speed.isFinite()) "${d.speedKmh} km/h" else "N/A",
                    if (LiveRuntime.rpm.isFinite()) "${d.rpm} rpm" else "N/A",
                    l("Vites ${if (d.gear >= 0) LiveDict.gear(d.gear) else "N/A"} · Ø ${fmt(d.avgSpeed, "", 0)}",
                        "Gang ${if (d.gear >= 0) LiveDict.gear(d.gear) else "N/A"} · Ø ${fmt(d.avgSpeed, "", 0)}")
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
        }

        // ---- SATIR 3 ----
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GaugeTile(
                key = "fuel", emoji = "⛽", title = L8("YAKIT & MENZİL", "KRAFTSTOFF & REICHWEITE"),
                status = statusOf("fuel", d),
                lines = listOf(
                    if (LiveRuntime.speed.isFinite() && LiveRuntime.speed > 2) fmt(d.l100, " L/100", 1)
                    else fmt(d.lph, " L/h", 2),
                    l("Depo ${pct(d.fuelPct)}", "Tank ${pct(d.fuelPct)}"),
                    fmt(d.range, " km", 0)
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
            GaugeTile(
                key = "sensors", emoji = "🌡️", title = L8("SENSÖRLER", "SENSOREN"),
                status = statusOf("sensors", d),
                lines = listOf(
                    "MAF " + fmt(d.maf, " g/s", 1),
                    "MAP " + fmt(d.map, " kPa", 0),
                    "DPF " + fmt(d.dpfDiff, " kPa", 1)
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
        }

        // ---- SATIR 4 ----
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GaugeTile(
                key = "brake", emoji = "🛑", title = L8("FREN DURUMU", "BREMSZUSTAND"),
                status = statusOf("brake", d),
                lines = listOf(
                    when {
                        !d.brakePress.isFinite() -> "N/A"
                        d.brakePedal -> l("BASILI", "GETRETEN")
                        else -> l("SERBEST", "FREI")
                    },
                    fmt(d.brakePress, " bar", 1),
                    when (LiveRuntime.absOnline) { true -> "ABS ✓"; false -> "ABS ✗"; null -> "ABS N/A" }
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
            GaugeTile(
                key = "trip", emoji = "⏱️", title = L8("YOLCULUK & MOLA", "FAHRT & PAUSE"),
                status = statusOf("trip", d),
                lines = listOf(
                    "%02d:%02d".format(d.driveMin / 60, d.driveMin % 60),
                    fmt(d.driveKm, " km", 1),
                    l("${(120 - d.driveMin).coerceAtLeast(0)} dk mola", "${(120 - d.driveMin).coerceAtLeast(0)} Min Pause")
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
        }

        // ---- SATIR 5 ----
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GaugeTile(
                key = "boost", emoji = "🌀", title = L8("MOTOR & TURBO", "MOTOR & LADEDRUCK"),
                status = statusOf("boost", d),
                lines = listOf(
                    "Yağ " + fmt(d.oilPress, " kPa", 0),
                    "Turbo " + fmt(d.boostPress, " kPa", 0),
                    "Rail " + fmt(d.railBar, " bar", 0)
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
            GaugeTile(
                key = "temp", emoji = "🌡️", title = L8("HARARET / SICAKLIK", "TEMPERATUR"),
                status = statusOf("temp", d),
                lines = listOf(
                    fmt(d.coolTemp, "°C", 0),
                    fmt(d.oilTemp, "°C", 0),
                    fmt(d.transTemp, "°C", 0)
                ),
                modifier = Modifier.weight(1f), onDetail = onDetail)
        }

        // ---- SATIR 6: TAM GENİŞLİK — GENEL SAĞLIK ----
        GaugeTile(
            key = "overall", emoji = "🏁", title = L8("GENEL SAĞLIK SKORU", "GESAMTGESUNDHEIT"),
            status = statusOf("overall", d),
            lines = listOf(
                l("Skor ${pct(d.overall)} · Motor ${pct(d.engineH)} · DPF ${pct(d.dpfH)} · Akü ${pct(d.battH)}",
                    "Score ${pct(d.overall)} · Motor ${pct(d.engineH)} · DPF ${pct(d.dpfH)} · Batt. ${pct(d.battH)}"),
                l("Şanzıman ${pct(d.transH)} · Fren ${pct(d.brakeH)} · Sensör ${pct(d.sensorH)}",
                    "Getriebe ${pct(d.transH)} · Bremse ${pct(d.brakeH)} · Sensor ${pct(d.sensorH)}")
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