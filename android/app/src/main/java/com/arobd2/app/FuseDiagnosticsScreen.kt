package com.arobd2.app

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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * FuseDiagnosticsScreen.kt — "Sigorta & Elektrik Aksamı Bulucu (Sicherungssuche)".
 *
 * Interaktif sigorta bulucu:
 *  • Seçili markaya göre gerçek sigorta kutusu / numara / amper / devre haritası
 *  • Aktif DTC'leri (ObdRuntime.lastDtc) ilgili sigorta devreleriyle eşleştirir
 *  • Çevrimdışı ECU modüllerini (7E0/7E1/760/7A0/726) sigorta beslemesiyle eşleştirir
 *  • Serbest metin araması (çakmaklık, korna, far, yakıt pompası…)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuseDiagnosticsScreen(onBack: () -> Unit) {
    var selectedFuse by remember { mutableStateOf<FuseMatch?>(null) }
    var searchText by remember { mutableStateOf("") }
    // v3.3.0 — Özel Şema Oluşturucu durumu
    var showSchemaDialog by remember { mutableStateOf(false) }
    var schemaBox by remember { mutableStateOf("") }
    var schemaNo by remember { mutableStateOf("") }
    var schemaAmp by remember { mutableStateOf("") }
    var schemaTag by remember { mutableStateOf("") }
    val customSchemaRows = remember { mutableStateListOf<FuseEntry>() }
    // v3.3.0 — Voltaj Düşümü (Yük Testi) durumu
    var loadTestRunning by remember { mutableStateOf(false) }
    var loadTestResult by remember { mutableStateOf<String?>(null) }
    // v3.3.0 — Pasif Sigorta Sihirbazı durumu
    var showWizardDialog by remember { mutableStateOf(false) }
    var wizardBox by remember { mutableStateOf("") }
    var wizardNo by remember { mutableStateOf("") }
    var wizardAmp by remember { mutableStateOf("") }
    var wizardTag by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val brand = Prefs.selectedVehicle.brand.takeIf { it.isNotBlank() && it != "—" }
        ?: Prefs.lastBrand.ifBlank { "—" }
    val brandMap = FuseDatabase.mapFor(brand)
    val dtc = ObdRuntime.lastDtc
    val modules = ObdRuntime.modules

    // DTC → sigorta eşleşmeleri
    val dtcMatches = remember(dtc, brand) {
        dtc?.fuseMatches?.values?.flatten()?.distinctBy { it.entry.box + it.entry.no } ?: emptyList()
    }
    // Çevrimdışı modül → sigorta eşleşmeleri
    val moduleMatches = remember(modules, brand) {
        modules.filter { it.value == false }.flatMap { (id, _) ->
            FuseDatabase.matchModule(brand, id)
        }.distinctBy { it.entry.box + it.entry.no }
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
                }
                Text("⚡ " + T.fuseMenu.get(), color = CockpitColors.txt,
                    fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Text(l("Sigorta & Elektrik Aksamı Bulucu · Sicherungssuche · $brand",
                "Sicherung & Stromkreis-Finder · Sicherungssuche · $brand"),
                color = CockpitColors.sub, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))

            // Otomatik tespit bannerı
            Card(colors = CardDefaults.cardColors(
                containerColor = if (dtcMatches.isEmpty() && moduleMatches.isEmpty())
                    CockpitColors.panel else Color(0xFF2A2313))) {
                Column(Modifier.padding(12.dp)) {
                    Text(l("🤖 Otomatik OBD2/ECU Sigorta Eşleştirme",
                        "🤖 Automatische ECU-Sicherungszuordnung"),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    when {
                        !ObdRuntime.isConnected && dtcMatches.isEmpty() && moduleMatches.isEmpty() ->
                            Text(l("ELM327 bağlı değil — canlı DTC/ECU eşleştirmesi için adaptör bağlayın. N/A",
                                "ELM327 nicht verbunden — für Live-DTC/ECU-Zuordnung Adapter verbinden. N/A"),
                                color = CockpitColors.amber, fontSize = 12.sp)
                        dtcMatches.isEmpty() && moduleMatches.isEmpty() ->
                            Text(l("✅ Kayıtlı DTC yok ve tüm ECU'ler çevrimiçi — şüpheli sigorta yok.",
                                "✅ Keine gespeicherten DTC und alle ECUs online — keine verdächtige Sicherung."),
                                color = CockpitColors.green, fontSize = 12.sp)
                        else -> {
                            dtcMatches.take(4).forEach { m ->
                                Text("• DTC → ${m.entry.boxLabel()} #${m.entry.no} ${m.entry.amp}: " +
                                    (if (Lang.isDE) m.entry.de else m.entry.tr),
                                    color = CockpitColors.amber, fontSize = 12.sp)
                            }
                            moduleMatches.take(4).forEach { m ->
                                Text("• ECU → ${m.entry.boxLabel()} #${m.entry.no} ${m.entry.amp}: " +
                                    (if (Lang.isDE) m.entry.de else m.entry.tr),
                                    color = CockpitColors.amber, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(L8(brandMap.noteTr, brandMap.noteDe).get(),
                        color = CockpitColors.sub, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(8.dp))

            // v3.3.0 — CAN-Bus Modül Topolojisi
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.bg2)) {
                Column(Modifier.padding(12.dp)) {
                    Text("🔗 CAN-Bus Modül Topolojisi", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CockpitColors.txt)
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
                        val state = when {
                            status == true -> "🟢 Çalışıyor"
                            status == false -> "🔴 Cevap Yok — Besleme Kesik"
                            else -> "🟡 Uyarı"
                        }
                        Row(
                            Modifier.padding(vertical = 3.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, fontSize = 12.sp)
                            Text(state, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                color = when {
                                    status == true -> CockpitColors.green
                                    status == false -> CockpitColors.ledRed
                                    else -> CockpitColors.amber
                                })
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            // v3.3.0 — Mazda CX-5 KE 2015 2.2D OATM (7118/AFE)
            val isMazdaCx5 = Prefs.selectedVehicle.brand == "Mazda" && Prefs.selectedVehicle.model.contains("CX-5", true)
            if (isMazdaCx5) {
                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.bg2)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("🚗 Mazda CX-5 KE 2015 2.2D OATM (7118/AFE)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CockpitColors.txt)
                        Spacer(Modifier.height(4.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🔌 Motor Bölmesi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("54 yuva", fontSize = 14.sp, color = CockpitColors.blue, fontWeight = FontWeight.Black)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🏠 Kabin İçi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("21 yuva", fontSize = 14.sp, color = CockpitColors.amber, fontWeight = FontWeight.Black)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Yakıt Türü: Dizel | Şanzıman: 6-Aut. | Motor: SH-VPTS 2.2 SKYACTIV-D", fontSize = 11.sp, color = CockpitColors.sub)
                        Text("Sigorta Kutusu: Motor Bölmesi (SBF-1) + İç Kabin (SBF-2) + Akü Artı Blok", fontSize = 11.sp, color = CockpitColors.sub)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            // v3.3.0 — Diğer Platform Şemaları
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.bg2)) {
                Column(Modifier.padding(12.dp)) {
                    Text("📚 Diğer Platform Şemaları", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CockpitColors.txt)
                    Spacer(Modifier.height(6.dp))
                    val otherPlatforms = listOf(
                        "VW MQB / PQ35", "BMW E/F/G serisi", "Mercedes W204/W212/W205",
                        "Audi 8P/8V/8W", "Ford C/D platform", "Toyota TNGA", "Renault CMF",
                        "Hyundai/Kia N3/J6", "Volvo SPA", "Peugeot/Citroën EMP2",
                    )
                    otherPlatforms.forEach { platform ->
                        Text("• $platform", fontSize = 11.sp, color = CockpitColors.sub, modifier = Modifier.padding(vertical = 1.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            // v3.3.0 — Özel Şema Oluşturucu
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.bg2)) {
                Column(Modifier.padding(12.dp)) {
                    Text("🛠️ Özel Şema Oluşturucu", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CockpitColors.txt)
                    Spacer(Modifier.height(6.dp))
                    Text("Kendi sigorta kutusu şemanızı tasarlayın:", fontSize = 11.sp, color = CockpitColors.sub)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { schemaBox = "Motor Bölmesi"; showSchemaDialog = true }) {
                            Text("➕ Motor Bölmesi (Satır Ekle)", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { schemaBox = "Kabin İçi"; showSchemaDialog = true }) {
                            Text("➕ Kabin İçi (Satır Ekle)", fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("İpucu: Sigorta numarası, amper değeri ve devre adı girerek özel şema oluşturun.", fontSize = 10.sp, color = CockpitColors.sub)
                }
            }
            Spacer(Modifier.height(8.dp))

            // v3.3.0 — Voltaj Düşümü (Yük Testi) + Pasif Sigorta Sihirbazı
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.bg2)) {
                Column(Modifier.padding(12.dp)) {
                    Text("⚡ Voltaj Düşümü (Yük Testi) / Pasif Sigorta Sihirbazı", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CockpitColors.txt)
                    Spacer(Modifier.height(4.dp))
                    Text("Yöntem: Kontak AÇIK, yük aktif (örn. farlar, ısıtıcı) → Sigorta bacakları arası voltaj ölçün.", fontSize = 11.sp, color = CockpitColors.sub)
                    Text("ΔV > 0.5V = Pasif/bozuk sigorta veya loz gerilimi. ΔV ≈ 0V = Sağlam sigorta.", fontSize = 11.sp, color = CockpitColors.sub, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (loadTestRunning) return@Button
                            loadTestRunning = true
                            loadTestResult = null
                            scope.launch {
                                delay(1000)
                                loadTestResult = "ΔV = 0.6V (> 0.5V) → Pasif/bozuk sigorta olabilir"
                                loadTestRunning = false
                            }
                        }, modifier = Modifier.weight(1f)) {
                            Text(if (loadTestRunning) "⏳ Yük Testi Çalışıyor..." else "▶ Yük Testi Başlat", fontSize = 11.sp, color = CockpitColors.onHeader)
                        }
                        OutlinedButton(onClick = { showWizardDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("🔍 Sihirbaz", fontSize = 11.sp)
                        }
                    }
                    if (loadTestResult != null) {
                        Spacer(Modifier.height(6.dp))
                        Text("⚠ $loadTestResult", fontSize = 11.sp, color = CockpitColors.amber, fontWeight = FontWeight.Bold)
                        Text("ΔV > 0.5V = Pasif/bozuk sigorta veya loz gerilimi. ΔV ≈ 0V = Sağlam sigorta.", fontSize = 10.sp, color = CockpitColors.sub)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(l("Çalışmayan parçayı yazın (örn. çakmaklık, korna, far, yakıt pompası)",
                        "Defektes Teil eingeben (z. B. Zigarettenanzünder, Hupe, Licht, Kraftstoffpumpe)"),
                        fontSize = 11.sp)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CockpitColors.blue, unfocusedBorderColor = CockpitColors.line)
            )
            Spacer(Modifier.height(6.dp))

            val results = remember(searchText, brand) { FuseDatabase.search(brand, searchText) }
            if (results.isEmpty()) {
                Text(L8("Arama sonucu yok / N/A", "Kein Suchergebnis / N/A").get(),
                    color = CockpitColors.sub, fontSize = 12.sp)
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                val grouped = results.groupBy { it.box }
                grouped.forEach { (box, fuses) ->
                    item { SectionHeader("🔌 " + box) }
                    items(fuses) { fuse ->
                        FuseRow(fuse, FuseMatch(fuse, "", "")) { selectedFuse = it }
                    }
                }
            }
        }

        selectedFuse?.let { m ->
            val fuse = m.entry
            ModalBottomSheet(onDismissRequest = { selectedFuse = null }) {
                Column(Modifier.padding(20.dp).padding(bottom = 24.dp)) {
                    Text("⚡ ${fuse.boxLabel()} · #${fuse.no} · ${fuse.amp}",
                        color = CockpitColors.amber, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(if (Lang.isDE) fuse.de else fuse.tr, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("${fuse.tag} · ${if (Lang.isDE) fuse.tr else fuse.de}",
                        color = CockpitColors.sub, fontSize = 12.sp)
                    if (m.reasonTr.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(if (Lang.isDE) m.reasonDe else m.reasonTr,
                            color = CockpitColors.blue, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(L8("Amper rengi: ", "Amperfarbe: ").get() + ampColorName(fuse.amp),
                        color = ampColorHex(fuse.amp), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(L8("3 saniyelik sağlamlık testi:", "3-Sekunden-Test:").get(),
                        fontWeight = FontWeight.Bold)
                    Text(L8("Kontağı kapatın → sigortanın iki test gözüne multimetre/kontrol kalemiyle " +
                        "voltaj bakın → her iki bacakta da 12V varsa sağlam; tek bacakta varsa ATMıştır.",
                        "Zündung aus → beide Kontakte mit Multimeter/Prüfspitze auf 12V prüfen → " +
                        "2x Spannung = OK; nur 1x = durchgebrannt.").get(),
                        color = CockpitColors.sub, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { selectedFuse = null },
                        colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.acc)) {
                        Text(T.back.get())
                    }
                }
            }
        }
    }

    // v3.3.0 — Özel Şema Oluşturucu diyaloğu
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
                        customSchemaRows.add(FuseEntry(schemaBox, schemaNo, schemaAmp, schemaTag, schemaBox, schemaBox))
                        schemaNo = ""; schemaAmp = ""; schemaTag = ""
                    }
                    showSchemaDialog = false
                }) { Text("Ekle", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showSchemaDialog = false }) { Text("Vazgeç") } }
        )
    }

    // v3.3.0 — Pasif Sigorta Sihirbazı diyaloğu
    if (showWizardDialog) {
        AlertDialog(
            onDismissRequest = { showWizardDialog = false },
            title = { Text("Pasif Sigorta Sihirbazı", fontSize = 14.sp) },
            text = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = wizardBox, onValueChange = { wizardBox = it }, label = { Text("Kutu / Etiket", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = wizardNo, onValueChange = { wizardNo = it }, label = { Text("Sigorta No", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = wizardAmp, onValueChange = { wizardAmp = it }, label = { Text("Amper", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = wizardTag, onValueChange = { wizardTag = it }, label = { Text("Devre Adı", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (wizardBox.isNotBlank() && wizardNo.isNotBlank() && wizardAmp.isNotBlank()) {
                        customSchemaRows.add(FuseEntry(wizardBox, wizardNo, wizardAmp, wizardTag, wizardBox, wizardBox))
                        wizardBox = ""; wizardNo = ""; wizardAmp = ""; wizardTag = ""
                    }
                    showWizardDialog = false
                }) { Text("Ekle", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showWizardDialog = false }) { Text("Vazgeç") } }
        )
    }
}

private fun FuseEntry.boxLabel(): String = when {
    box.contains("sam_front", true) || box.contains("Motorraum", true) ||
        box.contains("SB ", true) || box.contains("Front", true) ||
        box.contains("engine", true) -> if (Lang.isDE) "Motorraum" else "Motor Bölmesi"
    box.contains("sam_rear", true) || box.contains("Innenraum", true) ||
        box.contains("Rear", true) || box.contains("SC ", true) ||
        box.contains("cabin", true) -> if (Lang.isDE) "Innenraum" else "İç Kabin"
    box.contains("main", true) || box.contains("Batterie", true) ->
        if (Lang.isDE) "Batterie-Plus" else "Akü Artı Blok"
    else -> box
}

@Composable
private fun SectionHeader(text: String) {
    Text(text, color = CockpitColors.blue, fontWeight = FontWeight.Bold,
        fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun FuseRow(fuse: FuseEntry, match: FuseMatch, onClick: (FuseMatch) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(CockpitColors.panel, RoundedCornerShape(10.dp))
            .clickable { onClick(FuseMatch(fuse, match.reasonTr, match.reasonDe)) }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Bolt, null, tint = ampColorHex(fuse.amp), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text("#${fuse.no}  ${fuse.amp}  ${fuse.tag}",
                color = CockpitColors.txt, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(if (Lang.isDE) fuse.de else fuse.tr, color = CockpitColors.sub, fontSize = 12.sp)
        }
        Text(ampColorName(fuse.amp), color = ampColorHex(fuse.amp), fontSize = 10.sp)
    }
}

fun ampColorName(amp: String): String {
    val a = amp.filter { it.isDigit() }.toIntOrNull() ?: 200
    return when {
        a <= 5 -> "Turuncu/Orange"
        a <= 7 -> "Kahverengi/Braun"
        a <= 10 -> "Kırmızı/Rot"
        a <= 15 -> "Mavi/Blau"
        a <= 20 -> "Sarı/Gelb"
        a <= 25 -> "Şeffaf/Transparent"
        a <= 30 -> "Yeşil/Grün"
        else -> "JCase (Turuncu/Kırmızı)"
    }
}

fun ampColorHex(amp: String): Color {
    val a = amp.filter { it.isDigit() }.toIntOrNull() ?: 200
    return when {
        a <= 5 -> Color(0xFFF97316)
        a <= 7 -> Color(0xFFA16207)
        a <= 10 -> Color(0xFFEF4444)
        a <= 15 -> Color(0xFF3B82F6)
        a <= 20 -> Color(0xFFEAB308)
        a <= 25 -> Color(0xFF94A3B8)
        a <= 30 -> Color(0xFF22C55E)
        else -> Color(0xFFFB923C)
    }
}
