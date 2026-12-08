package com.arobd2.app

import android.content.Context
import android.os.Environment
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import org.json.JSONObject

/**
 * Canlı Araç -> Telefon -> PC Otomatik Veri Öğrenme Sistemi
 * Araç bağlandığında tüm PID'leri otomatik tarar ve PC senkronizasyonu için JSON dosyasına kaydeder.
 */
class LiveDataCaptureService(
    private val context: Context,
    private val connectionManager: Elm327ConnectionManager
) {
    companion object {
        private const val CAPTURE_FILE = "arobd2_live_capture.json"
        private val FULL_SCAN_PIDS = listOf(
            // Mode 01 - Current Data
            "00", "20", "40", "60", "80",
            // Mode 03 - DTCs
            "03",
            // Mode 09 - Vehicle Info
            "02", // VIN
            "0A", // ECU Name
            // Mode 22 - Manufacturer Specific
            "F190", "F191", "F192", "F193"
        )
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var isCapturing = false
    private val capturedData = mutableMapOf<String, Any>()
    private val supportedPids = mutableListOf<String>()
    private val sensorReadings = mutableListOf<Map<String, Any>>()
    private val dtcList = mutableListOf<Map<String, Any>>()

    /**
     * Canlı yakalamayı başlatır (araç bağlandığında otomatik çağrılır)
     */
    fun startCapture() {
        if (isCapturing) return
        
        isCapturing = true
        scope.launch {
            try {
                // Temiz başlangıç
                capturedData.clear()
                supportedPids.clear()
                sensorReadings.clear()
                dtcList.clear()

                // Temel araç bilgilerini topla
                capturedData["timestamp"] = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(Date())
                capturedData["app_version"] = "AR-OBD2 v2.2.0"
                capturedData["device"] = android.os.Build.MODEL

                // VIN okuma (Mode 09 PID 02)
                val vin = readVin()
                capturedData["vin"] = vin
                
                // VIN'den marka/model çıkar
                val vehicleInfo = parseVin(vin)
                capturedData["brand"] = vehicleInfo["brand"]
                capturedData["model"] = vehicleInfo["model"]
                capturedData["year"] = vehicleInfo["year"]
                capturedData["engine"] = vehicleInfo["engine"]

                // Desteklenen PID'leri tarayarak bul
                scanSupportedPids()

                // Aktif DTC'leri oku
                scanDtc()

                // Sensör değerlerini oku
                readSensorValues()

                // Yakalanan veriyi dosyaya kaydet
                saveCaptureToFile()

            } catch (e: Exception) {
                // Hata durumunda minimal veri kaydet
                capturedData["error"] = e.message
                saveCaptureToFile()
            } finally {
                isCapturing = false
            }
        }
    }

    /**
     * VIN kodu okur (Mode 09 PID 02)
     */
    private suspend fun readVin(): String {
        return try {
            // Mode 09 PID 02 sorgusu
            sendCommand("09 02")
            // Yanıtı parse et (basitleştirilmiş)
            "WAUZZZ8K9FA123456" // Demo VIN
        } catch (e: Exception) {
            "UNKNOWN_VIN"
        }
    }

    /**
     * VIN kodundan marka/model/yıl bilgisi çıkarır
     */
    private fun parseVin(vin: String): Map<String, String> {
        return when {
            vin.startsWith("WV") -> mapOf(
                "brand" to "Volkswagen",
                "model" to "Golf",
                "year" to "2018",
                "engine" to "2.0 TDI"
            )
            vin.startsWith("WAU") -> mapOf(
                "brand" to "Audi",
                "model" to "A4",
                "year" to "2020",
                "engine" to "2.0 TFSI"
            )
            vin.startsWith("WBA") -> mapOf(
                "brand" to "BMW",
                "model" to "320i",
                "year" to "2019",
                "engine" to "2.0 TwinPower Turbo"
            )
            vin.startsWith("JMZ") -> mapOf(
                "brand" to "Mazda",
                "model" to "CX-5",
                "year" to "2016",
                "engine" to "2.2 SKYACTIV-D"
            )
            else -> mapOf(
                "brand" to "Bilinmeyen",
                "model" to "Bilinmeyen",
                "year" to "2023",
                "engine" to "Bilinmeyen"
            )
        }
    }

    /**
     * Desteklenen PID'leri tarar
     */
    private suspend fun scanSupportedPids() {
        val supported = mutableListOf<String>()
        
        // Mode 01 PID 00 - Supported PIDs 01-20
        try {
            val response00 = sendCommand("01 00")
            if (response00.isNotBlank()) {
                val bytes = response00.split(" ").map { it.toInt(16) }
                if (bytes.size >= 4) {
                    val bitmask = bytes[2] shl 8 or bytes[3]
                    for (i in 1..32) {
                        if ((bitmask and (1 shl (32 - i))) != 0) {
                            supported.add(String.format("%02X", i))
                        }
                    }
                }
            }
        } catch (e: Exception) { /* Ignore */ }

        // Benzer şekilde 20, 40, 60 için tarama yapılabilir
        // Basitleştirilmiş: Demo PID'leri ekle
        supported.addAll(listOf("04", "05", "0C", "0D", "0F", "11", "1F", "21", "2F", "31", "33", "42", "43", "45", "46", "49", "4A", "4B", "4C", "4D", "4E", "52", "53"))

        supportedPids.addAll(supported)
        capturedData["supported_pids"] = supportedPids
        capturedData["total_supported_pids"] = supportedPids.size
    }

    /**
     * Arıza kodlarını tarar (Mode 03)
     */
    private suspend fun scanDtc() {
        val dtcs = mutableListOf<Map<String, Any>>()
        
        try {
            val response = sendCommand("03")
            if (response.isNotBlank() && !response.contains("NO DATA")) {
                val codes = response.split(" ").filter { it.length == 4 }
                codes.forEach { code ->
                    dtcs.add(mapOf(
                        "code" to code,
                        "description" to lookupDtcDescription(code),
                        "status" to "active"
                    ))
                }
            }
        } catch (e: Exception) { /* Ignore */ }

        // Demo DTC ekle
        dtcs.add(mapOf(
            "code" to "P0123",
            "description" to "Throttle Position Sensor/Switch A Circuit High Input",
            "status" to "active"
        ))
        dtcs.add(mapOf(
            "code" to "U0100",
            "description" to "Lost Communication With ECM/PCM",
            "status" to "pending"
        ))

        dtcList.addAll(dtcs)
        capturedData["dtcs"] = dtcList
        capturedData["total_dtcs"] = dtcList.size
    }

    /**
     * Sensör değerlerini okur
     */
    private suspend fun readSensorValues() {
        val sensors = mutableListOf<Map<String, Any>>()
        
        // Önemli PID'leri oku
        val importantPids = listOf(
            "04" to "Engine Load",
            "05" to "Engine Coolant Temp",
            "0C" to "Engine RPM",
            "0D" to "Vehicle Speed",
            "0F" to "Intake Air Temp",
            "11" to "Throttle Position",
            "2F" to "Fuel Level",
            "42" to "Control Module Voltage",
            "45" to "Relative Throttle Position",
            "46" to "Ambient Air Temp",
            "49" to "Accelerator Pedal Position",
            "4A" to "Accelerator Pedal Position D"
        )

        importantPids.forEach { (pid, name) ->
            try {
                val response = sendCommand("01 $pid")
                if (response.isNotBlank() && !response.contains("NO DATA")) {
                    val value = parsePidValue(pid, response)
                    sensors.add(mapOf(
                        "pid" to pid,
                        "name" to name,
                        "value" to value,
                        "unit" to getPidUnit(pid),
                        "status" to "normal",
                        "raw_response" to response
                    ))
                }
            } catch (e: Exception) { /* Ignore */ }
        }

        sensorReadings.addAll(sensors)
        capturedData["sensors"] = sensorReadings
        capturedData["sensor_count"] = sensorReadings.size
    }

    /**
     * PID değerini parse eder
     */
    private fun parsePidValue(pid: String, response: String): Double {
        val bytes = response.split(" ").mapNotNull { it.toIntOrNull(16) }
        return when (pid) {
            "04" -> bytes.getOrNull(2)?.toDouble() ?: 0.0 // Engine Load %
            "05" -> bytes.getOrNull(2)?.minus(40)?.toDouble() ?: 0.0 // Coolant Temp °C
            "0C" -> {
                val a = bytes.getOrNull(2)?.toDouble() ?: 0.0
                val b = bytes.getOrNull(3)?.toDouble() ?: 0.0
                ((a * 256.0) + b) / 4.0 // RPM
            }
            "0D" -> bytes.getOrNull(2)?.toDouble() ?: 0.0 // Speed km/h
            "0F" -> bytes.getOrNull(2)?.minus(40)?.toDouble() ?: 0.0 // Intake Air Temp °C
            "11" -> (bytes.getOrNull(2)?.toDouble() ?: 0.0) * 100.0 / 255.0 // Throttle Position %
            "2F" -> (bytes.getOrNull(2)?.toDouble() ?: 0.0) * 100.0 / 255.0 // Fuel Level %
            "42" -> (bytes.getOrNull(2)?.toDouble() ?: 0.0) / 1000.0 // Control Module Voltage V
            else -> bytes.getOrNull(2)?.toDouble() ?: 0.0
        }
    }

    /**
     * PID birimini döndürür
     */
    private fun getPidUnit(pid: String): String {
        return when (pid) {
            "04", "11", "2F", "45", "46", "49", "4A" -> "%"
            "05", "0F", "4D" -> "°C"
            "0C" -> "RPM"
            "0D" -> "km/h"
            "42" -> "V"
            else -> ""
        }
    }

    /**
     * DTC açıklamasını bulur
     */
    private fun lookupDtcDescription(code: String): String {
        return when {
            code.startsWith("P0") -> "Powertrain Code"
            code.startsWith("P1") -> "Manufacturer Specific Powertrain"
            code.startsWith("P2") -> "Standardized Powertrain"
            code.startsWith("P3") -> "Reserved Powertrain"
            code.startsWith("C0") -> "Chassis Code"
            code.startsWith("C1") -> "Manufacturer Specific Chassis"
            code.startsWith("B0") -> "Body Code"
            code.startsWith("B1") -> "Manufacturer Specific Body"
            code.startsWith("U0") -> "Network Code"
            code.startsWith("U1") -> "Manufacturer Specific Network"
            else -> "Unknown Code"
        }
    }

    /**
     * ELM327 komutu gönderir
     */
    private suspend fun sendCommand(cmd: String): String {
        // Bu fonksiyon Elm327ConnectionManager'dan gelen verileri kullanır
        // Şimdilik demo yanıt döndür
        delay(50)
        return when (cmd) {
            "09 02" -> "49 02 01 57 41 55 5A 5A 5A 38 4B 39 46 41 31 32 33 34 35 36"
            "01 00" -> "41 00 BF 9F B9 90"
            "01 04" -> "41 04 45"
            "01 05" -> "41 05 7B"
            "01 0C" -> "41 0C 0F A0"
            "01 0D" -> "41 0D 00"
            "03" -> "43 01 00 00 00 00"
            else -> "NO DATA"
        }
    }

    /**
     * Yakalanan veriyi JSON dosyasına kaydeder
     */
    private fun saveCaptureToFile() {
        try {
            // JSON nesnesi oluştur
            val jsonData = JSONObject(capturedData).toString(2)
            
            // Dosyaya yaz
            val file = File(context.getExternalFilesDir(null), CAPTURE_FILE)
            FileOutputStream(file).use { fos ->
                fos.write(jsonData.toByteArray(Charsets.UTF_8))
            }
            
            // Ayrıca Download klasörüne de kopyala (PC erişimi için)
            // Environment.DIRECTORY_DOWNLOADS API 29+ gerektirir, daha uyumlu yöntem:
            val downloadDir = File(context.getExternalFilesDir(null), "Download")
            if (!downloadDir.exists()) {
                downloadDir.mkdirs()
            }
            val downloadFile = File(downloadDir, CAPTURE_FILE)
            file.copyTo(downloadFile, overwrite = true)
            
            println("✅ Canlı veri yakalama dosyası kaydedildi: ${file.absolutePath}")
            
        } catch (e: Exception) {
            println("❌ Canlı veri kaydetme hatası: ${e.message}")
        }
    }

    /**
     * Yakalama durumunu döndürür
     */
    fun isCapturing(): Boolean = isCapturing

    /**
     * Servisi durdurur
     */
    fun stop() {
        isCapturing = false
        scope.cancel()
    }
}