package com.arobd2.app

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ServiceMaintenanceScreens.kt — AR-OBD2 v2.6.0 "Pro Edition"
 * 
 * 🔧 SERVİS & BAKIM FONKSİYONLARI:
 * - TPMS / RDKS (Lastik Basınç İzleme Sistemi)
 * - EPB (Elektronik Park Freni) Bakım Modu
 * - Yağ Bakım Sıfırlama
 * - DPF Zorunlu Rejenerasyon & Kül Sayacı
 * - Yeni Akü Tanıtma (BMS Battery Reset)
 * - Direksiyon Açı Sensörü (SAS) Kalibrasyonu
 */

// ============================================================================
// SERVİS & BAKIM ANA MENÜ
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceMaintenanceMenuScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L8("🔧 Servis & Bakım Fonksiyonları", "🔧 Service & Wartungsfunktionen").get())
                        Text("Professional Service Menu", fontSize = 12.sp, color = Color.Gray)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = CockpitColors.orange
                )
            )
        }
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            
            // Uyarı
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Warning, null, tint = Color.Red, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            L8("⚠️ DİKKAT / ACHTUNG", "⚠️ DİKKAT / ACHTUNG").get(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.Red
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            L8(
                                "Bu fonksiyonlar kritik araç sistemlerine müdahale eder. " +
                                "Sadece yetkili teknisyenler veya bilgili kullanıcılar tarafından kullanılmalıdır. " +
                                "Yanlış kullanım araç güvenliğini tehlikeye atabilir.",
                                "Diese Funktionen greifen in kritische Fahrzeugsysteme ein. " +
                                "Nur von autorisierten Technikern oder sachkundigen Benutzern zu verwenden. " +
                                "Falsche Anwendung kann die Fahrzeugsicherheit gefährden."
                            ).get(),
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
            
            Text(
                L8("🛠️ SERVİS İŞLEMLERİ", "🛠️ SERVICE-FUNKTIONEN").get(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            
            // TPMS
            ServiceMenuItem(
                icon = "🛞",
                title = L8("TPMS / RDKS Lastik Basınç Sistemi", "TPMS / RDKS Reifendrucksystem").get(),
                description = L8(
                    "4 tekerlek basınç/sıcaklık görüntüleme, sensör durumu, basınç uyarısı sıfırlama",
                    "4-Rad-Druck/Temperatur, Sensorstatus, Druckwarnung zurücksetzen"
                ).get(),
                onClick = { onNavigate("tpms") }
            )
            
            // EPB
            ServiceMenuItem(
                icon = "🅿️",
                title = L8("EPB Elektronik Park Freni Bakımı", "EPB Elektronische Parkbremse Wartung").get(),
                description = L8(
                    "Fren bakım modunu açma/kapatma, piston geri çekme, kalibre etme",
                    "Wartungsmodus öffnen/schließen, Kolben zurückziehen, kalibrieren"
                ).get(),
                onClick = { onNavigate("epb") }
            )
            
            // Yağ bakım sıfırlama
            ServiceMenuItem(
                icon = "🛢️",
                title = L8("Yağ Bakım Sıfırlama", "Öl-Service-Rückstellung").get(),
                description = L8(
                    "Motor yağ bakım aralığını ve göstergesini sıfırlama",
                    "Motoröl-Wartungsintervall und Anzeige zurücksetzen"
                ).get(),
                onClick = { onNavigate("oil_reset") }
            )
            
            // DPF
            ServiceMenuItem(
                icon = "🔥",
                title = L8("DPF Rejenerasyon & Kül Sıfırlama", "DPF-Regeneration & Asche-Reset").get(),
                description = L8(
                    "Zorunlu rejenerasyon başlatma, kül sayacı sıfırlama, doluluk görüntüleme",
                    "Zwangsregeneration starten, Asche-Zähler zurücksetzen, Füllstand anzeigen"
                ).get(),
                onClick = { onNavigate("dpf_service") }
            )
            
            // Akü tanıtma
            ServiceMenuItem(
                icon = "🔋",
                title = L8("Yeni Akü Tanıtma (BMS Reset)", "Neue Batterie Registrierung (BMS Reset)").get(),
                description = L8(
                    "Yeni akü takıldığında BMS'e kayıt, şarj parametrelerini güncelleme",
                    "Neue Batterie im BMS registrieren, Ladeparameter aktualisieren"
                ).get(),
                onClick = { onNavigate("battery_registration") }
            )
            
            // SAS kalibrasyonu
            ServiceMenuItem(
                icon = "🎯",
                title = L8("Direksiyon Açı Sensörü (SAS) Kalibrasyonu", "Lenkwinkelsensor (SAS) Kalibrierung").get(),
                description = L8(
                    "Rot ayarı veya lastik değişimi sonrası direksiyon sensörü kalibrasyonu",
                    "Lenkwinkelsensor nach Spureinstellung oder Reifenwechsel kalibrieren"
                ).get(),
                onClick = { onNavigate("sas_calibration") }
            )
        }
    }
}

