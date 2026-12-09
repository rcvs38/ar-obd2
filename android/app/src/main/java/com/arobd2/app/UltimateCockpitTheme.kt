package com.arobd2.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val primary = androidx.compose.ui.graphics.Color(0xFFFF9F1C)
private val surface = androidx.compose.ui.graphics.Color(0xFF141B29)
private val textPrimary = androidx.compose.ui.graphics.Color(0xFFF8FAFC)
private val textSecondary = androidx.compose.ui.graphics.Color(0xFF94A3B8)


/**
 * UltimateCockpitTheme.kt — AR-OBD2 v2.7.0 "Ultimate Cockpit Edition"
 * 
 * BMW iDrive / Porsche Taycan / Mercedes MBUX kalitesinde
 * Premium Otomotiv Arayüzü ve 4 Özel Tema Sistemi
 * 
 * 🏎️ 4 PROFESYONEL TEMA:
 * 1. Karbon & Neon Kehribar (Varsayılan)
 * 2. Spor Kırmızı Gece Modu
 * 3. Gündüz Güneş Işığı Modu
 * 4. Ön Cam HUD (Head-Up Display)
 */

// ============================================================================
// TEMA SİSTEMİ
// ============================================================================

enum class CockpitTheme {
    CARBON_COPPER_PRO, // Carbon & Copper Pro Cockpit (Varsayılan)
    SPORT_RED_NIGHT,   // Spor Kırmızı Gece Modu
    DAYLIGHT_BRIGHT,   // Gündüz Güneş Işığı
    HUD_MIRROR         // Ön Cam HUD (Ayna Görüntüsü)
}

object UltimateColors {
    
    // CARBON & COPPER PRO COCKPIT (v3.1.2 - ORTA TURKUAZ ARKA PLAN)
    object CarbonCopperPro {
        val background = Color(0xFF0F6B78)          // Canlı Orta Turkuaz (#0F6B78)
        val surface = Color(0xFF0A3640)             // Koyu Arduvaz-Turkuaz Cam
        val surfaceVariant = Color(0xFF082B33)      // Daha koyu varyant
        val primary = Color(0xFFFFB703)             // Parlak Kehribar
        val secondary = Color(0xFF00E5FF)           // Elektrik Mavisi/Cyan
        val accent = Color(0xFFE0F7FA)              // Açık Buz Mavisi
        val textPrimary = Color(0xFFFFFFFF)         // Saf Beyaz (%100 okunaklı)
        val textSecondary = Color(0xFFE0F7FA)       // Açık Buz Mavisi
        val warning = Color(0xFFEF4444)             // Uyarı kırmızı
        val success = Color(0xFF10B981)             // Başarı yeşil
        val border = Color(0xFF148291)              // Turkuaz Gradyan
        val borderGlow = Color(0x40FFB703)          // Kehribar parlama kenarlık
    }
    
    // SPOR KIRMIZI GECE MODU
    object SportRedNight {
        val background = Color(0xFF000000)          // Saf siyah
        val surface = Color(0xFF0D0D0D)             // Hafif siyah kart
        val surfaceVariant = Color(0xFF1A1A1A)
        val primary = Color(0xFFFF2A55)             // Yakut kırmızısı
        val secondary = Color(0xFFFF6B9D)           // Pembe vurgu
        val accent = Color(0xFFFF1744)              // Neon kırmızı
        val textPrimary = Color(0xFFFAFAFA)
        val textSecondary = Color(0xFFBDBDBD)
        val warning = Color(0xFFFF5252)
        val success = Color(0xFF69F0AE)
        val border = Color(0xFF2A2A2A)
        val borderGlow = Color(0x40FF2A55)
    }
    
