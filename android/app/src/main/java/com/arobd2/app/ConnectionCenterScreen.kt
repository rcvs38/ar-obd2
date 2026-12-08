package com.arobd2.app

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import android.net.wifi.WifiManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.hoho.android.usbserial.driver.UsbSerialProber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

private data class AdapterItem(
    val name: String,
    val address: String,
    val detail: String,
    val isBle: Boolean,
    val rssi: Int? = null,
)

private enum class ConnTab { BT, WIFI, USB }

/**
 * ConnectionCenterScreen.kt — tam kapsamlı ELM327 bağlantı merkezi.
 * Bluetooth (SPP + BLE) tarama, Wi-Fi/WLAN IP:port tarama, USB/OTG port
 * listeleme, baud seçimi ve canlı ATZ / ATI / ATSP0 testi.
 */
@Composable
fun ConnectionCenterScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(ConnTab.BT) }
    var log by remember { mutableStateOf(listOf<String>()) }
    var busy by remember { mutableStateOf(false) }
    var connectedMsg by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var manager by remember { mutableStateOf<Elm327ConnectionManager?>(null) }

    fun addLog(s: String) {
        log = (log + s).takeLast(40)
    }

    suspend fun testManager(mgr: Elm327ConnectionManager, label: String) {
        busy = true
        connectedMsg = ""
        addLog("▶ $label başlatılıyor…")
        try {
            withContext(Dispatchers.IO) { mgr.start() }
            delay(2600)
            addLog("• Bağlantı kuruldu, AT dizisi test ediliyor…")
            val steps = withContext(Dispatchers.IO) { mgr.runAtTest() }
            steps.forEach { (cmd, answer) ->
                addLog("  $cmd → ${answer.take(110)}")
            }
            connectedMsg = "✅ $label · ELM327 yanıt verdi (${steps.size} AT adımı)"
            addLog(connectedMsg)
        } catch (e: Exception) {
            connectedMsg = "❌ $label · ${e.message}"
            addLog(connectedMsg)
        } finally {
            busy = false
        }
    }

    fun connectBluetooth(item: AdapterItem) {
        if (manager != null) {
            runCatching { manager?.stop() }
        }
        val mgr = Elm327ConnectionManager(context, ConnectMode.BLUETOOTH,
            { elm, ecu, msg -> addLog("  [$elm/$ecu] $msg") }, { })
        mgr.btAddress = item.address
        mgr.btIsBle = item.isBle
        mgr.probeOnly = true
        manager = mgr
        Prefs.saveConnType("BT")
        scope.launch { testManager(mgr, "BT ${item.name}") }
    }

    fun connectWifi(host: String, port: Int) {
        if (manager != null) runCatching { manager?.stop() }
        val mgr = Elm327ConnectionManager(context, ConnectMode.WIFI,
            { elm, ecu, msg -> addLog("  [$elm/$ecu] $msg") }, { })
        mgr.wifiHost = host
        mgr.wifiPort = port
        mgr.probeOnly = true
        manager = mgr
        Prefs.saveConnType("WIFI")
        scope.launch { testManager(mgr, "WiFi $host:$port") }
    }

    fun connectUsb(deviceId: Int, baud: Int, label: String) {
        if (manager != null) runCatching { manager?.stop() }
        val mgr = Elm327ConnectionManager(context, ConnectMode.USB,
            { elm, ecu, msg -> addLog("  [$elm/$ecu] $msg") }, { })
        mgr.usbDeviceId = deviceId
        mgr.usbBaud = baud
        mgr.probeOnly = true
        manager = mgr
        Prefs.saveConnType("USB")
        scope.launch { testManager(mgr, "USB $label") }
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { manager?.stop() } }
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = CockpitColors.header)
                }
                Text(l("🔌 Bağlantı Merkezi (Verbindung)", "🔌 Verbindungszentrale"),
                    color = CockpitColors.txt, fontSize = 15.sp, fontWeight = FontWeight.Black)
            }
            Text(l("ELM327 adaptörünüzü Bluetooth, Wi-Fi veya USB ile bulun ve tek dokunuşla bağlanın.",
                "Finden und verbinden Sie Ihren ELM327-Adapter per Bluetooth, WLAN oder USB."),
                color = CockpitColors.sub, fontSize = 11.sp)

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TabChip("📶 BT", tab == ConnTab.BT) { tab = ConnTab.BT }
                TabChip("📡 Wi-Fi", tab == ConnTab.WIFI) { tab = ConnTab.WIFI }
                TabChip("🔌 USB", tab == ConnTab.USB) { tab = ConnTab.USB }
            }
            Spacer(Modifier.height(8.dp))

            Box(Modifier.weight(1f)) {
                when (tab) {
                    ConnTab.BT -> BluetoothPanel(busy, ::addLog, ::connectBluetooth)
                    ConnTab.WIFI -> WifiPanel(busy, ::addLog, ::connectWifi)
                    ConnTab.USB -> UsbPanel(busy, ::addLog, ::connectUsb)
                }
            }

            if (connectedMsg.isNotEmpty()) {
                Card(colors = CardDefaults.cardColors(
                    containerColor = if (connectedMsg.startsWith("✅")) CockpitColors.green else CockpitColors.acc),
                    modifier = Modifier.fillMaxWidth()) {
                    Text(connectedMsg, color = Color.White, fontSize = 11.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                }
            }
            if (log.isNotEmpty()) {
                Text(l("Bağlantı günlüğü", "Verbindungsprotokoll"),
                    color = CockpitColors.txt, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF102027)),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 150.dp)) {
                    Column(Modifier.padding(8.dp).verticalScroll(rememberScrollState())) {
                        log.forEach { line ->
                            Text(line, color = Color(0xFF80DEEA), fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) CockpitColors.header else Color.White,
            contentColor = if (selected) Color.White else CockpitColors.header),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
    ) { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Black) }
}

