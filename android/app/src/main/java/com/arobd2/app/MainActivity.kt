package com.arobd2.app

import androidx.compose.foundation.layout.navigationBarsPadding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

/**
 * MainActivity.kt — AR-OBD2 v2.0.0 ana kabuk.
 *
 * • Her ekranın en üstünde sabit "🚘 SEÇİLİ ARAÇ … [Araba Seç ▼]" şeridi
 * • Aynı şeritte 🇹🇷/🇩🇪 reaktif dil değiştirici (tüm ekran anında çevrilir)
 * • 3D logo üst başlıkta, 22 markalı araç veritabanı, şifreli yönetici paneli
 */
class MainActivity : ComponentActivity() {

    private val bluetoothPermLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.load(this)
        ThemeState.syncFromPrefs()
        AppDatabase.load(this)
        Vehicles.load(this)
        Lang.syncFromPrefs()
        requestPermissions()
        setContent { AROBD2App() }
    }

    private fun requestPermissions() {
        // v2.7.0 Ultimate Cockpit - Bluetooth + Ses Kayıt İzinleri
        val perms = mutableListOf<String>()
        
        if (Build.VERSION.SDK_INT >= 31) {
            perms.add(Manifest.permission.BLUETOOTH_SCAN)
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        
        // Sesli asistan için mikrofon izni
        perms.add(Manifest.permission.RECORD_AUDIO)
        
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()
        
        if (missing.isNotEmpty()) bluetoothPermLauncher.launch(missing)
    }
}

sealed class Screen {
    data object Menu : Screen()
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
    data object Admin : Screen()
    data object VehicleSelect : Screen()
    data object PurchaseCheck : Screen()
    data object NightHud : Screen()
    data object ServiceBook : Screen()
    data object AdapterTest : Screen()
    data object ConnectionCenter : Screen()
    data object Report : Screen()
    // v2.6.0 Pro Edition yeni ekranlar
    data object TuvInspection : Screen()
    data object MileageCheck : Screen()
    data object InjectorTurboMonitor : Screen()
    data object ServiceMaintenanceMenu : Screen()
    data object Tpms : Screen()
    data object EpbMaintenance : Screen()
    data object OilReset : Screen()
    data object DpfService : Screen()
    data object BatteryRegistration : Screen()
    data object SasCalibration : Screen()
    // v2.7.0 Ultimate Cockpit Edition
    data object DrivingSummary : Screen()
    // v2.8.0 Real Hardware
    data object FullCheckIn : Screen()
}

/** Ana menü tanımı (emoji, anahtar, TR, DE, hedef ekran). */
data class MenuItem(val icon: String, val key: String, val tr: String, val de: String, val screen: Screen)

