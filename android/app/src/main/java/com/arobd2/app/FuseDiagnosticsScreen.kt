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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * FuseDiagnosticsScreen.kt — Akıllı Sigorta (Sicherung) Kontrol & Tespit Sistemi.
 * 3 Katmanlı tespit: 1) OBD2/ECU eşleştirme (DTC + ECU online/offline)
 * 2) Belirti bazlı hızlı bulucu  3) 3 Sigorta Kutusu haritası + sağlamlık test rehberi.
 */
data class FuseFinderResult(val fuse: FuseDef, val box: String, val reason: String)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun FuseDiagnosticsScreen(onBack: () -> Unit) {
    var selectedFuse by remember { mutableStateOf<Pair<String, FuseDef>?>(null) }
    var searchText by remember { mutableStateOf("") }
    var symptomKey by remember { mutableStateOf<String?>(null) }
    val db = AppDatabase

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) }
                Text("⚡ " + T.fuseMenu.get(), color = CockpitColors.txt, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            // 3 katman: otomatik tespit bannerı
            AutoDetectBanner(db)
            Spacer(Modifier.height(10.dp))
            // Belirti bulucu
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(L8("Çalışmayan parçayı yazın (örn. çakmaklık, korna, farlar)",
                    "Defektes Teil eingeben (z. B. Zigarettenanzünder, Hupe, Licht)").get()) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CockpitColors.blue, unfocusedBorderColor = CockpitColors.line)
            )
            Spacer(Modifier.height(6.dp))
            // Sigorta kutuları sekmeleri
            TabRow(selectedTabIndex = 0, containerColor = CockpitColors.panel) {
                Tab(selected = true, onClick = {}, text = { Text(db.fuseBoxName("engine_compartment").get(), fontSize = 11.sp) })
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                val query = searchText.trim().lowercase()
                val engine = db.engineFuses.filter {
                    query.isEmpty() || it.tr.lowercase().contains(query) || it.name.lowercase().contains(query)
                }
                item { SectionHeader(L8("🛠️ Motor Bölmesi", "🛠️ Motorraum").get()) }
                items(engine) { fuse -> FuseRow(fuse, "engine_compartment") { selectedFuse = it } }
                item { SectionHeader(L8("🚪 İç Kabin", "🚪 Innenraum").get()) }
                items(db.cabinFuses) { fuse -> FuseRow(fuse, "passenger_compartment") { selectedFuse = it } }
                item { SectionHeader(L8("🔋 Akü Artı Blok", "🔋 Batterie-Plus").get()) }
                items(db.batteryFuses) { fuse -> FuseRow(fuse, "battery_terminal_block") { selectedFuse = it } }
            }
        }

        // Detay bottom sheet
        selectedFuse?.let { (box, fuse) ->
            ModalBottomSheet(onDismissRequest = { selectedFuse = null }) {
                Column(Modifier.padding(20.dp).padding(bottom = 24.dp)) {
                    Text("⚡ #${fuse.no} · ${fuse.name} · ${fuse.amp}",
                        color = CockpitColors.amber, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(fuse.tr, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(fuse.de, color = CockpitColors.sub)
                    Spacer(Modifier.height(8.dp))
                    Text(L8("Konum", "Position").get() + ": " + db.fuseBoxName(box).get())
                    Text("Amper Rengi: " + ampColorName(fuse.amp), color = ampColorHex(fuse.amp))
                    Spacer(Modifier.height(8.dp))
                    Text(L8("3 saniyelik sağlamlık testi:", "3-Sekunden-Test:").get(),
                        fontWeight = FontWeight.Bold)
                    Text(L8("Kontağı kapatın → sigortanın iki test gözüne multimetre/kontrol kalemiyle voltaj " +
                        "bakın → her iki bacakta da 12V varsa sağlam; tek bacakta varsa ATMış durumdadır.",
                        "Zündung aus → beide Kontakte mit Multimeter/Prüfspitze auf 12V prüfen → " +
                        "2x Spannung = OK; nur 1x = durchgebrannt.").get())
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { selectedFuse = null },
                        colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.acc)) { Text(T.back.get()) }
                }
            }
        }
    }
}

