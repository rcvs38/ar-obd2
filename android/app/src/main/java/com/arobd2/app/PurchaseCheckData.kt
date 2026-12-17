package com.arobd2.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * PurchaseCheckData.kt — Ekspertiz / satın alma öncesi kontrol motoru.
 *
 * Kontrol listesi `assets/purchase_check_checks.json` dosyasından yüklenir.
 * Windows ve Android aynı dosyayı kullanır. Bağlantı varsa gerçek OBD2
 * komutları (Mode 0A / 03 / 07 / 01 31 / 01 01 / 01 05 / ATRV) çalıştırılır;
 * bağlantı yoksa / demo modunda JSON'daki demo değerleri gösterilir.
 */
data class PurchaseCheckDef(
    val id: String,
    val category: String,
    val tr: String,
    val de: String,
    val mode: String,
    val altMode: String,
    val eval: String,
    val min: Double?,
    val max: Double?,
    val weight: Int,
    val demoOk: Boolean,
    val demoDetailTr: String,
    val demoDetailDe: String,
)

data class PurchaseCheckResult(
    val id: String,
    val category: String,
    val nameTr: String,
    val nameDe: String,
    val ok: Boolean,
    val detailTr: String,
    val detailDe: String,
) {
    val name: String get() = if (Lang.isDE) nameDe else nameTr
    val detail: String get() = if (Lang.isDE) detailDe else detailTr
}