@Composable
fun AROBD2App() {
    var screen by remember { mutableStateOf<Screen>(Screen.Menu) }
    val elmConnected = ObdRuntime.elmConnected
    val ecuConnected = ObdRuntime.ecuConnected
    var connectMode by remember {
        mutableStateOf(if (Prefs.connType.uppercase() == "DEMO") "USB" else Prefs.connType)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun connectModeOf(value: String): ConnectMode = when (value.uppercase()) {
        "BT", "BLUETOOTH" -> ConnectMode.BLUETOOTH
        "WIFI", "WLAN" -> ConnectMode.WIFI
        else -> ConnectMode.USB
    }

    fun connectNow() {
        val mode = connectModeOf(connectMode)
        scope.launch {
            val ok = ObdRuntime.connect(
                context, mode,
                btAddress = Prefs.btAddress,
                btIsBle = Prefs.btIsBle,
                wifiHost = Prefs.wifiHost,
                wifiPort = Prefs.wifiPort,
                usbDeviceId = Prefs.usbDeviceId,
                usbBaud = Prefs.usbBaud,
            )
            Toast.makeText(context, ObdRuntime.status, Toast.LENGTH_LONG).show()
            if (ok) {
                ObdRuntime.readVinNow()
            }
        }
    }

    // v2.7.1 — Global tema (tüm ekranlar aynı state'i okur)
    val theme = ThemeState.current
    val palette = ThemeState.palette

    // v2.7.1 — Sesli asistan (üst bar mikrofonu)
    var showVoiceAssistant by remember { mutableStateOf(false) }
    var voiceListening by remember { mutableStateOf(false) }
    var lastCommand by remember { mutableStateOf("") }
    var lastResponse by remember { mutableStateOf("") }
    val voiceManager = remember {
        VoiceAssistantManager(context, if (Lang.isDE) "de" else "tr")
    }
    DisposableEffect(voiceManager) {
        voiceManager.onListeningStateChanged = { voiceListening = it }
        voiceManager.onCommandRecognized = { cmd ->
            lastCommand = cmd
            if (cmd.contains("hud", ignoreCase = true) || cmd.contains("head up", ignoreCase = true)) {
                ThemeState.set(CockpitTheme.HUD_MIRROR)
            }
        }
        voiceManager.onResponse = { lastResponse = it }
        voiceManager.onError = { lastResponse = it; voiceListening = false }
        onDispose { voiceManager.destroy() }
    }

    var backPressState by remember { mutableStateOf(0L) }

    // Açılışta otomatik güncelleme kontrolü (yönetici ayarına bağlı)
    var updateInfo by remember { mutableStateOf<GitHubAutoUpdater.UpdateInfo?>(null) }
    LaunchedEffect(Unit) {
        if (Prefs.autoCheckUpdate || Prefs.updateNotify) {
            GitHubAutoUpdater.checkForUpdate(
                context,
                onResult = { info -> if (info != null && Prefs.updateNotify) updateInfo = info },
                onError = { }
            )
        }
    }

    BackHandler(enabled = true) {
        when (screen) {
            Screen.Menu -> {
                val now = System.currentTimeMillis()
                if (now - backPressState > 2000) {
                    Toast.makeText(context,
                        L8("Çıkmak için tekrar basın", "Zum Beenden erneut drücken").get(),
                        Toast.LENGTH_SHORT).show()
                    backPressState = now
                } else {
                    (context as? ComponentActivity)?.finish()
                }
            }
            else -> screen = Screen.Menu
        }
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(
            Modifier
                .fillMaxSize()
                // HUD AYNA MODU: tüm ekran yatayda aynalanır (ön cam yansıması)
                .graphicsLayer { scaleX = if (theme == CockpitTheme.HUD_MIRROR) -1f else 1f }
        ) {
            // ===== HER EKRANDA SABİT ARAÇ + TEMA + DİL ŞERİDİ =====
            VehicleBanner(
                onVehicleClick = { screen = Screen.VehicleSelect },
                onAdminClick = { screen = Screen.Admin },
                isListening = voiceListening,
                onMicClick = {
                    showVoiceAssistant = !showVoiceAssistant
                    if (showVoiceAssistant) voiceManager.startListening()
                    else voiceManager.stopListening()
                },
            )

            // Sesli asistan paneli (mikrofona basınca açılır)
            if (showVoiceAssistant) {
                VoiceAssistantPanel(
                    isListening = voiceListening,
                    lastCommand = lastCommand,
                    lastResponse = lastResponse,
                    onToggleListen = {
                        if (voiceListening) voiceManager.stopListening()
                        else voiceManager.startListening()
                    },
                    modifier = Modifier.fillMaxWidth().padding(8.dp)
                )
            }

            Box(Modifier.weight(1f)) {
                when (screen) {
                    Screen.Menu -> MenuScreen(
                        elmConnected = elmConnected,
                        ecuConnected = ecuConnected,
                        onConnectToggle = {
                            if (elmConnected) ObdRuntime.disconnect() else connectNow()
                        },
                        onModeChange = { m -> connectMode = m; Prefs.saveConnType(m) },
                        connectMode = connectMode,
                        onNavigate = { s -> screen = s }
                    )
                    Screen.Cockpit -> LiveDrivingCockpitScreen(onBack = { screen = Screen.Menu })
                    Screen.Fuse -> FuseDiagnosticsScreen(onBack = { screen = Screen.Menu })
                    Screen.Dashboard -> DashboardScreen(onBack = { screen = Screen.Menu })
                    Screen.Sensors -> SensorsScreen(onBack = { screen = Screen.Menu })
                    Screen.LiveData -> LiveDataGraphScreen(onBack = { screen = Screen.Menu })
                    Screen.Dtc -> DtcScreen(onBack = { screen = Screen.Menu })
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
                    Screen.Admin -> AdminScreen(onBack = { screen = Screen.Menu })
                    Screen.VehicleSelect -> VehicleSelectScreen(onBack = { screen = Screen.Menu })
                    Screen.PurchaseCheck -> PurchaseCheckScreen(onBack = { screen = Screen.Menu })
                    Screen.FullCheckIn -> FullCheckInScreen(onBack = { screen = Screen.Menu })
                    Screen.NightHud -> NightHudScreen(onBack = { screen = Screen.Menu })
                    Screen.ServiceBook -> ServiceBookScreen(onBack = { screen = Screen.Menu })
                    Screen.AdapterTest -> AdapterTestScreen(onBack = { screen = Screen.Menu })
                    Screen.ConnectionCenter -> ConnectionCenterScreen(onBack = { screen = Screen.Menu })
                    Screen.Report -> ReportExportScreen(onBack = { screen = Screen.Menu })
                    // v2.6.0 Pro Edition ekranlar
                    Screen.TuvInspection -> TuvInspectionScreen(onBack = { screen = Screen.Menu })
                    Screen.MileageCheck -> MileageCheckScreen(onBack = { screen = Screen.Menu })
                    Screen.InjectorTurboMonitor -> InjectorTurboMonitorScreen(onBack = { screen = Screen.Menu })
                    Screen.ServiceMaintenanceMenu -> ServiceMaintenanceMenuScreen(
                        onBack = { screen = Screen.Menu },
                        onNavigate = { route ->
                            screen = when(route) {
                                "tpms" -> Screen.Tpms
                                "epb" -> Screen.EpbMaintenance
                                "oil_reset" -> Screen.OilReset
                                "dpf_service" -> Screen.DpfService
                                "battery_registration" -> Screen.BatteryRegistration
                                "sas_calibration" -> Screen.SasCalibration
                                else -> Screen.Menu
                            }
                        }
                    )
                    Screen.Tpms -> TpmsScreen(onBack = { screen = Screen.ServiceMaintenanceMenu })
                    Screen.EpbMaintenance -> EpbMaintenanceScreen(onBack = { screen = Screen.ServiceMaintenanceMenu })
                    Screen.OilReset -> OilResetScreen(onBack = { screen = Screen.ServiceMaintenanceMenu })
                    Screen.DpfService -> DpfServiceAdvancedScreen(onBack = { screen = Screen.ServiceMaintenanceMenu })
                    Screen.BatteryRegistration -> BatteryRegistrationScreen(onBack = { screen = Screen.ServiceMaintenanceMenu })
                    Screen.SasCalibration -> SasCalibrationScreen(onBack = { screen = Screen.ServiceMaintenanceMenu })
                    // v2.7.0 Ultimate Cockpit
                    Screen.DrivingSummary -> DrivingSummaryScreen(onBack = { screen = Screen.Menu })
                }

                // HUD MODU — dev dijital hız/devir/uyarı rakamları
                if (theme == CockpitTheme.HUD_MIRROR) {
                    HudMirrorOverlay(Modifier.align(Alignment.BottomCenter))
                }
            }
        }

        // Güncelleme bildirimi
        updateInfo?.let { info ->
            AlertDialog(
                onDismissRequest = { updateInfo = null },
                title = { Text("🚀 " + l("Yeni Sürüm Mevcut", "Neue Version verfügbar")) },
                text = {
                    Text(l("AR-OBD2 v${info.version} yayınlandı. Şimdi indirip kuralım mı?",
                        "AR-OBD2 v${info.version} ist verfügbar. Jetzt herunterladen und installieren?"))
                },
                confirmButton = {
                    TextButton(onClick = {
                        val url = info.apkUrl
                        if (url != null) GitHubAutoUpdater.downloadAndInstall(context, url)
                        else GitHubAutoUpdater.openReleasePage(context, info.version)
                        updateInfo = null
                    }) { Text(l("İndir ve Kur", "Herunterladen & installieren")) }
                },
                dismissButton = {
                    TextButton(onClick = { updateInfo = null }) { Text(T.cancel.get()) }
                }
            )
        }
    }
}

/** Tüm ekranlarda en üstte sabit araç şeridi + tema seçici + mikrofon + reaktif dil. */
@Composable
private fun VehicleBanner(
    onVehicleClick: () -> Unit,
    onAdminClick: () -> Unit,
    isListening: Boolean,
    onMicClick: () -> Unit,
) {
    val v = Prefs.selectedVehicle
    val palette = ThemeState.palette
    Surface(color = palette.header, tonalElevation = 0.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("🚘", fontSize = 17.sp)
            Spacer(Modifier.width(5.dp))
            Column(Modifier.weight(1f)) {
                val modelClean = v.model.replace(Regex("\\s*\\(.*?\\)"), "").trim()
                val engineClean = v.engine.replace(Regex("\\s*\\(.*?\\)"), "").trim()
                Text("${T.selectedVehicle.get()}: ${v.brand} ${modelClean}",
                    color = palette.onHeader, fontSize = 10.sp, fontWeight = FontWeight.Black,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("(${v.year} | ${v.hsnTsn}) $engineClean",
                    color = palette.onHeader.copy(alpha = 0.78f), fontSize = 9.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onVehicleClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.surface, contentColor = palette.primary)
            ) {
                Text("🚘 " + T.changeVehicle.get(), fontSize = 9.sp, fontWeight = FontWeight.Black,
                    maxLines = 1)
            }
            Spacer(Modifier.width(3.dp))

            // v2.7.1 — Tema Değiştir
            ThemeSelector(
                currentTheme = ThemeState.current,
                onThemeChange = { ThemeState.set(it) }
            )
            Spacer(Modifier.width(3.dp))

            // v2.7.1 — Sesli Asistan Mikrofonu
            Surface(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onMicClick),
                color = if (isListening) palette.primary else palette.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.primary)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("🎤", fontSize = 16.sp)
                }
            }
            Spacer(Modifier.width(3.dp))

            IconButton(onClick = onAdminClick, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Filled.Settings, null, tint = palette.onHeader, modifier = Modifier.size(18.dp))
            }
            // Reaktif dil değiştirici
            Button(
                onClick = { Lang.toggle() },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 3.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.surface, contentColor = palette.primary)
            ) {
                Text(if (Lang.isDE) "🇩🇪 DE" else "🇹🇷 TR",
                    fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

/**
 * v2.7.1 — HUD Ayna Modu: ön cama yansıtılmış gibi dev dijital hız/devir/uyarı.
 */
@Composable
private fun HudMirrorOverlay(modifier: Modifier = Modifier) {
    val palette = ThemeState.palette
    val warning = when {
        LiveRuntime.absOnline == false -> "⚠ FREN / ABS ARIZASI"
        LiveRuntime.coolTemp.isFinite() && LiveRuntime.coolTemp > 105.0 -> "⚠ MOTOR SICAKLIĞI YÜKSEK"
        LiveRuntime.rpm.isFinite() && LiveRuntime.rpm > 4300 -> "⚠ AŞIRI DEVİR"
        LiveRuntime.rpm.isFinite() -> "✓ SİSTEM NORMAL"
        else -> "— VERİ YOK / N/A"
    }
    val warningColor = if (warning.startsWith("✓")) palette.success else palette.warning

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp)
            .background(palette.background.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(LiveRuntime.speedText(), color = palette.primary,
                    fontSize = 74.sp, fontWeight = FontWeight.Black, lineHeight = 78.sp)
                Text("km/h", color = palette.textSecondary, fontSize = 15.sp,
                    fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(LiveRuntime.rpmText(), color = palette.secondary,
                    fontSize = 42.sp, fontWeight = FontWeight.Black, lineHeight = 46.sp)
                Text("rpm", color = palette.textSecondary, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(warning, color = warningColor, fontSize = 16.sp,
            fontWeight = FontWeight.Black, maxLines = 1)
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
            TurquoiseHeader(elmConnected, ecuConnected, onNavigate)

            Column(
                Modifier.weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // v2.6.0 Pro: Ana ekran bağlantı durumu kartı
                ConnectionStatusMainCard(
                    elmConnected = elmConnected,
                    ecuConnected = ecuConnected,
                    onClick = { onNavigate(Screen.ConnectionCenter) }
                )
                
                // v2.6.0 Pro: Ağ durumu rozeti
                NetworkStatusBadge(modifier = Modifier.align(Alignment.End))
                
                BigMenuButton(
                    text = T.liveCockpit.get(),
                    color = CockpitColors.header,
                    contentColor = CockpitColors.onHeader,
                    onClick = { onNavigate(Screen.Cockpit) }
                )

                val items = buildList {
                    add(MenuItem("🔴", "dtc", T.dtcMenu.tr, T.dtcMenu.de, Screen.Dtc))
                    // v2.7.0 Ultimate Cockpit Edition
                    add(MenuItem("🏁", "summary", "Sürüş Özeti & Eko-Puan", "Fahrtübersicht & Öko-Punkte", Screen.DrivingSummary))
                    // v2.6.0 Pro Edition - Profesyonel Teşhis Modülleri
                    add(MenuItem("🏆", "tuv", "TÜV / AU Muayene Kontrolü", "TÜV / AU Prüfung", Screen.TuvInspection))
                    add(MenuItem("🔢", "mileage", "Kilometre Çapraz Kontrolü", "Kilometerzähler-Prüfung", Screen.MileageCheck))
                    add(MenuItem("💉", "injector", "Enjektör & Turbo Monitör", "Einspritz- & Turbo Monitor", Screen.InjectorTurboMonitor))
                    add(MenuItem("🔧", "service", "Servis & Bakım Fonksiyonları", "Service & Wartungsfunktionen", Screen.ServiceMaintenanceMenu))
                    // Standart özellikler
                    add(MenuItem("⚙️", "admin", T.settings.tr, T.settings.de, Screen.Admin))
                    add(MenuItem("🚘", "car", T.vehicleSelect.tr, T.vehicleSelect.de, Screen.VehicleSelect))
                    add(MenuItem("🔍", "buy", T.purchaseCheck.tr, T.purchaseCheck.de, Screen.PurchaseCheck))
                    add(MenuItem("✅", "checkin", "Tam Araç Check-In", "Komplett-Fahrzeug-Check-In", Screen.FullCheckIn))
                    add(MenuItem("🌙", "hud", T.nightHud.tr, T.nightHud.de, Screen.NightHud))
                    add(MenuItem("📒", "book", T.serviceBook.tr, T.serviceBook.de, Screen.ServiceBook))
                    add(MenuItem("🔌", "connection", "Bağlantı Merkezi (BT/WLAN/USB)", "Verbindungszentrale (BT/WLAN/USB)", Screen.ConnectionCenter))
                    add(MenuItem("📶", "adapter", T.adapterTest.tr, T.adapterTest.de, Screen.AdapterTest))
                    add(MenuItem("📄", "report", T.reportExport.tr, T.reportExport.de, Screen.Report))
                    add(MenuItem("📊", "dash", T.customizeDash.tr, T.customizeDash.de, Screen.Dashboard))
                    add(MenuItem("📈", "live", "Canlı Veri & Grafik",
                        "Live-Daten & Diagramm", Screen.LiveData))
                    add(MenuItem("🌡️", "sensors", T.allSensors.tr, T.allSensors.de, Screen.Sensors))
                    add(MenuItem("🧊", "freeze", T.freezeFrame.tr, T.freezeFrame.de, Screen.Freeze))
                    add(MenuItem("🔋", "batt", T.batteryTest.tr, T.batteryTest.de, Screen.Battery))
                    add(MenuItem("⚡", "fuse", T.fuseMenu.tr, T.fuseMenu.de, Screen.Fuse))
                    add(MenuItem("🧹", "dpf", T.dpfService.tr, T.dpfService.de, Screen.Dpf))
                    add(MenuItem("🖥️", "im", T.imReadiness.tr, T.imReadiness.de, Screen.Im))
                    add(MenuItem("🔬", "mode06", "Sürekli Olmayan İzleyiciler",
                        "Nicht-kontinuierliche Monitore", Screen.Mode06))
                    add(MenuItem("💨", "o2", T.o2Test.tr, T.o2Test.de, Screen.O2))
                    add(MenuItem("🏎️", "accel", T.accelTest.tr, T.accelTest.de, Screen.Accel))
                    add(MenuItem("⛽", "fuel", "Yakıt & Yolculuk",
                        "Kraftstoff & Fahrt", Screen.FuelTrip))
                    add(MenuItem("💾", "log", T.dataLog.tr, T.dataLog.de, Screen.Logger))
                    add(MenuItem("🪪", "vin", T.vehicleInfo.tr, T.vehicleInfo.de, Screen.Vehicle))
                    add(MenuItem("🖥️", "term", "OBD2 / Hex Terminali",
                        "OBD2 / Hex-Terminal", Screen.Terminal))
                }
                MenuGrid(items) { item -> onNavigate(item.screen) }
                VehicleInfoCard()
                Spacer(Modifier.height(12.dp))
            }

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
    val palette = ThemeState.palette
    Surface(color = palette.header, tonalElevation = 0.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.ar_logo),
                contentDescription = "AR-OBD2",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("AR-OBD2", color = palette.onHeader, fontSize = 19.sp, fontWeight = FontWeight.Black)
                Text("ECU ID: 7E8" + if (ecuConnected) "  ●" else "",
                    color = palette.onHeader.copy(alpha = 0.8f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { onNavigate(Screen.Cockpit) }) {
                Icon(Icons.Filled.LocalGasStation, null, tint = palette.onHeader)
            }
            IconButton(onClick = { onNavigate(Screen.Admin) }) {
                Icon(Icons.Filled.Settings, null, tint = palette.onHeader)
            }
        }
    }
}

@Composable
private fun BigMenuButton(
    text: String,
    color: Color,
    contentColor: Color = Color.White,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(64.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = contentColor)
    ) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center, maxLines = 2)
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
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Menü butonu — yazı ASLA "..." ile kesilmez (softWrap + 3 satır + Visible). */
@Composable
private fun androidx.compose.foundation.layout.RowScope.GridMenuButton(item: MenuItem, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.weight(1f).heightIn(min = 86.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = CockpitColors.card, contentColor = CockpitColors.txt),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, CockpitColors.line)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Text(item.icon, fontSize = 20.sp)
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (Lang.isDE) item.de else item.tr,
                color = CockpitColors.txt,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 3,
                softWrap = true,
                overflow = TextOverflow.Visible,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * v2.6.0 Pro: Ana Ekran Bağlantı Durumu Kartı
 * Büyük, canlı durum göstergeli bağlantı kartı
 */
@Composable
private fun ConnectionStatusMainCard(elmConnected: Boolean, ecuConnected: Boolean, onClick: () -> Unit) {
    val palette = ThemeState.palette
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = palette.surface),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, palette.primary),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Durum ikonu
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(
                            if (elmConnected && ecuConnected) palette.success
                            else if (elmConnected) palette.primary
                            else palette.warning
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (elmConnected && ecuConnected) Icons.Default.CheckCircle
                        else if (elmConnected) Icons.Default.Warning
                        else Icons.Default.Cancel,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.navigationBarsPadding().padding(bottom = 12.dp).width(16.dp))
                Column {
                    Text(
                        L8("🔌 BAĞLANTI / VERBINDUNG", "🔌 VERBINDUNG / CONNECTION").get(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (elmConnected && ecuConnected)
                            L8("✓ Bağlı", "✓ Verbunden").get()
                        else if (elmConnected)
                            L8("⚠ Sadece ELM", "⚠ Nur ELM").get()
                        else
                            L8("✗ Bağlı Değil", "✗ Nicht verbunden").get(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (elmConnected && ecuConnected) palette.success
                        else if (elmConnected) palette.primary
                        else palette.warning
                    )
                    if (elmConnected) {
                        Text(
                            "ELM327 · ${Prefs.connType} · ${LiveRuntime.voltText()}",
                            fontSize = 11.sp,
                            color = palette.textSecondary
                        )
                    }
                }
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun VehicleInfoCard() {
    val v = Prefs.selectedVehicle
    Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
        border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("OBD2 protocol: ${ObdRuntime.protocolName.ifBlank { v.protocol.ifBlank { "N/A" } }}",
                color = CockpitColors.txt, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("VIN: ${ObdRuntime.vin.ifBlank { Prefs.vehicleVin.ifBlank { "N/A" } }}",
                color = CockpitColors.txt, fontSize = 12.sp)
            Text("Calibration Id: ${ObdRuntime.calibrationId.ifBlank { "N/A" }}",
                color = CockpitColors.txt, fontSize = 12.sp)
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
    Surface(color = CockpitColors.card, tonalElevation = 0.dp) {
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
                val modes = listOf("USB", "BT", "WIFI")
                var modeIdx by remember { mutableStateOf(modes.indexOf(connectMode).coerceAtLeast(0)) }
                TextButton(onClick = {
                    modeIdx = (modeIdx + 1) % modes.size
                    onModeChange(modes[modeIdx])
                }) {
                    Text(modes[modeIdx], color = CockpitColors.header, fontWeight = FontWeight.Bold,
                        fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onConnectToggle,
                modifier = Modifier.fillMaxWidth().height(64.dp),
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
        Text("$label $value", color = CockpitColors.txt, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}