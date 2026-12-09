package com.arobd2.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/**
 * DrivingSummary.kt — AR-OBD2 v2.7.0
 * 
 * Sürüş Sonu Özeti & Eko-Puan Kartı
 * - Sürüş süresi ve mesafe
 * - Ortalama yakıt tüketimi
 * - Maksimum hız/devir
 * - 100 üzerinden sürüş verimlilik puanı
 * - Çevresel etki analizi
 */

data class DrivingSummaryData(
    val durationMinutes: Int = 0,
    val distanceKm: Float = 0f,
    val avgFuelConsumption: Float = 0f,  // L/100km
    val maxSpeed: Int = 0,                // km/h
    val maxRpm: Int = 0,
    val avgCoolantTemp: Float = 0f,       // °C
    val harshBraking: Int = 0,            // Sayı
    val harshAcceleration: Int = 0,       // Sayı
    val idleTimeMinutes: Int = 0,
    val ecoScore: Int = 0                 // 0-100
) {
    fun calculateEcoScore(): Int {
        // Eko-puan hesaplama algoritması
        var score = 100
        
        // Yakıt tüketimi (ideal 5-7 L/100km)
        when {
            avgFuelConsumption > 10 -> score -= 20
            avgFuelConsumption > 8 -> score -= 10
            avgFuelConsumption < 5 -> score -= 5 // Çok düşük = hesaplama hatası
        }
        
        // Sert frenlemeler
        score -= (harshBraking * 5).coerceAtMost(15)
        
        // Sert hızlanmalar
        score -= (harshAcceleration * 5).coerceAtMost(15)
        
        // Rölanti süresi (ideal <10%)
        val idlePercent = if (durationMinutes > 0) (idleTimeMinutes * 100) / durationMinutes else 0
        if (idlePercent > 20) score -= 10
        else if (idlePercent > 10) score -= 5
        
        // Maksimum devir (yüksek devir = kötü)
        when {
            maxRpm > 5000 -> score -= 10
            maxRpm > 4000 -> score -= 5
        }
        
        return score.coerceIn(0, 100)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrivingSummaryScreen(
    summaryData: DrivingSummaryData = DrivingSummaryData(),
    onBack: () -> Unit,
    colors: Any = UltimateColors.CarbonAmber
) {
    val themeColors = when (colors) {
        is CockpitTheme -> getThemeColors(colors)
        else -> UltimateColors.CarbonAmber
    }
    
    val ecoScore = remember(summaryData) { summaryData.calculateEcoScore() }
    
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        L8("🏁 Sürüş Özeti", "🏁 Fahrtübersicht").get(),
                        color = themeColors.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, null, tint = themeColors.textPrimary)
                    }
                },
                colors = UltimateColors.CarbonAmber.centerAlignedTopAppBarColors(
                    containerColor = themeColors.background
                )
            )
        },
        containerColor = themeColors.background
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            // Eko-Puan Kartı
            EcoScoreCard(
                score = ecoScore,
                colors = UltimateColors.CarbonAmber
            )
            
            // Sürüş İstatistikleri
            DrivingStatsGrid(
                summaryData = summaryData,
                colors = UltimateColors.CarbonAmber
            )
            
            // Çevresel Etki
            EnvironmentalImpactCard(
                fuelUsed = (summaryData.distanceKm * summaryData.avgFuelConsumption) / 100,
                co2Kg = ((summaryData.distanceKm * summaryData.avgFuelConsumption) / 100) * 2.31f, // Yakıt -> CO2
        colors = UltimateColors.CarbonAmber.CarbonAmber,
            )
            
            // Öneriler
            DrivingRecommendationsCard(
                summaryData = summaryData,
        colors = UltimateColors.CarbonAmber.CarbonAmber,
            )
        }
    }
}