    // GÜNDÜZ GÜNEŞ IŞIĞI MODU
    object DaylightBright {
        val background = Color(0xFFF5F5F5)          // Açık gri
        val surface = Color(0xFFFFFFFF)             // Beyaz kart
        val surfaceVariant = Color(0xFFF0F0F0)
        val primary = Color(0xFF1976D2)             // Derin mavi
        val secondary = Color(0xFF0288D1)           // Parlak mavi
        val accent = Color(0xFF00BCD4)              // Cyan vurgu
        val textPrimary = Color(0xFF212121)         // Siyah metin
        val textSecondary = Color(0xFF757575)       // Gri metin
        val warning = Color(0xFFE53935)
        val success = Color(0xFF43A047)
        val border = Color(0xFFE0E0E0)
        val borderGlow = Color(0x401976D2)
    }
    
    // ÖN CAM HUD (Ayna Görüntüsü)
    object HudMirror {
        val background = Color(0xFF000000)          // Tam siyah
        val surface = Color(0x20FFFFFF)             // Hafif saydam
        val surfaceVariant = Color(0x30FFFFFF)
        val primary = Color(0xFF00E5FF)             // Parlak turkuaz
        val secondary = Color(0xFF00FFA3)           // Neon yeşil
        val accent = Color(0xFFFF9F1C)              // Kehribar vurgu
        val textPrimary = Color(0xFFFFFFFF)         // Beyaz metin
        val textSecondary = Color(0xCCFFFFFF)       // Hafif saydam beyaz
        val warning = Color(0xFFFF3D00)
        val success = Color(0xFF00E676)
        val border = Color(0x40FFFFFF)
        val borderGlow = Color(0x6000E5FF)
    }
}

/**
 * Aktif tema için renk paletini döndürür
 */
fun getThemeColors(theme: CockpitTheme) = when (theme) {
    CockpitTheme.CARBON_COPPER_PRO -> UltimateColors.CarbonCopperPro
    CockpitTheme.SPORT_RED_NIGHT -> UltimateColors.SportRedNight
    CockpitTheme.DAYLIGHT_BRIGHT -> UltimateColors.DaylightBright
    CockpitTheme.HUD_MIRROR -> UltimateColors.HudMirror
}

/**
 * v2.7.1 — Tüm ekranların tek kaynaktan okuduğu tema paleti.
 */
data class ThemePalette(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val warning: Color,
    val success: Color,
    val border: Color,
    val borderGlow: Color,
    val header: Color,
    val onHeader: Color,
)

fun paletteFor(theme: CockpitTheme): ThemePalette = when (theme) {
    CockpitTheme.CARBON_COPPER_PRO -> ThemePalette(
        background = Color(0xFF0F6B78),          // Canlı Orta Turkuaz
        surface = Color(0xFF0A3640),             // Koyu Arduvaz-Turkuaz Cam
        surfaceVariant = Color(0xFF082B33),      // Daha koyu varyant
        primary = Color(0xFFFFB703),             // Parlak Kehribar
        secondary = Color(0xFF00E5FF),           // Elektrik Mavisi
        accent = Color(0xFFE0F7FA),              // Açık Buz Mavisi
        textPrimary = Color(0xFFFFFFFF),         // Saf Beyaz
        textSecondary = Color(0xFFE0F7FA),       // Açık Buz Mavisi
        warning = Color(0xFFEF4444),
        success = Color(0xFF10B981),
        border = Color(0xFF148291),              // Turkuaz Gradyan
        borderGlow = Color(0x40FFB703),          // Kehribar parlama
        header = Color(0xFFFFB703),              // Parlak Kehribar
        onHeader = Color(0xFF0F6B78),            // Turkuaz üzerine
    )
    CockpitTheme.SPORT_RED_NIGHT -> ThemePalette(
        background = Color(0xFF000000),
        surface = Color(0xFF0D0D0D),
        surfaceVariant = Color(0xFF1A1A1A),
        primary = Color(0xFFFF2A55),
        secondary = Color(0xFFFF6B9D),
        accent = Color(0xFFFF1744),
        textPrimary = Color(0xFFFAFAFA),
        textSecondary = Color(0xFFBDBDBD),
        warning = Color(0xFFFF5252),
        success = Color(0xFF69F0AE),
        border = Color(0xFF2A2A2A),
        borderGlow = Color(0x40FF2A55),
        header = Color(0xFFFF2A55),
        onHeader = Color(0xFFFFFFFF),
    )
    CockpitTheme.DAYLIGHT_BRIGHT -> ThemePalette(
        background = Color(0xFFF1F5F9),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE2E8F0),
        primary = Color(0xFF1976D2),
        secondary = Color(0xFF0288D1),
        accent = Color(0xFF00BCD4),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        warning = Color(0xFFE53935),
        success = Color(0xFF43A047),
        border = Color(0xFFCBD5E1),
        borderGlow = Color(0x401976D2),
        header = Color(0xFF1976D2),
        onHeader = Color(0xFFFFFFFF),
    )
    CockpitTheme.HUD_MIRROR -> ThemePalette(
        background = Color(0xFF000000),
        surface = Color(0xFF0A0A0A),
        surfaceVariant = Color(0xFF151515),
        primary = Color(0xFF00E5FF),
        secondary = Color(0xFF00FFA3),
        accent = Color(0xFFFF9F1C),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFB8F7FF),
        warning = Color(0xFFFF3D00),
        success = Color(0xFF00E676),
        border = Color(0xFF1F3A40),
        borderGlow = Color(0x6000E5FF),
        header = Color(0xFF00E5FF),
        onHeader = Color(0xFF000000),
    )
}

