package com.arobd2.app

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * FuseDiagnosticsScreen.kt - "Sigorta & Elektrik Aksamı Bulucu (Sicherungssuche)".
 * v3.3.1: Özel şema + sigorta durumu SharedPreferences(JSON) ile kalıcı; yük testi gerçek voltaj örneklemesi.
 */
private const val FUSE_PREFS = "fuse_diag_prefs"
private const val KEY_CUSTOM_SCHEMA = "custom_schema_json"
private const val KEY_FUSE_STATUS = "fuse_status_json"

private fun fuseKey(box: String, no: String, amp: String, tag: String): String = listOf(box, no, amp, tag).joinToString("|")

private fun loadCustomSchema(context: Context): MutableList<FuseEntry> {
    val sp = context.getSharedPreferences(FUSE_PREFS, Context.MODE_PRIVATE)
    val raw = sp.getString(KEY_CUSTOM_SCHEMA, "[]") ?: "[]"
    val out = mutableListOf<FuseEntry>()
    runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                FuseEntry(
                    o.optString("box"),
                    o.optString("no"),
                    o.optString("amp"),
                    o.optString("tag"),
                    o.optString("tr", o.optString("tag")),
                    o.optString("de", o.optString("tag"))
                )
            )
        }
    }
    return out
}

private fun saveCustomSchema(context: Context, rows: List<FuseEntry>) {
    val arr = JSONArray()
    rows.forEach { f ->
        arr.put(JSONObject().apply {
            put("box", f.box); put("no", f.no); put("amp", f.amp); put("tag", f.tag)
            put("tr", f.tr); put("de", f.de)
        })
    }
    context.getSharedPreferences(FUSE_PREFS, Context.MODE_PRIVATE).edit().putString(KEY_CUSTOM_SCHEMA, arr.toString()).apply()
}

private fun loadFuseStatuses(context: Context): MutableMap<String, String> {
    val sp = context.getSharedPreferences(FUSE_PREFS, Context.MODE_PRIVATE)
    val raw = sp.getString(KEY_FUSE_STATUS, "{}") ?: "{}"
    val out = mutableMapOf<String, String>()
    runCatching {
        val o = JSONObject(raw)
        o.keys().forEach { k -> out[k] = o.optString(k) }
    }
    return out
}

