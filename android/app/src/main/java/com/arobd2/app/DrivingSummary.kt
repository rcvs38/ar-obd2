package com.arobd2.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrivingSummaryScreen(
    onBack: () -> Unit = {},
    durationMinutes: Int = 34,
    distanceKm: Float = 28.4f,
    avgSpeedKmh: Float = 52.1f,
    maxRpm: Int = 3150,
    avgFuelConsumption: Float = 6.2f
) {
    val ecoScore = calculateEcoScore(avgSpeedKmh, maxRpm, avgFuelConsumption)
    val co2Kg = (distanceKm * avgFuelConsumption * 0.0232f)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Sürüş Özeti & Eko-Puan / Fahrtbericht",
                        color = Color(0xFFF8FAFC),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Geri",
                            tint = Color(0xFFFF9F1C)
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color(0xFF0A0E17)
                )
            )
        },
        containerColor = Color(0xFF0A0E17)
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141B29))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("EKO-SÜRÜŞ PUANI / ECO-SCORE", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "$ecoScore / 100",
                        color = if (ecoScore >= 75) Color(0xFF10B981) else Color(0xFFFF9F1C),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (ecoScore >= 80) "Mükemmel Verimli Sürüş / Sehr effizient"
                        else "Dengeli Sürüş / Ausgewogene Fahrt",
                        color = Color(0xFF00E5FF),
                        fontSize = 13.sp
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141B29))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("SÜRÜŞ İSTATİSTİKLERİ / FAHRTDATEN", color = Color(0xFFFF9F1C), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    SummaryRow("Süre / Dauer", "$durationMinutes dk / min")
                    SummaryRow("Mesafe / Strecke", String.format("%.1f km", distanceKm))
                    SummaryRow("Ort. Hız / Ø Tempo", String.format("%.1f km/h", avgSpeedKmh))
                    SummaryRow("Maks. Devir / Max. Drehzahl", "$maxRpm RPM")
                    SummaryRow("Ort. Tüketim / Ø Verbrauch", String.format("%.1f L/100km", avgFuelConsumption))
                    SummaryRow("Tahmini CO₂", String.format("%.2f kg", co2Kg))
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color(0xFF94A3B8), fontSize = 13.sp)
        Text(value, color = Color(0xFFF8FAFC), fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

fun calculateEcoScore(
    avgSpeedKmh: Float,
    maxRpm: Int,
    avgFuelConsumption: Float,
    hardBrakingCount: Int = 0
): Int {
    var score = 100
    if (avgSpeedKmh > 110f) score -= 15
    if (maxRpm > 3500) score -= 15
    if (avgFuelConsumption > 8.5f) score -= 15
    score -= hardBrakingCount * 5
    return score.coerceIn(0, 100)
}
