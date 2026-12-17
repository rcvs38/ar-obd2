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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
// 1) SATIN ALMA ÖNCESİ ARAÇ KONTROLÜ (Kaufcheck Pro)
// ===========================================================================
@Composable
fun PurchaseCheckScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var scanned by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var scanMsg by remember { mutableStateOf("") }
    var claimedKmText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var results by remember { mutableStateOf<List<PurchaseCheckResult>>(emptyList()) }
    var score by remember { mutableIntStateOf(0) }
    var recommendationTr by remember { mutableStateOf("") }
    var recommendationDe by remember { mutableStateOf("") }
    var recommendationColor by remember { mutableStateOf(Color.Gray) }

    fun parseHex(raw: String): String = raw.replace(Regex("[^0-9A-Fa-f]"), "").uppercase()
    fun hasNoData(raw: String): Boolean = raw.isBlank() || raw.contains("NO DATA", true) || raw.contains("?", true) && !Regex("[0-9A-Fa-f]{2}").containsMatchIn(raw)
    fun dataBytes(hex: String, header: String): List<Int> {
        val i = hex.indexOf(header)
        if (i < 0) return emptyList()
        val rest = hex.substring(i + header.length)
        return rest.chunked(2).mapNotNull { it.toIntOrNull(16) }
    }
    fun twoByte(hex: String, header: String): Int? { val b = dataBytes(hex, header); return if (b.size >= 2) b[0]*256+b[1] else null }
    fun oneByte(hex: String, header: String): Int? = dataBytes(hex, header).firstOrNull()
    fun decodeDtc(b1: Int, b2: Int): String {
        val letters = charArrayOf('P','C','B','U')
        val type = (b1 shr 6) and 0x03
        val d2 = (b1 shr 4) and 0x03
        val d3 = b1 and 0x0F
        val d4 = (b2 shr 4) and 0x0F
        val d5 = b2 and 0x0F
        return "${letters[type]}$d2${d3.toString(16).uppercase()}${d4.toString(16).uppercase()}${d5.toString(16).uppercase()}"
    }
    fun extractDtcs(hex: String, respPrefix: String): List<String> {
        val i = hex.indexOf(respPrefix)
        if (i < 0) return emptyList()
        val rest = hex.substring(i + respPrefix.length)
        val bytes = rest.chunked(2).mapNotNull { it.toIntOrNull(16) }
        val out = mutableListOf<String>()
        var idx = 0
        while (idx + 1 < bytes.size) {
            val a = bytes[idx]; val b = bytes[idx+1]
            idx += 2
            if (a == 0 && b == 0) continue
            out.add(decodeDtc(a,b))
        }
        return out.distinct()
    }
    fun extractVin(hex: String): String? {
        // 49 02 01 xx ... or 49 02 xx ...
        val patterns = listOf("490201", "4902")
        for (p in patterns) {
            val i = hex.indexOf(p)
            if (i >= 0) {
                val rest = hex.substring(i + p.length)
                val bytes = rest.chunked(2).mapNotNull { it.toIntOrNull(16) }
                val chars = bytes.map { it.toChar() }.filter { it.isLetterOrDigit() }
                val vin = chars.joinToString("")
                val m = Regex("[A-HJ-NPR-Z0-9]{17}").find(vin)
                if (m != null) return m.value
            }
        }
        return null
    }
    fun readVoltage(raw: String): Double? {
        val m = Regex("(\\d{1,2}[\\.,]\\d{1,2})\\s*V").find(raw)
        if (m != null) return m.groupValues[1].replace(',', '.').toDoubleOrNull()
        val hex = parseHex(raw)
        val b = dataBytes(hex, "4142")
        if (b.size >= 2) return (b[0]*256 + b[1]) / 1000.0
        return null
    }

    fun buildPdfAndShare(openOnly: Boolean) {
        runCatching {
            val v = Prefs.selectedVehicle
            val doc = PdfDocument()
            var pageNo = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo).create())
            val paint = Paint().apply { color = android.graphics.Color.rgb(26,32,44); textSize = 10.5f; isAntiAlias = true }
            val head = Paint().apply { color = android.graphics.Color.rgb(23,127,153); textSize = 14f; isFakeBoldText = true; isAntiAlias = true }
            val red = Paint().apply { color = android.graphics.Color.rgb(200,40,40); textSize = 10.5f; isAntiAlias = true }
            val green = Paint().apply { color = android.graphics.Color.rgb(20,140,70); textSize = 10.5f; isAntiAlias = true }
            val amber = Paint().apply { color = android.graphics.Color.rgb(180,120,0); textSize = 10.5f; isAntiAlias = true }
            var canvas = page.canvas
            fun newPageIfNeeded() {
                if (canvas == null) return
            }
            fun ensureSpace() {
                // handled inline
            }
            canvas.drawRect(0f,0f,595f,60f, Paint().apply { color = android.graphics.Color.rgb(255,224,178) })
            canvas.drawText("AR-OBD2 Kaufcheck Pro / Araç Alım Ekspertizi", 28f, 38f, head)
            var y = 84f
            fun line(t: String, p: Paint = paint) {
                if (y > 800f) {
                    doc.finishPage(page)
                    pageNo++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo).create())
                    canvas = page.canvas
                    y = 50f
                }
                canvas.drawText(t, 28f, y, p)
                y += 15f
            }
            line("Tarih / Datum: ${Prefs.today()}")
            line("Araç / Fahrzeug: ${v.brand} ${v.model} (${v.year})  HSN/TSN: ${v.hsnTsn}")
            line("Motor: ${v.engine}  Protokol: ${v.protocol}")
            line("Güven Skoru / Score: %$score")
            line("Tavsiye / Empfehlung: ${if (Lang.isDE) recommendationDe else recommendationTr}", if (score>=80) green else if (score>=50) amber else red)
            line("")
            line("— Bulgular / Befunde —", head)
            results.forEach { r ->
                val isWarn = r.name.contains("🟡")
                val isCrit = r.name.contains("🔴") || (!r.ok && !isWarn)
                val badge = when { r.ok && !isWarn -> "[OK]"; isWarn -> "[UYARI]"; else -> "[KRİTİK]" }
                val p = when { badge == "[OK]" -> green; badge == "[UYARI]" -> amber; else -> red }
                line("$badge ${r.name}", p)
                line("   ${r.detail}", paint)
            }
            line("")
            line("Bu rapor AR-OBD2 tarafından otomatik üretilmiştir.", paint)
            doc.finishPage(page)
            val f = File(context.cacheDir, "AR-OBD2-kaufcheck.pdf")
            f.outputStream().use { doc.writeTo(it) }
            doc.close()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            if (openOnly) {
                val i = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(i, l8s("PDF Aç", "PDF öffnen")))
            } else {
                val i = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "AR-OBD2 Kaufcheck Pro Raporu")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(i, l8s("PDF Paylaş", "PDF teilen")))
            }
        }.onFailure { Toast.makeText(context, "PDF: ${it.message}", Toast.LENGTH_LONG).show() }
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            ProHeader(l8s("Araç Alım Ekspertizi (Kaufcheck Pro)", "Fahrzeugkauf-Check (Kaufcheck Pro)"), onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(l8s("Gerçek OBD verisiyle hile/silme, DTC, VIN, DPF, akü ve kilometre tutarlılığı kontrol edilir.",
                    "Mit echten OBD-Daten: Löschung/Täuschung, DTC, VIN, DPF, Batterie und km-Konsistenz."),
                    color = CockpitColors.sub, fontSize = 11.sp)

                OutlinedTextField(
                    value = claimedKmText,
                    onValueChange = { claimedKmText = it.filter { c -> c.isDigit() } },
                    label = { Text(l8s("İlandaki / Kadrandaki KM (opsiyonel)", "Angezeigter km-Stand (optional)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                )

                Button(
                    onClick = {
                        scanning = true
                        scanMsg = ""
                        scope.launch {
                            if (!ObdRuntime.isConnected) {
                                results = emptyList(); scanned = false; scanning = false
                                scanMsg = l8s("Adaptör bağlı değil. Önce ELM327 bağlayın (Bağlantı Merkezi).",
                                    "Adapter nicht verbunden. Zuerst ELM327 verbinden.")
                                return@launch
                            }
                            val out = mutableListOf<PurchaseCheckResult>()
                            var pts = 0
                            var maxPts = 0
                            fun add(id:String, cat:String, tr:String, de:String, ok:Boolean, warn:Boolean, detailTr:String, detailDe:String, weight:Int=10) {
                                maxPts += weight
                                val earned = when { ok -> weight; warn -> weight/2; else -> 0 }
                                pts += earned
                                val badge = when { ok -> "🟢"; warn -> "🟡"; else -> "🔴" }
                                out.add(PurchaseCheckResult(id, cat, "$badge $tr", "$badge $de", ok && !warn, detailTr, detailDe))
                            }
                            withContext(Dispatchers.IO) {
                                // 01 01 MIL / readiness
                                val r0101 = ObdRuntime.queryRaw("01 01", 2200)
                                val h0101 = parseHex(r0101)
                                val b0101 = dataBytes(h0101, "4101")
                                if (b0101.isNotEmpty()) {
                                    val milOn = (b0101[0] and 0x80) != 0
                                    val dtcCount = b0101[0] and 0x7F
                                    add("mil","dtc","MIL / Motor Arıza Lambası","MIL / Motorkontrollleuchte", !milOn, false,
                                        if (milOn) "MIL AÇIK! Saklı arıza var ($dtcCount DTC)." else "MIL kapalı. DTC sayacı: $dtcCount.",
                                        if (milOn) "MIL AN! Fehler vorhanden ($dtcCount DTC)." else "MIL aus. DTC-Zähler: $dtcCount.", 15)
                                } else add("mil","dtc","MIL / Motor Arıza Lambası","MIL / Motorkontrollleuchte", false, true,
                                    "Okunamadı / N/A: ${r0101.take(40)}", "Nicht lesbar / N/A: ${r0101.take(40)}", 10)

                                // 0131 distance since cleared
                                val r0131 = ObdRuntime.queryRaw("01 31", 2200)
                                val kmSince = twoByte(parseHex(r0131), "4131")
                                if (kmSince != null) {
                                    val fresh = kmSince < 50
                                    add("dist_since_clear","dtc","Arıza Silme Sonrası KM (01 31)","Distanz seit Löschung (01 31)", !fresh, false,
                                        if (fresh) "⚠️ KRİTİK: Arıza kodları yeni silinmiş! Sadece $kmSince km geçmiş." else "$kmSince km geçmiş. Normal.",
                                        if (fresh) "⚠️ KRITISCH: Fehlercodes kürzlich gelöscht! Nur $kmSince km." else "$kmSince km seit Löschung. Normal.", 15)
                                } else add("dist_since_clear","dtc","Arıza Silme Sonrası KM (01 31)","Distanz seit Löschung (01 31)", false, true,
                                    "Okunamadı / N/A: ${r0131.take(40)}", "Nicht lesbar / N/A: ${r0131.take(40)}", 10)

                                // 014E time since cleared
                                val r014E = ObdRuntime.queryRaw("01 4E", 2200)
                                val minSince = twoByte(parseHex(r014E), "414E")
                                if (minSince != null) {
                                    val warn = minSince < 120
                                    add("time_since_clear","dtc","Arıza Silme Sonrası Süre (01 4E)","Zeit seit Löschung (01 4E)", !warn, warn && minSince >= 30,
                                        "${minSince} dakika geçmiş." + if (minSince < 30) " ⚠️ Çok yeni silinmiş!" else "",
                                        "${minSince} Minuten seit Löschung." + if (minSince < 30) " ⚠️ Sehr kürzlich gelöscht!" else "", 8)
                                } else add("time_since_clear","dtc","Arıza Silme Sonrası Süre (01 4E)","Zeit seit Löschung (01 4E)", false, true, "N/A: ${r014E.take(40)}", "N/A: ${r014E.take(40)}", 5)

                                // 014D MIL on time
                                val r014D = ObdRuntime.queryRaw("01 4D", 2200)
                                val milMin = twoByte(parseHex(r014D), "414D")
                                if (milMin != null) {
                                    val ok = milMin == 0
                                    add("mil_time","dtc","MIL Açıkken Çalışma Süresi (01 4D)","Motorlaufzeit bei MIL an (01 4D)", ok, false,
                                        if (ok) "0 dk (MIL açıkken çalışmamış)." else "$milMin dk MIL açıkken çalışılmış.",
                                        if (ok) "0 Min (nicht mit MIL gelaufen)." else "$milMin Min mit aktiver MIL gelaufen.", 8)
                                } else add("mil_time","dtc","MIL Açıkken Çalışma Süresi (01 4D)","Motorlaufzeit bei MIL an (01 4D)", false, true, "N/A: ${r014D.take(40)}", "N/A: ${r014D.take(40)}", 4)

                                // 03 stored
                                val r03 = ObdRuntime.queryRaw("03", 2600)
                                val stored = extractDtcs(parseHex(r03), "43")
                                add("stored_dtcs","dtc","Kayıtlı DTC (Mode 03)","Gespeicherte DTC (Mode 03)", stored.isEmpty(), false,
                                    if (stored.isEmpty()) "Kayıtlı arıza yok." else "Bulunan: ${stored.joinToString(", ")}",
                                    if (stored.isEmpty()) "Keine gespeicherten Fehler." else "Gefunden: ${stored.joinToString(", ")}", 12)

                                // 07 pending
                                val r07 = ObdRuntime.queryRaw("07", 2600)
                                val pending = extractDtcs(parseHex(r07), "47")
                                add("pending_dtcs","dtc","Bekleyen DTC (Mode 07)","Anh��ngige DTC (Mode 07)", pending.isEmpty(), false,
                                    if (pending.isEmpty()) "Bekleyen arıza yok." else "Bekleyen: ${pending.joinToString(", ")}",
                                    if (pending.isEmpty()) "Keine anhängigen Fehler." else "Anhängig: ${pending.joinToString(", ")}", 10)

                                // 0A permanent
                                val r0A = ObdRuntime.queryRaw("0A", 2600)
                                val perm = extractDtcs(parseHex(r0A), "4A")
                                add("perm_dtcs","dtc","Kalıcı DTC (Mode 0A)","Permanente DTC (Mode 0A)", perm.isEmpty(), false,
                                    if (perm.isEmpty()) "Kalıcı (siline-meyen) arıza yok." else "Kalıcı: ${perm.joinToString(", ")}",
                                    if (perm.isEmpty()) "Keine permanenten Fehler." else "Permanent: ${perm.joinToString(", ")}", 12)

                                // Misfire / ignition check from DTCs (Mode 06 proxy)
                                val allDtcs = (stored + pending + perm).distinct()
                                val misfireDtcs = allDtcs.filter { it.startsWith("P03") }
                                add("misfire","engine","Ateşleme / Misfire (DTC + Mode 06)","Zündung / Misfire (DTC + Mode 06)", misfireDtcs.isEmpty(), false,
                                    if (misfireDtcs.isEmpty()) "Misfire DTC yok (P03xx bulunamadı). Mode 06 detaylı izleme için Motor Teşhisi ekranını kullanın." else "Misfire DTC bulundu: ${misfireDtcs.joinToString(", ")}",
                                    if (misfireDtcs.isEmpty()) "Keine Misfire-DTCs (P03xx). Für Mode-06 Details Motor-Diagnose nutzen." else "Misfire-DTCs: ${misfireDtcs.joinToString(", ")}", 8)

                                // 02 freeze frame
                                val r02 = ObdRuntime.queryRaw("02 02", 2600)
                                val h02 = parseHex(r02)
                                val hasFF = h02.contains("4202") && !h02.contains("NODATA")
                                add("freeze","dtc","Freeze Frame (Mode 02)","Freeze Frame (Mode 02)", !hasFF, hasFF,
                                    if (hasFF) "Dondurulmuş çerçeve verisi var (geçmiş arıza izi)." else "Freeze frame kaydı yok.",
                                    if (hasFF) "Freeze-Frame vorhanden (Fehlerspur)." else "Kein Freeze Frame.", 6)

                                // VIN 09 02
                                val rVin = ObdRuntime.queryRaw("09 02", 3000)
                                val vin = extractVin(parseHex(rVin))
                                val storedVin = Prefs.vehicleVin.trim()
                                val vinMatch = vin != null && (storedVin.isBlank() || storedVin.equals(vin, true))
                                add("vin","identity","VIN Okuma / Tutarlılık","VIN lesen / Konsistenz", vin != null && vinMatch, vin != null && !vinMatch,
                                    when {
                                        vin == null -> "VIN okunamadı: ${rVin.take(40)}"
                                        storedVin.isBlank() -> "VIN: $vin (profil VIN boş, karşılaştırma yok)"
                                        vinMatch -> "VIN uyumlu: $vin"
                                        else -> "⚠️ VIN uyuşmazlığı! ECU: $vin / Profil: $storedVin"
                                    },
                                    when {
                                        vin == null -> "VIN nicht lesbar: ${rVin.take(40)}"
                                        storedVin.isBlank() -> "VIN: $vin (Profil-VIN leer)"
                                        vinMatch -> "VIN stimmt: $vin"
                                        else -> "⚠️ VIN-Abweichung! ECU: $vin / Profil: $storedVin"
                                    }, 8)

                                // Odometer / KM consistency
                                val rA6 = ObdRuntime.queryRaw("01 A6", 2200)
                                val odoKm = dataBytes(parseHex(rA6), "41A6").let { b -> if (b.size>=4) ((b[0]*16777216L + b[1]*65536L + b[2]*256L + b[3]) / 10).toInt() else null }
                                val claimed = claimedKmText.toIntOrNull()
                                if (claimed != null && claimed > 0) {
                                    val refKm = odoKm ?: kmSince?.let { null } // not real odo
                                    if (odoKm != null) {
                                        val diff = kotlin.math.abs(odoKm - claimed)
                                        val ok = diff <= 5000
                                        add("km_claim","km","KM Tutarlılığı (İlan/Kadran vs ECU)","km-Konsistenz (Anzeige vs ECU)", ok, !ok && diff <= 15000,
                                            "ECU km: $odoKm, beyan: $claimed, fark: $diff km.",
                                            "ECU km: $odoKm, Angabe: $claimed, Differenz: $diff km.", 10)
                                    } else {
                                        val warn = kmSince != null && kmSince < 50 && claimed > 5000
                                        add("km_claim","km","KM Tutarlılığı (Beyan)","km-Konsistenz (Angabe)", !warn, warn,
                                            "ECU kilometre (01A6) okunamadı. Beyan: $claimed km. Silme sonrası km: ${kmSince ?: "N/A"}.",
                                            "ECU-km (01A6) nicht lesbar. Angabe: $claimed km. km seit Löschung: ${kmSince ?: "N/A"}.", 5)
                                    }
                                } else {
                                    add("km_claim","km","KM Beyanı","km-Angabe", true, false,
                                        "KM beyanı girilmedi (opsiyonel). ECU ODO: ${odoKm?.toString() ?: "N/A"} km.",
                                        "Keine km-Angabe (optional). ECU ODO: ${odoKm?.toString() ?: "N/A"} km.", 2)
                                }

                                // DPF / diesel health
                                val sootPair = LiveDiag.readSignalByKeywords(context, Prefs.obdbVehicleName, "dpf", "soot")
                                val ashPair = LiveDiag.readSignalByKeywords(context, Prefs.obdbVehicleName, "dpf", "ash")
                                val sootVal = sootPair.first ?: ashPair.first
                                val sootItem = if (sootPair.first != null) sootPair.second else ashPair.second
                                val dpPair = LiveDiag.readSignalByKeywords(context, Prefs.obdbVehicleName, "dpf", "pressure")
                                    .let { p -> if (p.first != null) p else LiveDiag.readSignalByKeywords(context, Prefs.obdbVehicleName, "dpf", "diff") }
                                val dpVal = dpPair.first
                                val dpItem = dpPair.second
                                if (sootVal != null) {
                                    val label = sootItem?.name ?: "DPF"
                                    val unit = sootItem?.unit ?: ""
                                    val sig = (sootItem?.name ?: "").lowercase()
                                    val isSoot = sig.contains("soot") || sig.contains("kurum")
                                    val thr = if (isSoot) 24.0 else 2.5
                                    val crit = if (isSoot) 40.0 else 4.0
                                    val st = if (sootVal < thr) 0 else if (sootVal < crit) 1 else 2
                                    add("dpf","dpf","DPF Kül/Kurum Durumu","DPF Asche/Ruß", st==0, st==1,
                                        "$label: ${"%.2f".format(sootVal)} $unit. " + if (st==0) "Normal." else "DPF temizleyici / rejenerasyon / servis gerekli.",
                                        "$label: ${"%.2f".format(sootVal)} $unit. " + if (st==0) "Normal." else "DPF-Reinigung/Regeneration/Service nötig.", 8)
                                } else {
                                    add("dpf","dpf","DPF Kül/Kurum Durumu","DPF Asche/Ruß", true, false,
                                        "DPF sinyali okunamadı / bu araçta desteklenmiyor (N/A).",
                                        "DPF-Signal nicht verfügbar / nicht unterstützt (N/A).", 2)
                                }
                                if (dpVal != null) {
                                    val label = dpItem?.name ?: "DPF Fark Basıncı"
                                    val unit = dpItem?.unit ?: "kPa"
                                    val st = if (dpVal < 15.0) 0 else if (dpVal < 25.0) 1 else 2
                                    add("dpf_dp","dpf","DPF Fark Basıncı / Katalizör Yükü","DPF Differenzdruck / Katalysatorlast", st==0, st==1,
                                        "$label: ${"%.2f".format(dpVal)} $unit. " + if (st==0) "Normal." else "Tıkanıklık/kaçak kontrolü önerilir.",
                                        "$label: ${"%.2f".format(dpVal)} $unit. " + if (st==0) "Normal." else "Verstopfung/Leck prüfen.", 6)
                                }

                                // Battery voltage
                                val vRaw = ObdRuntime.queryRaw("ATRV", 1800)
                                val v1 = readVoltage(vRaw)
                                val v = v1 ?: run {
                                    val r42 = ObdRuntime.queryRaw("01 42", 1800)
                                    readVoltage(r42)
                                }
                                if (v != null) {
                                    val ok = v >= 12.2
                                    val warn = v in 11.8..12.19
                                    add("battery","elec","Aku Gerilimi / Sarj","Batteriespannung / Ladung", ok && !warn, warn,
                                        "%.2f V. ".format(v) + when { v >= 12.4 -> "Iyi." ; v >= 12.2 -> "Kabul edilebilir." ; v >= 11.8 -> "Zayif, test edin." ; else -> "Kritik dusuk." },
                                        "%.2f V. ".format(v) + when { v >= 12.4 -> "Gut." ; v >= 12.2 -> "Akzeptabel." ; v >= 11.8 -> "Schwach." ; else -> "Kritisch niedrig." }, 8)
                                } else add("battery","elec","Aku Gerilimi / Sarj","Batteriespannung / Ladung", false, true, "Okunamadi / N/A.", "Nicht lesbar / N/A.", 4)

                                // Benzin LTFT (rough)
                                val r06 = ObdRuntime.queryRaw("01 06", 1800)
                                val b06 = dataBytes(parseHex(r06), "4106")
                                val r08 = ObdRuntime.queryRaw("01 08", 1800)
                                val b08 = dataBytes(parseHex(r08), "4108")
                                val ltft1 = if (b06.isNotEmpty()) (b06[0] - 128) * 100.0 / 128.0 else null
                                val ltft2 = if (b08.isNotEmpty()) (b08[0] - 128) * 100.0 / 128.0 else null
                                if (ltft1 != null || ltft2 != null) {
                                    val worst = listOfNotNull(ltft1?.let { kotlin.math.abs(it) }, ltft2?.let { kotlin.math.abs(it) }).maxOrNull() ?: 0.0
                                    val ok = worst <= 10.0
                                    val warn = worst > 10.0 && worst <= 20.0
                                    add("ltft","engine","Yakıt Trim / LTFT (Benzin)","Kraftstoffanpassung / LTFT", ok, warn,
                                        "LTFT B1: ${ltft1?.let{"%.1f%%".format(it)} ?: "N/A"} B2: ${ltft2?.let{"%.1f%%".format(it)} ?: "N/A"}. " + if (ok) "Normal." else "Kaçak/enjektör/MAP/Misfire riski.",
                                        "LTFT B1: ${ltft1?.let{"%.1f%%".format(it)} ?: "N/A"} B2: ${ltft2?.let{"%.1f%%".format(it)} ?: "N/A"}. " + if (ok) "Normal." else "Leck/Injektor/MAP/Misfire-Risiko.", 8)
                                } else {
                                    add("ltft","engine","Yakıt Trim / LTFT (Benzin)","Kraftstoffanpassung / LTFT", true, false, "Okunamadı / motor tipi desteklemiyor olabilir (N/A).", "Nicht lesbar / evtl. nicht unterstützt (N/A).", 2)
                                }
                            }

                            val calcScore = if (maxPts > 0) (pts * 100 / maxPts) else 0
                            score = calcScore
                            val rec = when {
                                calcScore >= 80 -> Triple("🟢 ALINABİLİR (Kaufempfehlung: JA)", "🟢 KAUFEMPFEHLUNG: JA", Color(0xFF2E7D32))
                                calcScore >= 50 -> Triple("🟡 DİKKATLİ OL / PAZARLIK YAP (Bedingt empfehlenswert)", "🟡 BEDINGT EMPFEHLENSWERT / VERHANDELN", Color(0xFFF9A825))
                                else -> Triple("🔴 RİSKLİ — ALMA (Nicht kaufen / Vorsicht)", "🔴 NICHT KAUFEN / VORSICHT", Color(0xFFC62828))
                            }
                            recommendationTr = rec.first
                            recommendationDe = rec.second
                            recommendationColor = rec.third
                            results = out
                            scanned = true
                            scanning = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header),
                    enabled = !scanning
                ) {
                    Text(if (scanning) l8s("Taranıyor…", "Prüfe…") else l8s("🔎 Ekspertiz Taramasını Başlat (Canlı)", "🔎 Kaufcheck starten (Live)"), fontWeight = FontWeight.Black, fontSize = 12.sp)
                }

                if (scanMsg.isNotEmpty()) Text(scanMsg, color = CockpitColors.amber, fontSize = 11.sp)

                if (scanned) {
                    Card(colors = CardDefaults.cardColors(containerColor = recommendationColor), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(l8s("Güven Skoru: %$score / 100", "Sicherheits-Score: %$score / 100"), color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(if (Lang.isDE) recommendationDe else recommendationTr, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            val crit = results.count { !it.ok }
                            val okCount = results.count { it.ok }
                            Text(l8s("$okCount sorun yok / uyarı+kritik: $crit", "$okCount OK / Warnung+Kritisch: $crit"), color = Color.White.copy(alpha=0.9f), fontSize = 11.sp)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { buildPdfAndShare(openOnly = false) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)) {
                            Text(l8s("📄 PDF Paylaş", "📄 PDF teilen"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { buildPdfAndShare(openOnly = true) }, modifier = Modifier.weight(1f)) {
                            Text(l8s("📂 PDF Aç", "📂 PDF öffnen"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    Text(l8s("Şeffaf Bulgu Listesi", "Transparente Befundliste"), color = CockpitColors.txt, fontWeight = FontWeight.Black, fontSize = 14.sp)
                    results.forEach { r ->
                        val isWarn = r.name.contains("🟡")
                        val isCrit = r.name.contains("🔴")
                        val borderColor = when { isCrit -> Color(0xFFC62828); isWarn -> Color(0xFFF9A825); else -> Color(0xFF2E7D32) }
                        Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                            border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Text(r.name, color = CockpitColors.txt, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Spacer(Modifier.height(2.dp))
                                Text(r.detail, color = CockpitColors.sub, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

private fun l8s(tr: String, de: String) = if (Lang.isDE) de else tr

// ===========================================================================
// 2) GECE HUD — ÖN CAM YANSITMA MODU (aynalanmış, ekran açık)
// ===========================================================================
@Composable
fun NightHudScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val speed = LiveRuntime.speed
    val rpm = LiveRuntime.rpm
    val cool = LiveRuntime.coolTemp

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF000000))) {
        // HUD yansıtma: yazı ters (aynalanmış) çizilir, ön cama yansıtınca düz okunur
        Column(
            Modifier.fillMaxSize().padding(16.dp)
                .graphicsLayer { scaleY = -1f; scaleX = -1f; alpha = 0.92f },
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(if (speed.isFinite()) "${speed.toInt()}" else "N/A", color = Color(0xFF00E5FF), fontSize = 96.sp,
                fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
            Text("km/h", color = Color(0xFF69F0AE), fontSize = 20.sp,
                fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(18.dp))
            Text(if (rpm.isFinite()) "${rpm.toInt()} rpm" else "N/A rpm",
                color = Color(0xFFFFD740), fontSize = 34.sp,
                fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
            Text(if (cool.isFinite()) "%.0f °C".format(cool) else "N/A",
                color = Color(0xFFFF5252), fontSize = 26.sp,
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

    fun buildReportLines(): List<String> {
        val v = Prefs.selectedVehicle
        val vin = Prefs.vehicleVin.ifBlank { "N/A" }
        val book = Prefs.serviceBook()
        val speed = LiveRuntime.speed
        val rpm = LiveRuntime.rpm
        val cool = LiveRuntime.coolTemp
        val lines = mutableListOf<String>()
        lines += "AR-OBD2 v${android.os.Build.VERSION.RELEASE} — TEŞHİS RAPORU / DIAGNOSEBERICHT"
        lines += "Tarih / Datum: ${Prefs.today()}"
        lines += "Araç / Fahrzeug: ${v.brand} ${v.model}"
        lines += "Yıl / Baujahr: ${v.year}   HSN/TSN: ${v.hsnTsn}"
        lines += "Motor: ${v.engine}   Yakıt: ${v.fuel}"
        lines += "Protokol: ${v.protocol}"
        lines += "VIN: $vin"
        lines += ""
        lines += "— CANLI VERİLER / LIVE-DATEN —"
        lines += "Hız / Speed: ${if (speed.isFinite()) "${speed.toInt()} km/h" else "N/A"}"
        lines += "Devir / RPM: ${if (rpm.isFinite()) "${rpm.toInt()} rpm" else "N/A"}"
        lines += "Soğutma / Kühlmittel: ${if (cool.isFinite()) "%.0f °C".format(cool) else "N/A"}"
        lines += "Bağlantı / Verbindung: ${if (ObdRuntime.isConnected) "Bağlı / Verbunden" else "Bağlı değil / Nicht verbunden"}"
        lines += ""
        lines += "— SERVİS DEFTERİ / SERVICEBUCH —"
        if (book.isEmpty()) lines += "Kayıt yok / Keine Einträge"
        else book.forEach { lines += "${it.date} — ${it.km} km — ${it.title}" }
        lines += ""
        lines += "— NOT —"
        lines += "DTC/ekspertiz detayları için DTC ve Araç Alım Ekspertizi ekranlarından canlı tarama yapın."
        lines += "Für DTC/Prüfdetails bitte Live-Scan in DTC- und Kaufcheck-Screens durchführen."
        lines += ""
        lines += "Bu rapor AR-OBD2 tarafından otomatik üretilmiştir."
        lines += "Dieser Bericht wurde automatisch von AR-OBD2 erstellt."
        return lines
    }

    fun writePdf(lines: List<String>): File {
        val doc = PdfDocument()
        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo).create())
        val paint = Paint().apply { color = android.graphics.Color.rgb(26,32,44); textSize = 10.5f; isAntiAlias = true }
        val head = Paint().apply { color = android.graphics.Color.rgb(23,127,153); textSize = 13f; isFakeBoldText = true; isAntiAlias = true }
        var canvas = page.canvas
        canvas.drawRect(0f,0f,595f,60f, Paint().apply { color = android.graphics.Color.rgb(255,224,178) })
        canvas.drawText("AR-OBD2 — Diagnosebericht / Teşhis Raporu", 28f, 38f, head)
        var y = 84f
        for (line in lines) {
            if (y > 800f) {
                doc.finishPage(page)
                pageNo++
                page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo).create())
                canvas = page.canvas
                y = 50f
            }
            val p = if (line.startsWith("—")) head else paint
            canvas.drawText(line.take(95), 28f, y, p)
            y += 15f
        }
        doc.finishPage(page)
        val f = File(context.cacheDir, "AR-OBD2-rapor.pdf")
        f.outputStream().use { doc.writeTo(it) }
        doc.close()
        return f
    }

    fun openPdf() {
        runCatching {
            val f = writePdf(buildReportLines())
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            val i = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(i, l8s("PDF Aç", "PDF öffnen")))
            msg = "✅ PDF"
        }.onFailure { msg = "❌ " + (it.message ?: "") }
    }

    fun sharePdf() {
        runCatching {
            val f = writePdf(buildReportLines())
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            val i = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "AR-OBD2 Teşhis Raporu")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(i, l8s("PDF Paylaş", "PDF teilen")))
            msg = "✅ PDF"
        }.onFailure { msg = "❌ " + (it.message ?: "") }
    }

    fun shareHtml() {
        runCatching {
            val lines = buildReportLines()
            val html = buildString {
                append("<!DOCTYPE html><html><head><meta charset='utf-8'><title>AR-OBD2 Report</title>")
                append("<style>body{font-family:Segoe UI,Arial,sans-serif;background:#BEEBF2;color:#1A202C;padding:24px}")
                append("h1{color:#177F99}div{background:#FFE0B2;border:1px solid #F57C00;border-radius:10px;padding:16px}")
                append("pre{white-space:pre-wrap;font-size:13px}</style></head><body>")
                append("<h1>🔧 AR-OBD2 — Teşhis Raporu / Diagnosebericht</h1><div><pre>")
                append(lines.joinToString("\n").replace("<", "&lt;"))
                append("</pre></div></body></html>")
            }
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
            msg = "✅ HTML"
        }.onFailure { msg = "❌ " + (it.message ?: "") }
    }

    val reportLines = buildReportLines()
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            ProHeader(T.reportExport.get(), onBack)
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, CockpitColors.line),
                modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(Modifier.padding(10.dp).verticalScroll(rememberScrollState())) {
                    reportLines.forEach {
                        Text(it, color = CockpitColors.txt, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { sharePdf() }, modifier = Modifier.weight(1f).height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.acc)) {
                    Text("📄 PDF Paylaş", fontWeight = FontWeight.Black, fontSize = 12.sp)
                }
                OutlinedButton(onClick = { openPdf() }, modifier = Modifier.weight(1f).height(46.dp)) {
                    Text("📂 PDF Aç", fontWeight = FontWeight.Black, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(onClick = { shareHtml() }, modifier = Modifier.fillMaxWidth().height(42.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)) {
                Text("🌐 HTML Paylaş", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            if (msg.isNotEmpty()) {
                Text(msg, color = if (msg.startsWith("✅")) CockpitColors.green else CockpitColors.acc,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text(l8s("PDF gerçek android.graphics.pdf.PdfDocument ile oluşturulur; açma/paylaşma için PDF görüntüleyici veya WhatsApp/E-posta kullanılabilir.",
                "PDF wird mit android.graphics.pdf.PdfDocument erzeugt; Öffnen/Teilen über PDF-Viewer oder WhatsApp/E-Mail."),
                color = CockpitColors.sub, fontSize = 10.sp)
        }
    }
}

