package com.arobd2.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
 * MainActivity.kt — AR-OBD2 ana ekranı.
 * Üst bar: 🇹🇷 TR / 🇩🇪 DE dil anahtarı.
 * Ana menü: 13 buton (Canlı Kokpit başta, Sigorta ikincil).
 * Alt sabit çubuk: ELM / ECU durumu + BAĞLAN / KES butonu.
 */
class MainActivity : ComponentActivity() {

    private val bluetoothPermLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppDatabase.load(this)
        requestPermissions()
        setContent {
            AROBD2App()
        }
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
    data object Dtc : Screen()
    data object Freeze : Screen()
    data object Battery : Screen()
    data object Dpf : Screen()
    data object Im : Screen()
    data object O2 : Screen()
    data object Accel : Screen()
    data object Logger : Screen()
    data object Vehicle : Screen()
    data object Settings : Screen()
}

@Composable
fun AROBD2App() {
    var screen by remember { mutableStateOf<Screen>(Screen.Menu) }
    var elmConnected by remember { mutableStateOf(false) }
    var ecuConnected by remember { mutableStateOf(false) }
    var connectMode by remember { mutableStateOf("DEMO") }
    val context = LocalContext.current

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
        Screen.Dtc -> DtcScreen(onBack = { screen = Screen.Menu }, clear = false)
        Screen.Freeze -> FreezeFrameScreen(onBack = { screen = Screen.Menu })
        Screen.Battery -> BatteryTestScreen(onBack = { screen = Screen.Menu })
        Screen.Dpf -> DpfServiceScreen(onBack = { screen = Screen.Menu })
        Screen.Im -> ImReadinessScreen(onBack = { screen = Screen.Menu })
        Screen.O2 -> O2TestScreen(onBack = { screen = Screen.Menu })
        Screen.Accel -> AccelerationScreen(onBack = { screen = Screen.Menu })
        Screen.Logger -> DataLoggerScreen(onBack = { screen = Screen.Menu })
        Screen.Vehicle -> VehicleInfoScreen(onBack = { screen = Screen.Menu })
        Screen.Settings -> SettingsScreen(onBack = { screen = Screen.Menu })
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
            // ===== Üst bar: dil anahtarı =====
            TopBar()
            // ===== Ana menü içeriği =====
            Column(
                Modifier.weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Büyük Canlı Kokpit butonu
                BigMenuButton(
                    text = T.liveCockpit.get(),
                    color = CockpitColors.acc,
                    onClick = { onNavigate(Screen.Cockpit) }
                )
                // Sigorta modülü
                BigMenuButton(
                    text = T.fuseMenu.get(),
                    color = Color(0xFFDD7A00),
                    onClick = { onNavigate(Screen.Fuse) }
                )
                // Ana menü ızgara
                GridMenuButton(T.customizeDash.get()) { onNavigate(Screen.Dashboard) }
                GridMenuButton(T.allSensors.get()) { onNavigate(Screen.Sensors) }
                GridMenuButton(T.dtcMenu.get()) { onNavigate(Screen.Dtc) }
                GridMenuButton(T.freezeFrame.get()) { onNavigate(Screen.Freeze) }
                GridMenuButton(T.batteryTest.get()) { onNavigate(Screen.Battery) }
                GridMenuButton(T.dpfService.get()) { onNavigate(Screen.Dpf) }
                GridMenuButton(T.imReadiness.get()) { onNavigate(Screen.Im) }
                GridMenuButton(T.o2Test.get()) { onNavigate(Screen.O2) }
                GridMenuButton(T.accelTest.get()) { onNavigate(Screen.Accel) }
                GridMenuButton(T.dataLog.get()) { onNavigate(Screen.Logger) }
                GridMenuButton(T.vehicleInfo.get()) { onNavigate(Screen.Vehicle) }
                GridMenuButton(T.settings.get()) { onNavigate(Screen.Settings) }
                Spacer(Modifier.height(70.dp)) // alt çubuk boşluğu
            }

            // ===== Alt sabit durum çubuğu =====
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
private fun TopBar() {
    Surface(color = CockpitColors.panel, tonalElevation = 0.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("🚗 " + T.appName.get(), color = Color.White,
                    fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text(L8("Mazda CX-5 · 2.2 SKYACTIV-D 175 AWD · 7118/AFE",
                    "Mazda CX-5 · 2.2 SKYACTIV-D 175 AWD · 7118/AFE").get(),
                    color = CockpitColors.sub, fontSize = 11.sp)
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { Lang.current = "tr" },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (Lang.isDE) CockpitColors.panel2 else CockpitColors.acc)
            ) { Text("🇹🇷 TR", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = { Lang.current = "de" },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (Lang.isDE) CockpitColors.acc else CockpitColors.panel2)
            ) { Text("🇩🇪 DE", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun BigMenuButton(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(64.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color)
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun GridMenuButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.panel),
        border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line)
    ) {
        Text(text, color = CockpitColors.txt, fontSize = 14.sp,
            fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Start,
            modifier = Modifier.fillMaxWidth())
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
    Surface(color = CockpitColors.panel, tonalElevation = 0.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(T.elm.get(), if (elmConnected) T.connected.get() else T.notConnected.get(),
                if (elmConnected) CockpitColors.green else CockpitColors.acc)
            Spacer(Modifier.width(8.dp))
            StatusPill(T.ecu.get(), if (ecuConnected) T.connected.get() else T.notConnected.get(),
                if (ecuConnected) CockpitColors.green else CockpitColors.acc)
            Spacer(Modifier.weight(1f))
            // Bağlantı modu seçimi
            val modes = listOf("DEMO", "USB", "BT", "WIFI")
            var modeIdx by remember { mutableStateOf(modes.indexOf(connectMode).coerceAtLeast(0)) }
            TextButton(onClick = {
                modeIdx = (modeIdx + 1) % modes.size
                onModeChange(modes[modeIdx])
            }) {
                Text(modes[modeIdx], color = CockpitColors.blue, fontWeight = FontWeight.Bold,
                    fontSize = 12.sp)
            }
            Button(
                onClick = onConnectToggle,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.acc)
            ) {
                Text(if (elmConnected) T.disconnect.get() else T.connect.get(),
                    fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, value: String, color: Color) {
    Row(
        Modifier.background(CockpitColors.panel2, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).background(color, RoundedCornerShape(50)))
        Spacer(Modifier.width(5.dp))
        Text("$label $value", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
