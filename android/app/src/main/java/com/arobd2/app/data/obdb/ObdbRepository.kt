package com.arobd2.app.data.obdb

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * ObdbRepository — açılışta SADECE vehicles_index.json (~175 KB) okunur.
 * Araç JSON'u (0.4–850 KB) kullanıcı araç seçtiğinde diskten yüklenir.
 * Bellekte en fazla 2 signal seti tutulur (seçili araç + SAEJ1979 standart seti).
 */
object ObdbRepository {
    private const val INDEX_ASSET = "obdb/vehicles_index.json"
    private const val STANDARD = "SAEJ1979"

    val vehicles = mutableStateListOf<ObdbVehicle>()
    val indexLoaded = mutableStateOf(false)

    private var indexError = ""
    private val setCache = LinkedHashMap<String, ObdbSignalSet>()
    private val sensorCache = LinkedHashMap<String, List<ObdbSensorItem>>()

    fun lastError(): String = indexError

    suspend fun ensureIndex(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (indexLoaded.value) return@withContext true
        try {
            val text = context.assets.open(INDEX_ASSET).bufferedReader().use { it.readText() }
            val root = JSONObject(text)
            val arr = root.optJSONArray("details") ?: org.json.JSONArray()
            val parsed = mutableListOf<ObdbVehicle>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name")
                // Şablon/dot-repo'lar araç değildir.
                if (name.isBlank() || name.startsWith(".") || name.contains("template", true)) continue
                parsed.add(
                    ObdbVehicle(
                        name = name,
                        file = o.optString("file").ifBlank { "$name.json" },
                        defaultBranch = o.optString("default_branch").ifBlank { "main" },
                        url = o.optString("url"),
                    )
                )
            }
            parsed.sortBy { it.name.lowercase() }
            vehicles.clear()
            vehicles.addAll(parsed)
            indexError = ""
            indexLoaded.value = true
            true
        } catch (e: Exception) {
            indexError = e.message ?: "Index okunamadı"
            false
        }
    }

    suspend fun standardSet(context: Context): ObdbSignalSet? = loadSet(context, STANDARD)

    suspend fun vehicleSet(context: Context, name: String): ObdbSignalSet? {
        if (name.isBlank()) return null
        return loadSet(context, name)
    }

    private suspend fun loadSet(context: Context, name: String): ObdbSignalSet? = withContext(Dispatchers.IO) {
        val cached = synchronized(this) { setCache[name] }
        if (cached != null) return@withContext cached
        try {
            val path = "obdb/${name}.json"
            val text = context.assets.open(path).bufferedReader().use { it.readText() }
            val set = ObdbSignalSet.fromJson(text)
            synchronized(this) {
                setCache[name] = set
                sensorCache.remove(name)
                while (setCache.size > 2) setCache.remove(setCache.keys.first())
            }
            set
        } catch (e: Exception) {
            indexError = "$name okunamadı: ${e.message}"
            null
        }
    }

    /** UI için hafif sensör listesi; pahalı JSON nesneleri burada tutulmaz. */
    fun sensorsOf(set: ObdbSignalSet?, source: ObdbSource, cacheKey: String): List<ObdbSensorItem> {
        if (set == null) return emptyList()
        val cached = synchronized(this) { sensorCache[cacheKey] }
        if (cached != null) return cached
        val items = mutableListOf<ObdbSensorItem>()
        for (command in set.commands) {
            for (signal in command.signals) {
                items.add(
                    ObdbSensorItem(
                        key = "${source.name}:${signal.id}",
                        id = signal.id,
                        name = signal.name,
                        category = signal.path,
                        unit = signal.fmt.unit,
                        min = signal.fmt.min,
                        max = signal.fmt.max,
                        hdr = command.hdr,
                        command = command,
                        fmt = signal.fmt,
                        source = source,
                    )
                )
            }
        }
        items.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        synchronized(this) {
            sensorCache[cacheKey] = items
            while (sensorCache.size > 2) sensorCache.remove(sensorCache.keys.first())
        }
        return items
    }

    fun categoriesOf(items: List<ObdbSensorItem>): List<String> =
        items.asSequence().map { it.category }.distinct().sortedBy { it.lowercase() }.take(40).toList()
}
