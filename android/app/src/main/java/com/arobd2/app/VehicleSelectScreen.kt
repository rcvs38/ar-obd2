package com.arobd2.app

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * VehicleSelectScreen.kt — 54 marka / 880 model nesli / 3400+ motor kaydı.
 * Seçim: Marka -> Model/Nesil (kasa) -> Yıl aralığı -> Motor/Yakıt.
 * Seçim tüm ekranlara anında uygulanır (Prefs.selectedVehicleId reaktif).
 */
@Composable
fun VehicleSelectScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var selectedBrand by remember {
        mutableStateOf(Prefs.selectedVehicle.brand.takeIf { it != "—" } ?: Prefs.lastBrand
            .takeIf { it.isNotBlank() } ?: Vehicles.brands.firstOrNull() ?: "")
    }
    var selectedGeneration by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var vin by remember { mutableStateOf(Prefs.vehicleVin) }
    var vinMsg by remember { mutableStateOf("") }
    var reading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedBrand) { selectedGeneration = "" }

    /** Gerçek bağlı adaptörden VIN okur: Mode 09 PID 02, olmazsa 22 F1 90. */
    suspend fun readVin(): String? = withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (ObdRuntime.isConnected) return@withContext ObdRuntime.readVinNow()
        val mode = when (Prefs.connType.uppercase()) {
            "USB" -> ConnectMode.USB
            "BT" -> ConnectMode.BLUETOOTH
            "WIFI" -> ConnectMode.WIFI
            else -> return@withContext null
        }
        val mgr = Elm327ConnectionManager(context, mode, { _, _, _ -> }, { })
        mgr.probeOnly = true
        mgr.btAddress = Prefs.btAddress
        mgr.btIsBle = Prefs.btIsBle
        mgr.wifiHost = Prefs.wifiHost
        mgr.wifiPort = Prefs.wifiPort
        mgr.usbDeviceId = Prefs.usbDeviceId
        mgr.usbBaud = Prefs.usbBaud
        try {
            val ok = mgr.connectNow()
            if (!ok || !mgr.initDone) null else mgr.readVin()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { mgr.stop() }
        }
    }

    val brandVehicles = Vehicles.byBrand(selectedBrand)
    val generations = brandVehicles.map { it.generationLabel }.distinct()
    val q = query.trim().lowercase()
    val filtered = brandVehicles.filter { v ->
        (selectedGeneration.isBlank() || v.generationLabel == selectedGeneration) &&
            (q.isBlank() || listOf(v.brand, v.model, v.generationLabel, v.chassis,
                v.engine, v.year, v.fuel, v.body).joinToString(" ").lowercase().contains(q))
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = CockpitColors.header)
                }
                Text(T.vehicleSelect.get(), color = CockpitColors.txt,
                    fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
            Text("${T.selectVehicleHint.get()} · ${Vehicles.all.size} motor kaydı",
                color = CockpitColors.sub, fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 6.dp))

            // Seçili araç özeti
            val cur = Prefs.selectedVehicle
            Card(
                colors = CardDefaults.cardColors(containerColor = CockpitColors.header),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp)) {
                    Text("🚘 ${cur.brand} ${cur.model}", color = Color.White,
                        fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("${cur.yearLabel} · ${cur.hsnTsn} · ${cur.engine}",
                        color = Color(0xFFD9F5F8), fontSize = 11.sp)
                    if (cur.protocol.isNotBlank()) {
                        Text(cur.protocol, color = Color(0xFFD9F5F8), fontSize = 10.sp, maxLines = 1)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            // VIN otomatik algılama
            Card(
                colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line)
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(T.autoVin.get(), color = CockpitColors.txt,
                        fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = vin, onValueChange = { vin = it },
                            label = { Text("VIN") }, singleLine = true,
                            enabled = !reading,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CockpitColors.header,
                                unfocusedBorderColor = CockpitColors.line)
                        )
                        Spacer(Modifier.width(6.dp))
                        Button(
                            onClick = {
                                reading = true
                                vinMsg = ""
                                scope.launch {
                                    val manual = vin.trim().uppercase()
                                    val detected = manual.ifBlank { readVin() ?: "" }
                                    reading = false
                                    if (detected.isBlank()) {
                                        vinMsg = l("VIN okunamadı. Seçili marka/model korunuyor. VIN'i elle girin.",
                                            "VIN nicht lesbar. Marke/Modell bleibt erhalten. VIN manuell eingeben.")
                                        Toast.makeText(context,
                                            l("VIN okunamadı / N/A", "VIN nicht lesbar / N/A"),
                                            Toast.LENGTH_SHORT).show()
                                    } else {
                                        vin = detected
                                        Prefs.persistVehicleVin(detected)
                                        val brand = Vehicles.brandFromVin(detected)
                                        if (brand != null && Vehicles.brands.contains(brand)) {
                                            selectedBrand = brand
                                            Prefs.persistLastBrand(brand)
                                            val cur = Prefs.selectedVehicle
                                            if (cur.brand != brand || cur.id.isBlank()) {
                                                Vehicles.byBrand(brand).firstOrNull()?.let { Prefs.setVehicle(it.id) }
                                            }
                                            vinMsg = "✓ " + T.vinDetected.get() + brand + " · VIN: $detected"
                                            Toast.makeText(context, "$brand ✓", Toast.LENGTH_SHORT).show()
                                        } else {
                                            // WMI çözülemedi: kullanıcının seçili markası/modeli ASLA değiştirilmez.
                                            vinMsg = l("VIN okundu: $detected · Marka WMI'den çözülemedi; seçili marka korunuyor.",
                                                "VIN gelesen: $detected · Marke aus WMI nicht erkannt; gewählte Marke bleibt erhalten.")
                                        }
                                    }
                                }
                            },
                            enabled = !reading,
                            colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)
                        ) { Text(if (vin.isBlank()) T.vinRead.get() else l("VIN Uygula", "VIN anwenden"),
                            fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                    }
                    if (vinMsg.isNotEmpty()) {
                        Text(vinMsg, color = if (vinMsg.startsWith("✓") || vinMsg.contains("Algılanan") || vinMsg.contains("Erkannte"))
                            CockpitColors.green else CockpitColors.acc, fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("${T.brand.get()} (${Vehicles.brands.size})", color = CockpitColors.txt,
                fontWeight = FontWeight.Black, fontSize = 12.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp)) {
                items(Vehicles.brands) { b ->
                    val sel = b == selectedBrand
                    Button(
                        onClick = { selectedBrand = b },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (sel) CockpitColors.header else Color.White,
                            contentColor = if (sel) Color.White else CockpitColors.header),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text(b, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                }
            }

            Spacer(Modifier.height(6.dp))
            // Model / nesil (kasa) filtresi
            if (generations.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().height(40.dp)) {
                    item {
                        GenerationChip("Tümü / Alle", selectedGeneration.isBlank()) {
                            selectedGeneration = ""
                        }
                    }
                    items(generations) { g ->
                        GenerationChip(g, selectedGeneration == g) { selectedGeneration = g }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = CockpitColors.header) },
                placeholder = { Text(l("Model, kasa, yıl veya motor ara…",
                    "Modell, Karosserie, Jahr oder Motor suchen…"), fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CockpitColors.header,
                    unfocusedBorderColor = CockpitColors.line)
            )

            Spacer(Modifier.height(6.dp))
            Text("${selectedBrand} · ${generations.size} nesil · ${brandVehicles.size} motor · ${filtered.size} sonuç",
                color = CockpitColors.sub, fontSize = 10.sp)

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered) { v ->
                    val active = v.id == Prefs.selectedVehicleId
                    Card(
                        onClick = {
                            Prefs.setVehicle(v.id)
                            Toast.makeText(context, v.display, Toast.LENGTH_SHORT).show()
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = if (active) CockpitColors.header else CockpitColors.card),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, CockpitColors.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text("${v.brand} ${v.model}", color = if (active) Color.White else CockpitColors.txt,
                                fontWeight = FontWeight.Black, fontSize = 13.sp)
                            Text("${v.yearLabel} · kasa ${v.chassis.ifBlank { "-" }} · ${v.body.ifBlank { v.fuel }}",
                                color = if (active) Color(0xFFD9F5F8) else CockpitColors.sub,
                                fontSize = 11.sp)
                            Text("${v.engine} · ${v.fuel} · ${v.powerHp} HP · ${v.tankL.toInt()} L",
                                color = if (active) Color(0xFFD9F5F8) else CockpitColors.sub,
                                fontSize = 10.sp)
                            Text(v.protocol,
                                color = if (active) Color(0xFFE0F7FA) else CockpitColors.sub,
                                fontSize = 10.sp, maxLines = 1)
                            if (v.hsnTsn.isNotBlank() && v.hsnTsn != "—") {
                                Text("HSN/TSN: ${v.hsnTsn}",
                                    color = if (active) Color(0xFFE0F7FA) else CockpitColors.sub,
                                    fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenerationChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) CockpitColors.amber else Color.White,
            contentColor = if (selected) Color.White else CockpitColors.txt),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.height(34.dp)
    ) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
