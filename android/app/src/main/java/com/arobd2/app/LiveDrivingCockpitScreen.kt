package com.arobd2.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * LiveDrivingCockpitScreen.kt — 11 Özel Gösterge Kartı + Her kartın altında
 * "ℹ️ DETAY / AÇIKLAMA" butonu (BottomSheet/modal açılır).
 */
object CockpitColors {
    // Turkuaz (Türkis) Car Scanner teması
    val bg = Color(0xFFF5F7F8)      // açık gri-beyaz arka plan
    val panel = Color(0xFFFFFFFF)   // beyaz kartlar
    val panel2 = Color(0xFFE0F7FA)  // açık turkuaz kart içi
    val line = Color(0xFFB2EBF2)    // ince turkuaz çizgi
    val txt = Color(0xFF004D40)     // koyu teal metin
    val sub = Color(0xFF00838F)     // koyu turkuaz alt metin
    val acc = Color(0xFFE53935)     // kırmızı (bağlantı kes / alarm)
    val green = Color(0xFF00897B)   // turkuaz yeşil (bağlandı / CONNECT)
    val amber = Color(0xFFF1C40F)
    val blue = Color(0xFF00ACC1)    // canlı turkuaz vurgu
    val header = Color(0xFF00ACC1)  // üst bar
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
    var elapsed by mutableStateOf(0L)
    private var sumKmh = 0.0
    private var samples = 0

    fun startDemo(onTick: () -> Unit) {
        var frame = 0
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            while (true) {
                delay(600)
                frame++
                val wave = (frame % 7) / 7.0
                val prev = data
                sumKmh += prev.speedKmh
                samples++
                val avg = sumKmh / samples.coerceAtLeast(1)
                data = prev.copy(
                    speedKmh = (62 + 62 * wave).toInt(),
                    rpm = (850 + 2200 * wave).toInt(),
                    voltage = 12.6 + 0.3 * kotlin.math.sin(frame / 14.0),
                    current = (-3 + 14 * wave).toInt().toDouble(),
                    maf = 2 + 22 * wave,
                    map = 80 + 160 * wave,
                    railBar = 30 + 90 * wave,
                    dpfDiff = 9 + 8 * wave,
                    egt1 = 300 + 300 * wave, egt2 = 280 + 280 * wave, egt3 = 210 + 220 * wave,
                    oilTemp = 92 + 3 * wave, coolTemp = 88 + 4 * wave, transTemp = 80 + 6 * wave,
                    dpfsTemp = 280 + 280 * wave,
                    oilPress = 120 + 240 * wave, boostPress = 95 + 130 * wave,
                    brakePedal = frame % 9 == 0,
                    brakePress = if (frame % 9 == 0) (18 + (frame % 4)) .toDouble() else 0.8,
                    lph = (0.8 + 2.6 * wave),
                    l100 = if ((60 + 60 * wave) > 2) (((0.8 + 2.6 * wave) / (60 + 60 * wave)) * 100) else 0.0,
                    maxSpeed = if ((60 + 60 * wave) > prev.maxSpeed) (60 + 60 * wave) else prev.maxSpeed,
                    avgSpeed = avg,
                    range = if ((0.8 + 2.6 * wave) > 0.05) ((58.0 * 0.58) / ((0.8 + 2.6 * wave) / (60 + 60 * wave) * 100)) * 100 else 0.0,
                    fuelPct = if (frame % 50 == 0) (prev.fuelPct - 1).coerceAtLeast(20) else prev.fuelPct,
                    driveMin = (frame / 60).toInt(),
                    driveKm = prev.driveKm + (if ((60 + 60 * wave) > 0) (60 + 60 * wave) / 3600.0 else 0.0),
                    restMin = (120 - (frame / 60)).coerceAtLeast(0),
                    overall = (55 + 34 * wave).toInt(),
                )
                onTick()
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

@Composable
fun LiveDrivingCockpitScreen(onBack: () -> Unit) {
    val state = remember { CockpitState() }
    var selectedDetail by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        state.startDemo { }
    }

    val d = state.data
    var sheetText by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize()) {
            // Üst Bar
            Surface(color = CockpitColors.header, tonalElevation = 0.dp) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, null, tint = Color.White)
                    }
                    Text("🚗 Canlı Sürüş Kokpiti (11 Gösterge)", 
                         color = Color.White,
                         fontSize = 16.sp, 
                         fontWeight = FontWeight.Black,
                         modifier = Modifier.weight(1f))
                }
            }

            // 11 GÖSTERGE IZGARASI - KAYDIRMA YOK (Sıfır Scroll)
            CompactCockpitGrid(d, onDetail = { key ->
                sheetText = detailBody(key).get()
                selectedDetail = key
            })
        }
        if (selectedDetail != null) {
            DetailSheet(
                title = COCKPIT_CARDS.firstOrNull { it.detailKey == selectedDetail }?.detailTitle?.get()
                    ?: "Detay",
                body = sheetText,
                onDismiss = { selectedDetail = null })
        }
    }
}

