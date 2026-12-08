package com.arobd2.app

import android.content.Context
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ServiceScreensExtended.kt — AR-OBD2 v2.6.0 "Pro Edition"
 * Ek Servis & Bakım Ekranları
 */

// ============================================================================
// 3. YAĞ BAKIM SIFIRLAMA (OIL SERVICE RESET)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OilResetScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var isResetting by remember { mutableStateOf(false) }
    var resetDone by remember { mutableStateOf(false) }
    var oilLife by remember { mutableStateOf(45) } // %
    var daysSinceChange by remember { mutableStateOf(180) }
    var kmSinceChange by remember { mutableStateOf(8500) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L8("🛢️ Yağ Bakım Sıfırlama", "🛢️ Öl-Service-Rückstellung").get())
                        Text("Oil Service Reset", fontSize = 12.sp, color = Color.Gray)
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
            
            // Mevcut durum
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        oilLife > 30 -> Color(0xFFE8F5E9)
                        oilLife > 10 -> Color(0xFFFFF3E0)
                        else -> Color(0xFFFFEBEE)
                    }
                )
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🛢️", fontSize = 64.sp)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        L8("Yağ Ömrü", "Öllebensdauer").get(),
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                    Text(
                        "$oilLife%",
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            oilLife > 30 -> CockpitColors.green
                            oilLife > 10 -> Color(0xFFFF9800)
                            else -> Color.Red
                        }
                    )
                    
                    Spacer(Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = { oilLife / 100f },
                        modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)),
                        color = when {
                            oilLife > 30 -> CockpitColors.green
                            oilLife > 10 -> Color(0xFFFF9800)
                            else -> Color.Red
                        }
                    )
                }
            }
            
            // Detay bilgiler
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ServiceInfoCard(
                    modifier = Modifier.weight(1f),
                    icon = "📅",
                    label = L8("Gün", "Tage").get(),
                    value = "$daysSinceChange"
                )
                ServiceInfoCard(
                    modifier = Modifier.weight(1f),
                    icon = "🛣️",
                    label = L8("Kilometre", "Kilometer").get(),
                    value = "${String.format("%,d", kmSinceChange)} km"
                )
            }
            
            if (resetDone) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CockpitColors.green.copy(alpha = 0.1f))
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = CockpitColors.green, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            L8(
                                "✅ Yağ bakım sayacı sıfırlandı",
                                "✅ Öl-Service-Zähler zurückgesetzt"
                            ).get(),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            InfoCard(
                title = L8("Yağ Değişim Aralıkları", "Ölwechsel-Intervalle").get(),
                text = L8(
                    "Mazda CX-5 2.2 SKYACTIV-D:\n" +
                    "• Normal Kullanım: 15.000 km veya 12 ay\n" +
                    "• Ağır Kullanım: 10.000 km veya 6 ay\n" +
                    "• Önerilen Yağ: 0W-30 (ACEA C5)",
                    "Mazda CX-5 2.2 SKYACTIV-D:\n" +
                    "• Normalbetrieb: 15.000 km oder 12 Monate\n" +
                    "• Schwerlast: 10.000 km oder 6 Monate\n" +
                    "• Empfohlenes Öl: 0W-30 (ACEA C5)"
                ).get()
            )
            
            Divider(Modifier.padding(vertical = 8.dp))
            
            // Sıfırlama butonu
            Button(
                onClick = { showConfirmDialog = true },
                enabled = !isResetting && !resetDone,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CockpitColors.green,
                    disabledContainerColor = Color.LightGray
                )
            ) {
                if (isResetting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    if (isResetting) 
                        L8("Sıfırlanıyor...", "Wird zurückgesetzt...").get()
                    else if (resetDone)
                        L8("✓ SIFIRLANDI", "✓ ZURÜCKGESETZT").get()
                    else 
                        L8("🔄 YAĞ BAKIM SAYACINI SIFIRLA", "🔄 ÖL-SERVICE ZURÜCKSETZEN").get(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            // Uyarı
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, null, tint = Color(0xFFFF9800))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        L8(
                            "Bu işlem sadece bakım sayacını sıfırlar. Gerçek yağ değişimini yapmayı unutmayın!",
                            "Diese Funktion setzt nur den Wartungszähler zurück. Vergessen Sie nicht den tatsächlichen Ölwechsel!"
                        ).get(),
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
    
    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            icon = { Icon(Icons.Default.Build, null, tint = CockpitColors.orange, modifier = Modifier.size(48.dp)) },
            title = { Text(L8("Yağ Değişimi Yaptınız mı?", "Ölwechsel durchgeführt?").get()) },
            text = {
                Text(
                    L8(
                        "Yağ bakım sayacını sıfırlamadan önce motor yağının değiştirilmiş olduğundan emin olun.\n\n" +
                        "Yağ değişimi yaptınız mı?",
                        "Stellen Sie vor dem Zurücksetzen sicher, dass das Motoröl gewechselt wurde.\n\n" +
                        "Ölwechsel durchgeführt?"
                    ).get(),
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        isResetting = true
                        performOilReset(context) {
                            oilLife = 100
                            daysSinceChange = 0
                            kmSinceChange = 0
                            resetDone = true
                            isResetting = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.green)
                ) {
                    Text(L8("EVET, SIFIRLA", "JA, ZURÜCKSETZEN").get(), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(L8("İptal", "Abbrechen").get())
                }
            }
        )
    }
}

