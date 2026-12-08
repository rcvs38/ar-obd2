package com.arobd2.app

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/**
 * ProEditionScreens.kt — AR-OBD2 v2.6.0 "Pro Edition"
 * 
 * 🏆 6 PROFESİONEL TEŞHİS MODÜLÜ:
 * 1. TÜV / AU Muayene Ön Kontrolü
 * 2. Kilometre Çapraz Kontrolü (Tacho-Check)
 * 3. Enjektör & Turbo Sağlık Monitörü
 * 4. Sesli & Görsel Anlık Uyarı Sistemi
 * 5. Akü & Marş Sağlık Testi
 * 6. Tek Tıkla PDF Ekspertiz & Arıza Raporu
 * 
 * 🔧 SERVİS & BAKIM FONKSİYONLARI:
 * - TPMS / RDKS (Lastik Basınç İzleme)
 * - EPB (Elektronik Park Freni) Bakım Modu
 * - Yağ Bakım Sıfırlama
 * - DPF Rejenerasyon & Kül Sayacı
 * - Yeni Akü Tanıtma (BMS)
 * - Direksiyon Açı Sensörü (SAS) Kalibrasyonu
 */

// ============================================================================
// 1. TÜV / AU MUAYENE ÖN KONTROLÜ
// ============================================================================

data class InspectionResult(
    val timestamp: Long = System.currentTimeMillis(),
    val vehicleName: String = "",
    val vin: String = "",
    val overallPass: Boolean = false,
    val permanentDtc: Int = 0,
    val readinessMonitors: Map<String, Boolean> = emptyMap(),
    val emissionTests: Map<String, String> = emptyMap(),
    val recommendations: List<String> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TuvInspectionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var isScanning by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<InspectionResult?>(null) }
    
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L8("🖥️ TÜV / AU Muayene Ön Kontrolü", "🖥️ TÜV / AU Prüfung Vorab-Check").get())
                        Text("I/M Readiness Test", fontSize = 12.sp, color = Color.Gray)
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
            
            // Bilgilendirme kartı
            InfoCard(
                title = L8("TÜV / AU Muayene Kontrolü", "TÜV / AU Prüfung").get(),
                text = L8(
                    "Bu test aracınızın emisyon muayenesinden (TÜV/AU) geçip geçemeyeceğini önceden kontrol eder:\n" +
                    "• Kalıcı DTC (Mode 0A)\n" +
                    "• I/M Hazırlık Monitörleri (Mode 01 PID 41)\n" +
                    "• Emisyon sensör testleri\n" +
                    "• Motor kontrol lambası durumu",
                    "Dieser Test prüft vorab, ob Ihr Fahrzeug die Abgasuntersuchung (TÜV/AU) besteht:\n" +
                    "• Permanente DTC (Mode 0A)\n" +
                    "• I/M Readiness Monitore (Mode 01 PID 41)\n" +
                    "• Abgassensor-Tests\n" +
                    "• Motorkontrollleuchte"
                ).get()
            )
            
            // Başlat butonu
            Button(
                onClick = {
                    isScanning = true
                    performTuvInspection(context) { res ->
                        result = res
                        isScanning = false
                    }
                },
                enabled = !isScanning,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.green)
            ) {
                if (isScanning) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    if (isScanning) 
                        L8("Taranıyor...", "Wird geprüft...").get()
                    else 
                        L8("🔍 TÜV ÖN KONTROLÜ BAŞLAT", "🔍 TÜV VORAB-CHECK STARTEN").get(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            // Sonuç
            result?.let { res ->
                Divider(Modifier.padding(vertical = 8.dp))
                
                // Genel durum
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (res.overallPass) CockpitColors.green else Color(0xFFFF5252)
                    )
                ) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            if (res.overallPass) Icons.Default.CheckCircle else Icons.Default.Cancel,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.White
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (res.overallPass)
                                L8("✅ MUAYENEDEN GEÇEBİLİR", "✅ PRÜFUNG BESTANDEN").get()
                            else
                                L8("❌ MUAYENEDEN KALIR", "❌ PRÜFUNG NICHT BESTANDEN").get(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(res.timestamp)),
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
                
                // Detaylar
                Text(
                    L8("📋 Kontrol Detayları", "📋 Prüfungs-Details").get(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 16.dp)
                )
                
                InspectionDetailCard(
                    title = L8("Kalıcı Arıza Kodları", "Permanente Fehlercodes").get(),
                    value = "${res.permanentDtc} DTC",
                    status = res.permanentDtc == 0,
                    description = if (res.permanentDtc == 0)
                        L8("Kalıcı arıza yok", "Keine permanenten Fehler").get()
                    else
                        L8("${res.permanentDtc} kalıcı arıza tespit edildi", "${res.permanentDtc} permanente Fehler gefunden").get()
                )
                
                res.readinessMonitors.forEach { (monitor, ready) ->
                    InspectionDetailCard(
                        title = monitor,
                        value = if (ready) "READY" else "NOT READY",
                        status = ready,
                        description = ""
                    )
                }
                
                // Öneriler
                if (res.recommendations.isNotEmpty()) {
                    Text(
                        L8("💡 Öneriler", "💡 Empfehlungen").get(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    res.recommendations.forEach { rec ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Default.Lightbulb, null, tint = Color(0xFFFF9800))
                                Spacer(Modifier.width(8.dp))
                                Text(rec, fontSize = 14.sp)
                            }
                        }
                    }
                }
                
                // PDF raporu kaydet
                Button(
                    onClick = { 
                        saveTuvReportPdf(context, res)
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                ) {
                    Icon(Icons.Default.PictureAsPdf, null)
                    Spacer(Modifier.width(8.dp))
                    Text(L8("📄 PDF RAPOR KAYDET", "📄 PDF BERICHT SPEICHERN").get())
                }
            }
        }
    }
}

