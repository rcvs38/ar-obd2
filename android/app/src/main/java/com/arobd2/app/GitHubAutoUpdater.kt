package com.arobd2.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * GitHubAutoUpdater.kt — Uygulama her açılışta GitHub Releases API'sini kontrol eder;
 * yeni sürüm varsa .apk indirilir ve kullanıcıya kurulum bildirimi gösterilir.
 */
object GitHubAutoUpdater {
    private const val TAG = "AROBD2-Updater"
    // Repository: rcvs38/kaytom-full (KAYTOM) yerine kendi deposunu kullanın
    var repo: String = "rcvs38/ar-obd2"          // örn: kullanici/ad
    private const val RELEASE_API = "https://api.github.com/repos/%s/releases/latest"
    private const val RELEASE_ASSET = "https://github.com/%s/releases/tag/v%s"

    data class UpdateInfo(val version: String, val apkUrl: String?, val notes: String)

    fun repoUrl(): String = RELEASE_API.format(repo)

    /** Mevcut sürümü döndürür (AndroidManifest versionName). */
    fun currentVersion(context: Context): String {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName ?: "0.0.0"
        } catch (e: PackageManager.NameNotFoundException) {
            "0.0.0"
        }
    }

    /**
     * GitHub Releases'ten son sürüm bilgisini çeker. Yeni sürüm varsa veriyi döndürür.
     * @return null = güncel veya yeni sürüm yok; aksi halde UpdateInfo
     */
    fun checkForUpdate(context: Context, onResult: (UpdateInfo?) -> Unit, onError: (String) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val conn = URL(RELEASE_API.format(repo)).openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                conn.setRequestProperty("User-Agent", "AR-OBD2-Android")
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                if (conn.responseCode != 200) {
                    withContext(Dispatchers.Main) { onError("GitHub API HTTP ${conn.responseCode}") }
                    return@launch
                }
                val text = conn.inputStream.bufferedReader().readText()
                val json = JSONObject(text)
                val latestTag = json.optString("tag_name", "").removePrefix("v")
                val notes = json.optString("body", "")
                val current = currentVersion(context)
                var apkUrl: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        if (a.optString("name").lowercase().endsWith(".apk")) {
                            apkUrl = a.optString("browser_download_url")
                            break
                        }
                    }
                }
                val newVersion = compareVersions(latestTag, current) > 0
                withContext(Dispatchers.Main) {
                    if (newVersion) onResult(UpdateInfo(latestTag, apkUrl, notes)) else onResult(null)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onError(e.message ?: "Güncelleme kontrol hatası") }
            }
        }
    }

    private fun compareVersions(a: String, b: String): Int {
        val pa = a.split(".").mapNotNull { it.toIntOrNull() }
        val pb = b.split(".").mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return if (x > y) 1 else -1
        }
        return 0
    }

    /**
     * APK'yı arka planda indirir ve paket yükleyiciye yönlendirir.
     * Android 7+ için Uri.fromFile() yasak olduğundan FileProvider URI'si kullanılır.
     * İlerleme için progress callback: (downloadedBytes, totalBytes) -> Unit
     */
    fun downloadAndInstall(
        context: Context,
        url: String,
        onProgress: ((Long, Long) -> Unit)? = null,
        onResult: (Boolean) -> Unit = {}
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            var ok = false
            try {
                val file = File(context.cacheDir, "AR-OBD2-update.apk")
                if (file.exists()) file.delete()
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 20000
                conn.readTimeout = 20000
                conn.instanceFollowRedirects = true
                val totalBytes = conn.contentLengthLong
                val minApkSize = 100_000L
                conn.inputStream.use { input ->
                    file.outputStream().use { output ->
                        val buffer = ByteArray(262144)
                        var downloaded = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            onProgress?.let { withContext(Dispatchers.Main) { it(downloaded, if (totalBytes > 0) totalBytes else 0L) } }
                        }
                    }
                }
                if (file.length() < minApkSize) throw IllegalStateException("İndirilen APK geçersiz (boyut: ${file.length()} bytes)")
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context.applicationContext,
                    "${context.packageName}.fileprovider",
                    file,
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                withContext(Dispatchers.Main) { context.startActivity(intent) }
                ok = true
            } catch (e: Exception) {
                Log.e(TAG, "İndirme/kurulum hatası", e)
            }
            withContext(Dispatchers.Main) { onResult(ok) }
        }
    }

    /** Yeni sürümün release sayfasını tarayıcıda açar (manuel indirme). */
    fun openReleasePage(context: Context, version: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW,
                Uri.parse(RELEASE_ASSET.format(repo, version)))
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Tarayıcı açılamadı", e)
        }
    }
}
