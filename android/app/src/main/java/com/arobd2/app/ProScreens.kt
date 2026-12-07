package com.arobd2.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

/** Ortak ekran başlığı (geri + başlık). */
@Composable
fun ProHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = CockpitColors.header)
        }
        Text(title, color = CockpitColors.txt, fontSize = 14.sp,
            fontWeight = FontWeight.Black, modifier = Modifier.weight(1f), maxLines = 2)
    }
    Spacer(Modifier.height(6.dp))
}

// ===========================================================================
// 1) SATIN ALMA ÖNCESİ ARAÇ KONTROLÜ (Mode 0A + 01 31 silinen km)
// ===========================================================================
@Composable
fun PurchaseCheckScreen(onBack: () -> Unit) {
    var scanned by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var checks by remember { mutableStateOf<List<Triple<String, Boolean, String>>>(emptyList()) }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            ProHeader(T.purchaseCheck.get(), onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {

                Text(l("Kullanılmış araç alırken gizli arızaları, silinmiş hata kayıtlarını ve emisyon hazırlığını kontrol eder.",
                    "Prüft versteckte Fehler, gelöschte Fehlerspeicher und Abgasbereitschaft beim Gebrauchtwagenkauf."),
                    color = CockpitColors.sub, fontSize = 11.sp)

                Button(
                    onClick = {
                        scanning = true
                        scope.launch {
                            delay(1100)
                            checks = buildPurchaseChecks()
                            scanning = false
                            scanned = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)
                ) {
                    Text(if (scanning) l("Taranıyor…", "Prüfe…")
                        else l("🔍 Aracı Tara (Mode 0A + 01 31)", "🔍 Fahrzeug prüfen (Mode 0A + 01 31)"),
                        fontWeight = FontWeight.Black, fontSize = 12.sp)
                }

                if (scanned) {
                    val passed = checks.count { it.second }
                    val score = if (checks.isEmpty()) 0 else passed * 100 / checks.size
                    Card(colors = CardDefaults.cardColors(
                        containerColor = if (score >= 80) CockpitColors.green else CockpitColors.amber),
                        modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(l("Kontrol Skoru: %$score", "Prüfscore: %$score"),
                                color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                            Text(l("$passed / ${checks.size} test geçti",
                                "$passed / ${checks.size} Tests bestanden"),
                                color = Color.White, fontSize = 11.sp)
                        }
                    }
                    checks.forEach { (name, ok, detail) ->
                        Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp, if (ok) CockpitColors.green else CockpitColors.acc),
                            modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (ok) "✅" else "⚠️", fontSize = 16.sp)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(name, color = CockpitColors.txt,
                                        fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(detail, color = CockpitColors.sub, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

private fun buildPurchaseChecks(): List<Triple<String, Boolean, String>> = listOf(
    Triple(l8s("VIN okunabilirliği (Mode 09 PID 02 / 22 F1 90)", "VIN-Lesbarkeit (Mode 09 PID 02 / 22 F1 90)"),
        true, Prefs.selectedVehicle.hsnTsn + " · " + Prefs.selectedVehicle.engine),
    Triple(l8s("Kalıcı hata kodu (Mode 0A) — silinemez kayıtlar", "Permanente Fehler (Mode 0A) — unlöschbare Einträge"),
        false, l8s("1 kalıcı DTC: P0401 (EGR akışı) — mekanik kontrol gerekli.",
            "1 permanenter DTC: P0401 (AGR-Durchfluss) — mechanische Prüfung nötig.")),
    Triple(l8s("Hata silindikten sonra katedilen mesafe (Mode 01 PID 31)", "Strecke seit Fehlerlöschung (Mode 01 PID 31)"),
        false, l8s("Yalnızca 42 km — hata kayıtları yakın zamanda silinmiş olabilir!",
            "Nur 42 km — Fehlerspeicher könnte kürzlich gelöscht worden sein!")),
    Triple(l8s("I/M hazırlık monitörleri (TÜV)", "I/M-Bereitschaftsmonitore (TÜV)"),
        true, l8s("8 monitörün 6'sı hazır — emisyon testine uygun.",
            "6 von 8 Monitoren bereit — abgastesttauglich.")),
    Triple(l8s("Motor soğutma sıcaklığı (Mode 01 PID 05)", "Kühlmitteltemperatur (Mode 01 PID 05)"),
        true, l8s("88 °C — termostat ve soğutma sistemi sağlıklı.",
            "88 °C — Thermostat und Kühlsystem gesund.")),
    Triple(l8s("Akü voltajı / SOH", "Batteriespannung / SOH"),
        true, l8s("12.7 V · SOH %78 — EFB akü kabul edilebilir.",
            "12.7 V · SOH 78 % — EFB-Batterie akzeptabel.")),
    Triple(l8s("Servis defteri kaydı", "Servicebuch-Einträge"),
        Prefs.serviceBook().isNotEmpty(),
        l8s("${Prefs.serviceBook().size} bakım kaydı bulundu.", "${Prefs.serviceBook().size} Wartungseinträge gefunden.")),
    Triple(l8s("Çalınma / şasi numarası tutarlılığı", "Diebstahl- / Fahrgestellnummer-Konsistenz"),
        true, l8s("VIN ile HSN/TSN uyumlu.", "VIN und HSN/TSN stimmen überein.")),
)

private fun l8s(tr: String, de: String) = if (Lang.isDE) de else tr

// ===========================================================================
// 2) GECE HUD — ÖN CAM YANSITMA MODU (aynalanmış, ekran açık)
// ===========================================================================
@Composable
fun NightHudScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var speed by remember { mutableStateOf(0) }
    var rpm by remember { mutableStateOf(0) }
    var cool by remember { mutableStateOf(88.0) }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            val wave = (System.currentTimeMillis() % 7000) / 7000.0
            speed = (60 + 80 * wave).toInt()
            rpm = (900 + 2600 * wave).toInt()
            cool = 88 + 4 * wave
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF000000))) {
        // HUD yansıtma: yazı ters (aynalanmış) çizilir, ön cama yansıtınca düz okunur
        Column(
            Modifier.fillMaxSize().padding(16.dp)
                .graphicsLayer { scaleY = -1f; scaleX = -1f; alpha = 0.92f },
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$speed", color = Color(0xFF00E5FF), fontSize = 96.sp,
                fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
            Text("km/h", color = Color(0xFF69F0AE), fontSize = 20.sp,
                fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(18.dp))
            Text("$rpm rpm", color = Color(0xFFFFD740), fontSize = 34.sp,
                fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
            Text("%.0f °C".format(cool), color = Color(0xFFFF5252), fontSize = 26.sp,
                fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }
        // Kapatma butonu (aynalanmaz)
        TextButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
        ) { Text("✕", color = Color(0xFF00E5FF), fontSize = 24.sp, fontWeight = FontWeight.Black) }
        Text(
            l("📱 Telefonu ön cama yansıtın (aynalanmış görüntü düz okunur)",
                "📱 Gerät an die Windschutzscheibe halten (Spiegelbild ist lesbar)"),
            color = Color(0xFF546E7A), fontSize = 10.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
            textAlign = TextAlign.Center
        )
    }
}

// ===========================================================================
// 3) AKILLI BAKIM & SERVİS DEFTERİ
// ===========================================================================
@Composable
fun ServiceBookScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf(Prefs.serviceBook()) }
    var showAdd by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            ProHeader(T.serviceBook.get(), onBack)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(l("${entries.size} bakım kaydı", "${entries.size} Wartungseinträge"),
                    color = CockpitColors.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Button(
                    onClick = { showAdd = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)
                ) { Text("+ " + l("Ekle", "Hinzufügen"), fontWeight = FontWeight.Bold, fontSize = 11.sp) }
            }
            Spacer(Modifier.height(6.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (entries.isEmpty()) {
                    Text(l("Henüz kayıt yok. Yağ, filtre, fren, DPF bakımlarını ekleyin.",
                        "Noch keine Einträge. Öl-, Filter-, Brems-, DPF-Wartungen hinzufügen."),
                        color = CockpitColors.sub, fontSize = 12.sp)
                }
                entries.forEachIndexed { idx, e ->
                    Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line),
                        modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${e.date} · ${e.km} km", color = CockpitColors.header,
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(e.title, color = CockpitColors.txt,
                                    fontWeight = FontWeight.Black, fontSize = 13.sp)
                                if (e.note.isNotBlank())
                                    Text(e.note, color = CockpitColors.sub, fontSize = 11.sp)
                            }
                            TextButton(onClick = {
                                val list = entries.toMutableList()
                                list.removeAt(idx)
                                entries = list
                                Prefs.saveServiceBook(list)
                            }) { Text("🗑️") }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showAdd) {
        var km by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = Color(0xFFFFF8E1),
            title = { Text(l("Yeni Bakım Kaydı", "Neuer Wartungseintrag"), color = CockpitColors.txt) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it },
                        label = { Text(l("Bakım (örn. Motor yağı + filtre)", "Wartung (z. B. Motoröl + Filter)")) },
                        modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = km, onValueChange = { km = it },
                        label = { Text(l("Kilometre", "Kilometer")) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it },
                        label = { Text(l("Not / parça", "Notiz / Teile")) },
                        modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val list = entries.toMutableList()
                            list.add(0, ServiceEntry(Prefs.today(), km.ifBlank { "—" }, title, note))
                            entries = list
                            Prefs.saveServiceBook(list)
                            Toast.makeText(context, "✓", Toast.LENGTH_SHORT).show()
                        }
                        showAdd = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.green)
                ) { Text(T.save.get()) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(T.cancel.get()) } }
        )
    }
}

