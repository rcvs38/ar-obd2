package com.arobd2.app

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val CHECK_INTERVAL_MS = 4000L

/**
 * ConnectionWatchdog v3.3.0 - Canlı Otomatik Arıza Bekçisi & Çözüm Merkezi
 *
 * Özellikler:
 * • Her 4 saniyede bir (ELM327 Mutex kuyruğuyla çakışmadan):
 *   - 01 01 (MIL/DTC sayısı) kontrolü
 *   - Mode 03 (Confirmed/Aktif DTC) taraması
 *   - Mode 07 (Pending/Bekleyen DTC) taraması
 * • Yeni arıza veya kritik sensör anormalliği yakalandığında
 *   açılan ekranın en üstünde sesli ve dokunulabilir kırmızı/turuncu
 *   canlı uyarı banner'ı (Alert Banner) gösterir.
 * • Banner'a dokunulunca açılan detay ekranında:
 *   - Sorunun yeri/sistemi, aciliyet seviyesi
 *   - Seçili araç marka/model + DTC koduyla tek dokunuşla
 *   - YouTube Video Çözümleri ve Google Teknik Rehberler aramasını
 *   açan butonlar.
 */
class ConnectionWatchdog(
    private val context: Context,
    private val scope: CoroutineScope,
    private val reconnect: suspend () -> Boolean,
    private val onState: (String) -> Unit,
    private val onNewDtc: (String, String) -> Unit,
    private val onSensorAnomaly: (String, String, Double) -> Unit = { _, _, _ -> },
    private val onAlertBanner: (AlertBannerData) -> Unit = { _ -> },
) {
    @Volatile private var enabled = false
    @Volatile private var attempts = 0
    private var job: Job? = null

    // Son bilinen DTC setleri (değişiklik tespiti için)
    private var lastActiveDtcs = mutableSetOf<String>()
    private var lastPendingDtcs = mutableSetOf<String>()

    // Kritik sensör eşik değerleri
    private val criticalThresholds = mapOf(
        "COOLANT_TEMP" to 105.0,   // °C
        "ENGINE_LOAD" to 95.0,     // %
        "MAP" to 250.0,            // kPa (turbo aşırı basınç)
        "INTAKE_TEMP" to 80.0,     // °C
        "MAF" to 500.0,            // g/s (anormal yüksek)
        "RPM" to 6500.0,           // aşırı devir
        "OBD_VOLT" to 11.5,        // V (düşük voltaj)
        "FUEL_LEVEL" to 5.0,       // % (rezerv)
    )

    /** Alert banner verisi. */
    data class AlertBannerData(
        val title: String,
        val message: String,
        val severity: Severity,  // CRITICAL (kırmızı), WARNING (turuncu), INFO (mavi)
        val dtcCode: String? = null,
        val sensorName: String? = null,
        val onAction: () -> Unit = {},
    )

    enum class Severity { CRITICAL, WARNING, INFO }

    fun start() {
        if (job?.isActive == true) return
        enabled = true
        attempts = 0
        lastActiveDtcs.clear()
        lastPendingDtcs.clear()
        job = scope.launch(Dispatchers.IO) {
            while (isActive && enabled) {
                delay(CHECK_INTERVAL_MS)
                if (!enabled || ObdRuntime.connecting) continue
                val fs = ObdRuntime.readFaultStatus()
                // Aktif DTC'lerin yeni girişi
                val newActive = fs.activeDtcs - lastActiveDtcs
                if (newActive.isNotEmpty()) {
                    newActive.forEach { code ->
                        val severity = Severity.CRITICAL
                        onNewDtc(code, severity.name)
                        val brand = Prefs.selectedVehicle.brand.ifBlank { "Araç" }
                        val model = Prefs.selectedVehicle.model.ifBlank { "" }
                        onAlertBanner(AlertBannerData(
                            title = "🔴 YENİ ARIZA TESPİT EDİLDİ",
                            message = "$brand $model - $code (Aktif)",
                            severity = severity,
                            dtcCode = code,
                            onAction = { /* Detay ekranı açılacak */ }
                        ))
                    }
                    lastActiveDtcs = fs.activeDtcs.toMutableSet()
                }
                val newPending = fs.pendingDtcs - lastPendingDtcs
                if (newPending.isNotEmpty()) {
                    newPending.forEach { code ->
                        onNewDtc(code, Severity.WARNING.name)
                        val brand = Prefs.selectedVehicle.brand.ifBlank { "Araç" }
                        val model = Prefs.selectedVehicle.model.ifBlank { "" }
                        onAlertBanner(AlertBannerData(
                            title = "🟡 BEKLEYEN ARIZA (Pending)",
                            message = "$brand $model - $code",
                            severity = Severity.WARNING,
                            dtcCode = code,
                            onAction = { /* Detay ekranı açılacak */ }
                        ))
                    }
                    lastPendingDtcs = fs.pendingDtcs.toMutableSet()
                }
                // Eski DTC'ler silindiyse temizle
                if (fs.activeDtcs.isEmpty()) lastActiveDtcs.clear()
                if (fs.pendingDtcs.isEmpty()) lastPendingDtcs.clear()

                checkCriticalSensors()
            }
        }
    }

    private fun checkCriticalSensors() {
        LiveRuntime.readings.forEach { (sensor, value) ->
            if (!value.isFinite()) return@forEach
            criticalThresholds[sensor]?.let { threshold ->
                val isCritical = when (sensor) {
                    "OBD_VOLT", "FUEL_LEVEL" -> value < threshold  // alt sınır
                    else -> value > threshold  // üst sınır
                }
                if (isCritical) {
                    val desc = when (sensor) {
                        "COOLANT_TEMP" -> "Motor soğutma suyu aşırı sıcak (${"%.0f".format(value)}°C > ${"%.0f".format(threshold)}°C)"
                        "ENGINE_LOAD" -> "Motor yükü aşırı yüksek (${"%.0f".format(value)}%)"
                        "MAP" -> "Turbo/İntake basıncı aşırı (${"%.0f".format(value)} kPa)"
                        "INTAKE_TEMP" -> "Emme havası sıcaklığı yüksek (${"%.0f".format(value)}°C)"
                        "MAF" -> "Kütle hava akışı anormal (${"%.1f".format(value)} g/s)"
                        "RPM" -> "Motor devri aşırı (${value.toInt()} rpm)"
                        "OBD_VOLT" -> "Sistem voltajı düşük (${"%.2f".format(value)} V)"
                        "FUEL_LEVEL" -> "Yakıt seviyesi rezervde (${"%.0f".format(value)}%)"
                        else -> "Sensör anormalliği: $sensor = $value"
                    }
                    val severity = if (sensor == "COOLANT_TEMP" || sensor == "OBD_VOLT") Severity.CRITICAL else Severity.WARNING
                    onSensorAnomaly(sensor, desc, value)
                    val brand = Prefs.selectedVehicle.brand.ifBlank { "Araç" }
                    val model = Prefs.selectedVehicle.model.ifBlank { "" }
                    onAlertBanner(AlertBannerData(
                        title = if (severity == Severity.CRITICAL) "🔴 KRİTİK SENSÖR UYARISI" else "🟡 SENSÖR ANORMALLİĞİ",
                        message = "$brand $model - $desc",
                        severity = severity,
                        sensorName = sensor,
                        onAction = { /* Detay ekranı açılacak */ }
                    ))
                }
            }
        }
    }

    fun stop() {
        enabled = false
        job?.cancel()
        job = null
        attempts = 0
        lastActiveDtcs.clear()
        lastPendingDtcs.clear()
    }
}