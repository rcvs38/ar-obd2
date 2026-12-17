package com.arobd2.app

import android.app.Activity
import android.view.WindowManager
import com.arobd2.app.BuildConfig
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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

object CockpitColors {
    private val p get() = ThemeState.palette

    val bg get() = p.background
    val bg2 get() = p.surfaceVariant
    val panel get() = p.surface
    val panel2 get() = p.surfaceVariant  // Diğer dosyalar için gerekli
    val card get() = p.surface
    val line get() = p.border
    val txt get() = p.textPrimary
    val sub get() = p.textSecondary
    val acc get() = p.warning
    val green get() = p.success
    val amber get() = p.primary
    val orange get() = p.primary  // Diğer dosyalar için gerekli
    val blue get() = p.secondary
    val header get() = p.header
    val onHeader get() = p.onHeader
    val ledGreen get() = Color(0xFF10B981)
    val ledRed get() = Color(0xFFEF4444)
    val ledGray get() = Color(0xFF64748B)
}

/**
 * v3.2.0 "Smart Live Cockpit" — KAYDIRMA OLMADAN TEK EKRAN + CANLI LED NOKTALARI
 * 
 * • 2x4 kompakt grid düzeninde 8 temel gösterge (Hız, RPM, Soğutma, Yük/HP, Emme, Turbo, MAF, Akü)
 * • Her göstergenin sağ üst köşesinde canlı LED durum noktası (8.dp):
 *   - Yeşil: Normal/Sorunsuz
 *   - Kırmızı: Tehlike (ör. hararet > 105°C, akü < 11.8V, aktif DTC)
 *   - Gri: Adaptör bağlı değil
 * • Alt modül butonları da LED noktalı (Sigorta, TÜV, Terminal, Ayarlar)
 */