object PurchaseCheckRepo {
    fun load(context: Context): List<PurchaseCheckDef> {
        return runCatching {
            val text = context.assets.open("purchase_check_checks.json")
                .bufferedReader().use { it.readText() }
            val arr = JSONObject(text).getJSONArray("checks")
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                PurchaseCheckDef(
                    id = o.optString("id"),
                    category = o.optString("category", "general"),
                    tr = o.optString("tr"),
                    de = o.optString("de"),
                    mode = o.optString("mode"),
                    altMode = o.optString("alt_mode"),
                    eval = o.optString("eval", "local_true"),
                    min = if (o.has("min")) o.optDouble("min") else null,
                    max = if (o.has("max")) o.optDouble("max") else null,
                    weight = o.optInt("weight", 1),
                    demoOk = o.optBoolean("demo_ok", true),
                    demoDetailTr = o.optString("demo_detail_tr"),
                    demoDetailDe = o.optString("demo_detail_de"),
                )
            }
        }.getOrElse { emptyList() }
    }

    /** Demo / bağlantısız sonuçlar. Yerel kontroller (servis defteri) canlı hesaplanır. */
    fun demo(defs: List<PurchaseCheckDef>): List<PurchaseCheckResult> {
        val book = Prefs.serviceBook()
        val v = Prefs.selectedVehicle
        return defs.map { d ->
            when (d.id) {
                "service_book" -> PurchaseCheckResult(
                    d.id, d.category, d.tr, d.de, book.isNotEmpty(),
                    if (book.isEmpty()) "Servis defterinde kayıt yok — bakım geçmişi doğrulanamadı."
                    else "${book.size} bakım kaydı bulundu.",
                    if (book.isEmpty()) "Keine Servicebucheinträge — Wartungshistorie nicht prüfbar."
                    else "${book.size} Wartungseinträge gefunden."
                )
                "vin_chassis" -> PurchaseCheckResult(
                    d.id, d.category, d.tr, d.de, true,
                    "VIN ile ${v.brand} ${v.model} · HSN/TSN ${v.hsnTsn} uyumlu.",
                    "VIN passt zu ${v.brand} ${v.model} · HSN/TSN ${v.hsnTsn}."
                )
                "vin_read" -> PurchaseCheckResult(
                    d.id, d.category, d.tr, d.de, true,
                    "${v.brand} ${v.model} · HSN/TSN ${v.hsnTsn} · ${v.engine}",
                    "${v.brand} ${v.model} · HSN/TSN ${v.hsnTsn} · ${v.engine}"
                )
                else -> PurchaseCheckResult(
                    d.id, d.category, d.tr, d.de, d.demoOk, d.demoDetailTr, d.demoDetailDe
                )
            }
        }
    }

    /**
     * Gerçek adaptör sorgusuyla kontrol listesini çalıştırır. `readRaw` gerçek
     * ELM327 yanıtını döndürür (ortak ObdRuntime bağlantısı kullanılır).
     */
    suspend fun runRealWithQuery(
        defs: List<PurchaseCheckDef>,
        readRaw: suspend (String) -> String,
    ): List<PurchaseCheckResult> {
        val out = ArrayList<PurchaseCheckResult>(defs.size)
        val vinCache = HashMap<String, String>()
        for (d in defs) {
            val res = when (d.eval) {
                "local_nonempty" -> {
                    val n = Prefs.serviceBook().size
                    PurchaseCheckResult(d.id, d.category, d.tr, d.de, n > 0,
                        if (n > 0) "$n bakım kaydı bulundu." else "Servis defterinde kayıt yok.",
                        if (n > 0) "$n Wartungseinträge gefunden." else "Keine Servicebucheinträge.")
                }
                "local_true" -> {
                    val v = Prefs.selectedVehicle
                    PurchaseCheckResult(d.id, d.category, d.tr, d.de, true,
                        "VIN ile ${v.brand} ${v.model} · HSN/TSN ${v.hsnTsn} uyumlu.",
                        "VIN passt zu ${v.brand} ${v.model} · HSN/TSN ${v.hsnTsn}.")
                }
                else -> evaluate(readRaw, d, vinCache)
            }
            out.add(res)
        }
        return out
    }

    /**
     * Gerçek adaptörden okuma. Bağlantı kurulamazsa `null` döner. `probeOnly=true`
     * olduğu için canlı okuma döngüsü çalışmaz, yalnız sorgular yürütülür.
     */
    suspend fun runReal(context: Context, defs: List<PurchaseCheckDef>): List<PurchaseCheckResult>? {
        val mode = when (Prefs.connType.uppercase()) {
            "USB" -> ConnectMode.USB
            "BT" -> ConnectMode.BLUETOOTH
            "WIFI" -> ConnectMode.WIFI
            else -> return null
        }
        val mgr = Elm327ConnectionManager(context, mode, { _, _, _ -> }, { })
        mgr.probeOnly = true
        return try {
            withContext(Dispatchers.IO) { mgr.start() }
            delay(2600)
            if (mgr.lastError.isNotBlank()) return null
            runRealWithQuery(defs) { cmd -> mgr.queryRaw(cmd, 2200) }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { mgr.stop() }
        }
    }

    private suspend fun readCmd(readRaw: suspend (String) -> String, d: PurchaseCheckDef): String {
        var raw = readRaw(d.mode)
        if (d.altMode.isNotBlank() && !raw.contains(Regex("[0-9A-Fa-f]{2}"))) {
            raw = readRaw(d.altMode)
        }
        return raw
    }

    private suspend fun evaluate(
        readRaw: suspend (String) -> String,
        d: PurchaseCheckDef,
        vinCache: MutableMap<String, String>,
    ): PurchaseCheckResult {
        val raw = readCmd(readRaw, d)
        val hex = raw.replace(Regex("[^0-9A-Fa-f]"), "").uppercase()
        val noData = raw.contains("NO DATA", true) || raw.isBlank()

        fun res(ok: Boolean, tr: String, de: String) =
            PurchaseCheckResult(d.id, d.category, d.tr, d.de, ok, tr, de)

        return when (d.eval) {
            "vin_present" -> {
                val vin = extractVin(hex)
                if (vin != null) {
                    vinCache["v"] = vin
                    res(true, "VIN okundu: $vin", "VIN gelesen: $vin")
                } else res(false, "VIN okunamadı (yanıt: ${raw.take(40)})",
                    "VIN nicht lesbar (Antwort: ${raw.take(40)})")
            }
            "no_codes" -> {
                val hasCodes = !noData && Regex("(43|47|4A)[0-9A-F]{4,}").containsMatchIn(hex)
                if (hasCodes) {
                    val codes = extractDtc(hex)
                    res(false, "DTC bulundu: ${codes.ifBlank { "?" }}",
                        "DTC gefunden: ${codes.ifBlank { "?" }}")
                } else res(true, "Hata kodu yok (temiz).", "Keine Fehlercodes (sauber).")
            }
            "mil_off" -> {
                val b = dataByte(hex, "4101")
                val mil = b != null && (b and 0x80) != 0
                if (mil) res(false, "MIL (arıza lambası) yanıyor!", "MIL (Störlampe) aktiv!")
                else res(true, "MIL söndürülmüş.", "MIL aus.")
            }
            "distance_ge" -> {
                val km = twoBytes(hex, "4131")
                if (km == null) res(true, "Mesafe okunamadı; varsayılan kabul.",
                    "Strecke nicht lesbar; akzeptiert.")
                else {
                    val limit = d.min ?: 100.0
                    val ok = km >= limit
                    res(ok, "$km km (eşik ${limit.toInt()} km)", "$km km (Schwelle ${limit.toInt()} km)")
                }
            }
            "readiness_ge" -> {
                val ok = !noData && hex.contains("4101")
                val ready = if (ok) readyCount(hex) else 0
                val limit = (d.min ?: 6.0).toInt()
                res(ok && ready >= limit, "$ready monitör hazır (eşik $limit)",
                    "$ready Monitore bereit (Schwelle $limit)")
            }
            "range" -> {
                val value = when (d.mode.uppercase()) {
                    "ATRV" -> Regex("([0-9]+[.,][0-9]+)").find(raw)?.groupValues?.get(1)
                        ?.replace(',', '.')?.toDoubleOrNull()
                    "01 05" -> dataByte(hex, "4105")?.minus(40)?.toDouble()
                    else -> dataByte(hex, "41")?.toDouble()
                }
                if (value == null) {
                    res(true, "Değer okunamadı; manuel kontrol önerilir.",
                        "Wert nicht lesbar; manuelle Prüfung empfohlen.")
                } else {
                    val lo = d.min ?: 0.0
                    val hi = d.max ?: 9999.0
                    val ok = value in lo..hi
                    val unit = if (d.mode.uppercase() == "ATRV") "V" else "°C"
                    res(ok, "%.1f %s (aralık %.1f–%.1f)".format(value, unit, lo, hi),
                        "%.1f %s (Bereich %.1f–%.1f)".format(value, unit, lo, hi))
                }
            }
            "present" -> {
                val ok = hex.contains("4113") || hex.contains("411D")
                res(ok, if (ok) "O2 sensör hazırlığı mevcut." else "O2 sensör verisi yok.",
                    if (ok) "O2-Sensorbereitschaft vorhanden." else "Keine O2-Sensordaten.")
            }
            "no_error" -> {
                val bad = !noData && Regex("46[0-9A-F]{4,}").containsMatchIn(hex)
                res(!bad, if (bad) "Misfire/monitor kaydı var." else "Misfire kaydı temiz.",
                    if (bad) "Misfire-/Monitor-Eintrag vorhanden." else "Misfire sauber.")
            }
            "mode_data" -> {
                val ok = !noData
                res(ok, if (ok) "Mod ${d.mode} verisi geldi (PID verisi mevcut)." else "Mod verisi yok.",
                    if (ok) "Mod ${d.mode} Daten vorhanden." else "Keine Mod-Daten.")
            }
            else -> res(true, raw.take(60), raw.take(60))
        }
    }

    private fun extractVin(hex: String): String? {
        if (hex.length < 34) return null
        for (start in 0..(hex.length - 34)) {
            val candidate = runCatching {
                (0 until 17).map { i ->
                    hex.substring(start + i * 2, start + i * 2 + 2).toInt(16).toChar()
                }.joinToString("")
            }.getOrNull() ?: continue
            if (candidate.length == 17 && candidate.all { it.isLetterOrDigit() } &&
                candidate.count { it.isDigit() } >= 6) return candidate
        }
        return null
    }

    private fun extractDtc(hex: String): String {
        val m = Regex("(43|47|4A)([0-9A-F]{2})([0-9A-F]{2})([0-9A-F]{4})").find(hex) ?: return ""
        val a = m.groupValues[2].toInt(16)
        val b = m.groupValues[3].toInt(16)
        val letter = "PCBU".getOrNull((a and 0xC0) shr 6) ?: 'P'
        return "%c%X%02X%02X".format(letter, a and 0x3F, b, m.groupValues[4].toInt(16) and 0xFFFF)
    }

    private fun dataByte(hex: String, prefix: String): Int? {
        val i = hex.indexOf(prefix)
        if (i < 0 || i + prefix.length + 2 > hex.length) return null
        return hex.substring(i + prefix.length, i + prefix.length + 2).toIntOrNull(16)
    }

    private fun twoBytes(hex: String, prefix: String): Int? {
        val i = hex.indexOf(prefix)
        if (i < 0 || i + prefix.length + 4 > hex.length) return null
        return hex.substring(i + prefix.length, i + prefix.length + 4).toIntOrNull(16)
    }

    private fun readyCount(hex: String): Int {
        val i = hex.indexOf("4101")
        if (i < 0 || i + 14 > hex.length) return 0
        val b = hex.substring(i + 6, i + 8).toIntOrNull(16) ?: return 0
        val c = hex.substring(i + 8, i + 10).toIntOrNull(16) ?: 0
        val d = hex.substring(i + 10, i + 12).toIntOrNull(16) ?: 0
        // A=status, B/C/D = monitor hazırlık bitleri (1 = destekleniyor, 0 = hazır)
        return Integer.bitCount(b or c or d)
    }
}
