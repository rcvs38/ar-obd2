package com.arobd2.app

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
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
import androidx.core.view.WindowCompat
import com.arobd2.app.data.obdb.ObdbRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.SupervisorJob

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
        WindowCompat.setDecorFitsSystemWindows(window, true)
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
    // v3.3.0 Canlı Arıza Bekçisi
    data object WatchdogDetail : Screen()
    // v3.2.2 OBDb v3 veri katmanı
    data object ObdbVehicleSelect : Screen()
    data object ObdbDashboard : Screen()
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
    
    // v3.2.0: Seçili araç değiştiğinde ekranın yenilenmesi için
    val selectedVehicle = Prefs.selectedVehicle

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

    // v3.3.0 — Canlı Otomatik Arıza Bekçisi & Çözüm Merkezi (ConnectionWatchdog)
    var activeAlert by remember { mutableStateOf<ConnectionWatchdog.AlertBannerData?>(null) }
    val watchdogScope = remember { CoroutineScope(SupervisorJob() + Dispatchers.IO) }
    val onAlertBanner: (ConnectionWatchdog.AlertBannerData) -> Unit = { data ->
        if (data.severity == ConnectionWatchdog.Severity.CRITICAL || data.severity == ConnectionWatchdog.Severity.WARNING) activeAlert = data
    }
    val watchdog = remember {
        ConnectionWatchdog(
            context,
            watchdogScope,
            reconnect = { ObdRuntime.connect(context, connectModeOf(connectMode), btAddress = Prefs.btAddress, btIsBle = Prefs.btIsBle, wifiHost = Prefs.wifiHost, wifiPort = Prefs.wifiPort, usbDeviceId = Prefs.usbDeviceId, usbBaud = Prefs.usbBaud) },
            onState = {},
            onNewDtc = { code, severity ->
                onAlertBanner(
                    ConnectionWatchdog.AlertBannerData(
                        title = "Arıza DTC",
                        message = "$code ({$severity})",
                        severity = if (severity == "CRITICAL") ConnectionWatchdog.Severity.CRITICAL else ConnectionWatchdog.Severity.WARNING,
                        dtcCode = code
                    )
                )
            },
            onSensorAnomaly = { sensor, desc, value ->
                onAlertBanner(
                    ConnectionWatchdog.AlertBannerData(
                        title = "Sensör Anormalligi",
                        message = "$sensor = $desc ($value)",
                        severity = if (sensor == "COOLANT_TEMP" || sensor == "OBD_VOLT") ConnectionWatchdog.Severity.CRITICAL else ConnectionWatchdog.Severity.WARNING,
                        sensorName = sensor
                    )
                )
            },
            onAlertBanner = onAlertBanner,
        )
    }
    LaunchedEffect(elmConnected, ecuConnected) {
        if (elmConnected && ecuConnected) watchdog.start() else watchdog.stop()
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

    // v3.2.2 — açılışta SADECE vehicles_index.json okunur (araç dosyaları seçilince).
    LaunchedEffect(Unit) { ObdbRepository.ensureIndex(context) }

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
                // v3.3.0 — Canlı uyarı banner (Alert Banner) — ekranın en üstünde
                activeAlert?.let { data ->
                    ConnectionAlertBanner(
                        alert = data,
                        onClick = { screen = Screen.WatchdogDetail }
                    )
                }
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
                    Screen.Cockpit -> LiveDrivingCockpitScreen(
                        onBack = { screen = Screen.Menu },
                        onNavigate = { s -> screen = s }
                    )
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
                    Screen.ObdbVehicleSelect -> ObdbVehicleSelectorScreen(
                        onBack = { screen = Screen.Menu },
                        onSelected = { screen = Screen.ObdbDashboard },
                    )
                    Screen.ObdbDashboard -> ObdbLiveDashboardScreen(
                        onBack = { screen = Screen.Menu },
                        onSelectVehicle = { screen = Screen.ObdbVehicleSelect },
                        connectMode = connectMode,
                        onModeChange = { m -> connectMode = m; Prefs.saveConnType(m) },
                        onConnectToggle = {
                            if (elmConnected) ObdRuntime.disconnect() else connectNow()
                        },
                    )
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
                    Screen.WatchdogDetail -> WatchdogDetailScreen(onBack = { screen = Screen.Menu }, alert = activeAlert)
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
    
    Surface(
        color = palette.background,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // SOL TARAF: AR-OBD2 Logo + Seçili Araç Adı
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(palette.primary, palette.accent)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "AR",
                        color = palette.onHeader,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "AR-OBD2",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                    val modelClean = v.model.replace(Regex("\\s*\\(.*?\\)"), "").trim()
                    Text(
                        text = "${v.brand} ${modelClean}",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            
            // SAĞ TARAF: Tema Seçici + Sesli Asistan + Dil + Ayarlar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Tema Değiştirici
                ThemeSelector(
                    currentTheme = ThemeState.current,
                    onThemeChange = { ThemeState.set(it) },
                    modifier = Modifier
                )
                
                // Sesli Asistan Mikrofonu (Parlak Beyaz/Kehribar)
                Surface(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onMicClick),
                    color = if (isListening) Color(0xFFFF6F00) else Color(0xFFFFA726),
                    border = androidx.compose.foundation.BorderStroke(
                        2.dp,
                        if (isListening) Color(0xFFFFFFFF) else Color(0xFFFFD54F)
                    ),
                    shadowElevation = if (isListening) 10.dp else 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isListening) "🔴" else "🎤",
                            fontSize = 18.sp
                        )
                    }
                }
                
                // Dil Değiştirici (TR/DE/EN)
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { Lang.toggle() },
                    color = palette.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.border)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (Lang.current) {
                                "tr" -> "🇹🇷 TR"
                                "de" -> "🇩🇪 DE"
                                else -> "🇬🇧 EN"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                    }
                }
                
                // Ayarlar İkonu
                IconButton(
                    onClick = onAdminClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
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
    val palette = ThemeState.palette
    
    Box(Modifier.fillMaxSize().background(palette.background)) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 2 Sütunlu Modern Grid Kartlar (Kaydırılabilir)
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Üst Hero Kartı (kompakt)
                VehicleHeroCard(
                    elmConnected = elmConnected,
                    ecuConnected = ecuConnected,
                    onConnectClick = onConnectToggle,
                    onConnectionCenter = { onNavigate(Screen.ConnectionCenter) }
                )
                
                Spacer(modifier = Modifier.height(2.dp))
                // Ana Modül Kartları
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "🔴",
                        title = T.dtcMenu.get(),
                        subtitle = "Arıza Kodları & Çözümleri",
                        color = Color(0xFF3B82F6), // Mavi
                        onClick = { onNavigate(Screen.Dtc) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "🎯",
                        title = T.liveCockpit.get(),
                        subtitle = "Canlı Sürüş Kokpiti",
                        color = palette.primary, // Bakır
                        onClick = { onNavigate(Screen.Cockpit) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // v3.2.2 — OBDb v3 araç özel sensörleri
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "🚙",
                        title = "OBDb Araç Seç",
                        subtitle = "${ObdbRepository.vehicles.size} araç · anlık arama",
                        color = Color(0xFF06B6D4),
                        onClick = { onNavigate(Screen.ObdbVehicleSelect) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "📈",
                        title = "OBDb Canlı Panel",
                        subtitle = "Araç + SAE sensörleri",
                        color = Color(0xFF8B5CF6),
                        onClick = { onNavigate(Screen.ObdbDashboard) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "📊",
                        title = "TÜV / AU Kontrolü",
                        subtitle = "Muayene Hazırlık Testi",
                        color = Color(0xFF10B981), // Yeşil
                        onClick = { onNavigate(Screen.TuvInspection) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "🚗",
                        title = "Sürüş & Eko-Puan",
                        subtitle = "Yakıt Verimliliği Analizi",
                        color = Color(0xFFF59E0B), // Turuncu
                        onClick = { onNavigate(Screen.DrivingSummary) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "💉",
                        title = "Enjektör & Turbo",
                        subtitle = "Performans Monitörü",
                        color = Color(0xFF06B6D4), // Turkuaz
                        onClick = { onNavigate(Screen.InjectorTurboMonitor) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "⚡",
                        title = "Sigorta & Elektrik",
                        subtitle = "Fuse Bulucu & Testi",
                        color = Color(0xFFEF4444), // Kırmızı
                        onClick = { onNavigate(Screen.Fuse) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "🔧",
                        title = "Servis & Bakım",
                        subtitle = "Bakım Fonksiyonları",
                        color = Color(0xFF8B5CF6), // Mor
                        onClick = { onNavigate(Screen.ServiceMaintenanceMenu) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "📋",
                        title = "Tam Check-In",
                        subtitle = "Araç Tarama & Rapor",
                        color = Color(0xFF8B5CF6), // Mor
                        onClick = { onNavigate(Screen.FullCheckIn) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "🔍",
                        title = "Araç Satın Alırken Kontrol",
                        subtitle = "Ekspertiz & KM Kontrolü",
                        color = Color(0xFFEC4899), // Pembe
                        onClick = { onNavigate(Screen.PurchaseCheck) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "🔢",
                        title = "KM Manipülasyon Kontrolü",
                        subtitle = "ECU Çalışma Saati",
                        color = Color(0xFFF59E0B), // Turuncu
                        onClick = { onNavigate(Screen.MileageCheck) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                // Diğer Özellikler
                Text(
                    text = "Diğer Özellikler",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "📈",
                        title = "Canlı Veri & Grafik",
                        subtitle = "Real-time Sensörler",
                        color = palette.secondary, // Cyan
                        onClick = { onNavigate(Screen.LiveData) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "📊",
                        title = "Özelleştirilebilir Kadranlar",
                        subtitle = "Min/Max Göstergeler",
                        color = Color(0xFF8B5CF6), // Mor
                        onClick = { onNavigate(Screen.Dashboard) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "🌡️",
                        title = "Tüm Sensörler Listesi",
                        subtitle = "31+ PID Detaylı",
                        color = Color(0xFF06B6D4), // Turkuaz
                        onClick = { onNavigate(Screen.Sensors) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "❄️",
                        title = "Freeze Frame (Mode 02)",
                        subtitle = "Dondurulmuş Çerçeve",
                        color = Color(0xFF60A5FA), // Açık Mavi
                        onClick = { onNavigate(Screen.Freeze) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "🔋",
                        title = "Akü & i-stop Testi",
                        subtitle = "Detaylı Akü Analizi",
                        color = Color(0xFFFBBF24), // Sarı
                        onClick = { onNavigate(Screen.Battery) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "💨",
                        title = "O2 Sensör Testi",
                        subtitle = "Egzoz & Lambda",
                        color = Color(0xFF10B981), // Yeşil
                        onClick = { onNavigate(Screen.O2) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "🔬",
                        title = "Mode 06 Monitörler",
                        subtitle = "Sürekli Olmayan İzleme",
                        color = Color(0xFFA78BFA), // Lila
                        onClick = { onNavigate(Screen.Mode06) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "🏎️",
                        title = "Hızlanma Testleri",
                        subtitle = "0-100 km/h Ölçümü",
                        color = Color(0xFFEF4444), // Kırmızı
                        onClick = { onNavigate(Screen.Accel) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "⛽",
                        title = "Yakıt & Yolculuk",
                        subtitle = "Tüketim Analizi",
                        color = Color(0xFFF97316), // Turuncu
                        onClick = { onNavigate(Screen.FuelTrip) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "💾",
                        title = "Veri Kaydı (Logger)",
                        subtitle = "CSV Kayıt & Geçmiş",
                        color = Color(0xFF6366F1), // İndigo
                        onClick = { onNavigate(Screen.Logger) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "🪪",
                        title = "Araç Bilgisi (VIN)",
                        subtitle = "Kimlik & Protokol",
                        color = Color(0xFF14B8A6), // Teal
                        onClick = { onNavigate(Screen.Vehicle) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "🖥️",
                        title = "Ham Hex Terminal",
                        subtitle = "Manuel OBD Komutları",
                        color = Color(0xFF71717A), // Gri
                        onClick = { onNavigate(Screen.Terminal) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "📄",
                        title = "Rapor Dışa Aktar",
                        subtitle = "PDF/CSV Export",
                        color = Color(0xFF06B6D4), // Cyan
                        onClick = { onNavigate(Screen.Report) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "🌃",
                        title = "HUD Ekran Modu",
                        subtitle = "Ön Cam Yansıtma",
                        color = Color(0xFF8B5CF6), // Mor
                        onClick = { onNavigate(Screen.NightHud) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "📖",
                        title = "Servis Kitabı",
                        subtitle = "Bakım Geçmişi",
                        color = Color(0xFFF59E0B), // Amber
                        onClick = { onNavigate(Screen.ServiceBook) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "🔧",
                        title = "Adaptör Test Modu",
                        subtitle = "ELM327 Donanım Testi",
                        color = Color(0xFF10B981), // Yeşil
                        onClick = { onNavigate(Screen.AdapterTest) },
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernModuleCard(
                        icon = "⚙️",
                        title = "Ayarlar & Güncelleme",
                        subtitle = "Uygulama Yapılandırma",
                        color = Color(0xFF6B7280), // Gri
                        onClick = { onNavigate(Screen.Settings) },
                        modifier = Modifier.weight(1f)
                    )
                    ModernModuleCard(
                        icon = "🔍",
                        title = "Araç Seçimi",
                        subtitle = "Marka/Model/VIN",
                        color = Color(0xFF6366F1), // İndigo
                        onClick = { onNavigate(Screen.VehicleSelect) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            
            // Alt Navigasyon Barı (Bottom Bar) + Canlı Sürüş Kokpiti Butonu
            Column(modifier = Modifier.fillMaxWidth()) {
                BottomBar(
                    elmConnected = elmConnected,
                    ecuConnected = ecuConnected,
                    onConnectToggle = onConnectToggle,
                    onModeChange = onModeChange,
                    connectMode = connectMode,
                )
                
                // Canlı Sürüş Kokpiti Butonu (BAĞLAN butonunun altında)
                LiveCockpitButton(
                    onClick = { onNavigate(Screen.Cockpit) },
                    modifier = Modifier.navigationBarsPadding()
                )
            }
        }
    }
}

@Composable
private fun VehicleHeroCard(
    elmConnected: Boolean,
    ecuConnected: Boolean,
    onConnectClick: () -> Unit,
    onConnectionCenter: () -> Unit,
) {
    val palette = ThemeState.palette
    val v = Prefs.selectedVehicle
    
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 4.dp,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            palette.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onConnectionCenter)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Seçili Araç Bilgisi
            Column(modifier = Modifier.weight(1f)) {
                val modelClean = v.model.replace(Regex("\\s*\\(.*?\\)"), "").trim()
                Text(
                    text = "${v.brand} ${modelClean}",
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${v.year} | ${v.hsnTsn}",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            // Akü Voltajı Göstergesi
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "🔋",
                        fontSize = 16.sp
                    )
                    Text(
                        text = if (elmConnected) "12.6 V" else "N/A",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ModernModuleCard(
    icon: String,
    title: String,
    subtitle: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ThemeState.palette
    
    Surface(
        onClick = onClick,
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 2.dp,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            brush = Brush.linearGradient(
                colors = listOf(color.copy(alpha = 0.3f), palette.border)
            )
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = icon,
                    fontSize = 18.sp
                )
            }
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 10.sp
                )
            }
        }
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
                Spacer(Modifier.width(16.dp))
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
    val palette = ThemeState.palette
    
    Surface(
        color = palette.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // ÜSTTE: Yatay ELM327 & ECU Durum Rozetleri (tek satır)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                ConnectionStatusChip(
                    label = "ELM327",
                    connected = elmConnected,
                    color = if (elmConnected) Color(0xFF10B981) else Color(0xFFEF4444)
                )
                Spacer(modifier = Modifier.width(12.dp))
                ConnectionStatusChip(
                    label = "ECU",
                    connected = ecuConnected,
                    color = if (ecuConnected) Color(0xFF3B82F6) else Color(0xFF6B7280)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // ALTINDA: Tam yazılı Bluetooth | Wi-Fi | USB butonları (3 eşit sütun)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ConnectionModeButton(
                    icon = "📱",
                    label = "Bluetooth",
                    selected = connectMode == "BT",
                    onClick = { onModeChange("BT") },
                    modifier = Modifier.weight(1f)
                )
                ConnectionModeButton(
                    icon = "📶",
                    label = "Wi-Fi",
                    selected = connectMode == "WIFI",
                    onClick = { onModeChange("WIFI") },
                    modifier = Modifier.weight(1f)
                )
                ConnectionModeButton(
                    icon = "🔌",
                    label = "USB",
                    selected = connectMode == "USB",
                    onClick = { onModeChange("USB") },
                    modifier = Modifier.weight(1f)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Bağlan/Kes Butonu
            Button(
                onClick = onConnectToggle,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (elmConnected) Color(0xFFEF4444) else palette.primary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = if (elmConnected) "BAĞLANTIYI KES" else "BAĞLAN / CONNECT OBD2",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun ConnectionStatusChip(
    label: String,
    connected: Boolean,
    color: Color
) {
    val palette = ThemeState.palette
    
    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(2.dp, color)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = "$label: ${if (connected) "Bağlı" else "Bağlı Değil"}",
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ConnectionModeButton(
    icon: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ThemeState.palette
    
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) palette.primary else palette.surfaceVariant,
            contentColor = if (selected) Color.White else palette.textPrimary
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(56.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) palette.accent else palette.border
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = icon,
                fontSize = 20.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * v3.1.2 — Canlı Sürüş Kokpiti Butonu (BAĞLAN butonunun altında, Samsung 3 tuş üzerinde)
 */
@Composable
private fun LiveCockpitButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ThemeState.palette
    
    Surface(
        color = palette.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = modifier) {
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF00E5FF), // Parlak Cyan
                contentColor = Color(0xFF000000)
            ),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 0.dp, bottomEnd = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(60.dp),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 8.dp,
                pressedElevation = 12.dp
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "🎯",
                    fontSize = 24.sp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "CANLI SÜRÜŞ KOKPİTİ",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "LIVE DRIVING COCKPIT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF000000).copy(alpha = 0.7f)
                    )
                }
            }
        }
        }
    }
}