/**
 * v2.7.1 — Uygulama genelinde paylaşılan global tema durumu.
 * Tüm ekranlar `CockpitColors` üzerinden bu state'i okur; tema değişince anında recompose olur.
 */
object ThemeState {
    var current by mutableStateOf(CockpitTheme.CARBON_COPPER_PRO)
        private set

    val palette: ThemePalette get() = paletteFor(current)
    val isHud: Boolean get() = current == CockpitTheme.HUD_MIRROR

    fun set(theme: CockpitTheme, persist: Boolean = true) {
        current = theme
        if (persist) Prefs.saveTheme(theme.name)
    }

    fun syncFromPrefs() {
        current = runCatching { CockpitTheme.valueOf(Prefs.themeName) }
            .getOrDefault(CockpitTheme.CARBON_COPPER_PRO)
    }
}

// ============================================================================
// TEMA SEÇİCİ DROPDOWN
// ============================================================================

@Composable
fun ThemeSelector(
    currentTheme: CockpitTheme,
    onThemeChange: (CockpitTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ThemeState.palette
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        // Tema butonu
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = !expanded },
            color = colors.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.primary)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                )
                Text(
                    when (currentTheme) {
                        CockpitTheme.CARBON_COPPER_PRO -> "🚗"
                        CockpitTheme.SPORT_RED_NIGHT -> "🔴"
                        CockpitTheme.DAYLIGHT_BRIGHT -> "☀️"
                        CockpitTheme.HUD_MIRROR -> "🎯"
                    },
                    fontSize = 14.sp
                )
                Text(
                    "Tema",
                    color = colors.textPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Dropdown menü
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(colors.surface)
        ) {
            CockpitTheme.values().forEach { theme ->
                DropdownMenuItem(
                    text = {
                        Text(
                            when (theme) {
                                CockpitTheme.CARBON_COPPER_PRO -> "🚗 Carbon & Copper Pro"
                                CockpitTheme.SPORT_RED_NIGHT -> "🔴 Spor Kırmızı Gece"
                                CockpitTheme.DAYLIGHT_BRIGHT -> "☀️ Gündüz Güneş Işığı"
                                CockpitTheme.HUD_MIRROR -> "🎯 Ön Cam HUD Ayna"
                            },
                            color = if (theme == currentTheme) colors.primary else colors.textPrimary,
                            fontWeight = if (theme == currentTheme) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onThemeChange(theme)
                        expanded = false
                    }
                )
            }
        }
    }
}

// ============================================================================
// PREMIUM KART BİLEŞENİ
// ============================================================================

@Composable
fun PremiumCard(
    modifier: Modifier = Modifier,
    colors: ThemePalette = ThemeState.palette,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        color = colors.surface,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 4.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(colors.borderGlow, colors.border)
            )
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