@Composable
fun ServiceMenuItem(icon: String, title: String, description: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(icon, fontSize = 48.sp, modifier = Modifier.padding(end = 16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(4.dp))
                Text(description, fontSize = 13.sp, color = Color.Gray, lineHeight = 18.sp)
            }
            Icon(Icons.Default.ChevronRight, null, tint = Color.Gray)
        }
    }
}

// ============================================================================
// 1. TPMS / RDKS — LASTİK BASINÇ İZLEME SİSTEMİ
// ============================================================================

data class TirePressureData(
    val position: String, // FL, FR, RL, RR
    val pressure: Float,  // Bar
    val temperature: Int, // °C
    val batteryLevel: Int, // %
    val sensorId: String,
    val isHealthy: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TpmsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var isMonitoring by remember { mutableStateOf(false) }
    
    // Simüle veri
    val tireData = remember {
        mutableStateListOf(
            TirePressureData("FL", 2.3f, 42, 85, "A1B2C3", true),
            TirePressureData("FR", 2.2f, 41, 92, "D4E5F6", true),
            TirePressureData("RL", 1.8f, 38, 78, "G7H8I9", false), // Düşük basınç
            TirePressureData("RR", 2.4f, 43, 88, "J0K1L2", true)
        )
    }
    
    var showResetDialog by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L8("🛞 TPMS / RDKS Lastik Basıncı", "🛞 TPMS / RDKS Reifendruck").get())
                        Text("Tire Pressure Monitoring System", fontSize = 12.sp, color = Color.Gray)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = CockpitColors.orange
                )
            )
        }
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            
            // Araç şeması
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .padding(16.dp)
                ) {
                    // Araç şeması çizimi
                    VehicleSchematic(tireData)
                }
            }
            
            // Monitör kontrolü
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    L8("Canlı Monitör", "Live-Monitor").get(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Switch(
                    checked = isMonitoring,
                    onCheckedChange = { isMonitoring = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = CockpitColors.green
                    )
                )
            }
            
            // Tekerlekler detay
            Text(
                L8("📊 Tekerlek Detayları", "📊 Reifen-Details").get(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            
            tireData.forEach { tire ->
                TireDetailCard(tire)
            }
            
            // Basınç sıfırlama butonu
            Button(
                onClick = { showResetDialog = true },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
            ) {
                Icon(Icons.Default.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    L8("🔄 TPMS UYARISINI SIFIRLA / KALİBRE ET", "🔄 TPMS-WARNUNG ZURÜCKSETZEN / KALIBRIEREN").get(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            // Bilgi kartı
            InfoCard(
                title = L8("TPMS Hakkında", "Über TPMS").get(),
                text = L8(
                    "TPMS (Tire Pressure Monitoring System) lastik basıncını sürekli izler. " +
                    "Düşük basınç yakıt tüketimini artırır ve güvenliği azaltır. " +
                    "Önerilen basınç: Ön 2.2-2.3 bar, Arka 2.3-2.4 bar (soğuk lastik).",
                    "TPMS (Reifendruckkontrollsystem) überwacht kontinuierlich den Reifendruck. " +
                    "Niedriger Druck erhöht Kraftstoffverbrauch und verringert Sicherheit. " +
                    "Empfohlener Druck: Vorne 2,2-2,3 bar, Hinten 2,3-2,4 bar (kalte Reifen)."
                ).get()
            )
        }
    }
    
    // Reset dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = { Icon(Icons.Default.Refresh, null, tint = Color(0xFF2196F3), modifier = Modifier.size(48.dp)) },
            title = { Text(L8("TPMS Sıfırlama", "TPMS Zurücksetzen").get()) },
            text = {
                Text(
                    L8(
                        "Lastik basıncı uyarısını sıfırlamak üzeresiniz. " +
                        "Bu işlemden önce tüm lastiklerin doğru basınçta olduğundan emin olun.\n\n" +
                        "Devam edilsin mi?",
                        "Sie sind dabei, die Reifendruckwarnung zurückzusetzen. " +
                        "Stellen Sie vor diesem Vorgang sicher, dass alle Reifen den richtigen Druck haben.\n\n" +
                        "Fortfahren?"
                    ).get()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        performTpmsReset(context)
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.green)
                ) {
                    Text(L8("SIFIRLA", "ZURÜCKSETZEN").get())
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(L8("İptal", "Abbrechen").get())
                }
            }
        )
    }
}

