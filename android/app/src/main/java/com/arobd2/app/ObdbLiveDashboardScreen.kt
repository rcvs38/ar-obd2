package com.arobd2.app

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arobd2.app.data.obdb.ObdbRepository
import com.arobd2.app.data.obdb.ObdbSensorItem
import com.arobd2.app.data.obdb.ObdbSignalParser
import com.arobd2.app.data.obdb.ObdbSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * OBDb v3.2.2 Canlı Gösterge Paneli.
 * Seçili araç + SAEJ1979 standart sensörleri kategoriye göre filtrelenir;
 * seçilenler ELM327 komut kuyruğu ile 1 sn'de bir okunur.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObdbLiveDashboardScreen(
    onBack: () -> Unit,
    onSelectVehicle: () -> Unit,
    connectMode: String,
    onModeChange: (String) -> Unit,
    onConnectToggle: () -> Unit,
) {
    val context = LocalContext.current
    var vehicleName by remember { mutableStateOf(Prefs.obdbVehicleName) }
    var loading by remember { mutableStateOf(false) }
    var allItems by remember { mutableStateOf<List<ObdbSensorItem>>(emptyList()) }
    var selectedKeys by remember { mutableStateOf(Prefs.obdbSelectedSensors) }
    val values = remember { mutableStateMapOf<String, Double>() }
    val errors = remember { mutableStateMapOf<String, String>() }

    var showPicker by remember { mutableStateOf(false) }
    var pickerQuery by remember { mutableStateOf("") }
    var sourceFilter by remember { mutableStateOf("Tümü") }
    var categoryFilter by remember { mutableStateOf("Tümü") }
    // v3.3.0 — Kadran/Sayaç/Mini Grafik görünüm seçici
    var viewMode by remember { mutableStateOf("Kadran") }
    // v3.3.0 — Kullanıcı ayarlı Alt/Üst Alarm eşikleri (sensor key → (low, high))
    var alarmSettings by remember { mutableStateOf<Map<String, Pair<Double?, Double?>>>(emptyMap()) }
    var alarmDialogKey by remember { mutableStateOf<String?>(null) }
    var alarmLowInput by remember { mutableStateOf("") }
    var alarmHighInput by remember { mutableStateOf("") }

    LaunchedEffect(vehicleName) {
        ObdbRepository.ensureIndex(context)
        if (vehicleName.isBlank()) {
            allItems = emptyList()
            return@LaunchedEffect
        }
        loading = true
        val vehicleSet = ObdbRepository.vehicleSet(context, vehicleName)
        val standardSet = ObdbRepository.standardSet(context)
        val vehicleItems = ObdbRepository.sensorsOf(vehicleSet, ObdbSource.VEHICLE, vehicleName)
        val standardItems = ObdbRepository.sensorsOf(standardSet, ObdbSource.STANDARD, "SAEJ1979")
        allItems = vehicleItems + standardItems
        if (selectedKeys.isEmpty()) {
            val defaults = listOf("RPM", "MAP", "LOAD_PCT", "ECT", "VSS", "TP", "VPWR", "IAT")
                .map { "STANDARD:$it" }
                .filter { key -> standardItems.any { it.key == key } }
                .toSet()
            if (defaults.isNotEmpty()) {
                selectedKeys = defaults
                Prefs.setObdbSensors(defaults)
            }
        }
        loading = false
    }

    val selectedItems = remember(selectedKeys, allItems) {
        allItems.filter { selectedKeys.contains(it.key) }
    }

    // Canlı okuma döngüsü — aynı hdr+cmd bir kez sorgulanır, tüm sinyaller bu yanıttan çözülür.
    LaunchedEffect(selectedItems, ObdRuntime.elmConnected) {
        while (isActive) {
            if (!ObdRuntime.elmConnected || selectedItems.isEmpty()) {
                if (values.isNotEmpty()) values.clear()
                delay(500)
                continue
            }
            val groups = selectedItems.groupBy { it.commandKey }
            val commands = groups.values.map { it.first().command }.distinctBy { it.key }
            val results = ObdRuntime.runObdbCommands(commands)
            for (result in results) {
                groups[result.key]?.forEach { sensor ->
                    val parsed = ObdbSignalParser.parse(result.raw, sensor.command, sensor.fmt)
                    if (parsed.value != null) {
                        values[sensor.key] = parsed.value!!
                        errors.remove(sensor.key)
                    } else {
                        values.remove(sensor.key)
                        errors[sensor.key] = result.error.ifBlank { parsed.error }
                    }
                }
            }
            delay(1000)
        }
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize()) {
            // Üst bar: bağlantı türü + durum
            Surface(
                color = CockpitColors.panel,
                shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                shadowElevation = 6.dp,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = CockpitColors.txt)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("OBDb CANLI PANEL · v3.2.2", color = CockpitColors.txt,
                            fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (ObdRuntime.elmConnected) "● ELM bağlı" else "● ELM yok",
                                color = if (ObdRuntime.elmConnected) CockpitColors.green else CockpitColors.ledRed,
                                fontSize = 9.sp, fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (ObdRuntime.ecuConnected) "● ECU ✓" else "● ECU —",
                                color = if (ObdRuntime.ecuConnected) CockpitColors.blue else CockpitColors.sub,
                                fontSize = 9.sp, fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    listOf("USB" to "USB", "BT" to "BT", "WIFI" to "Wi-Fi").forEach { (value, label) ->
                        FilterChip(
                            selected = connectMode.equals(value, true),
                            onClick = { onModeChange(value) },
                            label = { Text(label, fontSize = 9.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CockpitColors.header,
                                selectedLabelColor = CockpitColors.onHeader,
                            ),
                        )
                        Spacer(Modifier.width(3.dp))
                    }
                    IconButton(onClick = onConnectToggle) {
                        Icon(Icons.Filled.PowerSettingsNew, "Bağlan/Kes",
                            tint = if (ObdRuntime.elmConnected) CockpitColors.ledRed else CockpitColors.green)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(vehicleName.ifBlank { "Araç seçilmedi" }, color = CockpitColors.txt,
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(
                        if (ObdRuntime.elmConnected) ObdRuntime.status else "Bağlanmak için üstteki güç düğmesine basın",
                        color = CockpitColors.sub, fontSize = 9.sp, maxLines = 1,
                    )
                }
                Spacer(Modifier.width(6.dp))
                OutlinedButton(onClick = onSelectVehicle, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text("Araç Değiştir", fontSize = 10.sp)
                }
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = { showPicker = true },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header),
                ) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sensör Seç (${selectedItems.size})", fontSize = 10.sp)
                }
            }

            // v3.3.0 — Kadran/Sayaç/Mini Grafik görünüm seçici + Alarm eşiği
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Görünüm:", color = CockpitColors.sub, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                listOf("Kadran", "Sayaç", "Mini Grafik").forEach { vm ->
                    FilterChip(
                        selected = viewMode == vm,
                        onClick = { viewMode = vm },
                        label = { Text(vm, fontSize = 9.sp) },
                    )
                }
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick = {
                    val first = selectedItems.firstOrNull()
                    if (first != null) {
                        val cur = alarmSettings[first.key]
                        alarmLowInput = cur?.first?.toString() ?: ""
                        alarmHighInput = cur?.second?.toString() ?: ""
                        alarmDialogKey = first.key
                    }
                }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text("⚙️ Alarm Eşiği", fontSize = 9.sp)
                }
            }

            // v3.3.0 — Kullanıcı ayarlı Alt/Üst Alarm eşiği diyaloğu
            if (alarmDialogKey != null) {
                val alarmSensor = selectedItems.firstOrNull { it.key == alarmDialogKey }
                if (alarmSensor != null) {
                    AlertDialog(
                        onDismissRequest = { alarmDialogKey = null },
                        title = { Text("Alarm Eşiği Ayarla · ${alarmSensor.name}", fontSize = 14.sp) },
                        text = {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = alarmLowInput,
                                    onValueChange = { alarmLowInput = it },
                                    label = { Text("Alt eşik (boş = yok)", fontSize = 11.sp) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = alarmHighInput,
                                    onValueChange = { alarmHighInput = it },
                                    label = { Text("Üst eşik (boş = yok)", fontSize = 11.sp) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("Not: Eşik aşılınca kart kırmızı uyarı gösterir.", fontSize = 10.sp, color = CockpitColors.sub)
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val low = alarmLowInput.toDoubleOrNull()
                                val high = alarmHighInput.toDoubleOrNull()
                                val newMap = alarmSettings.toMutableMap()
                                newMap[alarmSensor.key] = Pair(low, high)
                                alarmSettings = newMap
                                alarmDialogKey = null
                            }) { Text("Kaydet", fontWeight = FontWeight.Bold) }
                        },
                        dismissButton = { TextButton(onClick = { alarmDialogKey = null }) { Text("Vazgeç") } }
                    )
                } else {
                    alarmDialogKey = null
                }
            }

            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = CockpitColors.header)
                        Spacer(Modifier.height(8.dp))
                        Text("Araç signal seti yükleniyor…", color = CockpitColors.sub, fontSize = 11.sp)
                    }
                }
            } else if (selectedItems.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📡", fontSize = 32.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Henüz sensör seçilmedi", color = CockpitColors.txt, fontSize = 13.sp)
                        Text("'Sensör Seç' ile araç/standart sensörlerden seçim yapın.",
                            color = CockpitColors.sub, fontSize = 10.sp)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(selectedItems, key = { it.key }) { sensor ->
                        val al = alarmSettings[sensor.key]
                        ObdbGaugeCard(sensor, values[sensor.key], errors[sensor.key], viewMode, al?.first, al?.second)
                    }
                }
            }

            Text("Veri: OBDb (CC BY-SA 4.0) · obdb@clutch.engineering · Aktif header: ${ObdRuntime.activeHeader}",
                color = CockpitColors.sub, fontSize = 9.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
        }

        if (showPicker) {
            val categories = remember(allItems) { ObdbRepository.categoriesOf(allItems) }
            val filtered = remember(pickerQuery, sourceFilter, categoryFilter, allItems) {
                allItems.filter { item ->
                    (sourceFilter == "Tümü" || item.sourceLabel == sourceFilter) &&
                        (categoryFilter == "Tümü" || item.category == categoryFilter) &&
                        (pickerQuery.isBlank() || item.name.contains(pickerQuery, true) ||
                            item.id.contains(pickerQuery, true))
                }
            }
            AlertDialog(
                onDismissRequest = { showPicker = false },
                title = { Text("Sensör Seç / Filtrele", fontSize = 15.sp) },
                text = {
                    Column(Modifier.heightIn(max = 460.dp)) {
                        OutlinedTextField(
                            value = pickerQuery,
                            onValueChange = { pickerQuery = it },
                            singleLine = true,
                            placeholder = { Text("Sensör adı veya ID ara…", fontSize = 11.sp) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("Tümü", "ARAÇ", "SAE").forEach { source ->
                                FilterChip(
                                    selected = sourceFilter == source,
                                    onClick = { sourceFilter = source },
                                    label = { Text(source, fontSize = 10.sp) },
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            item {
                                FilterChip(selected = categoryFilter == "Tümü",
                                    onClick = { categoryFilter = "Tümü" },
                                    label = { Text("Tüm kategoriler", fontSize = 10.sp) })
                            }
                            items(categories) { category ->
                                FilterChip(selected = categoryFilter == category,
                                    onClick = { categoryFilter = category },
                                    label = { Text(category, fontSize = 10.sp, maxLines = 1) })
                            }
                        }
                        Text("${filtered.size} sensör · ${selectedKeys.size} seçili",
                            color = CockpitColors.sub, fontSize = 10.sp)
                        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            items(filtered.take(400), key = { it.key }) { item ->
                                val checked = selectedKeys.contains(item.key)
                                Row(
                                    Modifier.fillMaxWidth().clickable {
                                        selectedKeys = if (checked) selectedKeys - item.key else selectedKeys + item.key
                                    }.padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(checked = checked, onCheckedChange = null)
                                    Column(Modifier.weight(1f)) {
                                        Text(item.name, fontSize = 11.sp, maxLines = 1)
                                        Text("${item.sourceLabel} · ${item.hdr} · ${item.id}",
                                            color = CockpitColors.sub, fontSize = 9.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        Prefs.setObdbSensors(selectedKeys)
                        showPicker = false
                        Toast.makeText(context, "${selectedKeys.size} sensör seçildi", Toast.LENGTH_SHORT).show()
                    }) { Text("Uygula") }
                },
                dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Vazgeç") } },
            )
        }
    }
}

@Composable
private fun ObdbGaugeCard(
    item: ObdbSensorItem,
    value: Double?,
    error: String?,
    viewMode: String = "Kadran",
    alarmLow: Double? = null,
    alarmHigh: Double? = null,
) {
    val min = item.min ?: 0.0
    val max = item.max ?: (value?.let { if (it > 0) it * 1.25 else 1.0 } ?: 1.0)
    val range = max - min
    val progress = if (value != null && range > 0) ((value - min) / range).toFloat().coerceIn(0f, 1f) else 0f
    val numberText = value?.let { ObdbSignalParser.formatNumber(it) } ?: "—"
    val unitText = ObdbSignalParser.unitLabel(item.unit)

    // v3.3.0 — Kullanıcı ayarlı Alt/Üst alarm eşikleri
    val isLowAlarm = value != null && alarmLow != null && value < alarmLow
    val isHighAlarm = value != null && alarmHigh != null && value > alarmHigh
    val alarm = if (isLowAlarm) "🔴 ALT" else if (isHighAlarm) "🔴 ÜST" else null
    val borderColor = if (isLowAlarm || isHighAlarm) CockpitColors.ledRed else CockpitColors.line

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Text(item.name, color = CockpitColors.txt, fontSize = 11.sp,
                fontWeight = FontWeight.Bold, maxLines = 2)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(numberText, color = CockpitColors.header, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.width(4.dp))
                Text(unitText, color = CockpitColors.sub, fontSize = 10.sp)
            }
            Spacer(Modifier.height(6.dp))
            when (viewMode) {
                "Sayaç" -> { /* sadece sayı */ }
                "Mini Grafik" -> {
                    Box(
                        Modifier.fillMaxWidth().height(8.dp)
                            .background(CockpitColors.line)
                    ) {
                        if (value != null) {
                            Box(
                                Modifier.fillMaxWidth(progress).height(8.dp)
                                    .background(if (isLowAlarm || isHighAlarm) CockpitColors.ledRed else CockpitColors.header)
                            )
                        }
                    }
                }
                else -> {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = if (isLowAlarm || isHighAlarm) CockpitColors.ledRed else CockpitColors.header,
                        trackColor = CockpitColors.line,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(ObdbSignalParser.formatNumber(min), color = CockpitColors.sub, fontSize = 9.sp)
                Text(
                    error?.takeIf { it.isNotBlank() } ?: "${item.sourceLabel} · ${item.hdr} · ${item.command.parameter}",
                    color = if (error.isNullOrBlank()) CockpitColors.sub else CockpitColors.acc,
                    fontSize = 9.sp, maxLines = 1,
                )
                Text(ObdbSignalParser.formatNumber(max), color = CockpitColors.sub, fontSize = 9.sp)
            }
            if (alarm != null) {
                Spacer(Modifier.height(4.dp))
                Text(alarm, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CockpitColors.ledRed)
            }
        }
    }
}