@Composable
private fun CompactCockpitGrid(d: GaugeValue, onDetail: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(8.dp)) {
        // SATIR 1: 2 kart - Otomatik ölçeklenen yükseklik
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactGaugeCard(
                title = "🔋 AKÜ",
                icon = "🔋",
                values = listOf(
                    "${d.voltage.toInt()}V",
                    "${d.soc}%",
                    "${d.current.toInt()}A"
                ),
                ledColor = if (d.voltage > 12.2 && d.voltage < 15.0 && d.soc >= 75) Color.Green else Color.Red,
                onClick = { onDetail("battery") },
                modifier = Modifier.weight(1f)
            )
            CompactGaugeCard(
                title = "🚨 ARIZA",
                icon = "🚨",
                values = listOf(
                    "${d.activeDtc} Aktif",
                    "${d.pendingDtc} Bekleyen",
                    if (d.mil) "MIL ⚠" else "MIL ✓"
                ),
                ledColor = if (d.activeDtc > 0 || d.pendingDtc > 0 || d.mil) Color.Red else Color.Green,
                onClick = { onDetail("fault") },
                modifier = Modifier.weight(1f)
            )
        }
        
        // SATIR 2: 2 kart
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactGaugeCard(
                title = "⚡ SİGORTA",
                icon = "⚡",
                values = listOf(
                    "7E0: ✓",
                    "7E1: ✓",
                    "760: ✓"
                ),
                ledColor = if (d.absOnline) Color.Green else Color.Red,
                onClick = { onDetail("fuse") },
                modifier = Modifier.weight(1f)
            )
            CompactGaugeCard(
                title = "🚗 HIZ",
                icon = "🚗",
                values = listOf(
                    "${d.speedKmh} km/h",
                    "${d.rpm} rpm",
                    "Vites: D${d.gear}"
                ),
                ledColor = if (d.rpm <= 4300) Color.Green else Color.Red,
                onClick = { onDetail("speed") },
                modifier = Modifier.weight(1f)
            )
        }
        
        // SATIR 3: 2 kart
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactGaugeCard(
                title = "⛽ YAKIT",
                icon = "⛽",
                values = listOf(
                    "${d.l100.toInt()} L/100km",
                    "${d.fuelPct}% Depo",
                    "${d.range.toInt()} km"
                ),
                ledColor = if (d.range >= 80 && d.fuelPct >= 15) Color.Green else Color.Red,
                onClick = { onDetail("fuel") },
                modifier = Modifier.weight(1f)
            )
            CompactGaugeCard(
                title = "🌡️ SENSÖR",
                icon = "🌡️",
                values = listOf(
                    "${d.maf.toInt()} g/s",
                    "${d.map.toInt()} kPa",
                    "${d.dpfDiff.toInt()} kPa"
                ),
                ledColor = if (d.maf >= 2 && d.maf <= 150 && d.map >= 85 && d.map <= 260) Color.Green else Color.Red,
                onClick = { onDetail("sensors") },
                modifier = Modifier.weight(1f)
            )
        }
        
        // SATIR 4: 2 kart
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactGaugeCard(
                title = "🛑 FREN",
                icon = "🛑",
                values = listOf(
                    if (d.brakePedal) "BASILI" else "SERBEST",
                    "${d.brakePress.toInt()} bar",
                    if (d.absOnline) "ABS ✓" else "ABS ✗"
                ),
                ledColor = if (d.absOnline) Color.Green else Color.Red,
                onClick = { onDetail("brake") },
                modifier = Modifier.weight(1f)
            )
            CompactGaugeCard(
                title = "⏱️ YOLCULUK",
                icon = "⏱️",
                values = listOf(
                    "${d.driveMin / 60}:${d.driveMin % 60}",
                    "${d.driveKm.toInt()} km",
                    "${d.restMin} dk mola"
                ),
                ledColor = if (d.driveMin < 120) Color.Green else Color.Red,
                onClick = { onDetail("trip") },
                modifier = Modifier.weight(1f)
            )
        }
        
        // SATIR 5: 2 kart
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactGaugeCard(
                title = "🌀 BASINÇ",
                icon = "🌀",
                values = listOf(
                    "${d.oilPress.toInt()} kPa",
                    "${d.boostPress.toInt()} kPa",
                    "${d.railBar.toInt()} bar"
                ),
                ledColor = if (d.oilPress >= 100 && d.boostPress <= 260) Color.Green else Color.Red,
                onClick = { onDetail("boost") },
                modifier = Modifier.weight(1f)
            )
            CompactGaugeCard(
                title = "🌡️ SICAKLIK",
                icon = "🌡️",
                values = listOf(
                    "${d.coolTemp.toInt()}°C",
                    "${d.oilTemp.toInt()}°C",
                    "${d.transTemp.toInt()}°C"
                ),
                ledColor = if (d.coolTemp <= 102 && d.transTemp <= 115) Color.Green else Color.Red,
                onClick = { onDetail("temp") },
                modifier = Modifier.weight(1f)
            )
        }
        
        // SATIR 6: TAM GENİŞLİKTE 1 KART (11. Gösterge)
        CompactGaugeCard(
            title = "🏁 GENEL SAĞLIK",
            icon = "🏁",
            values = listOf(
                "%${d.overall} Skor",
                "Motor: %${d.engineH}",
                "DPF: %${d.dpfH}",
                "Akü: %${d.battH}"
            ),
            ledColor = if (d.overall >= 75) Color.Green else Color.Red,
            onClick = { onDetail("overall") },
            modifier = Modifier.fillMaxWidth().weight(0.8f)
        )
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
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        border = androidx.compose.foundation.BorderStroke(2.dp, CockpitColors.line)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            // LED GÖSTERGESİ (sağ üst köşe)
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(ledColor, androidx.compose.foundation.shape.CircleShape)
                    .align(Alignment.TopEnd)
            ) {
                Text(
                    text = if (ledColor == Color.Green) "🟢" else "🔴",
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // BAŞLIK VE İKON
                Text(
                    text = "$icon $title",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = CockpitColors.txt,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1
                )
                
                Spacer(Modifier.height(8.dp))
                
                // DEĞERLER
                values.forEachIndexed { index, value ->
                    if (value.isNotBlank()) {
                        Text(
                            text = value,
                            fontSize = if (index == 0) 18.sp else 13.sp,
                            fontWeight = if (index == 0) FontWeight.Black else FontWeight.SemiBold,
                            color = if (index == 0) CockpitColors.blue else CockpitColors.sub,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 1
                        )
                        if (index < values.size - 1) {
                            Spacer(Modifier.height(2.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CockpitGrid(d: GaugeValue, onDetail: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GaugePanel(title = "🔋 " + L8("AKÜ DURUMU", "BATTERIESTATUS").get() + " · Volt / Amper / SOC / Ömür",
            rows = buildGaugeRows(d),
            detailKey = "battery", onDetail = onDetail)
        GaugePanel(title = "🚨 " + L8("CANLI ARIZA GÖSTERGESİ", "LIVE-FEHLERANZEIGE").get() + " · Mode 03/07 · MIL",
            rows = listOf(
                GaugeRow(L8("Aktif Arıza", "Aktive Fehler"), "${d.activeDtc}"),
                GaugeRow(L8("Bekleyen Arıza", "Pendente Fehler"), "${d.pendingDtc}"),
                GaugeRow(L8("MIL", "MIL"),
                    if (d.mil) L8("Kırmızı: Arıza Var", "Rot: Fehler").get()
                    else L8("Yeşil: Temiz", "Grün: Sauber").get(), if (d.mil) CockpitColors.acc else CockpitColors.green)),
            detailKey = "fault", onDetail = onDetail)
        GaugePanel(title = "⚡ " + L8("SİGORTA & ELEKTRİK DEVRE DURUMU", "SICHERUNGS- & STROMKREISSTATUS").get(),
            rows = listOf(
                GaugeRow("7E0 PCM", "✓", CockpitColors.green),
                GaugeRow("7E1 TCM", "✓", CockpitColors.green),
                GaugeRow("760 ABS", if (d.absOnline) "✓" else "✗",
                    if (d.absOnline) CockpitColors.green else CockpitColors.acc),
                GaugeRow(L8("Devre Durumu", "Stromkreis"), L8("Tüm Devreler Sağlam", "Alle OK").get(),
                    CockpitColors.green)),
            detailKey = "fuse", onDetail = onDetail)
        GaugePanel(title = "🚗 " + L8("HIZ & DEVİR", "GESCHWINDIGKEIT & DREHZAHL").get(),
            rows = listOf(
                GaugeRow("km/h", "${d.speedKmh} km/h", CockpitColors.blue),
                GaugeRow("RPM", "${d.rpm}", CockpitColors.amber),
                GaugeRow(L8("Aktif Vites", "Gang"), FormulaEngine.gearLabel(d.gear)),
                GaugeRow(L8("Ortalama", "Schnitt"), "${d.avgSpeed.toInt()} km/h"),
                GaugeRow(L8("Maksimum", "Max"), "${d.maxSpeed.toInt()} km/h")),
            detailKey = "speed", onDetail = onDetail)
        GaugePanel(title = "⛽ " + L8("YAKIT DURUMU & MENZİL", "KRAFTSTOFF & REICHWEITE").get(),
            rows = listOf(
                GaugeRow(L8("Anlık Tüketim", "Verbrauch"),
                    if (d.speedKmh > 2) "%.1f L/100km".format(d.l100)
                    else "%.2f L/h".format(d.lph)),
                GaugeRow(L8("Harcanan", "Verbraucht"), "%.1f L".format(d.litersUsed)),
                GaugeRow(L8("Depodaki", "Tank"), "%d%% · %.1f / 58L".format(d.fuelPct, 58.0 * d.fuelPct / 100)),
                GaugeRow(L8("Menzil", "Reichweite"), "%.0f km".format(d.range), CockpitColors.blue)),
            detailKey = "fuel", onDetail = onDetail)
        GaugePanel(title = "🌡️ " + L8("SENSÖRLER DURUMU", "SENSORSTATUS").get(),
            rows = listOf(
                GaugeRow("MAF", "%.1f g/s".format(d.maf)),
                GaugeRow("MAP Turbo", "%.0f kPa".format(d.map)),
                GaugeRow("DPF Fark", "%.1f kPa".format(d.dpfDiff)),
                GaugeRow("EGT 1/2/3", "%.0f / %.0f / %.0f °C".format(d.egt1, d.egt2, d.egt3)),
                GaugeRow("EGR A/B", "%.0f%% / %.0f%%".format(d.egrA, d.egrB)),
                GaugeRow("Rail", "%.0f bar".format(d.railBar))),
            detailKey = "sensors", onDetail = onDetail)
        GaugePanel(title = "🛑 " + L8("FREN DURUMU", "BREMSZUSTAND").get(),
            rows = listOf(
                GaugeRow(L8("Pedal", "Pedal"), if (d.brakePedal) L8("BASILI", "GETRETEN").get()
                    else L8("SERBEST", "FREI").get(), if (d.brakePedal) CockpitColors.green else CockpitColors.sub),
                GaugeRow(L8("Hidrolik Basınç", "Bremsdruck"), "%.1f bar".format(d.brakePress)),
                GaugeRow("ABS/DSC (760)", if (d.absOnline) "✓" else "✗",
                    if (d.absOnline) CockpitColors.green else CockpitColors.acc),
                GaugeRow(L8("Vakum Pompa", "Vakuumpumpe"), "✓", CockpitColors.green)),
            detailKey = "brake", onDetail = onDetail)
        GaugePanel(title = "⏱️ " + L8("YOLCULUK & MOLA ZAMANI", "FAHRTZEIT & PAUSENEMPFEHLUNG").get(),
            rows = listOf(
                GaugeRow(L8("Sürüş Süresi", "Fahrzeit"), "%02d:%02d Saat:Dk".format(d.driveMin / 60, d.driveMin % 60)),
                GaugeRow(L8("Mesafe", "Strecke"), "%.1f km".format(d.driveKm)),
                GaugeRow(L8("Mola Geri Sayım", "Pause Countdown"), "${d.restMin} dk", CockpitColors.amber),
                GaugeRow(L8("Şanzıman Yağı", "Getriebeöl"), "%.0f °C".format(d.transTemp)),
                GaugeRow(L8("Motor Yağı", "Motoröl"), "%.0f °C".format(d.oilTemp))),
            detailKey = "trip", onDetail = onDetail)
        GaugePanel(title = "🌀 " + L8("MOTOR & TURBO BASINCI", "MOTOR- & LADEDRUCK").get(),
            rows = listOf(
                GaugeRow(L8("Yağ Basıncı", "Öldruck"), "%.0f kPa".format(d.oilPress)),
                GaugeRow(L8("Turbo Basıncı", "Ladedruck"), "%.0f kPa".format(d.boostPress)),
                GaugeRow(L8("Rail Basıncı", "Raildruck"), "%.0f bar".format(d.railBar)),
                GaugeRow(L8("DPF Fark", "DPF-Differenz"), "%.1f kPa".format(d.dpfDiff))),
            detailKey = "boost", onDetail = onDetail)
        GaugePanel(title = "🌡️ " + L8("HARARET / SICAKLIKLAR", "MOTORTEMPERATUR").get(),
            rows = listOf(
                GaugeRow(L8("Soğutma Suyu", "Kühlmittel"), "%.0f °C".format(d.coolTemp),
                    if (d.coolTemp > 112) CockpitColors.acc else CockpitColors.txt),
                GaugeRow(L8("Motor Yağı", "Motoröl"), "%.0f °C".format(d.oilTemp)),
                GaugeRow(L8("Şanzıman Yağı", "Getriebeöl"), "%.0f °C".format(d.transTemp)),
                GaugeRow(L8("DPF Egzoz", "DPF-Abgas"), "%.0f °C".format(d.dpfsTemp))),
            detailKey = "temp", onDetail = onDetail)
        // Genel sağlık bandı
        val bandColor = when {
            d.overall >= 85 -> CockpitColors.green
            d.overall >= 60 -> CockpitColors.amber
            else -> CockpitColors.acc
        }
        val bandText = when {
            d.overall >= 85 -> L8("MÜKEMMEL", "AUSGEZEICHNET").get()
            d.overall >= 60 -> L8("DİKKAT", "ACHTUNG").get()
            else -> L8("ACİL SERVİS", "WERKSTATT").get()
        }
        GaugePanel(title = "🏁 " + L8("GENEL DURUM BİLDİRİMİ", "GESAMTZUSTAND").get(),
            rows = listOf(
                GaugeRow(L8("Genel Sağlık Skoru", "Gesamt-Gesundheit"), "%d%%".format(d.overall), bandColor),
                GaugeRow(L8("Durum Bandı", "Status"), bandText, bandColor),
                GaugeRow("Motor/DPF/Akü", "${d.engineH}% / ${d.dpfH}% / ${d.battH}%"),
                GaugeRow("Şanzıman/Fren/Sensör", "${d.transH}% / ${d.brakeH}% / ${d.sensorH}%")),
            detailKey = "overall", onDetail = onDetail)
    }
}

data class GaugeRow(val label: String, val value: String, val color: Color = CockpitColors.txt)

/** GaugeRow(L8(...), ...) çağrılarını otomatik çeviren aşırı yükleme. */
fun GaugeRow(label: L8, value: String, color: Color = CockpitColors.txt): GaugeRow =
    GaugeRow(label.get(), value, color)

@Composable
fun GaugePanel(title: String, rows: List<GaugeRow>, detailKey: String, onDetail: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .background(CockpitColors.panel, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Text(title, color = CockpitColors.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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

private fun buildGaugeRows(d: GaugeValue): List<GaugeRow> {
    val soh = FormulaEngine.batterySoh(d.battDays.toDouble())
    val months = FormulaEngine.batteryRemainingMonths(soh)
    return listOf(
        GaugeRow(T.vol.get(), "%.2f V".format(d.voltage), CockpitColors.blue),
        GaugeRow(T.amp.get(), "%+.1f A".format(d.current),
            if (d.current >= 0) CockpitColors.green else CockpitColors.acc),
        GaugeRow(T.watt.get(), "%.0f W".format(FormulaEngine.batteryPowerWatt(d.voltage, d.current))),
        GaugeRow(T.soc.get(), "%d%%".format(d.soc)),
        GaugeRow(T.soh.get(), "%.0f%%".format(soh)),
        GaugeRow(T.life.get(), "~%.0f ay · %d gün".format(months, d.battDays)),
    )
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(title: String, body: String, onDismiss: () -> Unit) {
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(20.dp).padding(bottom = 24.dp)) {
            Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text(body, fontSize = 14.sp, lineHeight = 22.sp)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.acc)) {
                Text(T.back.get())
            }
        }
    }
}
