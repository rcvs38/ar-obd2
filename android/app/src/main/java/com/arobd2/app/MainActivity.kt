package com.arobd2.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

/**
 * MainActivity.kt — AR-OBD2 Car Scanner Pro düzeninde ana ekran.
 * Üst Turkuaz bar: AR-OBD2 + "ECU ID: 7E8" + (⛽ Yakıt / ⚙️ Ayarlar) + 🇹🇷/🇩🇪.
 * Orta: 15'li ikonlu menü ızgarası. Alt: araç/protokol bilgi kartı.
 * En alt sabit çubuk: ELM / ECU bağlantı durumu + BAĞLAN / KES butonu.
 */
class MainActivity : ComponentActivity() {

    private val bluetoothPermLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppDatabase.load(this)
        requestPermissions()
        setContent { AROBD2App() }
    }

    private fun requestPermissions() {
        if (Build.VERSION.SDK_INT >= 31) {
            val perms = arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
            )
            val missing = perms.filter {
                ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }.toTypedArray()
            if (missing.isNotEmpty()) bluetoothPermLauncher.launch(missing)
        }
    }
}

sealed class Screen {
    object Menu : Screen()
    data object Cockpit : Screen()
    data object Fuse : Screen()
    data object Dashboard : Screen()
    data object Sensors : Screen()
    data object LiveData : Screen()
    data object Dtc : Screen()
    data object Freeze : Screen()
    data object Battery : Screen()
    data object Dpf : Screen()
    data object Im : Screen()
    data object O2 : Screen()
    data object Mode06 : Screen()
    data object Accel : Screen()
    data object FuelTrip : Screen()
    data object Logger : Screen()
    data object Vehicle : Screen()
    data object Settings : Screen()
    data object Terminal : Screen()
}

/** Car Scanner düzeninde 15'li ana menü tanımı (icon emoji, anahtar, TR, DE, hedef ekran). */
data class MenuItem(val icon: String, val key: String, val tr: String, val de: String, val screen: Screen)

@Composable
fun AROBD2App() {
    var screen by remember { mutableStateOf<Screen>(Screen.Menu) }
    var elmConnected by remember { mutableStateOf(false) }
    var ecuConnected by remember { mutableStateOf(false) }
    var connectMode by remember { mutableStateOf("DEMO") }
    val context = LocalContext.current
    
    // Geri tuşu çıkış kontrolü
    var backPressState by remember { mutableStateOf(0L) }
    val showExitToast = remember { mutableStateOf(false) }
    
    // Geri tuşu işleyicisi
    BackHandler(enabled = true) {
        when (screen) {
            Screen.Menu -> {
                val currentTime = System.currentTimeMillis()
                if (currentTime - backPressState > 2000) {
                    Toast.makeText(
                        context,
                        L8("Çıkmak için tekrar basın", "Zum Beenden erneut drücken").get(),
                        Toast.LENGTH_SHORT
                    ).show()
                    backPressState = currentTime
                } else {
                    (context as? ComponentActivity)?.finish()
                }
            }
            else -> {
                // Ana menü dışındaki tüm ekranlarda geri tuşu önceki ekrana döner
                screen = Screen.Menu
            }
        }
    }

    when (screen) {
        Screen.Menu -> MenuScreen(
            elmConnected = elmConnected,
            ecuConnected = ecuConnected,
            onConnectToggle = {
                if (elmConnected) {
                    elmConnected = false; ecuConnected = false
                } else {
                    elmConnected = true; ecuConnected = true
                    Toast.makeText(context,
                        L8("Bağlandı (" + connectMode + ")", "Verbunden (" + connectMode + ")").get(),
                        Toast.LENGTH_SHORT).show()
                }
            },
            onModeChange = { m -> connectMode = m },
            connectMode = connectMode,
            onNavigate = { s -> screen = s }
        )
        Screen.Cockpit -> LiveDrivingCockpitScreen(onBack = { screen = Screen.Menu })
        Screen.Fuse -> FuseDiagnosticsScreen(onBack = { screen = Screen.Menu })
        Screen.Dashboard -> DashboardScreen(onBack = { screen = Screen.Menu })
        Screen.Sensors -> SensorsScreen(onBack = { screen = Screen.Menu })
        Screen.LiveData -> LiveDataGraphScreen(onBack = { screen = Screen.Menu })
        Screen.Dtc -> DtcScreen(onBack = { screen = Screen.Menu }, clear = false)
        Screen.Freeze -> FreezeFrameScreen(onBack = { screen = Screen.Menu })
        Screen.Battery -> BatteryTestScreen(onBack = { screen = Screen.Menu })
        Screen.Dpf -> DpfServiceScreen(onBack = { screen = Screen.Menu })
        Screen.Im -> ImReadinessScreen(onBack = { screen = Screen.Menu })
        Screen.O2 -> O2TestScreen(onBack = { screen = Screen.Menu })
        Screen.Mode06 -> MonitorsScreen(onBack = { screen = Screen.Menu })
        Screen.Accel -> AccelerationScreen(onBack = { screen = Screen.Menu })
        Screen.FuelTrip -> FuelTripScreen(onBack = { screen = Screen.Menu })
        Screen.Logger -> DataLoggerScreen(onBack = { screen = Screen.Menu })
        Screen.Vehicle -> VehicleInfoScreen(onBack = { screen = Screen.Menu })
        Screen.Settings -> SettingsScreen(onBack = { screen = Screen.Menu })
        Screen.Terminal -> TerminalScreen(onBack = { screen = Screen.Menu })
    }
}

