package com.arobd2.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * FullCheckInScreen.kt — Tam Araç Check-In (5 adım gerçek OBD2 testi)
 *
 * 1) ELM327 adaptör & protokol testi (ATI, ATDP)
 * 2) Akü / alternatör voltajı (ATRV + PID 42)
 * 3) VIN & Kalibrasyon ID (09 02 + 09 04)
 * 4) Aktif / bekleyen / kalıcı DTC + sigorta eşleştirmesi
 * 5) TÜV / emisyon hazırlığı (Mode 01 PID 01)
 *
 * Her adım gerçek ELM327 sorgusu yürütür; demo/progress simülasyonu yoktur.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullCheckInScreen(onBack: () -> Unit) {
    var steps by remember { mutableStateOf<List<CheckStep>>(emptyList()) }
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
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = CockpitColors.header)
                }
                Text(l("✅ Tam Araç Check-In (Real Hardware)",
                    "✅ Komplett-Fahrzeug-Check-In (Echtgerät)"),
                    color = CockpitColors.txt, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Text(l("5 adım gerçek ELM327 taraması — sahte demo yok. / 5 Schritte echte ELM327-Prüfung — kein Fake-Progress.",
                "5 Schritte echte ELM327-Prüfung — kein Fake-Progress."),
                color = CockpitColors.sub, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))

            Card(colors = CardDefaults.cardColors(containerColor = CockpitColors.panel),
                border = androidx.compose.foundation.BorderStroke(1.dp, CockpitColors.line)) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("1) " + l("ELM327 adaptör & protokol",
                            "ELM327-Adapter & Protokoll"),
                            color = CockpitColors.txt, fontSize = 14.sp,
                            modifier = Modifier.weight(1f))
                        if (steps.isNotEmpty()) {
                            Box(
                                Modifier.size(10.dp).background(
                                    colors[steps[0].status] ?: Color.Gray,
                                    RoundedCornerShape(5.dp)
                                )
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("2) " + l("Akü / alternatör voltajı", "Batterie / Lichtmaschine"),
                            color = CockpitColors.txt, fontSize = 14.sp,
                            modifier = Modifier.weight(1f))
                        if (steps.size > 1) {
                            Box(
                                Modifier.size(10.dp).background(
                                    colors[steps[1].status] ?: Color.Gray,
                                    RoundedCornerShape(5.dp)
                                )
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("3) " + l("VIN & Kalibrasyon kimliği", "VIN & Kalibrierungs-ID"),
                            color = CockpitColors.txt, fontSize = 14.sp,
                            modifier = Modifier.weight(1f))
                        if (steps.size > 2) {
                            Box(
                                Modifier.size(10.dp).background(
                                    colors[steps[2].status] ?: Color.Gray,
                                    RoundedCornerShape(5.dp)
                                )
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("4) " + l("Aktif / bekleyen / kalıcı DTC",
                            "Aktive / pendente / permanente DTC"),
                            color = CockpitColors.txt, fontSize = 14.sp,
                            modifier = Modifier.weight(1f))
                        if (steps.size > 3) {
                            Box(
                                Modifier.size(10.dp).background(
                                    colors[steps[3].status] ?: Color.Gray,
                                    RoundedCornerShape(5.dp)
                                )
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("5) " + l("TÜV / emisyon hazırlığı", "TÜV / Abgasbereitschaft"),
                            color = CockpitColors.txt, fontSize = 14.sp,
                            modifier = Modifier.weight(1f))
                        if (steps.size > 4) {
                            Box(
                                Modifier.size(10.dp).background(
                                    colors[steps[4].status] ?: Color.Gray,
                                    RoundedCornerShape(5.dp)
                                )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {
                    if (running) return@Button
                    running = true
                    started = true
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            ObdRuntime.runFullCheckIn { newSteps ->
                                steps = newSteps
                            }
                        }
                        running = false
                    }
                },
                enabled = !running,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (!running) CockpitColors.acc else CockpitColors.line)
            ) {
                Text(
                    if (running) l("⏳ Tarama çalışıyor…", "⏳ Scan läuft…")
                    else if (!ObdRuntime.isConnected) l("Adaptör bağlı değil (Bağlantı Merkezi)", "Adapter nicht verbunden (Verbindungszentrale)")
                    else l("▶️ Tam Check-In'i Başlat", "▶️ Komplett-Check-In starten"),
                    fontWeight = FontWeight.Black, fontSize = 13.sp
                )
            }

            if (!ObdRuntime.isConnected) {
                Text(l("Gerçek tarama için önce ELM327 adaptörünü bağlayın (Bağlantı Merkezi). / N/A",
                    "Für echte Prüfung zuerst ELM327-Adapter verbinden (Verbindungszentrale). / N/A"),
                    color = CockpitColors.amber, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp))
            }

            if (steps.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(steps) { step ->
                        CheckStepCard(step, colors)
                    }
                }
            } else if (started && !running) {
                Text(l("Check-In sonucu bekleniyor…", "Check-In-Ergebnis wird erwartet…"),
                    color = CockpitColors.sub, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 12.dp))
            }
        }
    }
}

@Composable
private fun CheckStepCard(step: CheckStep, colors: Map<CheckStatus, Color>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CockpitColors.card),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, colors[step.status] ?: Color.Gray),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(12.dp).background(
                        colors[step.status] ?: Color.Gray,
                        RoundedCornerShape(6.dp)
                    )
                )
                Spacer(Modifier.width(8.dp))
                Text(step.title.get(), color = CockpitColors.txt,
                    fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                Text(when (step.status) {
                    CheckStatus.PENDING -> "⏳"
                    CheckStatus.RUNNING -> "⚡"
                    CheckStatus.OK -> "✓"
                    CheckStatus.WARN -> "⚠"
                    CheckStatus.FAIL -> "✗"
                    CheckStatus.NA -> "—"
                }, fontSize = 18.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(step.detail.get(), color = CockpitColors.sub,
                fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}