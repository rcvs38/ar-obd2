package com.arobd2.app

import android.content.Context
import kotlinx.coroutines.*
import java.io.File
import java.io.FileOutputStream
import org.json.JSONObject

/**
 * Basitleştirilmiş LiveDataCaptureService - sadece temel JSON kaydetme
 */
class LiveDataCaptureServiceSimple(
    private val context: Context
) {
    companion object {
        private const val CAPTURE_FILE = "arobd2_live_capture.json"
    }
    
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    /**
     * Basit JSON dosyası oluşturur
     */
    fun createSimpleCapture() {
        scope.launch {
            try {
                val jsonData = JSONObject().apply {
                    put("timestamp", System.currentTimeMillis())
                    put("app_version", "AR-OBD2 v2.2.4")
                    put("status", "ready_for_pc_sync")
                    put("vehicle", JSONObject().apply {
                        put("brand", "Demo")
                        put("model", "Vehicle")
                        put("vin", "DEMO123456789")
                    })
                }
                
                val file = File(context.getExternalFilesDir(null), CAPTURE_FILE)
                FileOutputStream(file).use { fos ->
                    fos.write(jsonData.toString(2).toByteArray(Charsets.UTF_8))
                }
                
                // Download klasörüne kopyala
                val downloadDir = File(context.getExternalFilesDir(null), "Download")
                if (!downloadDir.exists()) downloadDir.mkdirs()
                val downloadFile = File(downloadDir, CAPTURE_FILE)
                file.copyTo(downloadFile, overwrite = true)
                
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    fun stop() {
        scope.cancel()
    }
}