private fun saveFuseStatuses(context: Context, map: Map<String, String>) {
    val o = JSONObject()
    map.forEach { (k, v) -> o.put(k, v) }
    context.getSharedPreferences(FUSE_PREFS, Context.MODE_PRIVATE).edit().putString(KEY_FUSE_STATUS, o.toString()).apply()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuseDiagnosticsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var selectedFuse by remember { mutableStateOf<FuseMatch?>(null) }
    var searchText by remember { mutableStateOf("") }
    var showSchemaDialog by remember { mutableStateOf(false) }
    var schemaBox by remember { mutableStateOf("") }
    var schemaNo by remember { mutableStateOf("") }
    var schemaAmp by remember { mutableStateOf("") }
    var schemaTag by remember { mutableStateOf("") }
    val customSchemaRows = remember { mutableStateListOf<FuseEntry>().also { it.addAll(loadCustomSchema(context)) } }
    val fuseStatusMap = remember { mutableStateMapOf<String, String>().also { it.putAll(loadFuseStatuses(context)) } }
    var loadTestRunning by remember { mutableStateOf(false) }
    var loadTestResult by remember { mutableStateOf<String?>(null) }
    var loadTestDetail by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val brand = Prefs.selectedVehicle.brand.takeIf { it.isNotBlank() && it != "-" }
        ?: Prefs.lastBrand.ifBlank { "-" }
    val brandMap = FuseDatabase.mapFor(brand)
    val dtc = ObdRuntime.lastDtc
    val modules = ObdRuntime.modules

    val dtcMatches = remember(dtc, brand) {
        dtc?.fuseMatches?.values?.flatten()?.distinctBy { it.entry.box + it.entry.no } ?: emptyList()
    }
    val moduleMatches = remember(modules, brand) {
        modules.filter { it.value == false }.flatMap { (id, _) ->
            FuseDatabase.matchModule(brand, id)
        }.distinctBy { it.entry.box + it.entry.no }
    }

    fun persistSchema() { saveCustomSchema(context, customSchemaRows) }
    fun persistStatuses() { saveFuseStatuses(context, fuseStatusMap) }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
                }
                Text("⚡ " + T.fuseMenu.get(), color = CockpitColors.txt, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Text(l("Sigorta & Elektrik Aksamı Bulucu • $brand", "Sicherung & Stromkreis-Finder • $brand"), color = CockpitColors.sub, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))

            Card(colors = CardDefaults.cardColors(containerColor = if (dtcMatches.isEmpty() && moduleMatches.isEmpty()) CockpitColors.panel else Color(0xFF2A2313))) {
                Column(Modifier.padding(12.dp)) {
                    Text(l("🤖 Otomatik OBD2/ECU Sigorta Eşleştirme", "🤖 Automatische ECU-Sicherungszuordnung"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    when {
                        !ObdRuntime.isConnected && dtcMatches.isEmpty() && moduleMatches.isEmpty() ->
                            Text(l("ELM327 bağlı değil - canlı DTC/ECU eşleştirmesi için adaptör bağlayın. N/A", "ELM327 nicht verbunden - für Live-DTC/ECU-Zuordnung Adapter verbinden. N/A"), color = CockpitColors.amber, fontSize = 12.sp)
                        dtcMatches.isEmpty() && moduleMatches.isEmpty() ->
                            Text(l("✅ Kayıtlı DTC yok ve tüm ECU'ler çevrimiçi - şüpheli sigorta yok.", "✅ Keine gespeicherten DTC und alle ECUs online - keine verdächtige Sicherung."), color = CockpitColors.green, fontSize = 12.sp)
                        else -> {
                            dtcMatches.take(4).forEach { m ->
                                Text("• DTC → ${m.entry.boxLabel()} #${m.entry.no} ${m.entry.amp}: " + (if (Lang.isDE) m.entry.de else m.entry.tr), color = CockpitColors.amber, fontSize = 12.sp)
                            }
                            moduleMatches.take(4).forEach { m ->
                                Text("• ECU → ${m.entry.boxLabel()} #${m.entry.no} ${m.entry.amp}: " + (if (Lang.isDE) m.entry.de else m.entry.tr), color = CockpitColors.amber, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(L8(brandMap.noteTr, brandMap.noteDe).get(), color = CockpitColors.sub, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(8.dp))

            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.bg2)) {
                Column(Modifier.padding(12.dp)) {
                    Text("📡 CAN-Bus Modül Topolojisi", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CockpitColors.txt)
                    Spacer(Modifier.height(6.dp))
                    listOf(
                        "ECM (7E0/7E8)" to ObdRuntime.modules["ECM"],
                        "TCM (7E1/7E9)" to ObdRuntime.modules["TCM"],
                        "ABS/ESP (760/768)" to ObdRuntime.modules["ABS"],
                        "SRS (7A0/7A8)" to ObdRuntime.modules["SRS"],
                        "BCM/SAM (726/72E)" to ObdRuntime.modules["BCM"],
                        "BATT (7E2/7EA)" to ObdRuntime.modules["BATT"],
                        "OBD (7DF/7E8)" to ObdRuntime.modules["OBD"],
                    ).forEach { (label, status) ->
                        val state = when { status == true -> "🟢 Çalışıyor"; status == false -> "🔴 Cevap Yok - Besleme Kesik"; else -> "🟡 Bilinmiyor" }
                        Row(Modifier.padding(vertical = 3.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label, fontSize = 12.sp)
                            Text(state, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = when { status == true -> CockpitColors.green; status == false -> CockpitColors.ledRed; else -> CockpitColors.amber })
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            val isMazdaCx5 = Prefs.selectedVehicle.brand == "Mazda" && Prefs.selectedVehicle.model.contains("CX-5", true)
            if (isMazdaCx5) {
                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.bg2)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("🚗 Mazda CX-5 KE 2015 2.2D OATM (7118/AFE)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CockpitColors.txt)
                        Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("🔥 Motor Bölmesi", fontSize = 12.sp, fontWeight = FontWeight.Bold); Text("54 yuva", fontSize = 14.sp, color = CockpitColors.blue, fontWeight = FontWeight.Black) }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("🏠 Kabin İçi", fontSize = 12.sp, fontWeight = FontWeight.Bold); Text("21 yuva", fontSize = 14.sp, color = CockpitColors.amber, fontWeight = FontWeight.Black) }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.bg2)) {
                Column(Modifier.padding(12.dp)) {
                    Text("🛠️ Özel Şema Oluşturucu (Kalıcı)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CockpitColors.txt)
                    Spacer(Modifier.height(6.dp))
                    Text("Kendi sigorta kutusu şemanızı tasarlayın. Kayıtlar uygulama kapansa da kalır.", fontSize = 11.sp, color = CockpitColors.sub)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { schemaBox = "Motor Bölmesi"; showSchemaDialog = true }) { Text("➕ Motor Bölmesi", fontSize = 11.sp) }
                        OutlinedButton(onClick = { schemaBox = "Kabin İçi"; showSchemaDialog = true }) { Text("➕ Kabin İçi", fontSize = 11.sp) }
                    }
                    if (customSchemaRows.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        customSchemaRows.forEachIndexed { idx, fuse ->
                            val key = fuseKey(fuse.box, fuse.no, fuse.amp, fuse.tag)
                            val st = fuseStatusMap[key]
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${fuse.box} #${fuse.no} ${fuse.amp}A ${fuse.tag}", fontSize = 11.sp, modifier = Modifier.weight(1f), color = CockpitColors.txt)
                                TextButton(onClick = { fuseStatusMap[key] = "OK"; persistStatuses() }) { Text("🟢", fontSize = 14.sp) }
                                TextButton(onClick = { fuseStatusMap[key] = "BLOWN"; persistStatuses() }) { Text("🔴", fontSize = 14.sp) }
                                Text(if (st == "OK") "Sağlam" else if (st == "BLOWN") "Yanık" else "?", fontSize = 10.sp, color = if (st == "OK") CockpitColors.green else if (st == "BLOWN") CockpitColors.ledRed else CockpitColors.sub)
                                IconButton(onClick = { customSchemaRows.removeAt(idx); persistSchema() }) { Icon(Icons.Default.Delete, null, tint = CockpitColors.sub) }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.bg2)) {
                Column(Modifier.padding(12.dp)) {
                    Text("⚡ Voltaj Düşümü (Yük Testi) / Pasif Sigorta Sihirbazı", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CockpitColors.txt)
                    Spacer(Modifier.height(4.dp))
                    Text("Canlı AT RV / 01 42 voltajı 5 saniye örneklenir (başlangıç vs minimum).", fontSize = 11.sp, color = CockpitColors.sub)
                    Text("ΔV > 0.5V = Pasif/bozuk sigorta veya loz gerilim. ΔV ≈ 0V = Sağlam sigorta.", fontSize = 11.sp, color = CockpitColors.sub, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (loadTestRunning) return@Button
                            if (!ObdRuntime.isConnected) {
                                Toast.makeText(context, "ECU Bağlı Değil. Gerçek ölçüm için bağlanın.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            loadTestRunning = true
                            loadTestResult = null
                            loadTestDetail = null
                            scope.launch {
                                val sample = withContext(Dispatchers.IO) { LiveDiag.sampleVoltage(durationMs = 5000L, intervalMs = 250L) }
                                if (sample.samples.isEmpty()) {
                                    loadTestResult = "N/A - ECU/voltaj okunamadı"
                                    loadTestDetail = "ECU Bağlı Değil veya adaptör voltaj yanıtı vermedi."
                                } else {
                                    val delta = sample.start - sample.min
                                    val verdict = if (delta > 0.5) "Pasif/bozuk sigorta veya loz gerilim olabilir" else "Sağlam görünür (düşüm düşük)"
                                    loadTestResult = "ΔV = ${"%.2f".format(delta)} V → $verdict"
                                    loadTestDetail = "Başlangıç: ${"%.2f".format(sample.start)} V, Min: ${"%.2f".format(sample.min)} V, Max: ${"%.2f".format(sample.max)} V, Örnek: ${sample.samples.size}"
                                }
                                loadTestRunning = false
                            }
                        }, modifier = Modifier.weight(1f)) {
                            Text(if (loadTestRunning) "⏳ 5 sn Ölçülüyor..." else "▶ Yük Testi Başlat", fontSize = 11.sp, color = CockpitColors.onHeader)
                        }
                    }
                    if (loadTestResult != null) {
                        Spacer(Modifier.height(6.dp))
                        Text("• $loadTestResult", fontSize = 11.sp, color = CockpitColors.amber, fontWeight = FontWeight.Bold)
                        if (loadTestDetail != null) Text(loadTestDetail!!, fontSize = 10.sp, color = CockpitColors.sub)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(l("Çalışmayan parçayı yazın (örn. çakmaklık, korna, far, yakıt pompası)", "Defektes Teil eingeben"), fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CockpitColors.blue, unfocusedBorderColor = CockpitColors.line)
            )
            Spacer(Modifier.height(6.dp))

            val dbResults = remember(searchText, brand) { FuseDatabase.search(brand, searchText) }
            val customResults = remember(searchText, customSchemaRows.size) {
                val q = searchText.trim().lowercase()
                customSchemaRows.filter { q.isBlank() || it.tag.lowercase().contains(q) || it.box.lowercase().contains(q) || it.no.lowercase().contains(q) }
            }
            val results = dbResults + customResults.filter { c -> dbResults.none { it.box == c.box && it.no == c.no && it.amp == c.amp && it.tag == c.tag } }

            if (results.isEmpty() && customSchemaRows.isEmpty()) {
                Text(L8("Arama sonucu yok / N/A", "Kein Suchergebnis / N/A").get(), color = CockpitColors.sub, fontSize = 12.sp)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                if (customResults.isNotEmpty()) {
                    item { SectionHeader("🛠️ Özel Şema (Kalıcı)") }
                    items(customResults) { fuse ->
                        val key = fuseKey(fuse.box, fuse.no, fuse.amp, fuse.tag)
                        FuseRow(fuse, FuseMatch(fuse, "", ""), fuseStatusMap[key],
                            onStatus = { s -> fuseStatusMap[key] = s; persistStatuses() },
                            onClick = { selectedFuse = it })
                    }
                }
                val grouped = dbResults.groupBy { it.box }
                grouped.forEach { (box, fuses) ->
                    item { SectionHeader("📦 $box") }
                    items(fuses) { fuse ->
                        val key = fuseKey(fuse.box, fuse.no, fuse.amp, fuse.tag)
                        FuseRow(fuse, FuseMatch(fuse, "", ""), fuseStatusMap[key],
                            onStatus = { s -> fuseStatusMap[key] = s; persistStatuses() },
                            onClick = { selectedFuse = it })
                    }
                }
            }
        }

        selectedFuse?.let { m ->
            val fuse = m.entry
            val key = fuseKey(fuse.box, fuse.no, fuse.amp, fuse.tag)
            ModalBottomSheet(onDismissRequest = { selectedFuse = null }) {
                Column(Modifier.padding(20.dp).padding(bottom = 24.dp)) {
                    Text("⚡ ${fuse.boxLabel()} • #${fuse.no} • ${fuse.amp}", color = CockpitColors.amber, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(if (Lang.isDE) fuse.de else fuse.tr, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("${fuse.tag} • ${if (Lang.isDE) fuse.tr else fuse.de}", color = CockpitColors.sub, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { fuseStatusMap[key] = "OK"; persistStatuses() }) { Text("🟢 Sağlam") }
                        OutlinedButton(onClick = { fuseStatusMap[key] = "BLOWN"; persistStatuses() }) { Text("🔴 Yanık") }
                    }
                    val st = fuseStatusMap[key]
                    if (st != null) Text("Durum: ${if (st == "OK") "🟢 Sağlam" else "🔴 Yanık"} (kalıcı kaydedildi)", fontSize = 11.sp, color = if (st == "OK") CockpitColors.green else CockpitColors.ledRed)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { selectedFuse = null }, colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.acc)) { Text(T.back.get()) }
                }
            }
        }
    }

    if (showSchemaDialog) {
        AlertDialog(
            onDismissRequest = { showSchemaDialog = false },
            title = { Text("Özel Şema Oluşturucu", fontSize = 14.sp) },
            text = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = schemaBox, onValueChange = { schemaBox = it }, label = { Text("Kutu / Etiket", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = schemaNo, onValueChange = { schemaNo = it }, label = { Text("Sigorta No", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = schemaAmp, onValueChange = { schemaAmp = it }, label = { Text("Amper", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = schemaTag, onValueChange = { schemaTag = it }, label = { Text("Devre Adı", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (schemaBox.isNotBlank() && schemaNo.isNotBlank() && schemaAmp.isNotBlank()) {
                        customSchemaRows.add(FuseEntry(schemaBox, schemaNo, schemaAmp, schemaTag.ifBlank { "Özel" }, schemaTag.ifBlank { "Özel" }, schemaTag.ifBlank { "Custom" }))
                        persistSchema()
                        schemaNo = ""; schemaAmp = ""; schemaTag = ""
                    }
                    showSchemaDialog = false
                }) { Text("Ekle", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showSchemaDialog = false }) { Text("Vazgeç") } }
        )
    }
}

private fun FuseEntry.boxLabel(): String = when {
    box.contains("sam_front", true) || box.contains("Motorraum", true) || box.contains("SB ", true) || box.contains("Front", true) || box.contains("engine", true) -> if (Lang.isDE) "Motorraum" else "Motor Bölmesi"
    box.contains("sam_rear", true) || box.contains("Innenraum", true) || box.contains("Rear", true) || box.contains("SC ", true) || box.contains("cabin", true) -> if (Lang.isDE) "Innenraum" else "İç Kabin"
    box.contains("main", true) || box.contains("Batterie", true) -> if (Lang.isDE) "Batterie-Plus" else "Akü Artı Blok"
    else -> box
}

@Composable
private fun SectionHeader(text: String) {
    Text(text, color = CockpitColors.blue, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun FuseRow(fuse: FuseEntry, match: FuseMatch, status: String?, onStatus: (String) -> Unit, onClick: (FuseMatch) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(CockpitColors.panel, RoundedCornerShape(10.dp)).clickable { onClick(FuseMatch(fuse, match.reasonTr, match.reasonDe)) }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Bolt, null, tint = ampColorHex(fuse.amp), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text("#${fuse.no}  ${fuse.amp}  ${fuse.tag}", color = CockpitColors.txt, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(if (Lang.isDE) fuse.de else fuse.tr, color = CockpitColors.sub, fontSize = 12.sp)
            if (status != null) Text(if (status == "OK") "🟢 Sağlam" else "🔴 Yanık", fontSize = 10.sp, color = if (status == "OK") CockpitColors.green else CockpitColors.ledRed)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(ampColorName(fuse.amp), color = ampColorHex(fuse.amp), fontSize = 10.sp)
            Row {
                TextButton(onClick = { onStatus("OK") }, contentPadding = PaddingValues(2.dp)) { Text("🟢", fontSize = 12.sp) }
                TextButton(onClick = { onStatus("BLOWN") }, contentPadding = PaddingValues(2.dp)) { Text("🔴", fontSize = 12.sp) }
            }
        }
    }
}

fun ampColorName(amp: String): String = when (amp.trim().uppercase()) {
    "5A" -> "Tan 5A"; "7.5A", "7,5A" -> "Brown 7.5A"; "10A" -> "Red 10A"; "15A" -> "Blue 15A"; "20A" -> "Yellow 20A"
    "25A" -> "Clear 25A"; "30A" -> "Green 30A"; "40A" -> "Orange 40A"; "50A" -> "Red 50A"; "60A" -> "Blue 60A"; else -> amp
}

fun ampColorHex(amp: String): Color = when (amp.trim().uppercase()) {
    "5A" -> Color(0xFFD2A679); "7.5A", "7,5A" -> Color(0xFF8D6E63); "10A" -> Color(0xFFE53935); "15A" -> Color(0xFF1E88E5)
    "20A" -> Color(0xFFFDD835); "25A" -> Color(0xFFBDBDBD); "30A" -> Color(0xFF43A047); "40A" -> Color(0xFFFF9800)
    "50A" -> Color(0xFFE53935); "60A" -> Color(0xFF1E88E5); else -> CockpitColors.sub
}

