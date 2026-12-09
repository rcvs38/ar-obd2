package com.arobd2.app

import android.app.Activity
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object CockpitColors {
    private val p get() = ThemeState.palette

    val bg get() = p.background
    val bg2 get() = p.surfaceVariant
    val panel get() = p.surface
    val panel2 get() = p.surfaceVariant
    val card get() = p.surface
    val line get() = p.border
    val txt get() = p.textPrimary
    val sub get() = p.textSecondary
    val acc get() = p.warning
    val green get() = p.success
    val amber get() = p.primary
    val orange get() = p.primary
    val blue get() = p.secondary
    val header get() = p.header
    val onHeader get() = p.onHeader
}

@Composable
fun LiveDrivingCockpitScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // v2.7.1 — Global tema yönetimi (tüm ekranlarla paylaşılır)
    val currentTheme = ThemeState.current
    val themeColors = ThemeState.palette
    
    // Sesli asistan durumu
    var showVoiceAssistant by remember { mutableStateOf(false) }
    var isVoiceListening by remember { mutableStateOf(false) }
    
    // ---- EKRANI AÇIK TUT (FLAG_KEEP_SCREEN_ON) ----
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    
    Box(Modifier.fillMaxSize().background(themeColors.background)) {
        Column(Modifier.fillMaxSize()) {
            // Carbon & Copper Pro Üst Bar
            Surface(
                color = themeColors.surface,
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                shadowElevation = 8.dp,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(themeColors.borderGlow, themeColors.border)
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Geri Butonu ve Başlık
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(themeColors.surfaceVariant)
                        ) {
                            Icon(
                                Icons.Filled.ArrowBack,
                                contentDescription = null,
                                tint = themeColors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "🚗 LIVE COCKPIT v3.1.1",
                                color = themeColors.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ELM: ${if (ObdRuntime.elmConnected) "✓" else "✗"}",
                                    color = if (ObdRuntime.elmConnected) themeColors.success else themeColors.warning,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "ECU: ${if (ObdRuntime.ecuConnected) "✓" else "✗"}",
                                    color = if (ObdRuntime.ecuConnected) themeColors.secondary else themeColors.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    
                    // Sağ Taraf Kontrolleri
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Tema Seçici
                        ThemeSelector(
                            currentTheme = currentTheme,
                            onThemeChange = { ThemeState.set(it) },
                            modifier = Modifier
                        )
                        
                        // Sesli Asistan
                        IconButton(
                            onClick = { showVoiceAssistant = !showVoiceAssistant },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (showVoiceAssistant) themeColors.primary 
                                    else themeColors.surfaceVariant
                                )
                        ) {
                            Text(
                                text = if (isVoiceListening) "🔴" else "🎤",
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
            
            // Modern Carbon & Copper Göstergeler
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Üst Satır: Dev Dijital Göstergeler
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Dev RPM Göstergesi
                    CopperGaugeCard(
                        title = "DEVİR (RPM)",
                        value = if (LiveRuntime.rpm.isFinite()) LiveRuntime.rpm.toFloat() else 0f,
                        unit = "RPM",
                        maxValue = 8000f,
                        warningThreshold = 5000f,
                        dangerThreshold = 7000f,
                        modifier = Modifier.weight(1f)
                    )
                    
                    // Dev Hız Göstergesi
                    CopperGaugeCard(
                        title = "HIZ",
                        value = if (LiveRuntime.speed.isFinite()) LiveRuntime.speed.toFloat() else 0f,
                        unit = "km/h",
                        maxValue = 220f,
                        warningThreshold = 120f,
                        dangerThreshold = 180f,
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Orta Satır: Kare Yaylı Göstergeler
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SquareArcGauge(
                        title = "Soğutucu Sıcaklığı",
                        value = if (LiveRuntime.coolTemp.isFinite()) LiveRuntime.coolTemp.toFloat() else 0f,
                        unit = "°C",
                        minValue = 60f,
                        maxValue = 120f,
                        warningThreshold = 100f,
                        dangerThreshold = 110f,
                        modifier = Modifier.weight(1f)
                    )
                    
                    SquareArcGauge(
                        title = "Motor Yükü",
                        value = if (LiveRuntime.engineLoad.isFinite()) LiveRuntime.engineLoad.toFloat() else 0f,
                        unit = "%",
                        minValue = 0f,
                        maxValue = 100f,
                        warningThreshold = 85f,
                        dangerThreshold = 95f,
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Alt Satır: Yuvarlak Analog Göstergeler
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RadialCopperGauge(
                        title = "MAF Akışı",
                        value = if (LiveRuntime.maf.isFinite()) LiveRuntime.maf.toFloat() else 0f,
                        unit = "g/s",
                        maxValue = 100f,
                        warningThreshold = 80f,
                        dangerThreshold = 90f,
                        modifier = Modifier.weight(1f)
                    )
                    
                    RadialCopperGauge(
                        title = "Turbo Basıncı",
                        value = if (LiveRuntime.map.isFinite()) (LiveRuntime.map / 100.0).toFloat() else 0f,
                        unit = "bar",
                        maxValue = 2.5f,
                        warningThreshold = 1.8f,
                        dangerThreshold = 2.2f,
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Ek Göstergeler Satırı
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RadialCopperGauge(
                        title = "Emme Havası",
                        value = if (LiveRuntime.intakeTemp.isFinite()) LiveRuntime.intakeTemp.toFloat() else 0f,
                        unit = "°C",
                        maxValue = 80f,
                        warningThreshold = 60f,
                        dangerThreshold = 70f,
                        modifier = Modifier.weight(1f)
                    )
                    
                    RadialCopperGauge(
                        title = "Akü Voltajı",
                        value = if (LiveRuntime.voltage.isFinite()) LiveRuntime.voltage.toFloat() else 0f,
                        unit = "V",
                        maxValue = 16f,
                        warningThreshold = 11.8f,
                        dangerThreshold = 11.5f,
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Yakıt Seviyesi ve Throttle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SquareArcGauge(
                        title = "Yakıt Seviyesi",
                        value = if (LiveRuntime.fuelLevel.isFinite()) LiveRuntime.fuelLevel.toFloat() else 0f,
                        unit = "%",
                        minValue = 0f,
                        maxValue = 100f,
                        warningThreshold = 25f,
                        dangerThreshold = 10f,
                        modifier = Modifier.weight(1f)
                    )
                    
                    SquareArcGauge(
                        title = "Gaz Pedalı",
                        value = if (LiveRuntime.throttle.isFinite()) LiveRuntime.throttle.toFloat() else 0f,
                        unit = "%",
                        minValue = 0f,
                        maxValue = 100f,
                        warningThreshold = 85f,
                        dangerThreshold = 95f,
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Canlı Grafik Modülü
                LiveGraphModule(
                    title = "REVS RPM Zaman Serisi",
                    dataPoints = remember { mutableStateListOf(0f, 500f, 1000f, 1500f, 2000f, 2500f, 2000f, 1500f) },
                    maxValue = 3000f,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun CopperGaugeCard(
    title: String,
    value: Float,
    unit: String,
    maxValue: Float,
    warningThreshold: Float,
    dangerThreshold: Float,
    modifier: Modifier = Modifier
) {
    val palette = ThemeState.palette
    val percentage = value / maxValue
    
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 8.dp,
        border = androidx.compose.foundation.BorderStroke(
            2.dp,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFB85D19), Color(0xFFF59E0B), Color(0xFF78350F))
            )
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Başlık
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Dijital Değer
            Text(
                text = "%.0f".format(value),
                color = if (value >= dangerThreshold) palette.warning 
                       else if (value >= warningThreshold) palette.accent 
                       else palette.textPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black
            )
            
            // Birim
            Text(
                text = unit,
                color = palette.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // İlerleme Çubuğu
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = percentage.coerceIn(0f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    if (value >= dangerThreshold) palette.warning 
                                    else if (value >= warningThreshold) palette.accent 
                                    else palette.primary,
                                    palette.secondary
                                )
                            )
                        )
                )
            }
            
            // En Yüksek/Düşük Değerler
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lowest: 0",
                    color = palette.textSecondary,
                    fontSize = 9.sp
                )
                Text(
                    text = "Highest: %.0f".format(maxValue),
                    color = palette.textSecondary,
                    fontSize = 9.sp
                )
            }
        }
    }
}

@Composable
fun SquareArcGauge(
    title: String,
    value: Float,
    unit: String,
    minValue: Float,
    maxValue: Float,
    warningThreshold: Float,
    dangerThreshold: Float,
    modifier: Modifier = Modifier
) {
    val palette = ThemeState.palette
    
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 8.dp,
        border = androidx.compose.foundation.BorderStroke(
            2.dp,
            brush = Brush.linearGradient(
                colors = listOf(palette.borderGlow, palette.border)
            )
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Başlık
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Box(
                modifier = Modifier.size(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "%.1f".format(value),
                        color = if (value >= dangerThreshold) palette.warning 
                               else if (value >= warningThreshold) palette.accent 
                               else palette.textPrimary,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = unit,
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // İstatistikler
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = "Highest",
                        color = palette.textSecondary,
                        fontSize = 9.sp
                    )
                    Text(
                        text = "%.1f".format(maxValue),
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Lowest",
                        color = palette.textSecondary,
                        fontSize = 9.sp
                    )
                    Text(
                        text = "%.1f".format(minValue),
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun RadialCopperGauge(
    title: String,
    value: Float,
    unit: String,
    maxValue: Float,
    warningThreshold: Float,
    dangerThreshold: Float,
    modifier: Modifier = Modifier
) {
    val palette = ThemeState.palette
    val percentage = value / maxValue
    
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 8.dp,
        border = androidx.compose.foundation.BorderStroke(
            2.dp,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFB85D19), Color(0xFFF59E0B), Color(0xFF78350F))
            )
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Başlık
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Box(
                modifier = Modifier.size(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF59E0B))
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "%.1f".format(value),
                        color = palette.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            // Birim
            Text(
                text = unit,
                color = palette.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Tehlike Göstergesi
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.surfaceVariant)
            ) {
                val dangerPosition = dangerThreshold / maxValue
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = dangerPosition.coerceIn(0f, 1f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.warning)
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "0",
                    color = palette.textSecondary,
                    fontSize = 9.sp
                )
                Text(
                    text = "Danger",
                    color = palette.warning,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "%.1f".format(maxValue),
                    color = palette.textSecondary,
                    fontSize = 9.sp
                )
            }
        }
    }
}

@Composable
fun LiveGraphModule(
    title: String,
    dataPoints: List<Float>,
    maxValue: Float,
    modifier: Modifier = Modifier
) {
    val palette = ThemeState.palette
    val currentValue = dataPoints.lastOrNull() ?: 0f
    
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 8.dp,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            brush = Brush.linearGradient(
                colors = listOf(palette.borderGlow, palette.border)
            )
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Başlık
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                
                Text(
                    text = "%.0f".format(currentValue),
                    color = if (currentValue >= maxValue * 0.8f) palette.warning else palette.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Grafik Alanı
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(Color.Black, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val minValue = dataPoints.minOrNull() ?: 0f
                    val maxValueActual = dataPoints.maxOrNull() ?: 0f
                    Text(
                        text = "Canlı Grafik: %.0f".format(currentValue),
                        color = Color(0xFF00FFA3),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Min: %.0f | Max: %.0f".format(minValue, maxValueActual),
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Zaman Aralığı
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "0s",
                    color = palette.textSecondary,
                    fontSize = 10.sp
                )
                Text(
                    text = "30s",
                    color = palette.textSecondary,
                    fontSize = 10.sp
                )
            }
        }
    }
}