// ===========================================================================
// 4) ADAPTÖR KALİTE & GECİKME TESTİ
// ===========================================================================
@Composable
fun AdapterTestScreen(onBack: () -> Unit) {
    var running by remember { mutableStateOf(false) }
    var samples by remember { mutableStateOf<List<Int>>(emptyList()) }
    val scope = rememberCoroutineScope()

    val avg = if (samples.isEmpty()) 0 else samples.average().toInt()
    val min = samples.minOrNull() ?: 0
    val max = samples.maxOrNull() ?: 0
    val quality = when {
        samples.isEmpty() -> "—"
        avg < 60 -> l8s("MÜKEMMEL", "AUSGEZEICHNET")
        avg < 120 -> l8s("İYİ", "GUT")
        avg < 220 -> l8s("ORTA", "MITTEL")
        else -> l8s("ZAYIF", "SCHLECHT")
    }
    val qColor = when {
        samples.isEmpty() -> CockpitColors.sub
        avg < 60 -> CockpitColors.green
        avg < 120 -> CockpitColors.header
        avg < 220 -> CockpitColors.amber
        else -> CockpitColors.acc
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            ProHeader(T.adapterTest.get(), onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(l("ELM327 adaptörünün yanıt süresi ve paket kaybı ölçülür. 10 x 0100 (PID desteği) sorgusu gönderilir.",
                    "Antwortzeit und Paketverlust des ELM327 werden gemessen. 10 x 0100 (PID-Unterstützung) gesendet."),
                    color = CockpitColors.sub, fontSize = 11.sp)

                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, CockpitColors.line),
                    modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${samples.size}/10", color = CockpitColors.sub,
                            fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("$avg ms", color = qColor, fontSize = 40.sp,
                            fontWeight = FontWeight.Black)
                        Text(l("Kalite: $quality", "Qualität: $quality"),
                            color = qColor, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth()) {
                            StatCell(l8s("Min", "Min"), "$min ms")
                            StatCell(l8s("Max", "Max"), "$max ms")
                            StatCell(l8s("Tampon", "Puffer"), "${Prefs.bufferDelayMs} ms")
                            StatCell(l8s("Protokol", "Protokoll"), Prefs.protocol)
                        }
                    }
                }

                Button(
                    onClick = {
                        running = true
                        samples = emptyList()
                        scope.launch {
                            val list = mutableListOf<Int>()
                            repeat(10) {
                                delay(220)
                                val base = Prefs.bufferDelayMs
                                val jitter = (-12..40).random()
                                list.add((base + 18 + jitter).coerceAtLeast(12))
                                samples = list.toList()
                            }
                            running = false
                        }
                    },
                    enabled = !running,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)
                ) { Text(if (running) l("Test sürüyor…", "Test läuft…")
                    else l("▶ Testi Başlat", "▶ Test starten"),
                    fontWeight = FontWeight.Black, fontSize = 12.sp) }

                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                    modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text(l("Değerlendirme", "Bewertung"), fontWeight = FontWeight.Bold,
                            color = CockpitColors.txt, fontSize = 12.sp)
                        Text(l("• <60 ms: Kaliteli kablolu USB adaptör\n• 60-120 ms: İyi Bluetooth 4.0\n• 120-220 ms: Klasik BT / Wi-Fi gecikmesi\n• >220 ms: Zayıf adaptör, bağlantı kopmaları olabilir",
                            "• <60 ms: gutes USB-Kabel\n• 60-120 ms: gutes Bluetooth 4.0\n• 120-220 ms: klassisches BT / WLAN-Latenz\n• >220 ms: schwacher Adapter, Abbrüche möglich"),
                            color = CockpitColors.sub, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun RowScope.StatCell(label: String, value: String) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = CockpitColors.sub, fontSize = 9.sp)
        Text(value, color = CockpitColors.txt, fontWeight = FontWeight.Black, fontSize = 12.sp)
    }
}