@Composable
private fun BluetoothPanel(
    busy: Boolean,
    addLog: (String) -> Unit,
    onConnect: (AdapterItem) -> Unit,
) {
    val context = LocalContext.current
    val adapter = remember {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
            ?: BluetoothAdapter.getDefaultAdapter()
    }
    var devices by remember { mutableStateOf(listOf<AdapterItem>()) }
    var scanning by remember { mutableStateOf(false) }
    var bleScanning by remember { mutableStateOf(false) }

    fun hasPermissions(): Boolean {
        if (Build.VERSION.SDK_INT < 31) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun requestPermissions() {
        if (Build.VERSION.SDK_INT >= 31) {
            (context as? Activity)?.requestPermissions(
                arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT), 9001)
        } else {
            (context as? Activity)?.requestPermissions(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 9001)
        }
    }

    fun merge(items: List<AdapterItem>) {
        val map = LinkedHashMap<String, AdapterItem>()
        devices.forEach { map[it.address] = it }
        items.forEach { d ->
            val old = map[d.address]
            map[d.address] = if (old != null) old.copy(rssi = d.rssi ?: old.rssi) else d
        }
        devices = map.values.sortedWith(compareByDescending<AdapterItem> { it.isBle }
            .thenByDescending { it.rssi ?: -999 })
    }

    fun bondedList(): List<AdapterItem> {
        if (adapter == null || !hasPermissions()) return emptyList()
        return runCatching {
            adapter.bondedDevices.map { d ->
                AdapterItem(d.name ?: "Bilinmeyen cihaz", d.address,
                    "Eşleşmiş (${if (d.type == BluetoothDevice.DEVICE_TYPE_LE ||
                        d.type == BluetoothDevice.DEVICE_TYPE_DUAL) "BLE/Dual" else "Klasik SPP"})",
                    d.type == BluetoothDevice.DEVICE_TYPE_LE)
            }
        }.getOrDefault(emptyList())
    }

    val receiver = remember {
        object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action == BluetoothDevice.ACTION_FOUND) {
                    @Suppress("DEPRECATION")
                    val d = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
                    val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE).toInt()
                    if (d != null) {
                        merge(listOf(AdapterItem(d.name ?: "ELM327 / OBD", d.address,
                            "Yakındaki cihaz · RSSI $rssi dBm", false, rssi)))
                        addLog("BT bulundu: ${d.name ?: "?"} ${d.address} ($rssi dBm)")
                    }
                }
                if (intent?.action == BluetoothAdapter.ACTION_DISCOVERY_FINISHED) {
                    scanning = false
                    addLog("Klasik Bluetooth taraması bitti.")
                }
            }
        }
    }

    val bleCallback = remember {
        object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult?) {
                val d = result?.device ?: return
                val name = result.scanRecord?.deviceName ?: d.name ?: "BLE cihaz"
                if (name.contains("ELM", true) || name.contains("OBD", true) ||
                    name.contains("Vgate", true) || name.contains("Viecar", true) ||
                    name.contains("iCar", true) || name.contains("KONNWEI", true) ||
                    result.scanRecord?.serviceUuids?.any {
                        it.uuid.toString().uppercase().contains("FFE0")
                    } == true) {
                    merge(listOf(AdapterItem(name, d.address,
                        "BLE · RSSI ${result.rssi} dBm", true, result.rssi)))
                    addLog("BLE bulundu: $name ${d.address}")
                }
            }
        }
    }

    DisposableEffect(Unit) {
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (adapter == null) {
            Text(l("Bu cihazda Bluetooth yok.", "Kein Bluetooth auf diesem Gerät."),
                color = CockpitColors.acc, fontSize = 12.sp)
            return@Column
        }
        if (!hasPermissions()) {
            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.amber)) {
                Column(Modifier.padding(10.dp)) {
                    Text(l("Bluetooth izinleri gerekli (Android 12+).",
                        "Bluetooth-Berechtigungen erforderlich (Android 12+)."),
                        color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Button(onClick = { requestPermissions() }) {
                        Text(l("İzin Ver", "Erlauben"), fontSize = 11.sp)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = {
                    if (adapter == null) return@Button
                    if (!hasPermissions()) { requestPermissions(); return@Button }
                    merge(bondedList())
                    scanning = true
                    addLog("Klasik Bluetooth taraması başladı…")
                    runCatching { adapter.startDiscovery() }
                },
                enabled = !scanning,
                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)
            ) { Text(if (scanning) l("Taranıyor…", "Suche…") else l("📶 Klasik Tara", "📶 Klassisch suchen"),
                fontSize = 11.sp, fontWeight = FontWeight.Bold) }

            Button(
                onClick = {
                    if (!hasPermissions()) { requestPermissions(); return@Button }
                    val scanner = adapter.bluetoothLeScanner
                    if (scanner == null) {
                        addLog("BLE tarayıcı yok / BLE-Scanner fehlt")
                        return@Button
                    }
                    bleScanning = true
                    addLog("BLE taraması başladı…")
                    runCatching {
                        val settings = ScanSettings.Builder()
                            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
                        scanner.startScan(null, settings, bleCallback)
                    }
                    Thread {
                        Thread.sleep(9000)
                        runCatching { scanner.stopScan(bleCallback) }
                        bleScanning = false
                    }.start()
                },
                enabled = !bleScanning,
                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.amber)
            ) { Text(if (bleScanning) l("BLE taranıyor…", "BLE-Suche…") else l("📡 BLE Tara", "📡 BLE suchen"),
                fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        }

        val shown = (bondedList() + devices).distinctBy { it.address }
        if (shown.isEmpty()) {
            Text(l("Henüz cihaz yok. Tarama başlatın veya telefon ayarlarından eşleştirin.",
                "Noch keine Geräte. Suche starten oder im Telefon koppeln."),
                color = CockpitColors.sub, fontSize = 11.sp)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(shown) { item ->
                    Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line),
                        modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (item.isBle) "📡" else "📶", fontSize = 18.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.name, color = CockpitColors.txt, fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold)
                                Text("${item.address} · ${item.detail}", color = CockpitColors.sub,
                                    fontSize = 10.sp)
                            }
                            Button(onClick = { onConnect(item) }, enabled = !busy,
                                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.green),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                                Text(l("Bağlan", "Verbinden"), fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WifiPanel(
    busy: Boolean,
    addLog: (String) -> Unit,
    onConnect: (String, Int) -> Unit,
) {
    val context = LocalContext.current
    var host by remember { mutableStateOf("192.168.0.10") }
    var port by remember { mutableStateOf("35000") }
    var results by remember { mutableStateOf(listOf<Pair<String, Boolean>>()) }
    var scanning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val ssid = remember {
        runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            wm.connectionInfo.ssid?.trim('"') ?: ""
        }.getOrDefault("")
    }

    fun scan() {
        scanning = true
        results = emptyList()
        scope.launch {
            val hosts = linkedSetOf(
                host, "192.168.0.10", "192.168.1.10", "192.168.4.1",
                "10.0.0.10", "192.168.0.1", "192.168.1.1",
            )
            val p = port.toIntOrNull() ?: 35000
            val found = mutableListOf<Pair<String, Boolean>>()
            withContext(Dispatchers.IO) {
                hosts.forEach { h ->
                    val ok = probe(h, p)
                    found.add(h to ok)
                    if (ok) addLog("Wi-Fi ELM bulundu: $h:$p")
                }
            }
            results = found.toList()
            if (found.none { it.second }) addLog("Wi-Fi adaptör bulunamadı (port $p).")
            scanning = false
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("📡 " + l("WLAN / Wi-Fi ELM327", "WLAN / Wi-Fi ELM327"),
            color = CockpitColors.txt, fontSize = 12.sp, fontWeight = FontWeight.Black)
        if (ssid.isNotBlank()) Text("Wi-Fi: $ssid", color = CockpitColors.sub, fontSize = 10.sp)
        Text(l("Varsayılan: 192.168.0.10:35000 · özel IP/port girebilirsiniz.",
            "Standard: 192.168.0.10:35000 · eigene IP/Port möglich."),
            color = CockpitColors.sub, fontSize = 10.sp)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = host, onValueChange = { host = it },
                label = { Text("IP / Host") }, singleLine = true,
                modifier = Modifier.weight(1.4f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CockpitColors.header, unfocusedBorderColor = CockpitColors.line))
            OutlinedTextField(value = port, onValueChange = { port = it.filter { c -> c.isDigit() } },
                label = { Text("Port") }, singleLine = true,
                modifier = Modifier.weight(0.7f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CockpitColors.header, unfocusedBorderColor = CockpitColors.line))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { scan() }, enabled = !scanning,
                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.header)) {
                Text(if (scanning) l("Taranıyor…", "Suche…") else l("🔍 Ağda Ara", "🔍 Netz durchsuchen"),
                    fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Button(onClick = { onConnect(host, port.toIntOrNull() ?: 35000) }, enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.green)) {
                Text(l("🔌 Bağlan", "🔌 Verbinden"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            items(results) { (h, ok) ->
                Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp, if (ok) CockpitColors.green else CockpitColors.line),
                    modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (ok) "✅" else "⚪", fontSize = 16.sp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("$h:${port.ifBlank { "35000" }}", color = CockpitColors.txt,
                                fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(if (ok) l("ELM327 TCP portu açık", "ELM327 TCP-Port offen")
                            else l("yanıt yok / Port kapalı", "keine Antwort / Port zu"),
                                color = CockpitColors.sub, fontSize = 10.sp)
                        }
                        if (ok) Button(onClick = { onConnect(h, port.toIntOrNull() ?: 35000) },
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.green),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                            Text(l("Bağlan", "Verbinden"), fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

private suspend fun probe(host: String, port: Int): Boolean = withContext(Dispatchers.IO) {
    try {
        Socket().use { s ->
            s.connect(InetSocketAddress(host, port), 450)
            true
        }
    } catch (_: Exception) {
        false
    }
}

@Composable
private fun UsbPanel(
    busy: Boolean,
    addLog: (String) -> Unit,
    onConnect: (Int, Int, String) -> Unit,
) {
    val context = LocalContext.current
    var baud by remember { mutableStateOf(0) }
    var devices by remember { mutableStateOf(listOf<Pair<String, Int>>()) }

    fun refresh() {
        val manager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val drivers = runCatching {
            UsbSerialProber.getDefaultProber().findAllDrivers(manager)
        }.getOrDefault(emptyList())
        devices = drivers.map { d ->
            val name = "${d.device.manufacturerName ?: "USB"} ${d.device.productName ?: "ELM327"}"
            val detail = "VID:%04X PID:%04X".format(d.device.vendorId, d.device.productId)
            "$name · $detail" to d.device.deviceId
        }
        addLog("USB tarandı: ${devices.size} cihaz")
    }

    LaunchedEffect(Unit) { refresh() }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("🔌 " + l("USB / OTG Seri ELM327", "USB / OTG Seriell ELM327"),
            color = CockpitColors.txt, fontSize = 12.sp, fontWeight = FontWeight.Black)
        Text(l("FTDI, CP210x, CH340, PL2303 desteklenir. Baud hızını seçin.",
            "FTDI, CP210x, CH340, PL2303 unterstützt. Baudrate wählen."),
            color = CockpitColors.sub, fontSize = 10.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Baud:", color = CockpitColors.txt, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            listOf(0, 38400, 115200).forEach { b ->
                FilterChip(selected = baud == b, onClick = { baud = b },
                    label = { Text(if (b == 0) l("Otomatik", "Auto") else "$b", fontSize = 10.sp) })
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = { refresh() }, colors = ButtonDefaults.buttonColors(
                containerColor = CockpitColors.header), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                Text(l("Yenile", "Aktualisieren"), fontSize = 10.sp)
            }
        }
        if (devices.isEmpty()) {
            Text(l("USB ELM327 bulunamadı. OTG kablosunu ve adaptörü kontrol edin.",
                "Kein USB-ELM327 gefunden. OTG-Kabel/Adapter prüfen."),
                color = CockpitColors.acc, fontSize = 11.sp)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(devices) { (label, id) ->
                    Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line),
                        modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("🔌", fontSize = 18.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(label, color = CockpitColors.txt, fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold)
                                Text(l("Hazır · tek dokunuşla bağlan", "Bereit · mit einem Tipp verbinden"),
                                    color = CockpitColors.sub, fontSize = 10.sp)
                            }
                            Button(onClick = { onConnect(id, baud, label) }, enabled = !busy,
                                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.green),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                                Text(l("Bağlan", "Verbinden"), fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}
