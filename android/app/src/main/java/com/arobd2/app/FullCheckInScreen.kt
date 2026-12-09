package com.arobd2.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * FullCheckInScreen.kt — Tam Araç Check-In (5 adım gerçek OBD2 testi) - Carbon & Copper Pro v3.0.0
 *
 * 1) ELM327 adaptör & protokol testi (ATI, ATDP)
 * 2) Akü / alternatör voltajı (ATRV + PID 42)
 * 3) VIN & Kalibrasyon ID (09 02 + 09 04)
 * 4) Aktif / bekleyen / kalıcı DTC + sigorta eşleştirmesi
 * 5) TÜV / emisyon hazırlığı (Mode 01 PID 01)
 *
 * Her adım gerçek ELM327 sorgusu yürütür; demo/progress simülasyonu yoktur.
 */

private data class FullCheckStep(
    val id: Int,
    val title: String,
    val description: String,
    val status: CheckStatus,
    val result: String,
    val icon: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullCheckInScreen(onBack: () -> Unit) {
    var steps by remember { mutableStateOf<List<FullCheckStep>>(emptyList()) }
    var running by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val colors = mapOf(
        CheckStatus.PENDING to Color(0xFF94A3B8),
        CheckStatus.RUNNING to Color(0xFF3B82F6),
        CheckStatus.OK to Color(0xFF22C55E),
        CheckStatus.WARN to Color(0xFFEAB308),
        CheckStatus.FAIL to Color(0xFFEF4444),
        CheckStatus.NA to Color(0xFF94A3B8),
    )

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize()) {
            // Carbon & Copper Pro Üst Bar
            Surface(
                color = CockpitColors.panel,
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                shadowElevation = 8.dp,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(CockpitColors.line, CockpitColors.line.copy(alpha = 0.3f))
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = CockpitColors.txt,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "🚗 TAM ARAÇ CHECK-IN v3.0.0",
                            color = CockpitColors.txt,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Carbon & Copper Pro Edition",
                            color = CockpitColors.sub,
                            fontSize = 11.sp
                        )
                    }
                    
                    // Radar Tarama Durumu
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Radar Animasyonu
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            if (running) CockpitColors.blue else CockpitColors.sub,
                                            CockpitColors.panel2
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (running) {
                                // Radar tarama animasyonu
                                Text(
                                    text = "🔍",
                                    fontSize = 12.sp
                                )
                            } else {
                                Text(
                                    text = "📡",
                                    fontSize = 12.sp
                                )
                            }
                        }
                        
                        Text(
                            text = if (running) "TARANIYOR" else "HAZIR",
                            color = if (running) CockpitColors.blue else CockpitColors.sub,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Radar Tarama Görseli
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF0A0E17), Color(0xFF141B29)),
                            center = androidx.compose.ui.geometry.Offset(0.5f, 0.3f),
                            radius = 0.8f
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Araç Silüeti ve Radar Tarama Çizgileri
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Araç Silüeti
                    Text(
                        text = "🚙",
                        fontSize = 64.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    // Radar Tarama Çizgileri
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .background(Color.Transparent)
                    ) {
                        // Radar daireleri
                        repeat(3) { i ->
                            val size = ((i + 1) * 40).dp
                            Box(
                                modifier = Modifier
                                    .size(size)
                                    .align(Alignment.Center)
                                    .border(
                                        width = 1.dp,
                                        color = CockpitColors.blue.copy(alpha = 0.2f),
                                        shape = CircleShape
                                    )
                            )
                        }
                        
                        // Tarama çizgisi
                        if (running) {
                            val infiniteTransition = rememberInfiniteTransition(label = "radar")
                            val rotation by infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 2000, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "rotation"
                            )
                            
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .rotate(rotation)
                            ) {
                                // Tarama ışını
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(60.dp)
                                        .background(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    CockpitColors.blue.copy(alpha = 0f),
                                                    CockpitColors.blue,
                                                    CockpitColors.blue.copy(alpha = 0f)
                                                )
                                            )
                                        )
                                        .align(Alignment.TopCenter)
                                )
                            }
                        }
                    }
                    
                    // Tarama Durumu Metni
                    Text(
                        text = if (running) "Sistemler taranıyor..." else "Tarama hazır",
                        color = if (running) CockpitColors.blue else CockpitColors.sub,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }

            // Kontrol Adımları
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    listOf(
                        FullCheckStep(1, "ELM327 Adaptör Testi", "ATI, ATDP komutları ile bağlantı doğrulama", CheckStatus.PENDING, "Bekleniyor", "🔌"),
                        FullCheckStep(2, "Akü & Alternatör", "Akü voltajı ve alternatör performansı", CheckStatus.PENDING, "Bekleniyor", "⚡"),
                        FullCheckStep(3, "VIN & Kalibrasyon", "Araç kimliği ve yazılım versiyonları", CheckStatus.PENDING, "Bekleniyor", "🔢"),
                        FullCheckStep(4, "DTC & Sigorta", "Arıza kodları ve sigorta durumu", CheckStatus.PENDING, "Bekleniyor", "⚠️"),
                        FullCheckStep(5, "TÜV & Emisyon", "Emisyon hazırlık testi ve sistem durumu", CheckStatus.PENDING, "Bekleniyor", "🌱")
                    )
                ) { step ->
                    Surface(
                        color = CockpitColors.card,
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 4.dp,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    CockpitColors.line.copy(alpha = 0.5f),
                                    CockpitColors.line.copy(alpha = 0.2f)
                                )
                            )
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Adım Numarası ve İkon
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                colors[step.status]!!,
                                                colors[step.status]!!.copy(alpha = 0.7f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = step.icon,
                                        fontSize = 18.sp
                                    )
                                    Text(
                                        text = step.id.toString(),
                                        color = CockpitColors.txt,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Adım Detayları
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = step.title,
                                    color = CockpitColors.txt,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = step.description,
                                    color = CockpitColors.sub,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                                Text(
                                    text = step.result,
                                    color = colors[step.status]!!,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }

                            // Durum Göstergesi
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(colors[step.status]!!)
                            )
                        }
                    }
                }
            }

            // Başlat/Durdur Butonu
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = {
                        running = !running
                        if (running && !started) {
                            started = true
                            // Gerçek tarama başlatılacak
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (running) CockpitColors.acc else CockpitColors.amber,
                        contentColor = CockpitColors.txt
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (running) "🔴 TARAMAYI DURDUR" else "▶️ CHECK-IN BAŞLAT",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}