@Composable
fun MenuScreen(
    elmConnected: Boolean,
    ecuConnected: Boolean,
    onConnectToggle: () -> Unit,
    onModeChange: (String) -> Unit,
    connectMode: String,
    onNavigate: (Screen) -> Unit,
) {
    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize()) {
            // ===== Üst Turkuaz bar (Car Scanner) =====
            TurquoiseHeader(elmConnected, ecuConnected) { s -> onNavigate(s) }

            // ===== Orta: 15'li menü + bilgi kartı =====
            Column(
                Modifier.weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // En üstte tam genişlik Canlı Kokpit butonu
                BigMenuButton(
                    text = T.liveCockpit.get(),
                    color = CockpitColors.header,
                    onClick = { onNavigate(Screen.Cockpit) }
                )
                // 15'li ikonlu ızgara
                val items = buildList {
                    add(MenuItem("📊", "dash", T.customizeDash.tr, T.customizeDash.de, Screen.Dashboard))
                    add(MenuItem("📈", "live", L8("Canlı Veri & Grafik", "Live-Daten & Diagramm").tr,
                        L8("Canlı Veri & Grafik", "Live-Daten & Diagramm").de, Screen.LiveData))
                    add(MenuItem("🌡️", "sensors", T.allSensors.tr, T.allSensors.de, Screen.Sensors))
                    add(MenuItem("🔴", "dtc", L8("Arıza Kodları Oku & Sil", "Fehlercodes Lesen & Löschen").tr,
                        L8("Arıza Kodları Oku & Sil", "Fehlercodes Lesen & Löschen").de, Screen.Dtc))
                    add(MenuItem("🧊", "freeze", T.freezeFrame.tr, T.freezeFrame.de, Screen.Freeze))
                    add(MenuItem("🔋", "batt", T.batteryTest.tr, T.batteryTest.de, Screen.Battery))
                    add(MenuItem("⚡", "fuse", T.fuseMenu.tr, T.fuseMenu.de, Screen.Fuse))
                    add(MenuItem("🧹", "dpf", T.dpfService.tr, T.dpfService.de, Screen.Dpf))
                    add(MenuItem("🖥️", "im", T.imReadiness.tr, T.imReadiness.de, Screen.Im))
                    add(MenuItem("🔬", "mode06", L8("Sürekli Olmayan İzleyiciler", "Nicht-kontinuierliche Monitore").tr,
                        L8("Sürekli Olmayan İzleyiciler", "Nicht-kontinuierliche Monitore").de, Screen.Mode06))
                    add(MenuItem("💨", "o2", T.o2Test.tr, T.o2Test.de, Screen.O2))
                    add(MenuItem("🏎️", "accel", T.accelTest.tr, T.accelTest.de, Screen.Accel))
                    add(MenuItem("⛽", "fuel", L8("Yakıt & Yolculuk", "Kraftstoff & Fahrt").tr,
                        L8("Yakıt & Yolculuk", "Kraftstoff & Fahrt").de, Screen.FuelTrip))
                    add(MenuItem("💾", "log", T.dataLog.tr, T.dataLog.de, Screen.Logger))
                    add(MenuItem("⚙️", "term", L8("Terminal / Ayarlar", "Terminal / Einstellungen").tr,
                        L8("Terminal / Ayarlar", "Terminal / Einstellungen").de, Screen.Terminal))
                }
                MenuGrid(items) { item -> onNavigate(item.screen) }
                // Araç & protokol bilgi kartı
                VehicleInfoCard()
                Spacer(Modifier.height(70.dp))
            }

            // ===== En alt sabit bağlantı çubuğu =====
            BottomBar(
                elmConnected = elmConnected,
                ecuConnected = ecuConnected,
                onConnectToggle = onConnectToggle,
                onModeChange = onModeChange,
                connectMode = connectMode,
            )
        }
    }
}