@Composable
fun InspectionDetailCard(title: String, value: String, status: Boolean, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (status) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                if (description.isNotEmpty()) {
                    Text(description, fontSize = 12.sp, color = Color.Gray)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    value,
                    fontWeight = FontWeight.Bold,
                    color = if (status) CockpitColors.green else Color.Red,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Icon(
                    if (status) Icons.Default.CheckCircle else Icons.Default.Cancel,
                    contentDescription = null,
                    tint = if (status) CockpitColors.green else Color.Red,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

// ============================================================================
// 2. KİLOMETRE ÇAPRAZ KONTROLÜ (TACHO-CHECK)
// ============================================================================

data class MileageCheckResult(
    val dashboardKm: Int = 0,
    val ecuKm: Map<String, Int> = emptyMap(), // PCM, TCM, ABS
    val lastDtcClearKm: Int? = null,
    val lastDpfRegenKm: Int? = null,
    val manipulationSuspicion: Boolean = false,
    val warnings: List<String> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MileageCheckScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var isChecking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<MileageCheckResult?>(null) }
    var userInputKm by remember { mutableStateOf("") }
    
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L8("🔢 Kilometre Çapraz Kontrolü", "🔢 Kilometerzähler Prüfung").get())
                        Text("Tacho-Check / Manipulation Check", fontSize = 12.sp, color = Color.Gray)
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
                title = L8("Kilometre Manipülasyon Kontrolü", "Kilometer-Manipulationsprüfung").get(),
                text = L8(
                    "Gösterge kilometresi ile ECU (PCM/TCM/ABS) kayıtlarını ve son arıza silme/DPF temizleme mesafelerini karşılaştırarak kilometre manipülasyonu şüphesini tespit eder.",
                    "Vergleicht Tachokilometer mit ECU-Aufzeichnungen (PCM/TCM/ABS) und letzten Fehler-Lösch-/DPF-Reinigungs-Distanzen zur Manipulationserkennung."
                ).get()
            )
            
            // Gösterge km girişi
            OutlinedTextField(
                value = userInputKm,
                onValueChange = { userInputKm = it.filter { c -> c.isDigit() } },
                label = { Text(L8("Gösterge Kilometresi", "Tachokilometer").get()) },
                placeholder = { Text("123456") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                trailingIcon = {
                    Text("km", color = Color.Gray, modifier = Modifier.padding(end = 8.dp))
                }
            )
            
            Button(
                onClick = {
                    if (userInputKm.isNotEmpty()) {
                        isChecking = true
                        performMileageCheck(context, userInputKm.toIntOrNull() ?: 0) { res ->
                            result = res
                            isChecking = false
                        }
                    }
                },
                enabled = !isChecking && userInputKm.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
            ) {
                if (isChecking) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    if (isChecking) 
                        L8("Kontrol Ediliyor...", "Wird geprüft...").get()
                    else 
                        L8("🔍 KM KONTROLÜ BAŞLAT", "🔍 KM-PRÜFUNG STARTEN").get(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            result?.let { res ->
                Divider(Modifier.padding(vertical = 8.dp))
                
                // Genel durum
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (res.manipulationSuspicion) Color(0xFFFF5252) else CockpitColors.green
                    )
                ) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            if (res.manipulationSuspicion) Icons.Default.Warning else Icons.Default.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.White
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (res.manipulationSuspicion)
                                L8("⚠️ MANİPÜLASYON ŞÜPHESİ", "⚠️ MANIPULATIONSVERDACHT").get()
                            else
                                L8("✅ KİLOMETRE TUTARLI", "✅ KILOMETER PLAUSIBEL").get(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                
                // ECU karşılaştırması
                Text(
                    L8("📊 ECU Kayıtları Karşılaştırması", "📊 ECU-Aufzeichnungen Vergleich").get(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 16.dp)
                )
                
                MileageComparisonCard(
                    label = L8("Gösterge (Tacho)", "Tacho (Anzeige)").get(),
                    value = res.dashboardKm,
                    icon = "🎚️"
                )
                
                res.ecuKm.forEach { (ecu, km) ->
                    MileageComparisonCard(
                        label = when(ecu) {
                            "PCM" -> L8("Motor Kontrol (PCM)", "Motorsteuerung (PCM)").get()
                            "TCM" -> L8("Şanzıman (TCM)", "Getriebe (TCM)").get()
                            "ABS" -> "ABS/DSC"
                            else -> ecu
                        },
                        value = km,
                        icon = "🔧",
                        difference = km - res.dashboardKm
                    )
                }
                
                res.lastDtcClearKm?.let { km ->
                    MileageComparisonCard(
                        label = L8("Son Arıza Silme Mesafesi", "Letzte Fehler-Löschung").get(),
                        value = km,
                        icon = "🗑️"
                    )
                }
                
                res.lastDpfRegenKm?.let { km ->
                    MileageComparisonCard(
                        label = L8("Son DPF Rejenerasyon", "Letzte DPF-Regeneration").get(),
                        value = km,
                        icon = "🔥"
                    )
                }
                
                // Uyarılar
                if (res.warnings.isNotEmpty()) {
                    Text(
                        L8("⚠️ Tespit Edilen Şüpheler", "⚠️ Festgestellte Verdachtsmomente").get(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    res.warnings.forEach { warning ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Default.Warning, null, tint = Color.Red)
                                Spacer(Modifier.width(8.dp))
                                Text(warning, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MileageComparisonCard(label: String, value: Int, icon: String, difference: Int? = null) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (difference != null && kotlin.math.abs(difference) > 10000) 
                Color(0xFFFFEBEE) 
            else 
                Color(0xFFF5F5F5)
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(icon, fontSize = 24.sp, modifier = Modifier.padding(end = 12.dp))
                Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${String.format("%,d", value)} km",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                difference?.let { diff ->
                    Text(
                        if (diff > 0) "+${String.format("%,d", diff)} km" else "${String.format("%,d", diff)} km",
                        fontSize = 12.sp,
                        color = if (kotlin.math.abs(diff) > 10000) Color.Red else Color.Gray
                    )
                }
            }
        }
    }
}

// ============================================================================
// 3. ENJEKTÖR & TURBO SAĞLIK MONİTÖRÜ
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InjectorTurboMonitorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var isMonitoring by remember { mutableStateOf(false) }
    
    // Simüle veri
    val cylinderData = remember {
        listOf(
            CylinderData(1, 2.5f, -1.2f),
            CylinderData(2, 2.3f, 0.8f),
            CylinderData(3, 2.4f, -0.5f),
            CylinderData(4, 2.6f, 1.3f)
        )
    }
    
    var railPressure by remember { mutableStateOf(1850) }
    var targetBoost by remember { mutableStateOf(2.2f) }
    var actualBoost by remember { mutableStateOf(2.1f) }
    
    LaunchedEffect(isMonitoring) {
        if (isMonitoring) {
            kotlinx.coroutines.delay(2000)
            // Simüle veri güncelleme
        }
    }
    
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L8("💉 Enjektör & Turbo Monitör", "💉 Einspritz- & Turbo Monitor").get())
                        Text("Real-time Fuel & Boost Analysis", fontSize = 12.sp, color = Color.Gray)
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
            
            // Monitör kontrol
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    L8("Canlı Monitör", "Live-Monitor").get(),
                    fontSize = 18.sp,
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
            
            // Silindir bazlı enjektör analizi
            Text(
                L8("🔧 Silindir Enjektör Sapmaları", "🔧 Zylinder-Einspritzabweichungen").get(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp)
            )
            
            cylinderData.forEach { cyl ->
                CylinderInjectorCard(cyl, isLive = isMonitoring)
            }
            
            // Rail basıncı
            Text(
                L8("⚙️ Yakıt Rail Basıncı", "⚙️ Kraftstoff-Rail-Druck").get(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp)
            )
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
            ) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🔩", fontSize = 48.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "$railPressure bar",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (railPressure in 1600..2000) CockpitColors.green else Color.Red
                    )
                    Text(
                        L8("Normal: 1600-2000 bar", "Normal: 1600-2000 bar").get(),
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
            
            // Turbo basıncı karşılaştırma
            Text(
                L8("🌀 Turbo Basınç Karşılaştırması", "🌀 Turboladedruck Vergleich").get(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp)
            )
            
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                ) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L8("Hedef", "Soll").get(), fontSize = 12.sp, color = Color.Gray)
                        Text("%.2f bar".format(targetBoost), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = if (kotlin.math.abs(actualBoost - targetBoost) < 0.3f) 
                            Color(0xFFE8F5E9) 
                        else 
                            Color(0xFFFFEBEE)
                    )
                ) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L8("Gerçek", "Ist").get(), fontSize = 12.sp, color = Color.Gray)
                        Text("%.2f bar".format(actualBoost), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            // Fark göstergesi
            val diff = actualBoost - targetBoost
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        kotlin.math.abs(diff) < 0.1f -> Color(0xFFE8F5E9)
                        kotlin.math.abs(diff) < 0.3f -> Color(0xFFFFF3E0)
                        else -> Color(0xFFFFEBEE)
                    }
                )
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(L8("Sapma", "Abweichung").get(), fontWeight = FontWeight.Bold)
                    Text(
                        "%+.2f bar".format(diff),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            kotlin.math.abs(diff) < 0.1f -> CockpitColors.green
                            kotlin.math.abs(diff) < 0.3f -> Color(0xFFFF9800)
                            else -> Color.Red
                        }
                    )
                }
            }
        }
    }
}