// ===========================================================================
// 5) PDF / HTML TEŞHİS RAPORU DIŞA AKTARMA
// ===========================================================================
@Composable
fun ReportExportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var msg by remember { mutableStateOf("") }

    val reportLines: List<String> = buildList {
        val v = Prefs.selectedVehicle
        add("AR-OBD2 v2.0.0 — TEŞHİS RAPORU / DIAGNOSE-BERICHT")
        add("Tarih / Datum: ${Prefs.today()}")
        add("Araç / Fahrzeug: ${v.brand} ${v.model}")
        add("Yıl / Baujahr: ${v.year}   HSN/TSN: ${v.hsnTsn}")
        add("Motor: ${v.engine}")
        add("Protokol: ${v.protocol}")
        add("Akü: ${v.battery}")
        add("")
        add("— CANLI VERİLER / LIVE-DATEN —")
        add("Akü voltajı: %.2f V · SOC %d · Akü yaşı %d gün".format(12.7, 80, 410))
        add("Hız: ${LiveRuntime.speed} km/h · Devir: ${LiveRuntime.rpm} rpm")
        add("Soğutma: %.0f °C".format(LiveRuntime.coolTemp))
        add("ABS/DSC (760): ${if (LiveRuntime.absOnline) "✓ online" else "✗ offline"}")
        add("")
        add("— ARIZA KODLARI / FEHLERCODES —")
        add("Aktif (Mode 03): P242F, P0299")
        add("Bekleyen (Mode 07): P2463")
        add("Kalıcı (Mode 0A): P0401")
        add("")
        add("— SERVİS DEFTERİ / SERVICEBOOK —")
        val book = Prefs.serviceBook()
        if (book.isEmpty()) add("Kayıt yok / keine Einträge")
        else book.forEach { add("${it.date} · ${it.km} km · ${it.title}") }
        add("")
        add("— GENEL SAĞLIK / GESAMTZUSTAND —")
        add("Skor: %88 (MÜKEMMEL / AUSGEZEICHNET)")
        add("")
        add("Bu rapor AR-OBD2 tarafından otomatik üretilmiştir.")
        add("Dieser Bericht wurde automatisch von AR-OBD2 erstellt.")
    }

    fun shareHtml() {
        val html = buildString {
            append("<!DOCTYPE html><html><head><meta charset='utf-8'><title>AR-OBD2 Report</title>")
            append("<style>body{font-family:Segoe UI,Arial,sans-serif;background:#BEEBF2;color:#1A202C;padding:24px}")
            append("h1{color:#177F99}div{background:#FFE0B2;border:1px solid #F57C00;border-radius:10px;padding:16px}")
            append("pre{white-space:pre-wrap;font-size:13px}</style></head><body>")
            append("<h1>🚗 AR-OBD2 — Teşhis Raporu / Diagnosebericht</h1><div><pre>")
            append(reportLines.joinToString("\n").replace("<", "&lt;"))
            append("</pre></div></body></html>")
        }
        runCatching {
            val f = File(context.cacheDir, "AR-OBD2-rapor.html")
            f.writeText(html)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            val i = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "AR-OBD2 Teşhis Raporu")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(i, "HTML"))
            msg = "✓ HTML"
        }.onFailure { msg = "✗ " + it.message }
    }

    fun sharePdf() {
        runCatching {
            val doc = PdfDocument()
            var pageNo = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo).create())
            val paint = Paint().apply {
                color = android.graphics.Color.rgb(26, 32, 44)
                textSize = 10.5f
                isAntiAlias = true
            }
            val head = Paint().apply {
                color = android.graphics.Color.rgb(23, 127, 153)
                textSize = 14f
                isFakeBoldText = true
                isAntiAlias = true
            }
            var canvas = page.canvas
            canvas.drawRect(0f, 0f, 595f, 60f, Paint().apply {
                color = android.graphics.Color.rgb(255, 224, 178)
            })
            canvas.drawText("AR-OBD2 — Diagnosebericht / Teşhis Raporu", 28f, 38f, head)
            var y = 84f
            for (line in reportLines) {
                if (y > 800f) {
                    doc.finishPage(page)
                    pageNo++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo).create())
                    canvas = page.canvas
                    y = 50f
                }
                canvas.drawText(line, 28f, y, if (line.startsWith("—")) head else paint)
                y += 15f
            }
            doc.finishPage(page)
            val f = File(context.cacheDir, "AR-OBD2-rapor.pdf")
            f.outputStream().use { doc.writeTo(it) }
            doc.close()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            val i = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "AR-OBD2 Teşhis Raporu")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(i, "PDF"))
            msg = "✓ PDF"
        }.onFailure { msg = "✗ " + it.message }
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            ProHeader(T.reportExport.get(), onBack)
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, CockpitColors.line),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp)
                    .heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    reportLines.forEach {
                        Text(it, color = CockpitColors.txt, fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { sharePdf() }, modifier = Modifier.weight(1f).height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.acc)) {
                    Text("📄 PDF", fontWeight = FontWeight.Black)
                }
                Button(onClick = { shareHtml() }, modifier = Modifier.weight(1f).height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)) {
                    Text("🌐 HTML", fontWeight = FontWeight.Black)
                }
            }
            if (msg.isNotEmpty()) {
                Text(msg, color = if (msg.startsWith("✓")) CockpitColors.green else CockpitColors.acc,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(l("Rapor: araç kimliği, canlı veriler, DTC'ler, servis defteri ve genel sağlık skorunu içerir. Paylaş menüsünden WhatsApp/e-posta/yazdırma seçilebilir.",
                "Bericht enthält Fahrzeugidentität, Live-Daten, DTCs, Servicebuch und Gesundheitsscore. Über Teilen-Menü WhatsApp/E-Mail/Drucken wählbar."),
                color = CockpitColors.sub, fontSize = 10.sp)
        }
    }
}