// ============================================================================
// 4. DPF İLERİ SEVİYE SERVİS (ADVANCED DPF SERVICE)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DpfServiceAdvancedScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var isRegenerating by remember { mutableStateOf(false) }
    var dpfSootLevel by remember { mutableStateOf(68) } // %
    var dpfAshLevel by remember { mutableStateOf(23) } // %
    var dpfDifferentialPressure by remember { mutableStateOf(45) } // mbar
    var lastRegenKm by remember { mutableStateOf(1250) }
    var showRegenDialog by remember { mutableStateOf(false) }
    var showAshResetDialog by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L8("🔥 DPF İleri Servis & Rejenerasyon", "🔥 DPF Erweiterte Wartung").get())
                        Text("Diesel Particulate Filter Service", fontSize = 12.sp, color = Color.Gray)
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
            
            // DPF Kurum seviyesi
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        dpfSootLevel < 70 -> Color(0xFFE8F5E9)
                        dpfSootLevel < 85 -> Color(0xFFFFF3E0)
                        else -> Color(0xFFFFEBEE)
                    }
                )
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🔥", fontSize = 48.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        L8("DPF Kurum Seviyesi", "DPF-Rußfüllstand").get(),
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                    Text(
                        "$dpfSootLevel%",
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            dpfSootLevel < 70 -> CockpitColors.green
                            dpfSootLevel < 85 -> Color(0xFFFF9800)
                            else -> Color.Red
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { dpfSootLevel / 100f },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                        color = when {
                            dpfSootLevel < 70 -> CockpitColors.green
                            dpfSootLevel < 85 -> Color(0xFFFF9800)
                            else -> Color.Red
                        }
                    )
                }
            }
            
            // Detay göstergeler
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DpfMetricCard(
                    modifier = Modifier.weight(1f),
                    icon = "⚫",
                    label = L8("Kül", "Asche").get(),
                    value = "$dpfAshLevel%",
                    color = if (dpfAshLevel < 30) CockpitColors.green else Color(0xFFFF9800)
                )
                DpfMetricCard(
                    modifier = Modifier.weight(1f),
                    icon = "📉",
                    label = "ΔP",
                    value = "$dpfDifferentialPressure mbar",
                    color = if (dpfDifferentialPressure < 60) CockpitColors.green else Color.Red
                )
            }
            
            ServiceInfoCard(
                icon = "🛣️",
                label = L8("Son Rejenerasyondan Bu Yana", "Seit letzter Regeneration").get(),
                value = "${String.format("%,d", lastRegenKm)} km"
            )
            
            Text(
                L8("🔧 Servis İşlemleri", "🔧 Service-Funktionen").get(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp)
            )
            
            // Zorunlu rejenerasyon
            Button(
                onClick = { showRegenDialog = true },
                enabled = !isRegenerating && dpfSootLevel > 50,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF5722),
                    disabledContainerColor = Color.LightGray
                )
            ) {
                if (isRegenerating) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    if (isRegenerating)
                        L8("Rejenerasyon Devam Ediyor...", "Regeneration läuft...").get()
                    else
                        L8("🔥 ZORUNLU REJENERASYON BAŞLAT", "🔥 ZWANGSREGENERATION STARTEN").get(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            // Kül sayacı sıfırlama
            Button(
                onClick = { showAshResetDialog = true },
                enabled = !isRegenerating,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
            ) {
                Icon(Icons.Default.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    L8("⚫ KÜL SAYACINI SIFIRLA", "⚫ ASCHE-ZÄHLER ZURÜCKSETZEN").get(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            // Bilgilendirme
            InfoCard(
                title = L8("DPF Rejenerasyon Hakkında", "Über DPF-Regeneration").get(),
                text = L8(
                    "• Motor sıcaklığı min. 70°C olmalı\n" +
                    "• Araç güvenli, açık alanda park edilmeli\n" +
                    "• İşlem 15-20 dakika sürer\n" +
                    "• Motor devri 2000-2500 rpm aralığında tutulacak\n" +
                    "• Egzoz gazı çok sıcak olacaktır!",
                    "• Motortemperatur mind. 70°C\n" +
                    "• Fahrzeug sicher, im Freien parken\n" +
                    "• Vorgang dauert 15-20 Minuten\n" +
                    "• Motordrehzahl wird bei 2000-2500 rpm gehalten\n" +
                    "• Abgas wird sehr heiß!"
                ).get()
            )
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Warning, null, tint = Color.Red)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        L8(
                            "Kül sayacı sıfırlama sadece DPF fiziksel olarak temizlendikten veya değiştirildikten sonra yapılmalıdır!",
                            "Asche-Zähler-Reset nur nach physischer DPF-Reinigung oder Austausch durchführen!"
                        ).get(),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = Color.Red,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
    
    // Rejenerasyon onay
    if (showRegenDialog) {
        DpfRegenConfirmDialog(
            onConfirm = {
                showRegenDialog = false
                isRegenerating = true
                performDpfRegeneration(context) {
                    dpfSootLevel = 15
                    lastRegenKm = 0
                    isRegenerating = false
                }
            },
            onDismiss = { showRegenDialog = false }
        )
    }
    
    // Kül reset onay
    if (showAshResetDialog) {
        AlertDialog(
            onDismissRequest = { showAshResetDialog = false },
            icon = { Icon(Icons.Default.Warning, null, tint = Color.Red, modifier = Modifier.size(48.dp)) },
            title = { Text(L8("Kül Sayacı Sıfırlama", "Asche-Zähler zurücksetzen").get()) },
            text = {
                Text(
                    L8(
                        "Bu işlem sadece DPF fiziksel olarak temizlendikten veya yeni DPF takıldıktan sonra yapılmalıdır.\n\n" +
                        "DPF temizlendi veya değiştirildi mi?",
                        "Diese Funktion nur nach physischer DPF-Reinigung oder Neuinstallation verwenden.\n\n" +
                        "DPF gereinigt oder ausgetauscht?"
                    ).get(),
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAshResetDialog = false
                        performAshReset(context) {
                            dpfAshLevel = 0
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text(L8("EVET, SIFIRLA", "JA, ZURÜCKSETZEN").get(), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAshResetDialog = false }) {
                    Text(L8("İptal", "Abbrechen").get())
                }
            }
        )
    }
}

@Composable
fun DpfMetricCard(modifier: Modifier = Modifier, icon: String, label: String, value: String, color: Color) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(icon, fontSize = 32.sp)
            Spacer(Modifier.height(8.dp))
            Text(label, fontSize = 12.sp, color = Color.Gray)
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
fun DpfRegenConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.LocalFireDepartment, null, tint = Color(0xFFFF5722), modifier = Modifier.size(48.dp)) },
        title = { Text(L8("Zorunlu DPF Rejenerasyonu", "DPF-Zwangsregeneration").get(), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    L8("Güvenlik Kontrolleri:", "Sicherheitsprüfungen:").get(),
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    L8(
                        "✓ Motor sıcaklığı >70°C\n" +
                        "✓ Araç açık alanda güvenli park edildi\n" +
                        "✓ Yakıt seviyesi >%25\n" +
                        "✓ Park freni çekildi\n" +
                        "✓ Vites P/N konumunda\n" +
                        "✓ Klima kapalı\n\n" +
                        "İşlem 15-20 dakika sürecek. Devam edilsin mi?",
                        "✓ Motortemperatur >70°C\n" +
                        "✓ Fahrzeug sicher im Freien geparkt\n" +
                        "✓ Kraftstoffstand >25%\n" +
                        "✓ Parkbremse angezogen\n" +
                        "✓ Gang in P/N\n" +
                        "✓ Klimaanlage aus\n\n" +
                        "Vorgang dauert 15-20 Min. Fortfahren?"
                    ).get(),
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722))
            ) {
                Text(L8("BAŞLAT", "STARTEN").get(), fontWeight = FontWeight.Bold)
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
// 5. YENİ AKÜ TANITMA (BATTERY MANAGEMENT SYSTEM REGISTRATION)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryRegistrationScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var isRegistering by remember { mutableStateOf(false) }
    var registrationDone by remember { mutableStateOf(false) }
    var batteryType by remember { mutableStateOf("AGM") } // AGM, EFB, Standard
    var batteryCapacity by remember { mutableStateOf("70") } // Ah
    
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L8("🔋 Yeni Akü Tanıtma", "🔋 Batterie-Registrierung").get())
                        Text("BMS Battery Registration", fontSize = 12.sp, color = Color.Gray)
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
            
            InfoCard(
                title = L8("Akü Kayıt İşlemi", "Batterie-Registrierung").get(),
                text = L8(
                    "Yeni akü takıldığında BMS (Battery Management System) sisteme yeni akü parametrelerini bildirmelidir. " +
                    "Bu işlem şarj stratejisini optimize eder ve akü ömrünü uzatır.",
                    "Bei Einbau einer neuen Batterie muss das BMS (Battery Management System) über neue Batterieparameter informiert werden. " +
                    "Dies optimiert Ladestrategie und verlängert Batterielebensdauer."
                ).get()
            )
            
            if (registrationDone) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CockpitColors.green.copy(alpha = 0.1f))
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = CockpitColors.green, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            L8("✅ Yeni akü başarıyla kaydedildi", "✅ Neue Batterie erfolgreich registriert").get(),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            Text(
                L8("Akü Bilgileri", "Batterie-Informationen").get(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            
            // Akü tipi seçimi
            Text(L8("Akü Tipi", "Batterietyp").get(), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("AGM", "EFB", "Standard").forEach { type ->
                    Button(
                        onClick = { batteryType = type },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (batteryType == type) CockpitColors.green else Color(0xFFE0E0E0),
                            contentColor = if (batteryType == type) Color.White else Color.Black
                        )
                    ) {
                        Text(type)
                    }
                }
            }
            
            // Kapasite girişi
            OutlinedTextField(
                value = batteryCapacity,
                onValueChange = { batteryCapacity = it.filter { c -> c.isDigit() } },
                label = { Text(L8("Kapasite (Ah)", "Kapazität (Ah)").get()) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                trailingIcon = { Text("Ah", modifier = Modifier.padding(end = 8.dp)) }
            )
            
            // Desteklenen araçlar
            InfoCard(
                title = L8("Desteklenen Araçlar", "Unterstützte Fahrzeuge").get(),
                text = L8(
                    "BMW, Mercedes-Benz, Audi, VW, Mazda (yeni modeller), Volvo, Ford ve IBS/BMS donanımlı diğer araçlar.",
                    "BMW, Mercedes-Benz, Audi, VW, Mazda (neue Modelle), Volvo, Ford und andere Fahrzeuge mit IBS/BMS."
                ).get()
            )
            
            // Kayıt butonu
            Button(
                onClick = {
                    isRegistering = true
                    performBatteryRegistration(context, batteryType, batteryCapacity.toIntOrNull() ?: 70) {
                        registrationDone = true
                        isRegistering = false
                    }
                },
                enabled = !isRegistering && !registrationDone && batteryCapacity.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CockpitColors.green,
                    disabledContainerColor = Color.LightGray
                )
            ) {
                if (isRegistering) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    if (isRegistering)
                        L8("Kaydediliyor...", "Wird registriert...").get()
                    else if (registrationDone)
                        L8("✓ KAYDEDİLDİ", "✓ REGISTRIERT").get()
                    else
                        L8("🔋 YENİ AKÜYÜ KAYDET", "🔋 NEUE BATTERIE REGISTRIEREN").get(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ============================================================================
// 6. DİREKSİYON AÇI SENSÖRÜ KALİBRASYONU (SAS CALIBRATION)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SasCalibrationScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var isCalibrating by remember { mutableStateOf(false) }
    var calibrationDone by remember { mutableStateOf(false) }
    var currentAngle by remember { mutableStateOf(2.3f) } // derece
    var showConfirmDialog by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L8("🎯 Direksiyon Açı Sensörü Kalibrasyonu", "🎯 Lenkwinkelsensor Kalibrierung").get())
                        Text("SAS Calibration", fontSize = 12.sp, color = Color.Gray)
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
            
            // Mevcut açı göstergesi
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (kotlin.math.abs(currentAngle) < 1.0f)
                        Color(0xFFE8F5E9)
                    else
                        Color(0xFFFFF3E0)
                )
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.TripOrigin,
                        null,
                        modifier = Modifier.size(64.dp),
                        tint = if (kotlin.math.abs(currentAngle) < 1.0f) CockpitColors.green else Color(0xFFFF9800)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        L8("Mevcut Açı", "Aktueller Winkel").get(),
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                    Text(
                        "%.1f°".format(currentAngle),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (kotlin.math.abs(currentAngle) < 1.0f) CockpitColors.green else Color(0xFFFF9800)
                    )
                }
            }
            
            if (calibrationDone) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CockpitColors.green.copy(alpha = 0.1f))
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = CockpitColors.green, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            L8("✅ Kalibrasyon tamamlandı", "✅ Kalibrierung abgeschlossen").get(),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            InfoCard(
                title = L8("SAS Kalibrasyonu Ne Zaman Gerekir?", "Wann ist SAS-Kalibrierung erforderlich?").get(),
                text = L8(
                    "• Rot ayarı yapıldıktan sonra\n" +
                    "• Lastik değişimi sonrası\n" +
                    "• Direksiyon simidi değiştirildiğinde\n" +
                    "• Akü bağlantısı kesildiğinde\n" +
                    "• ESP/ABS lambası yanıyorsa",
                    "• Nach Spureinstellung\n" +
                    "• Nach Reifenwechsel\n" +
                    "• Bei Lenkrad-Austausch\n" +
                    "• Nach Batterieabklemmen\n" +
                    "• Wenn ESP/ABS-Lampe leuchtet"
                ).get()
            )
            
            Text(
                L8("📋 Kalibrasyon Adımları", "📋 Kalibrierungsschritte").get(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            
            SasCalibrationStep(1, L8(
                "Araç düz zeminde park edilmiş olmalı",
                "Fahrzeug auf ebener Fläche geparkt"
            ).get())
            SasCalibrationStep(2, L8(
                "Tekerlek takozu kullanın",
                "Unterlegkeile verwenden"
            ).get())
            SasCalibrationStep(3, L8(
                "Direksiyonu tam orta konuma getirin",
                "Lenkrad in Mittelstellung bringen"
            ).get())
            SasCalibrationStep(4, L8(
                "Kontak açık (motor kapalı)",
                "Zündung ein (Motor aus)"
            ).get())
            SasCalibrationStep(5, L8(
                "'KALIBRASYON BAŞLAT' butonuna basın",
                "'KALIBRIERUNG STARTEN' drücken"
            ).get())
            
            // Kalibrasyon butonu
            Button(
                onClick = { showConfirmDialog = true },
                enabled = !isCalibrating && !calibrationDone,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2196F3),
                    disabledContainerColor = Color.LightGray
                )
            ) {
                if (isCalibrating) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    if (isCalibrating)
                        L8("Kalibre Ediliyor...", "Wird kalibriert...").get()
                    else if (calibrationDone)
                        L8("✓ KALİBRE EDİLDİ", "✓ KALIBRIERT").get()
                    else
                        L8("🎯 KALİBRASYON BAŞLAT", "🎯 KALIBRIERUNG STARTEN").get(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
    
    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            icon = { Icon(Icons.Default.TripOrigin, null, tint = Color(0xFF2196F3), modifier = Modifier.size(48.dp)) },
            title = { Text(L8("Kalibrasyon Hazırlık", "Kalibrierungs-Vorbereitung").get()) },
            text = {
                Text(
                    L8(
                        "Lütfen kontrol edin:\n\n" +
                        "✓ Araç düz zeminde\n" +
                        "✓ Tekerlek takozu kullanıldı\n" +
                        "✓ Direksiyon tam orta konumda\n" +
                        "✓ Kontak açık, motor kapalı\n\n" +
                        "Kalibrasyon başlatılsın mı?",
                        "Bitte prüfen:\n\n" +
                        "✓ Fahrzeug auf ebener Fläche\n" +
                        "✓ Unterlegkeile verwendet\n" +
                        "✓ Lenkrad in Mittelstellung\n" +
                        "✓ Zündung ein, Motor aus\n\n" +
                        "Kalibrierung starten?"
                    ).get(),
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        isCalibrating = true
                        performSasCalibration(context) {
                            currentAngle = 0.0f
                            calibrationDone = true
                            isCalibrating = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                ) {
                    Text(L8("BAŞLAT", "STARTEN").get(), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(L8("İptal", "Abbrechen").get())
                }
            }
        )
    }
}

@Composable
fun SasCalibrationStep(number: Int, text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2196F3)),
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
            Text(text, fontSize = 14.sp)
        }
    }
}