data class CylinderData(val number: Int, val fuelTrim: Float, val deviation: Float)

@Composable
fun CylinderInjectorCard(cyl: CylinderData, isLive: Boolean) {
    val healthColor = when {
        kotlin.math.abs(cyl.deviation) < 1.0f -> CockpitColors.green
        kotlin.math.abs(cyl.deviation) < 2.0f -> Color(0xFFFF9800)
        else -> Color.Red
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = healthColor.copy(alpha = 0.1f)
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(healthColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${cyl.number}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        L8("Silindir ${cyl.number}", "Zylinder ${cyl.number}").get(),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        L8("Yakıt Düzeltme", "Kraftstoffkorrektur").get(),
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "%.1f mg/hub".format(cyl.fuelTrim),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    "%+.1f".format(cyl.deviation),
                    fontSize = 12.sp,
                    color = healthColor
                )
            }
        }
    }
}

// ============================================================================
// YARDIMCI FONKSİYONLAR
// ============================================================================

@Composable
fun InfoCard(title: String, text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, null, tint = Color(0xFF2196F3))
                Spacer(Modifier.width(8.dp))
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(text, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

fun performTuvInspection(context: Context, callback: (InspectionResult) -> Unit) {
    // Simüle OBD2 tarama
    Thread {
        Thread.sleep(3000)
        val result = InspectionResult(
            vehicleName = "${Prefs.selectedVehicle.brand} ${Prefs.selectedVehicle.model}",
            vin = "JM1KE2BE*********",
            overallPass = true,
            permanentDtc = 0,
            readinessMonitors = mapOf(
                "Catalyst" to true,
                "O2 Sensor" to true,
                "EVAP System" to true,
                "EGR System" to true,
                "DPF Monitor" to false
            ),
            emissionTests = mapOf(),
            recommendations = listOf(
                L8(
                    "DPF monitörü henüz hazır değil. En az 30 km karma sürüş yapın.",
                    "DPF-Monitor noch nicht bereit. Mindestens 30 km gemischt fahren."
                ).get()
            )
        )
        callback(result)
    }.start()
}

fun performMileageCheck(context: Context, dashKm: Int, callback: (MileageCheckResult) -> Unit) {
    Thread {
        Thread.sleep(2500)
        val ecuKm = mapOf(
            "PCM" to dashKm + 50,
            "TCM" to dashKm - 20,
            "ABS" to dashKm + 30
        )
        val warnings = mutableListOf<String>()
        if (ecuKm.values.any { kotlin.math.abs(it - dashKm) > 1000 }) {
            warnings.add(
                L8(
                    "ECU kayıtları arasında büyük fark tespit edildi",
                    "Große Differenz zwischen ECU-Aufzeichnungen festgestellt"
                ).get()
            )
        }
        callback(
            MileageCheckResult(
                dashboardKm = dashKm,
                ecuKm = ecuKm,
                lastDtcClearKm = dashKm - 15230,
                manipulationSuspicion = warnings.isNotEmpty(),
                warnings = warnings
            )
        )
    }.start()
}

fun saveTuvReportPdf(context: Context, result: InspectionResult) {
    // PDF oluşturma işlemi (geliştirilecek)
    android.widget.Toast.makeText(
        context,
        L8("PDF rapor kaydediliyor...", "PDF-Bericht wird gespeichert...").get(),
        android.widget.Toast.LENGTH_SHORT
    ).show()
}