// ============================================================================
// ANİMASYONLU RADİAL GAUGE (DAİRESEL İBRELİ GÖSTERGE)
// ============================================================================

@Composable
fun RadialGauge(
    value: Float,
    min: Float = 0f,
    max: Float = 100f,
    unit: String = "",
    label: String = "",
    colors: ThemePalette = ThemeState.palette,
    warningThreshold: Float? = null,
    dangerThreshold: Float? = null,
    modifier: Modifier = Modifier
) {
    val themeColors = colors
    
    // Animasyonlu değer geçişi
    val animatedValue by animateFloatAsState(
        targetValue = value,
        animationSpec = tween(durationMillis = 800, easing = EaseOutCubic),
        label = "gauge_value"
    )
    
    // Renk geçişi (eşik değerlerine göre)
    val gaugeColor by animateColorAsState(
        targetValue = when {
            dangerThreshold != null && value >= dangerThreshold -> themeColors.warning
            warningThreshold != null && value >= warningThreshold -> themeColors.accent
            else -> themeColors.primary
        },
        animationSpec = tween(500),
        label = "gauge_color"
    )
    
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Ana gauge
        Box(
            modifier = Modifier.size(120.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 12.dp.toPx()
                val radius = (size.minDimension - strokeWidth) / 2
                val center = Offset(size.width / 2, size.height / 2)
                
                // Arka plan arc (gri)
                drawArc(
                    color = themeColors.border,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                
                // Değer arc (renkli)
                val percentage = ((animatedValue - min) / (max - min)).coerceIn(0f, 1f)
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(gaugeColor, gaugeColor.copy(alpha = 0.6f)),
                        center = center
                    ),
                    startAngle = 135f,
                    sweepAngle = 270f * percentage,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                
                // İbre (needle)
                val angle = 135f + (270f * percentage)
                val needleLength = radius * 0.7f
                val angleRad = Math.toRadians(angle.toDouble())
                val needleEnd = Offset(
                    center.x + needleLength * cos(angleRad).toFloat(),
                    center.y + needleLength * sin(angleRad).toFloat()
                )
                
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(themeColors.primary, gaugeColor),
                        start = center,
                        end = needleEnd
                    ),
                    start = center,
                    end = needleEnd,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                
                // Merkez daire
                drawCircle(
                    color = gaugeColor,
                    radius = 8.dp.toPx(),
                    center = center
                )
            }
            
            // Dijital değer gösterimi
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 20.dp)
            ) {
                Text(
                    text = "%.1f".format(animatedValue),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.textPrimary
                )
                Text(
                    text = unit,
                    fontSize = 12.sp,
                    color = themeColors.textSecondary
                )
            }
        }
        
        // Etiket
        if (label.isNotEmpty()) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = themeColors.textSecondary
            )
        }
    }
}

// ============================================================================
// SPARKLINE (MİNİ CANLI ÇİZGİ GRAFİK)
// ============================================================================

@Composable
fun Sparkline(
    dataPoints: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = UltimateColors.CarbonCopperPro.primary,
    lineWidth: Float = 2f
) {
    Canvas(modifier = modifier.height(40.dp)) {
        if (dataPoints.size < 2) return@Canvas
        
        val min = dataPoints.minOrNull() ?: 0f
        val max = dataPoints.maxOrNull() ?: 1f
        val range = max - min
        
        if (range == 0f) return@Canvas
        
        val stepX = size.width / (dataPoints.size - 1)
        
        val path = Path().apply {
            dataPoints.forEachIndexed { index, value ->
                val x = index * stepX
                val y = size.height - ((value - min) / range * size.height)
                
                if (index == 0) {
                    moveTo(x, y)
                } else {
                    lineTo(x, y)
                }
            }
        }
        
        // Gradient fill altı
        val fillPath = Path().apply {
            addPath(path)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    color.copy(alpha = 0.3f),
                    color.copy(alpha = 0.0f)
                )
            )
        )
        
        // Çizgi
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = lineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}