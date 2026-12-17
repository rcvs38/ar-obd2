package com.arobd2.app

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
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
import com.arobd2.app.data.obdb.ObdbRepository
import com.arobd2.app.data.obdb.ObdbVehicle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Birleşik "Araç Seçimi & VIN" ekranı.
 * - Üstte: bağlı araçtan otomatik VIN bulma
 * - Anlık arama kutusu (OBDb 931 araç indeksi)
 * - Seçim: OBDb sensör dosyası + banner (Prefs.selectedVehicle) + sigorta markası eşlemesi
 */
@Composable
fun UnifiedVehicleSelectScreen(
    onBack: () -> Unit,
    onSelected: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var selectedObdb by remember { mutableStateOf(Prefs.obdbVehicleName) }
    var vinBusy by remember { mutableStateOf(false) }
    var vinStatus by remember { mutableStateOf("") }
    var vinStatusOk by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { ObdbRepository.ensureIndex(context) }

    val all = ObdbRepository.vehicles.toList()
    val q = query.trim()
    val filtered = remember(q, all) {
        if (q.isBlank()) all else all.filter {
            it.name.contains(q, true) || it.label.contains(q, true)
        }
    }

    fun applyVehicle(vehicle: ObdbVehicle?, vin: String?, brandHint: String?, year: Int?, toast: String) {
        val applied = VinAutoMatcher.applySelection(context, vehicle, vin, brandHint, year)
        if (vehicle != null) selectedObdb = vehicle.name
        val label = vehicle?.label ?: applied?.display ?: brandHint ?: "Araç"
        Toast.makeText(context, toast.ifBlank { "$label seçildi" }, Toast.LENGTH_SHORT).show()
        onSelected(vehicle?.name ?: applied?.id ?: "")
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = CockpitColors.header)
                }
                Column(Modifier.weight(1f)) {
                    Text("Araç Seçimi & VIN", color = CockpitColors.txt,
                        fontSize = 16.sp, fontWeight = FontWeight.Black)
                    Text("${all.size} OBDb araç • anlık arama • otomatik VIN",
                        color = CockpitColors.sub, fontSize = 10.sp)
                }
            }

            // Üst banner özeti
            val cur = Prefs.selectedVehicle
            Card(
                colors = CardDefaults.cardColors(containerColor = CockpitColors.header),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp)) {
                    Text("🚘 ${cur.brand} ${cur.model}".trim().ifBlank { "Araç seçilmedi" },
                        color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                    val obdb = Prefs.obdbVehicleName.ifBlank { "—" }
                    Text("OBDb: $obdb  •  VIN: ${Prefs.vehicleVin.ifBlank { "—" }}",
                        color = Color(0xFFD9F5F8), fontSize = 10.sp, maxLines = 2)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Otomatik VIN
            Card(
                colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Bağlı araçtan VIN ile otomatik tanı", color = CockpitColors.txt,
                        fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Button(
                        onClick = {
                            vinBusy = true
                            vinStatus = "VIN okunuyor (09 02 / UDS 22 F1 90)…"
                            vinStatusOk = false
                            scope.launch {
                                val vin = withContext(Dispatchers.IO) {
                                    ObdRuntime.readVinNow() ?: readVinFallback(context)
                                }
                                if (vin.isNullOrBlank()) {
                                    vinStatus = "VIN okunamadı. Bağlantıyı ve kontağı kontrol edin."
                                    vinStatusOk = false
                                    vinBusy = false
                                    return@launch
                                }
                                val info = VinAutoMatcher.decode(vin, vin)
                                if (info == null) {
                                    vinStatus = "VIN geçersiz: $vin"
                                    vinStatusOk = false
                                    vinBusy = false
                                    return@launch
                                }
                                val match = VinAutoMatcher.match(context, info)
                                applyVehicle(match.vehicle, info.vin, info.brand, info.modelYear,
                                    "🚘 Araç Otomatik Tanındı: ${match.vehicle?.label ?: info.brand.ifBlank { info.vin }}")
                                vinStatus = "✓ ${match.suggestionText}\nVIN: ${info.vin}"
                                vinStatusOk = true
                                vinBusy = false
                            }
                        },
                        enabled = !vinBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (vinBusy) "⏳ Okunuyor…" else "🔍 Bağlı Araçtan Otomatik Bul (VIN)",
                            fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    if (vinStatus.isNotBlank()) {
                        Text(vinStatus,
                            color = if (vinStatusOk) CockpitColors.green else CockpitColors.sub,
                            fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = CockpitColors.header) },
                placeholder = { Text("Marka/model ara… (örn. Mazda, BMW, Toyota)", fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CockpitColors.header,
                    unfocusedBorderColor = CockpitColors.line,
                    focusedTextColor = CockpitColors.txt,
                    unfocusedTextColor = CockpitColors.txt,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(6.dp))
            Text(
                "Seçili OBDb: ${selectedObdb.ifBlank { "—" }}",
                color = CockpitColors.green, fontSize = 11.sp, fontWeight = FontWeight.Bold,
            )

            Spacer(Modifier.height(6.dp))
            if (!ObdbRepository.indexLoaded.value) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = CockpitColors.header)
                        Spacer(Modifier.height(10.dp))
                        Text("Araç indeksi okunuyor…", color = CockpitColors.sub, fontSize = 12.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(filtered, key = { it.name }) { vehicle ->
                        val isSelected = vehicle.name == selectedObdb
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) CockpitColors.header else CockpitColors.card,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable {
                                applyVehicle(vehicle, Prefs.vehicleVin.ifBlank { null }, null, null,
                                    "${vehicle.label} seçildi")
                            },
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("🚘", fontSize = 16.sp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(vehicle.label, color = if (isSelected) Color.White else CockpitColors.txt,
                                        fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(vehicle.name, color = if (isSelected) Color(0xFFD9F5F8) else CockpitColors.sub,
                                        fontSize = 10.sp, maxLines = 1)
                                }
                                if (isSelected) Icon(Icons.Filled.Check, null, tint = Color.White)
                            }
                        }
                    }
                }
            }

            Text("Veri: OBDb • CC BY-SA 4.0 • obdb@clutch.engineering",
                color = CockpitColors.sub, fontSize = 9.sp,
                modifier = Modifier.padding(vertical = 4.dp))
        }
    }
}

/** Geriye dönük uyumluluk: eski isim. */
@Composable
fun ObdbVehicleSelectorScreen(
    onBack: () -> Unit,
    onSelected: (String) -> Unit = {},
) = UnifiedVehicleSelectScreen(onBack = onBack, onSelected = onSelected)

/** Bağlantı yokken tek seferlik probe ile VIN okuma (mevcut VehicleSelectScreen mantığı). */
private suspend fun readVinFallback(context: android.content.Context): String? = withContext(Dispatchers.IO) {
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