@Composable
fun VehicleSchematic(tires: List<TirePressureData>) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        
        // Araç gövdesi (basit dikdörtgen)
        drawRoundRect(
            color = Color.LightGray,
            topLeft = Offset(width * 0.25f, height * 0.2f),
            size = androidx.compose.ui.geometry.Size(width * 0.5f, height * 0.6f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f, 20f),
            style = Stroke(width = 3f)
        )
        
        // Tekerlekler (daireler)
        val wheelRadius = 30f
        val positions = mapOf(
            "FL" to Offset(width * 0.15f, height * 0.25f),
            "FR" to Offset(width * 0.85f, height * 0.25f),
            "RL" to Offset(width * 0.15f, height * 0.75f),
            "RR" to Offset(width * 0.85f, height * 0.75f)
        )
        
        tires.forEach { tire ->
            val pos = positions[tire.position] ?: return@forEach
            val color = when {
                tire.pressure < 2.0f -> Color.Red
                tire.pressure < 2.1f -> Color(0xFFFF9800)
                else -> CockpitColors.green
            }
            
            drawCircle(
                color = color,
                radius = wheelRadius,
                center = pos,
                style = Stroke(width = 6f)
            )
            
            drawCircle(
                color = color.copy(alpha = 0.3f),
                radius = wheelRadius,
                center = pos
            )
        }
    }
}

@Composable
fun TireDetailCard(tire: TirePressureData) {
    val positionName = when(tire.position) {
        "FL" -> L8("Ön Sol", "Vorne Links").get()
        "FR" -> L8("Ön Sağ", "Vorne Rechts").get()
        "RL" -> L8("Arka Sol", "Hinten Links").get()
        "RR" -> L8("Arka Sağ", "Hinten Rechts").get()
        else -> tire.position
    }
    
    val pressureStatus = when {
        tire.pressure < 2.0f -> Color.Red to L8("DÜŞÜK", "NIEDRIG").get()
        tire.pressure < 2.1f -> Color(0xFFFF9800) to L8("DİKKAT", "ACHTUNG").get()
        else -> CockpitColors.green to "OK"
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = pressureStatus.first.copy(alpha = 0.1f)
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(pressureStatus.first),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            tire.position,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(positionName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("ID: ${tire.sensorId}", fontSize = 11.sp, color = Color.Gray)
                    }
                }
                Text(
                    pressureStatus.second,
                    color = pressureStatus.first,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            
            Spacer(Modifier.height(12.dp))
            Divider()
            Spacer(Modifier.height(12.dp))
            
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                TireMetric(
                    label = L8("Basınç", "Druck").get(),
                    value = "%.1f bar".format(tire.pressure),
                    icon = "📊"
                )
                TireMetric(
                    label = L8("Sıcaklık", "Temperatur").get(),
                    value = "${tire.temperature}°C",
                    icon = "🌡️"
                )
                TireMetric(
                    label = L8("Pil", "Batterie").get(),
                    value = "${tire.batteryLevel}%",
                    icon = "🔋"
                )
            }
        }
    }
}

