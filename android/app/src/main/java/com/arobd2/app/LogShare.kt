package com.arobd2.app

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/**
 * LogShare.kt - v3.3.0
 * Tek tusla initLog'u .txt olarak kaydedip sistem paylasimina gonderir.
 */
object LogShare {
    fun shareInitLog(context: Context, text: String) {
        try {
            val dir = File(context.cacheDir, "logs").apply { mkdirs() }
            val file = File(dir, "ar-obd2-initlog-${System.currentTimeMillis()}.txt")
            file.writeText(text)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "AR-OBD2 Baglanti Gunlugu")
                putExtra(Intent.EXTRA_TEXT, text.take(20000))
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "initLog paylas"))
        } catch (e: Exception) {
            Toast.makeText(context, "Log paylasim hatasi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
