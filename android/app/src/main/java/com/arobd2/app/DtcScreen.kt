package com.arobd2.app

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * DtcScreen.kt — "Arıza Bul & Sil"
 *  • Mode 03 / 07 / 0A listesi (gerçek ELM327 taraması; demo liste yok)
 *  • Koda dokun → çevrimdışı açıklama + olası sebepler + sigorta
 *  • 3 canlı internet butonu (Google / YouTube / çevrimiçi DTC açıklaması)
 *  • Mode 04 silme öncesi akıllı güvenlik uyarısı (motor çalışıyor / kritik DTC)
 */
private val CRITICAL_PREFIX = listOf(
    "P2463", "P242F", "P2002", "P0299", "P0234", "P0087", "P0088", "P0401", "P0402",
    "P0627", "P0683", "P0A8D", "P0571", "P0500", "P0335", "P0340", "P0016", "P0217",
    "P0524", "P06DA", "P2453", "P2454", "P20EE", "P207F"
)

private fun isCritical(code: String): Boolean {
    val up = code.uppercase()
    if (CRITICAL_PREFIX.any { up.startsWith(it) }) return true
    // Fren/ABS/DPF/Yağ/Turbo ile ilgili genel kodlar
    return up.startsWith("C0") || up.startsWith("C1") || up in setOf("U0100", "U0121", "U0101")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DtcScreen(onBack: () -> Unit) {
    val dtcActive = remember { mutableStateListOf<String>() }
    val dtcPending = remember { mutableStateListOf<String>() }
    val dtcPermanent = remember { mutableStateListOf<String>() }
    var selectedCode by remember { mutableStateOf<String?>(null) }
    var showEraseDialog by remember { mutableStateOf(false) }
    var actionMsg by remember { mutableStateOf("") }
    var scanning by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // v3.2.0: Otomatik arıza uyarı penceresi için state
    var showAutoWarning by remember { mutableStateOf(false) }
    var warningDtcCode by remember { mutableStateOf("") }
    var warningDtcDesc by remember { mutableStateOf("") }
    val vehicle = Prefs.selectedVehicle

    suspend fun refresh() {
        val prevCount = dtcActive.size + dtcPending.size + dtcPermanent.size
        scanning = true
        scanError = ""
        val res = withContext(Dispatchers.IO) { ObdRuntime.scanDtcs() }
        dtcActive.clear(); dtcActive.addAll(res.active)
        dtcPending.clear(); dtcPending.addAll(res.pending)
        dtcPermanent.clear(); dtcPermanent.addAll(res.permanent)
        scanError = res.error
        scanning = false
        
        // v3.2.0: Yeni arıza tespiti için kontrol
        val newCount = res.total
        if (newCount > prevCount && prevCount > 0) {
            // Yeni arıza bulundu: ilk aktif DTC'yi al ve uyarı göster
            val newCode = res.active.firstOrNull() ?: res.pending.firstOrNull() ?: res.permanent.firstOrNull()
            if (newCode != null) {
                val def = AppDatabase.dtcMap[newCode]
                val desc = def?.let { if (Lang.isDE) it.de else it.tr } ?: newCode
                warningDtcCode = newCode
                warningDtcDesc = desc
                showAutoWarning = true
            }
        }
        
        if (res.total == 0 && res.error.isBlank()) {
            actionMsg = l("Tarama tamam: hata kodu yok.", "Scan fertig: keine Fehlercodes.")
        }
    }

    LaunchedEffect(Unit) {
        if (ObdRuntime.isConnected) refresh()
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = CockpitColors.header)
                }
                Text("🔴 " + T.dtcMenu.get(), color = CockpitColors.txt,
                    fontSize = 15.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                Button(
                    onClick = { scope.launch { refresh() } },
                    enabled = !scanning,
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(if (scanning) "…" else l("Tara", "Scannen"), fontSize = 10.sp,
                        fontWeight = FontWeight.Black)
                }
            }
            Text(T.tapForDetail.get(), color = CockpitColors.sub, fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 6.dp))
            if (scanError.isNotBlank()) {
                Text("⚠ $scanError", color = CockpitColors.amber, fontSize = 11.sp)
            } else if (!ObdRuntime.isConnected) {
                Text(l("Gerçek tarama için önce ELM327 adaptörünü bağlayın (Bağlantı Merkezi).",
                    "Für echte Scan-Funktion zuerst ELM327-Adapter verbinden (Verbindungszentrale)."),
                    color = CockpitColors.amber, fontSize = 11.sp)
            }

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                SectionTitle("${T.dtcActive.get()} · ${dtcActive.size}", CockpitColors.acc)
                if (dtcActive.isEmpty()) Text(T.noDtc.get(), color = CockpitColors.green, fontSize = 12.sp)
                dtcActive.forEach { code ->
                    DtcRow(code) { selectedCode = code }
                }

                Spacer(Modifier.height(10.dp))
                SectionTitle("${T.dtcPending.get()} · ${dtcPending.size}", CockpitColors.amber)
                if (dtcPending.isEmpty()) Text(T.noDtc.get(), color = CockpitColors.green, fontSize = 12.sp)
                dtcPending.forEach { code ->
                    DtcRow(code) { selectedCode = code }
                }

                Spacer(Modifier.height(10.dp))
                SectionTitle("${T.dtcPermanent.get()} · ${dtcPermanent.size}", CockpitColors.header)
                if (dtcPermanent.isEmpty()) Text(T.noDtc.get(), color = CockpitColors.green, fontSize = 12.sp)
                dtcPermanent.forEach { code ->
                    DtcRow(code) { selectedCode = code }
                }

                Spacer(Modifier.height(14.dp))
                // Motor çalışma durumu bilgisi (gerçek PID'lerden)
                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line)) {
                    Column(Modifier.padding(10.dp)) {
                        Text(l("Canlı motor durumu", "Live-Motorstatus"),
                            fontWeight = FontWeight.Bold, color = CockpitColors.txt, fontSize = 12.sp)
                        Text(
                            l("RPM: ${LiveRuntime.rpmText()} · Hız: ${LiveRuntime.speedText()} km/h · Soğutma: ${LiveRuntime.coolText()}",
                                "Drehzahl: ${LiveRuntime.rpmText()} · Tempo: ${LiveRuntime.speedText()} km/h · Kühlung: ${LiveRuntime.coolText()}"),
                            color = CockpitColors.sub, fontSize = 11.sp)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { showEraseDialog = true },
                    enabled = ObdRuntime.isConnected && !scanning,
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.acc)
                ) {
                    Text(T.dtcErase.get(), fontWeight = FontWeight.Black, fontSize = 13.sp,
                        maxLines = 2)
                }
                if (actionMsg.isNotEmpty()) {
                    Text(actionMsg, color = CockpitColors.green, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // ---- OTOMATİK ARIZA UYARI PENCERESİ (v3.2.0) ----
    if (showAutoWarning) {
        AutomaticDtcWarningDialog(
            code = warningDtcCode,
            description = warningDtcDesc,
            onSolutionSearch = {
                showAutoWarning = false
                selectedCode = warningDtcCode
            },
            onClose = {
                showAutoWarning = false
            }
        )
    }

    // ---- DTC DETAY PENCERESİ ----
    selectedCode?.let { code ->
        DtcDetailDialog(code = code, onDismiss = { selectedCode = null })
    }

    // ---- GÜVENLİK UYARILI SİLME PENCERESİ ----
    if (showEraseDialog) {
        val engineRunning = LiveRuntime.engineOn
        val critical = (dtcActive + dtcPending + dtcPermanent).filter { isCritical(it) }
        AlertDialog(
            onDismissRequest = { showEraseDialog = false },
            containerColor = Color(0xFFFFF3E0),
            titleContentColor = Color(0xFFB71C1C),
            title = {
                Text(T.eraseWarningTitle.get(), fontWeight = FontWeight.Black)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (engineRunning) {
                        Text(T.engineRunning.get(), color = Color(0xFFB71C1C),
                            fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    if (critical.isNotEmpty()) {
                        Text(T.criticalDtc.get(), color = Color(0xFFBF360C),
                            fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("${l("Kritik kodlar", "Kritische Codes")}: ${critical.joinToString(", ")}",
                            color = Color(0xFFBF360C), fontSize = 12.sp)
                    }
                    if (!engineRunning && critical.isEmpty()) {
                        Text(l("Motor stop halinde, kontak açıkken silme güvenlidir.",
                            "Löschen bei stehendem Motor und Zündung an ist sicher."),
                            color = Color(0xFF2E7D32), fontSize = 12.sp)
                    }
                    Text(l("Mode 04 yalnızca hata kaydını ve MIL lambasını söndürür; mekanik arızayı onarmaz.",
                        "Mode 04 löscht nur den Fehlerspeicher und die MIL; behebt keinen mechanischen Defekt."),
                        color = Color(0xFF5D4037), fontSize = 11.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEraseDialog = false
                        actionMsg = l("Mode 04 gönderiliyor…", "Mode 04 wird gesendet…")
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                ObdRuntime.queryRaw("ATSH 7E0", 300)
                                val a = ObdRuntime.queryRaw("04", 3000)
                                ObdRuntime.queryRaw("ATSH 7DF", 300)
                                val b = ObdRuntime.queryRaw("04", 3000)
                                a + "\n" + b
                            }
                            actionMsg = if (res.contains("44", true) || !res.contains("NO DATA", true))
                                T.eraseDone.get()
                            else l("Silme yanıtı yok / N/A", "Keine Löschantwort / N/A")
                            delay(600)
                            refresh()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.acc)
                ) { Text(T.confirmErase.get(), fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 2) }
            },
            dismissButton = {
                TextButton(onClick = { showEraseDialog = false }) { Text(T.cancel.get()) }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String, color: Color) {
    Text(text, color = color, fontWeight = FontWeight.Black, fontSize = 13.sp,
        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp))
}

@Composable
private fun DtcRow(code: String, onClick: () -> Unit) {
    val def = AppDatabase.dtcMap[code]
    val desc = def?.let { if (Lang.isDE) it.de else it.tr }
        ?: AppDatabase.dtcExtended[code]?.desc ?: code
    Card(
        colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
        border = androidx.compose.foundation.BorderStroke(
            1.5.dp, if (isCritical(code)) CockpitColors.acc else CockpitColors.line),
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
            .clickable { onClick() }
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(code, color = if (isCritical(code)) CockpitColors.acc else CockpitColors.blue,
                    fontWeight = FontWeight.Black, fontSize = 16.sp)
                Spacer(Modifier.weight(1f))
                Text("ℹ️ ${l("DETAY", "DETAIL")}", color = CockpitColors.blue,
                    fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text(desc, color = CockpitColors.txt, fontSize = 12.sp, maxLines = 3)
            def?.fuseHint?.takeIf { it != "-" }?.let {
                Text("⚡ " + it, color = CockpitColors.sub, fontSize = 11.sp)
            }
        }
    }
}

/** Çevrimiçi DTC kaynağı (bağlantı yoksa çevrimdışı veritabanı kullanılır). */
object DtcOnline {
    fun isOnline(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val nc = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
            nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            false
        }
    }

    suspend fun fetch(code: String): String? = withContext(Dispatchers.IO) {
        val sources = listOf(
            "https://www.dtcdecode.com/$code",
            "https://www.obd-codes.com/$code"
        )
        for (src in sources) {
            runCatching {
                val conn = URL(src).openConnection() as HttpURLConnection
                conn.connectTimeout = 7000
                conn.readTimeout = 9000
                conn.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
                conn.setRequestProperty("Accept-Language", if (Lang.isDE) "de,en;q=0.8" else "tr,en;q=0.8")
                if (conn.responseCode !in 200..299) return@runCatching null
                val html = conn.inputStream.bufferedReader().readText()
                val desc = Regex(
                    """<meta[^>]+name=["']description["'][^>]+content=["']([^"']{25,})["']""",
                    RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)
                val title = Regex("""<title[^>]*>(.*?)</title>""",
                    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(html)?.groupValues?.get(1)
                val text = listOfNotNull(title?.trim(), desc?.trim())
                    .joinToString("\n\n")
                    .replace(Regex("<[^>]+>"), "")
                    .replace("&amp;", "&").replace("&#39;", "'").replace("&quot;", "\"")
                if (text.length > 40) text.take(1200) else null
            }.getOrNull()?.let { return@withContext it }
        }
        null
    }
}

/** v3.2.0: Otomatik Arıza Uyarı Penceresi (Pop-Up) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomaticDtcWarningDialog(
    code: String,
    description: String,
    onSolutionSearch: () -> Unit,
    onClose: () -> Unit,
) {
    val vehicle = Prefs.selectedVehicle
    val query = "${vehicle.brand} ${vehicle.model} $code"
    
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color(0xFFFFF3E0),
        titleContentColor = Color(0xFFB71C1C),
        textContentColor = Color(0xFF4A148C),
        title = {
            Text("🚨 YENİ ARIZA KODU TESPİT EDİLDİ!", 
                 fontWeight = FontWeight.Black,
                 fontSize = 16.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("🔴 Kod: $code", 
                     color = Color(0xFFD32F2F),
                     fontWeight = FontWeight.Bold,
                     fontSize = 14.sp)
                
                Text(description, 
                     color = Color(0xFF5D4037),
                     fontSize = 13.sp)
                
                val fuseHint = AppDatabase.dtcMap[code]?.fuseHint
                if (!fuseHint.isNullOrBlank() && fuseHint != "-") {
                    Text("⚡ İlgili Sigorta: $fuseHint",
                         color = Color(0xFFBF360C),
                         fontWeight = FontWeight.Bold,
                         fontSize = 12.sp)
                }
                
                Text("Araç: ${vehicle.brand} ${vehicle.model} (${vehicle.year})",
                     color = Color(0xFF607D8B),
                     fontSize = 11.sp)
                
                Divider(color = Color(0xFFBDBDBD))
                
                Text("Tüm çözüm makalelerini ve YouTube tamir videolarını bulmak için aşağıdaki butona basın:",
                     color = Color(0xFF4A148C),
                     fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = onSolutionSearch,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2)),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Text("🔍 Çözüm Bul (Veri & Video)",
                     fontWeight = FontWeight.Black,
                     fontSize = 13.sp)
            }
        },
        dismissButton = {
            Button(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF757575)),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                Text("✕ Ekranı Kapat (Schließen)",
                     fontWeight = FontWeight.Bold,
                     fontSize = 12.sp)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DtcDetailDialog(code: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val vehicle = Prefs.selectedVehicle
    val def = AppDatabase.dtcMap[code]
    val ext = AppDatabase.dtcExtended[code]
    val scope = rememberCoroutineScope()
    var onlineText by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var onlineMsg by remember { mutableStateOf("") }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
    
    fun getSearchQuery(vehicleBrand: String, vehicleModel: String, dtcCode: String): String {
        val cleanModel = vehicleModel.replace(Regex("\\(.*?\\)"), "").trim()
        return "$vehicleBrand $cleanModel $dtcCode"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFFF8E1),
        title = {
            Text("🔧 $code — ${T.dtcDetail.get()}", color = CockpitColors.txt,
                fontWeight = FontWeight.Black, fontSize = 17.sp)
        },
        text = {
            Column(Modifier.heightIn(max = 470.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {

                // Açıklama Bölümü
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E8)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("📋 Çevrimdışı Veritabanı Açıklaması",
                            fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32), fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            ext?.desc ?: def?.let { if (Lang.isDE) it.de else it.tr } ?: code,
                            color = CockpitColors.txt, fontSize = 13.sp)
                    }
                }

                // Olası Sebepler
                if (ext != null && ext.causes.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("🔍 Olası Sebepler",
                                fontWeight = FontWeight.Bold, color = Color(0xFFBF360C), fontSize = 12.sp)
                            Spacer(Modifier.height(4.dp))
                            ext.causes.forEach {
                                Text("• $it", color = CockpitColors.txt, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Sigorta Bilgisi
                val hint = def?.fuseHint
                if (!hint.isNullOrBlank() && hint != "-") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("⚡ İlgili Sigorta",
                                fontWeight = FontWeight.Bold, color = Color(0xFF1565C0), fontSize = 12.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(hint, color = CockpitColors.txt, fontSize = 13.sp)
                        }
                    }
                }

                // Araç Bilgisi
                Text("🚗 Araç: ${vehicle.brand} ${vehicle.model} (${vehicle.year})",
                    color = CockpitColors.sub, fontSize = 11.sp,
                    fontWeight = FontWeight.Medium)

                Divider(color = CockpitColors.line, thickness = 2.dp)

                // v3.2.0: Çözüm Bul (Veri & Video) Bölümü
                Text("🌐 ANINDA ÇÖZÜM ARAMASI",
                    fontWeight = FontWeight.Black, color = Color(0xFF4A148C), fontSize = 14.sp,
                    modifier = Modifier.padding(top = 4.dp))
                
                Text("Mobil Veri (4G/5G) veya Wi-Fi üzerinden internete bağlıyken çalışır.",
                    color = CockpitColors.sub, fontSize = 10.sp)

                val searchQuery = getSearchQuery(vehicle.brand, vehicle.model, code)
                
                // 🌐 Web'de Teknik Çözüm Ara (Google)
                Button(
                    onClick = {
                        openUrl("https://www.google.com/search?q=" + URLEncoder.encode(
                            "$searchQuery OBD2 arıza kodu açıklama tamir çözüm", "UTF-8"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2)),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🌐", fontSize = 16.sp)
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text("Web'de Teknik Çözüm Ara (Google)",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp)
                            Text("Tüm teknik makaleler ve çözümler",
                                fontSize = 9.sp)
                        }
                    }
                }

                // ▶️ YouTube Tamir Videosu Ara
                Button(
                    onClick = {
                        openUrl("https://www.youtube.com/results?search_query=" + URLEncoder.encode(
                            "$searchQuery fix repair tamir videosu how to", "UTF-8"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("▶️", fontSize = 16.sp)
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text("YouTube Tamir Videosu Ara",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp)
                            Text("Görsel tamir rehberleri ve videolar",
                                fontSize = 9.sp)
                        }
                    }
                }

                // Çevrimiçi DTC Açıklama
                Button(
                    onClick = {
                        loading = true
                        onlineMsg = ""
                        if (!DtcOnline.isOnline(context)) {
                            loading = false
                            onlineMsg = "İnternet bağlantısı yok"
                            return@Button
                        }
                        scope.launch {
                            val res = DtcOnline.fetch(code)
                            loading = false
                            if (res != null) {
                                onlineText = res
                            } else {
                                onlineMsg = "Çevrimiçi bilgi alınamadı"
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📡", fontSize = 16.sp)
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text("Çevrimiçi DTC Açıklama Çek",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp)
                        }
                    }
                }

                if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp,
                            color = CockpitColors.header)
                        Spacer(Modifier.width(8.dp))
                        Text("Çevrimiçi bilgi alınıyor...", color = CockpitColors.sub, fontSize = 11.sp)
                    }
                }
                if (onlineMsg.isNotEmpty()) {
                    Text(onlineMsg, color = CockpitColors.acc, fontSize = 11.sp,
                         fontWeight = FontWeight.Bold)
                }
                onlineText?.let {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E8)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text("✅ Çevrimiçi Sonuç", fontWeight = FontWeight.Bold,
                                color = CockpitColors.green, fontSize = 12.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(it, color = CockpitColors.txt, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF757575)),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
            ) {
                Text("✕ Ekranı Kapat", fontWeight = FontWeight.Bold)
            }
        }
    )
}