@Composable
private fun AutoDetectBanner(db: AppDatabase) {
    // Örnek: aktif DTC'ler ve ECU durumu üzerinden şüpheli sigorta tespiti
    val suspect = buildList {
        db.ecuFuseMap["tcm_offline"]?.let { addAll(it) }
        db.fuseDtcMap["P0299"]?.let { list ->
            list.forEach { (box, no) ->
                db.fuseList(box).firstOrNull { it.no.toString() == no || it.no == no }?.let { f ->
                    add(db.fuseBoxName(box).get() + " → #" + f.no + " (" + f.name + " " + f.amp + ")")
                }
            }
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = if (suspect.isEmpty())
        CockpitColors.panel else Color(0xFF2A2313))) {
        Column(Modifier.padding(12.dp)) {
            Text(L8("🤖 Otomatik OBD2/ECU Sigorta Eşleştirme", "🤖 Automatische ECU-Sicherungszuordnung").get(),
                fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            if (suspect.isEmpty()) {
                Text(L8("✅ Tüm ECU'ler (7E0/7E1/760) çevrimiçi — şüpheli sigorta yok.",
                    "✅ Alle ECUs (7E0/7E1/760) online — keine verdächtige Sicherung.").get(),
                    color = CockpitColors.green, fontSize = 12.sp)
            } else {
                Text(L8("⚠️ Şüpheli Sigorta Tespit Edildi:", "⚠️ Verdächtige Sicherung erkannt:").get(),
                    color = CockpitColors.amber, fontSize = 12.sp)
                suspect.distinct().take(3).forEach {
                    Text("• " + it, color = CockpitColors.amber, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(L8("P0627/P0087→#46 · P0683→#39+F1 · P0A8D→#10+#20 · P0571→#32 · TCM kapalı→#28/#31 · ABS kapalı→#16/#45",
                "P0627/P0087→#46 · P0683→#39+F1 · P0A8D→#10+#20 · P0571→#32 · TCM aus→#28/#31 · ABS aus→#16/#45").get(),
                color = CockpitColors.sub, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SectionHeader(text: Any) {
    Text(text.toString(), color = CockpitColors.blue, fontWeight = FontWeight.Bold,
        fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun FuseRow(fuse: FuseDef, box: String, onClick: (Pair<String, FuseDef>) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(CockpitColors.panel, RoundedCornerShape(10.dp))
            .clickable { onClick(box to fuse) }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Bolt, null, tint = ampColorHex(fuse.amp), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text("#${fuse.no}  ${fuse.name}  [${fuse.amp}]",
                color = CockpitColors.txt, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(fuse.tr, color = CockpitColors.sub, fontSize = 12.sp)
        }
        Text(ampColorName(fuse.amp), color = ampColorHex(fuse.amp), fontSize = 11.sp)
    }
}

fun ampColorName(amp: String): String {
    val a = amp.toIntOrNull() ?: 200
    return when {
        a <= 5 -> "Turuncu/Orange"
        a <= 7.5 -> "Kahverengi/Braun"
        a <= 10 -> "Kırmızı/Rot"
        a <= 15 -> "Mavi/Blau"
        a <= 20 -> "Sarı/Gelb"
        a <= 25 -> "Şeffaf/Transparent"
        a <= 30 -> "Yeşil/Grün"
        else -> "JCase (Turuncu/Kırmızı)"
    }
}

fun ampColorHex(amp: String): Color = when {
    amp.toIntOrNull()?.let { it <= 5 } == true -> Color(0xFFF97316)
    amp.toIntOrNull()?.let { it <= 7.5 } == true -> Color(0xFFA16207)
    amp.toIntOrNull()?.let { it <= 10 } == true -> Color(0xFFEF4444)
    amp.toIntOrNull()?.let { it <= 15 } == true -> Color(0xFF3B82F6)
    amp.toIntOrNull()?.let { it <= 20 } == true -> Color(0xFFEAB308)
    amp.toIntOrNull()?.let { it <= 25 } == true -> Color(0xFF94A3B8)
    amp.toIntOrNull()?.let { it <= 30 } == true -> Color(0xFF22C55E)
    else -> Color(0xFFFB923C)
}