@Composable
fun LiveDrivingCockpitScreen(
    onBack: () -> Unit,
    onNavigate: (Screen) -> Unit = {},
) {
    val context = LocalContext.current
    val themeColors = ThemeState.palette
    val dtcCount = remember { mutableStateOf(0) }
    
    // Ekranı açık tut
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    
    Box(Modifier.fillMaxSize().background(themeColors.background)) {
        Column(Modifier.fillMaxSize()) {
            // Üst Bar
            Surface(
                color = themeColors.surface,
                shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(themeColors.surfaceVariant)
                        ) {
                            Icon(
                                Icons.Filled.ArrowBack,
                                contentDescription = null,
                                tint = themeColors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "🚗 LIVE COCKPIT v${BuildConfig.VERSION_NAME}",
                                color = themeColors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ELM: ${if (ObdRuntime.elmConnected) "✓" else "✗"}",
                                    color = if (ObdRuntime.elmConnected) themeColors.success else themeColors.warning,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "ECU: ${if (ObdRuntime.ecuConnected) "✓" else "✗"}",
                                    color = if (ObdRuntime.ecuConnected) themeColors.secondary else themeColors.textSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    
                    // Tema Seçici
                    ThemeSelector(
                        currentTheme = ThemeState.current,
                        onThemeChange = { ThemeState.set(it) },
                        modifier = Modifier
                    )
                }
            }
            
            // Ana Kompakt Grid (2x4 = 8 gösterge) — KAYDIRMA YOK
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Satır 1: Hız + RPM
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactGaugeCard(
                        title = "Hız",
                        value = if (LiveRuntime.speed.isFinite()) LiveRuntime.speed.toFloat() else 0f,
                        unit = "km/h",
                        maxValue = 220f,
                        dangerThreshold = 180f,
                        ledStatus = getLedStatus(LiveRuntime.speed.toFloat(), 0f, 180f, 220f),
                        modifier = Modifier.weight(1f)
                    )
                    CompactGaugeCard(
                        title = "Devir",
                        value = if (LiveRuntime.rpm.isFinite()) LiveRuntime.rpm.toFloat() else 0f,
                        unit = "RPM",
                        maxValue = 8000f,
                        dangerThreshold = 7000f,
                        ledStatus = getLedStatus(LiveRuntime.rpm.toFloat(), 0f, 5000f, 7000f),
                        modifier = Modifier.weight(1f)
                    )
                }
                
                // Satır 2: Soğutma + Motor Yükü/HP
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactGaugeCard(
                        title = "Soğutma",
                        value = if (LiveRuntime.coolTemp.isFinite()) LiveRuntime.coolTemp.toFloat() else 0f,
                        unit = "°C",
                        maxValue = 120f,
                        dangerThreshold = 105f,
                        ledStatus = getLedStatus(LiveRuntime.coolTemp.toFloat(), 60f, 100f, 105f),
                        modifier = Modifier.weight(1f)
                    )
                    val hp = (LiveRuntime.engineLoad * 1.5).toFloat() // Tahmini HP
                    CompactGaugeCard(
                        title = "Motor Yükü",
                        value = if (LiveRuntime.engineLoad.isFinite()) hp else 0f,
                        unit = "HP",
                        maxValue = 200f,
                        dangerThreshold = 180f,
                        ledStatus = getLedStatus(hp, 0f, 150f, 180f),
                        modifier = Modifier.weight(1f)
                    )
                }
                
                // Satır 3: Emme Havası + Turbo Basıncı
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactGaugeCard(
                        title = "Emme Havası",
                        value = if (LiveRuntime.intakeTemp.isFinite()) LiveRuntime.intakeTemp.toFloat() else 0f,
                        unit = "°C",
                        maxValue = 80f,
                        dangerThreshold = 70f,
                        ledStatus = getLedStatus(LiveRuntime.intakeTemp.toFloat(), 0f, 60f, 70f),
                        modifier = Modifier.weight(1f)
                    )
                    val turboBar = if (LiveRuntime.map.isFinite()) (LiveRuntime.map / 100.0).toFloat() else 0f
                    CompactGaugeCard(
                        title = "Turbo/Boost",
                        value = turboBar,
                        unit = "Bar",
                        maxValue = 2.5f,
                        dangerThreshold = 2.2f,
                        ledStatus = getLedStatus(turboBar, 0f, 1.8f, 2.2f),
                        modifier = Modifier.weight(1f)
                    )
                }
                
                // Satır 4: MAF + Akü Voltajı
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactGaugeCard(
                        title = "MAF Akışı",
                        value = if (LiveRuntime.maf.isFinite()) LiveRuntime.maf.toFloat() else 0f,
                        unit = "g/s",
                        maxValue = 100f,
                        dangerThreshold = 90f,
                        ledStatus = getLedStatus(LiveRuntime.maf.toFloat(), 0f, 80f, 90f),
                        modifier = Modifier.weight(1f)
                    )
                    val voltage = if (LiveRuntime.voltage.isFinite()) LiveRuntime.voltage.toFloat() else 0f
                    CompactGaugeCard(
                        title = "Akü Voltajı",
                        value = voltage,
                        unit = "V",
                        maxValue = 16f,
                        dangerThreshold = 11.8f,
                        // Akü için özel mantık: < 11.8V kırmızı
                        ledStatus = if (!ObdRuntime.isConnected) LedStatus.GRAY
                                    else if (voltage < 11.8f) LedStatus.RED
                                    else LedStatus.GREEN,
                        modifier = Modifier.weight(1f)
                    )
                }
                
                // Alt Modül Butonları (4 adet, LED noktalı)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModuleButtonWithLed(
                        icon = "⚡",
                        label = "Sigorta",
                        ledStatus = if (ObdRuntime.isConnected) LedStatus.GREEN else LedStatus.GRAY,
                        onClick = { onNavigate(Screen.Fuse) },
                        modifier = Modifier.weight(1f)
                    )
                    ModuleButtonWithLed(
                        icon = "📊",
                        label = "TÜV",
                        ledStatus = if (ObdRuntime.isConnected) LedStatus.GREEN else LedStatus.GRAY,
                        onClick = { onNavigate(Screen.TuvInspection) },
                        modifier = Modifier.weight(1f)
                    )
                    ModuleButtonWithLed(
                        icon = "🖥️",
                        label = "Terminal",
                        ledStatus = if (ObdRuntime.elmConnected) LedStatus.GREEN else LedStatus.GRAY,
                        onClick = { onNavigate(Screen.Terminal) },
                        modifier = Modifier.weight(1f)
                    )
                    ModuleButtonWithLed(
                        icon = "⚙️",
                        label = "Ayarlar",
                        ledStatus = LedStatus.GREEN,
                        onClick = { onNavigate(Screen.Settings) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** LED durum belirleme helper */
enum class LedStatus {
    GREEN, RED, GRAY
}

fun getLedStatus(value: Float, minNormal: Float, warningThreshold: Float, dangerThreshold: Float): LedStatus {
    if (!ObdRuntime.isConnected) return LedStatus.GRAY
    if (!value.isFinite() || value < minNormal) return LedStatus.GRAY
    if (value >= dangerThreshold) return LedStatus.RED
    if (value >= warningThreshold) return LedStatus.RED
    return LedStatus.GREEN
}

/**
 * Kompakt gösterge kartı: Başlık + Dijital Değer + Birim + İlerleme Bar + Sağ Üst LED Nokta (8.dp)
 */
@Composable
fun CompactGaugeCard(
    title: String,
    value: Float,
    unit: String,
    maxValue: Float,
    dangerThreshold: Float,
    ledStatus: LedStatus,
    modifier: Modifier = Modifier
) {
    val palette = ThemeState.palette
    val percentage = (value / maxValue).coerceIn(0f, 1f)
    val isDanger = value >= dangerThreshold
    
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 4.dp,
        border = androidx.compose.foundation.BorderStroke(
            1.5.dp,
            if (isDanger) Color(0xFFEF4444) else palette.border
        ),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // LED Nokta (Sağ Üst Köşe)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        when (ledStatus) {
                            LedStatus.GREEN -> CockpitColors.ledGreen
                            LedStatus.RED -> CockpitColors.ledRed
                            LedStatus.GRAY -> CockpitColors.ledGray
                        }
                    )
            )
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Başlık
                Text(
                    text = title,
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                // Dijital Değer (büyük)
                Text(
                    text = "%.0f".format(value),
                    color = if (isDanger) Color(0xFFEF4444) else palette.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black
                )
                
                // Birim
                Text(
                    text = unit,
                    color = palette.textSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium
                )
                
                Spacer(modifier = Modifier.height(6.dp))
                
                // İlerleme Çubuğu
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = percentage)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (isDanger) Color(0xFFEF4444) else palette.primary
                            )
                    )
                }
            }
        }
    }
}

/**
 * Alt modül butonu + LED nokta (sol üst köşe)
 */
@Composable
fun ModuleButtonWithLed(
    icon: String,
    label: String,
    ledStatus: LedStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ThemeState.palette
    
    Surface(
        onClick = onClick,
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 2.dp,
        modifier = modifier.height(48.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // LED Nokta (Sol Üst)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        when (ledStatus) {
                            LedStatus.GREEN -> CockpitColors.ledGreen
                            LedStatus.RED -> CockpitColors.ledRed
                            LedStatus.GRAY -> CockpitColors.ledGray
                        }
                    )
            )
            
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = icon,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    color = palette.textPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