@Composable
fun EcoScoreCard(score: Int, colors: UltimateColors.CarbonAmber) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = UltimateColors.CarbonAmber.cardColors(containerColor = colors.surface)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                L8("🌿 EKO-PUAN", "🌿 ÖKO-PUNKTE").get(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary
            )
            
            // Dairesel puan göstergesi
            Box(
                modifier = Modifier.size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularScoreIndicator(
                    score = score,
                    colors = UltimateColors.CarbonAmber.CarbonAmber
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$score",
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Bold,
                        color = getScoreColor(score, colors)
                    )
                    Text(
                        text = "/100",
                        fontSize = 20.sp,
                        color = colors.textSecondary
                    )
                }
            }
            
            // Durum metni
            Text(
                text = getScoreLabel(score),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = getScoreColor(score, colors)
            )
            
            Text(
                text = getScoreDescription(score),
                fontSize = 13.sp,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
fun CircularScoreIndicator(score: Int, colors: UltimateColors.CarbonAmber) {
    val animatedScore by animateFloatAsState(
        targetValue = score.toFloat(),
        animationSpec = tween(durationMillis = 1500, easing = EaseOutCubic),
        label = "score_animation"
    )
    
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 20.dp.toPx()
        val radius = (size.minDimension - strokeWidth) / 2
        val center = Offset(size.width / 2, size.height / 2)
        
        // Arka plan arc
        drawArc(
            color = colors.border,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
        
        // Puan arc (renkli gradient)
        val percentage = animatedScore / 100f
        val scoreColor = when {
            animatedScore >= 80 -> colors.success
            animatedScore >= 60 -> colors.accent
            animatedScore >= 40 -> Color(0xFFFF9800)
            else -> colors.warning
        }
        
        drawArc(
            brush = Brush.sweepGradient(
                colors = UltimateColors.CarbonAmber(scoreColor.copy(alpha = 0.6f), scoreColor),
                center = center
            ),
            startAngle = -90f,
            sweepAngle = 360f * percentage,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun DrivingStatsGrid(summaryData: DrivingSummaryData, colors: UltimateColors.CarbonAmber) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            L8("📊 Sürüş İstatistikleri", "📊 Fahrstatistiken").get(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                icon = "⏱️",
                value = "${summaryData.durationMinutes} dk",
                label = L8("Süre", "Dauer").get(),
                colors = UltimateColors.CarbonAmber.CarbonAmber,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                icon = "🛣️",
                value = "%.1f km".format(summaryData.distanceKm),
                label = L8("Mesafe", "Strecke").get(),
                colors = UltimateColors.CarbonAmber.CarbonAmber,
                modifier = Modifier.weight(1f)
            )
        }
        
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                icon = "⛽",
                value = "%.1f L/100km".format(summaryData.avgFuelConsumption),
                label = L8("Ort. Yakıt", "Ø Verbrauch").get(),
                colors = UltimateColors.CarbonAmber.CarbonAmber,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                icon = "🏎️",
                value = "${summaryData.maxSpeed} km/h",
                label = L8("Maks. Hız", "Max. Speed").get(),
                colors = UltimateColors.CarbonAmber.CarbonAmber,
                modifier = Modifier.weight(1f)
            )
        }
        
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                icon = "🔧",
                value = "${summaryData.maxRpm} rpm",
                label = L8("Maks. Devir", "Max. Drehzahl").get(),
                colors = UltimateColors.CarbonAmber.CarbonAmber,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                icon = "🌡️",
                value = "%.0f°C".format(summaryData.avgCoolantTemp),
                label = L8("Ort. Sıcaklık", "Ø Temp.").get(),
                colors = UltimateColors.CarbonAmber.CarbonAmber,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun StatCard(
    icon: String,
    value: String,
    label: String,
    colors: UltimateColors.CarbonAmber,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = UltimateColors.CarbonAmber.cardColors(containerColor = colors.surface)
    ) {
        Column(
            Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(icon, fontSize = 32.sp)
            Text(
                value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )
            Text(
                label,
                fontSize = 11.sp,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
fun EnvironmentalImpactCard(fuelUsed: Float, co2Kg: Float, colors: UltimateColors.CarbonAmber) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = UltimateColors.CarbonAmber.cardColors(containerColor = colors.surface)
    ) {
        Column(
            Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                L8("🌍 Çevresel Etki", "🌍 Umweltauswirkung").get(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    L8("Harcanan Yakıt:", "Verbrauchter Kraftstoff:").get(),
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
                Text(
                    "%.2f L".format(fuelUsed),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }
            
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    L8("CO₂ Emisyonu:", "CO₂-Emission:").get(),
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
                Text(
                    "%.2f kg".format(co2Kg),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.warning
                )
            }
            
            Text(
                L8(
                    "💡 Bu mesafe için ${(co2Kg / 0.5).toInt()} ağaç 1 gün boyunca CO₂ absorbe eder.",
                    "💡 ${(co2Kg / 0.5).toInt()} Bäume absorbieren dieses CO₂ in 1 Tag."
                ).get(),
                fontSize = 11.sp,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun DrivingRecommendationsCard(summaryData: DrivingSummaryData, colors: UltimateColors.CarbonAmber) {
    val recommendations = buildList {
        if (summaryData.avgFuelConsumption > 8) {
            add(L8(
                "• Daha düşük devir aralığında sürüş yaparak yakıt tasarrufu sağlayabilirsiniz.",
                "• Fahren Sie in niedrigeren Drehzahlbereichen für Kraftstoffersparnis."
            ).get())
        }
        if (summaryData.harshBraking > 3) {
            add(L8(
                "• Sert frenlemelerden kaçının. Önceden fren yapın.",
                "• Vermeiden Sie harte Bremsungen. Bremsen Sie vorausschauend."
            ).get())
        }
        if (summaryData.idleTimeMinutes > summaryData.durationMinutes / 10) {
            add(L8(
                "• Uzun bekleme sürelerinde motoru kapatın (1 dk+).",
                "• Schalten Sie den Motor bei langen Wartezeiten aus (1+ Min.)."
            ).get())
        }
        if (summaryData.maxRpm > 5000) {
            add(L8(
                "• Çok yüksek devirlere çıkmayın. Motor ömrünü koruyun.",
                "• Vermeiden Sie sehr hohe Drehzahlen. Schonen Sie den Motor."
            ).get())
        }
    }
    
    if (recommendations.isEmpty()) return
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = UltimateColors.CarbonAmber.cardColors(containerColor = Color(0xFFFFF3E0))
    ) {
        Column(
            Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lightbulb, null, tint = Color(0xFFFF9800))
                Spacer(Modifier.width(8.dp))
                Text(
                    L8("💡 Sürüş Önerileri", "💡 Fahrtipps").get(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF5D4037)
                )
            }
            
            recommendations.forEach { rec ->
                Text(
                    rec,
                    fontSize = 13.sp,
                    color = Color(0xFF5D4037),
                    lineHeight = 18.sp
                )
            }
        }
    }
}

private fun getScoreColor(score: Int, colors: UltimateColors.CarbonAmber) = when {
    score >= 80 -> colors.success
    score >= 60 -> colors.accent
    score >= 40 -> Color(0xFFFF9800)
    else -> colors.warning
}

private fun getScoreLabel(score: Int) = when {
    score >= 90 -> L8("🏆 Mükemmel!", "🏆 Ausgezeichnet!")
    score >= 80 -> L8("⭐ Çok İyi", "⭐ Sehr gut")
    score >= 70 -> L8("✅ İyi", "✅ Gut")
    score >= 60 -> L8("👍 Orta", "👍 Mittel")
    score >= 40 -> L8("⚠️ Geliştirilmeli", "⚠️ Verbesserungswürdig")
    else -> L8("❌ Zayıf", "❌ Schwach")
}.get()

private fun getScoreDescription(score: Int) = when {
    score >= 80 -> L8(
        "Sürüşünüz çevre dostu ve ekonomikti. Harika iş!",
        "Ihre Fahrt war umweltfreundlich und wirtschaftlich. Großartige Arbeit!"
    )
    score >= 60 -> L8(
        "Sürüşünüz iyiydi, ancak bazı alanlarda gelişme sağlanabilir.",
        "Ihre Fahrt war gut, aber es gibt Verbesserungspotenzial."
    )
    score >= 40 -> L8(
        "Sürüş tarzınız ortalamanın üzerinde yakıt tüketimine neden oluyor.",
        "Ihr Fahrstil verursacht überdurchschnittlichen Kraftstoffverbrauch."
    )
    else -> L8(
        "Sürüş tarzınızı gözden geçirmenizi öneririz.",
        "Wir empfehlen, Ihren Fahrstil zu überdenken."
    )
}.get()