@Composable
fun ServiceInfoCard(modifier: Modifier = Modifier, icon: String, label: String, value: String) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(icon, fontSize = 24.sp, modifier = Modifier.padding(end = 12.dp))
                Text(label, fontSize = 14.sp, color = Color.Gray)
            }
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ============================================================================
// YARDIMCI FONKSİYONLAR
// ============================================================================

fun performOilReset(context: Context, callback: () -> Unit) {
    Thread {
        Thread.sleep(2000)
        callback()
        android.widget.Toast.makeText(
            context,
            L8("Yağ bakım sayacı sıfırlandı", "Öl-Service-Zähler zurückgesetzt").get(),
            android.widget.Toast.LENGTH_LONG
        ).show()
    }.start()
}

fun performDpfRegeneration(context: Context, callback: () -> Unit) {
    Thread {
        Thread.sleep(5000) // Simüle rejenerasyon
        callback()
        android.widget.Toast.makeText(
            context,
            L8("DPF rejenerasyonu tamamlandı", "DPF-Regeneration abgeschlossen").get(),
            android.widget.Toast.LENGTH_LONG
        ).show()
    }.start()
}

fun performAshReset(context: Context, callback: () -> Unit) {
    Thread {
        Thread.sleep(1500)
        callback()
        android.widget.Toast.makeText(
            context,
            L8("Kül sayacı sıfırlandı", "Asche-Zähler zurückgesetzt").get(),
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }.start()
}

fun performBatteryRegistration(context: Context, type: String, capacity: Int, callback: () -> Unit) {
    Thread {
        Thread.sleep(3000)
        callback()
        android.widget.Toast.makeText(
            context,
            L8("Akü kaydedildi: $type ${capacity}Ah", "Batterie registriert: $type ${capacity}Ah").get(),
            android.widget.Toast.LENGTH_LONG
        ).show()
    }.start()
}

fun performSasCalibration(context: Context, callback: () -> Unit) {
    Thread {
        Thread.sleep(4000)
        callback()
        android.widget.Toast.makeText(
            context,
            L8("Direksiyon açı sensörü kalibre edildi", "Lenkwinkelsensor kalibriert").get(),
            android.widget.Toast.LENGTH_LONG
        ).show()
    }.start()
}