@Composable
private fun TurquoiseHeader(elmConnected: Boolean, ecuConnected: Boolean, onNavigate: (Screen) -> Unit) {
    Surface(color = CockpitColors.header, tonalElevation = 0.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("🚗 AR-OBD2", color = Color.White,
                    fontSize = 19.sp, fontWeight = FontWeight.Black)
                Text("ECU ID: 7E8" + if (ecuConnected) "  ●" else "",
                    color = Color(0xFFE0F7FA), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            // Yakıt ikonu -> Kokpit (yakıt kartı)
            IconButton(onClick = { onNavigate(Screen.Cockpit) }) {
                Icon(Icons.Filled.LocalGasStation, null, tint = Color.White)
            }
            // Ayarlar ikonu
            IconButton(onClick = { onNavigate(Screen.Settings) }) {
                Icon(Icons.Filled.Settings, null, tint = Color.White)
            }
            Spacer(Modifier.width(4.dp))
            Button(
                onClick = { Lang.current = "tr" },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (Lang.isDE) Color(0xFF006064) else Color.White,
                    contentColor = if (Lang.isDE) Color.White else CockpitColors.sub)
            ) { Text("🇹🇷 TR", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = { Lang.current = "de" },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (Lang.isDE) Color.White else Color(0xFF006064),
                    contentColor = if (Lang.isDE) CockpitColors.sub else Color.White)
            ) { Text("🇩🇪 DE", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun BigMenuButton(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(62.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color)
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun MenuGrid(items: List<MenuItem>, onItem: (MenuItem) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { item ->
                    GridMenuButton(item) { onItem(item) }
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.GridMenuButton(item: MenuItem, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.weight(1f).height(74.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(item.icon, fontSize = 20.sp)
            Text(if (Lang.isDE) item.de else item.tr, color = CockpitColors.sub,
                fontSize = 11.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun VehicleInfoCard() {
    val v = AppDatabase.vehicle
    Card(colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("OBD2 protocol: ${v.getString("protocol")}",
                color = CockpitColors.sub, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("VIN: MAZDA CX-5 KE · " + v.getString("hsn_tsn"),
                color = CockpitColors.sub, fontSize = 12.sp)
            Text("Calibration Id: SH-VPTS-2.2D-175AWD",
                color = CockpitColors.sub, fontSize = 12.sp)
        }
    }
}

@Composable
private fun BottomBar(
    elmConnected: Boolean,
    ecuConnected: Boolean,
    onConnectToggle: () -> Unit,
    onModeChange: (String) -> Unit,
    connectMode: String,
) {
    Surface(color = Color.White, tonalElevation = 0.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(T.elm.get() + " ",
                    if (elmConnected) T.connected.get() else T.notConnected.get(),
                    if (elmConnected) CockpitColors.green else CockpitColors.acc)
                Spacer(Modifier.width(8.dp))
                StatusPill(T.ecu.get() + " ",
                    if (ecuConnected) T.connected.get() else T.notConnected.get(),
                    if (ecuConnected) CockpitColors.green else CockpitColors.acc)
                Spacer(Modifier.weight(1f))
                // Bağlantı modu seçici (USB / BT / WIFI / DEMO)
                val modes = listOf("DEMO", "USB", "BT", "WIFI")
                var modeIdx by remember { mutableStateOf(modes.indexOf(connectMode).coerceAtLeast(0)) }
                TextButton(onClick = {
                    modeIdx = (modeIdx + 1) % modes.size
                    onModeChange(modes[modeIdx])
                }) {
                    Text(modes[modeIdx], color = CockpitColors.blue, fontWeight = FontWeight.Bold,
                        fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onConnectToggle,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (elmConnected) CockpitColors.acc else CockpitColors.green)
            ) {
                Text(if (elmConnected) T.disconnect.get() else T.connect.get(),
                    fontWeight = FontWeight.Black, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, value: String, color: Color) {
    Row(
        Modifier.background(CockpitColors.panel2, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).background(color, RoundedCornerShape(50)))
        Spacer(Modifier.width(5.dp))
        Text("$label $value", color = CockpitColors.sub, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