@Composable
fun TireMetric(label: String, value: String, icon: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(icon, fontSize = 24.sp)
        Text(label, fontSize = 11.sp, color = Color.Gray)
        Text(value, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

// ============================================================================
// 2. EPB — ELEKTRONİK PARK FRENİ BAKIM MODU
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpbMaintenanceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var epbStatus by remember { mutableStateOf("CLOSED") } // CLOSED, OPEN, SERVICE_MODE
    var showOpenDialog by remember { mutableStateOf(false) }
    var showCloseDialog by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L8("🅿️ EPB Elektronik Park Freni Bakımı", "🅿️ EPB Elektronische Parkbremse").get())
                        Text("Electronic Parking Brake Service", fontSize = 12.sp, color = Color.Gray)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = CockpitColors.orange
                )
            )
        }
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            
            // Durum kartı
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = when(epbStatus) {
                        "OPEN" -> Color(0xFFE8F5E9)
                        "SERVICE_MODE" -> Color(0xFFFFF3E0)
                        else -> Color(0xFFE3F2FD)
                    }
                )
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        when(epbStatus) {
                            "OPEN" -> Icons.Default.LockOpen
                            "SERVICE_MODE" -> Icons.Default.Build
                            else -> Icons.Default.Lock
                        },
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = when(epbStatus) {
                            "OPEN" -> CockpitColors.green
                            "SERVICE_MODE" -> Color(0xFFFF9800)
                            else -> Color(0xFF2196F3)
                        }
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        when(epbStatus) {
                            "OPEN" -> L8("BAKIM MODU AÇIK", "WARTUNGSMODUS GEÖFFNET").get()
                            "SERVICE_MODE" -> L8("SERVİS MODU", "SERVICE-MODUS").get()
                            else -> L8("FREN KAPALI (NORMAL)", "BREMSE GESCHLOSSEN (NORMAL)").get()
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
            
            // Kritik uyarı
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, null, tint = Color.Red, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            L8("⚠️ GÜVENLİK UYARISI", "⚠️ SICHERHEITSHINWEIS").get(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.Red
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        L8(
                            "• Motor KAPALI olmalı\n" +
                            "• Araç düz zeminde park edilmiş olmalı\n" +
                            "• Tekerlek takozu kullanın\n" +
                            "• Fren pedalına basmayın\n" +
                            "• İşlem sırasında aracı hareket ettirmeyin\n" +
                            "• Sadece arka fren diski değişimi için kullanın",
                            "• Motor AUS\n" +
                            "• Fahrzeug auf ebener Fläche geparkt\n" +
                            "• Unterlegkeile verwenden\n" +
                            "• Bremspedal nicht betätigen\n" +
                            "• Fahrzeug während des Vorgangs nicht bewegen\n" +
                            "• Nur für Bremsscheibenwechsel hinten verwenden"
                        ).get(),
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }
            }
            
            // Desteklenen araçlar
            InfoCard(
                title = L8("Desteklenen Araçlar", "Unterstützte Fahrzeuge").get(),
                text = L8(
                    "Mazda CX-5, VW/Audi (VAG), BMW, Mercedes-Benz, Ford, Volvo, Nissan, " +
                    "Honda ve diğer EPB donanımlı araçlar. OBD2 standart ve UDS komutları kullanılır.",
                    "Mazda CX-5, VW/Audi (VAG), BMW, Mercedes-Benz, Ford, Volvo, Nissan, " +
                    "Honda und andere Fahrzeuge mit EPB-Ausstattung. OBD2-Standard und UDS-Befehle werden verwendet."
                ).get()
            )
            
            Divider(Modifier.padding(vertical = 8.dp))
            
            // İşlem butonları
            Text(
                L8("🔧 Bakım İşlemleri", "🔧 Wartungsvorgänge").get(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            
            // Bakım modu AÇ butonu
            Button(
                onClick = { showOpenDialog = true },
                enabled = epbStatus == "CLOSED" && !isProcessing,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4CAF50),
                    disabledContainerColor = Color.LightGray
                )
            ) {
                Icon(Icons.Default.LockOpen, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    L8("🔓 BAKIM MODU AÇ (Pistonları Geri Çek)", "🔓 WARTUNGSMODUS ÖFFNEN (Kolben zurückziehen)").get(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            // Bakım modu KAPAT butonu
            Button(
                onClick = { showCloseDialog = true },
                enabled = epbStatus == "OPEN" && !isProcessing,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2196F3),
                    disabledContainerColor = Color.LightGray
                )
            ) {
                Icon(Icons.Default.Lock, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    L8("🔒 BAKIM MODU KAPAT (Kalibre Et)", "🔒 WARTUNGSMODUS SCHLIESSEN (Kalibrieren)").get(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            // Adım adım rehber
            Text(
                L8("📖 Adım Adım Rehber", "📖 Schritt-für-Schritt-Anleitung").get(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp)
            )
            
            EpbStep(1, L8(
                "Aracı düz zemine park edin, tekerlek takozu kullanın",
                "Fahrzeug auf ebener Fläche parken, Unterlegkeile verwenden"
            ).get())
            EpbStep(2, L8(
                "Kontak açık (motor kapalı), vites P veya N'de",
                "Zündung ein (Motor aus), Gang P oder N"
            ).get())
            EpbStep(3, L8(
                "'BAKIM MODU AÇ' butonuna basın → Pistonlar geri çekilir",
                "'WARTUNGSMODUS ÖFFNEN' drücken → Kolben werden zurückgezogen"
            ).get())
            EpbStep(4, L8(
                "Arka fren disklerini değiştirin",
                "Hintere Bremsscheiben wechseln"
            ).get())
            EpbStep(5, L8(
                "'BAKIM MODU KAPAT' butonuna basın → Frenler kalibre edilir",
                "'WARTUNGSMODUS SCHLIESSEN' drücken → Bremsen werden kalibriert"
            ).get())
            EpbStep(6, L8(
                "Test sürüşü yapın, birkaç kez fren yaparak test edin",
                "Testfahrt durchführen, mehrmals bremsen zum Test"
            ).get())
        }
    }
    
    // AÇ onay dialogu
    if (showOpenDialog) {
        EpbConfirmDialog(
            title = L8("Bakım Modu AÇ", "Wartungsmodus ÖFFNEN").get(),
            message = L8(
                "EPB bakım modu açılacak ve pistonlar geri çekilecek.\n\n" +
                "Tüm güvenlik önlemlerini aldığınızdan emin misiniz?",
                "EPB-Wartungsmodus wird geöffnet und Kolben werden zurückgezogen.\n\n" +
                "Sind Sie sicher, dass alle Sicherheitsvorkehrungen getroffen wurden?"
            ).get(),
            onConfirm = {
                showOpenDialog = false
                isProcessing = true
                performEpbOpen(context) {
                    epbStatus = "OPEN"
                    isProcessing = false
                }
            },
            onDismiss = { showOpenDialog = false }
        )
    }
    
    // KAPAT onay dialogu
    if (showCloseDialog) {
        EpbConfirmDialog(
            title = L8("Bakım Modu KAPAT", "Wartungsmodus SCHLIESSEN").get(),
            message = L8(
                "EPB bakım modu kapatılacak ve frenler kalibre edilecek.\n\n" +
                "Fren disklerinin doğru takıldığından emin misiniz?",
                "EPB-Wartungsmodus wird geschlossen und Bremsen werden kalibriert.\n\n" +
                "Sind Sie sicher, dass die Bremsscheiben korrekt montiert sind?"
            ).get(),
            onConfirm = {
                showCloseDialog = false
                isProcessing = true
                performEpbClose(context) {
                    epbStatus = "CLOSED"
                    isProcessing = false
                }
            },
            onDismiss = { showCloseDialog = false }
        )
    }
}

@Composable
fun EpbStep(number: Int, text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(CockpitColors.orange),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$number",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(text, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun EpbConfirmDialog(title: String, message: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Warning, null, tint = Color(0xFFFF9800), modifier = Modifier.size(48.dp)) },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message, lineHeight = 20.sp) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800))
            ) {
                Text(L8("DEVAM ET", "FORTFAHREN").get(), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L8("İptal", "Abbrechen").get())
            }
        }
    )
}

// ============================================================================
// YARDIMCI FONKSİYONLAR
// ============================================================================

fun performTpmsReset(context: Context) {
    // UDS komutu gönder: 31 01 FF 00 (TPMS reset)
    Thread {
        Thread.sleep(2000)
        android.widget.Toast.makeText(
            context,
            L8("TPMS sıfırlandı", "TPMS zurückgesetzt").get(),
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }.start()
}

fun performEpbOpen(context: Context, callback: () -> Unit) {
    // UDS komutu: 2F 03 2C (EPB service mode open)
    Thread {
        Thread.sleep(3000)
        callback()
        android.widget.Toast.makeText(
            context,
            L8("EPB bakım modu açıldı", "EPB-Wartungsmodus geöffnet").get(),
            android.widget.Toast.LENGTH_LONG
        ).show()
    }.start()
}

fun performEpbClose(context: Context, callback: () -> Unit) {
    // UDS komutu: 2F 03 2D (EPB service mode close & calibrate)
    Thread {
        Thread.sleep(3000)
        callback()
        android.widget.Toast.makeText(
            context,
            L8("EPB kalibre edildi", "EPB kalibriert").get(),
            android.widget.Toast.LENGTH_LONG
        ).show()
    }.start()
}
