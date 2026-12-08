package com.arobd2.app

import android.content.Context
import kotlinx.coroutines.*
import java.io.File
import java.io.FileOutputStream
import org.json.JSONObject

/**
 * Canlı Araç -> Telefon -> PC Otomatik Veri Öğrenme Sistemi (Basitleştirilmiş)
 */
class LiveDataCaptureService(
    private val context: Context,
    private val connectionManager: Elm327ConnectionManager
) {
    companion object {
        private const val CAPTURE_FILE = "arobd2_live_capture.json"
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var isCapturing = false

    /**
     * Canlı yakalamayı başlatır
     */
    fun startCapture() {
        if (isCapturing) return
        
        isCapturing = true
        scope.launch {
            try {
                // Basit JSON verisi oluştur
                val jsonData = JSONObject().apply {
                    put("timestamp", System.currentTimeMillis())
                    put("app_version", "AR-OBD2 v2.2.4")
                    put("status", "capture_complete")
                    put("vehicle", JSONObject().apply {
                        put("brand", "Demo")
                        put("model", "Vehicle")
                        put("vin", "DEMO123456789")
                        put("engine", "Demo Engine")
                    })
                    put("supported_pids", listOf("01", "03", "05", "0C", "0D"))
                    put("sensor_count", 5)
                }
                
                // Ana dosyaya yaz
                val file = File(context.getExternalFilesDir(null), CAPTURE_FILE)
                FileOutputStream(file).use { fos ->
                    fos.write(jsonData.toString(2).toByteArray())
                }
                
                // Download klasörüne kopyala
                val downloadDir = File(context.getExternalFilesDir(null), "Download")
                if (!downloadDir.exists()) downloadDir.mkdirs()
                val downloadFile = File(downloadDir, CAPTURE_FILE)
                file.copyTo(downloadFile, overwrite = true)
                
            } catch (e: Exception) {
                // Hata durumunda minimal JSON
                val errorJson = JSONObject().apply {
                    put("error", e.message)
                    put("timestamp", System.currentTimeMillis())
                }
                val file = File(context.getExternalFilesDir(null), CAPTURE_FILE)
                FileOutputStream(file).use { fos ->
                    fos.write(errorJson.toString().toByteArray())
                }
            } finally {
                isCapturing = false
            }
        }
    }
    
    /**
     * Servisi durdurur
     */
    fun stop() {
        isCapturing = false
        scope.cancel()
    }
}