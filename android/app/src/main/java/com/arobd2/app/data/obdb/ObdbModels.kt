package com.arobd2.app.data.obdb

import org.json.JSONArray
import org.json.JSONObject

/** vehicles_index.json içindeki hafif araç kaydı. */
data class ObdbVehicle(
    val name: String,
    val file: String,
    val defaultBranch: String,
    val url: String,
) {
    val label: String get() = name.replace('-', ' ')
}

/** Signaldaki `fmt` bloğu. OBDb v3 şemasıyla birebir eşleşir. */
data class ObdbFormat(
    val bix: Int = 0,
    val len: Int,
    val mul: Double = 1.0,
    val div: Double = 1.0,
    val add: Double = 0.0,
    val unit: String = "scalar",
    val min: Double? = null,
    val max: Double? = null,
    val sign: Boolean = false,
    val blsb: Boolean = false,
    val nullmin: Double? = null,
    val nullmax: Double? = null,
    val map: Map<String, String> = emptyMap(),
)

data class ObdbSignal(
    val id: String,
    val name: String,
    val path: String,
    val fmt: ObdbFormat,
    val suggestedMetric: String = "",
)

/** `cmd` bir map'tir: {"22": "F190"}, {"01": "0C"} veya {"21": "05"}. */
data class ObdbCommand(
    val hdr: String,
    val rax: String = "",
    val cmd: Map<String, String>,
    val freq: Double = 0.0,
    val signals: List<ObdbSignal>,
) {
    val mode: String get() = cmd.keys.firstOrNull().orEmpty()

    val parameter: String get() = cmd.values.firstOrNull().orEmpty()

    /** Komut kuyruğunda aynı sorguyu iki kez göndermemek için kararlı anahtar. */
    val key: String get() = "$hdr|${cmd.entries.sortedBy { it.key }.joinToString(",") { "${it.key}=${it.value}" }}"

    /** ELM327'ye gönderilecek komut metni. */
    fun toElmCommand(): String = when {
        mode.isEmpty() -> ""
        mode == "01" || mode == "21" -> mode + parameter.replace(" ", "")
        else -> "$mode " + parameter.replace(" ", "").chunked(2).joinToString(" ")
    }
}

data class ObdbSignalSet(
    val notice: String = "",
    val commands: List<ObdbCommand>,
) {
    val signalCount: Int get() = commands.sumOf { it.signals.size }

    companion object {
        /** Gizli alanları ve açıklamaları atlayarak bellek kullanımını düşürür. */
        fun fromJson(text: String): ObdbSignalSet {
            val root = JSONObject(text)
            val commands = mutableListOf<ObdbCommand>()
            val arr = root.optJSONArray("commands") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                val cmdObj = c.optJSONObject("cmd") ?: continue
                val cmd = LinkedHashMap<String, String>()
                cmdObj.keys().forEach { key -> cmd[key] = cmdObj.optString(key) }
                if (cmd.isEmpty()) continue
                val signals = mutableListOf<ObdbSignal>()
                val sigArr = c.optJSONArray("signals") ?: JSONArray()
                for (j in 0 until sigArr.length()) {
                    val s = sigArr.optJSONObject(j) ?: continue
                    if (s.optBoolean("hidden", false)) continue
                    val fmtObj = s.optJSONObject("fmt") ?: continue
                    val fmt = parseFormat(fmtObj) ?: continue
                    signals.add(
                        ObdbSignal(
                            id = s.optString("id"),
                            name = s.optString("name").ifBlank { s.optString("id") },
                            path = s.optString("path").ifBlank { "Diğer" },
                            fmt = fmt,
                            suggestedMetric = s.optString("suggestedMetric"),
                        )
                    )
                }
                if (signals.isEmpty()) continue
                commands.add(
                    ObdbCommand(
                        hdr = c.optString("hdr").ifBlank { "7E0" },
                        rax = c.optString("rax"),
                        cmd = cmd,
                        freq = c.optDouble("freq", 0.0),
                        signals = signals,
                    )
                )
            }
            return ObdbSignalSet(root.optString("notice"), commands)
        }

        private fun parseFormat(o: JSONObject): ObdbFormat? {
            val len = o.optInt("len", 0)
            if (len <= 0) return null
            val map = mutableMapOf<String, String>()
            o.optJSONObject("map")?.let { m ->
                m.keys().forEach { key ->
                    val v = m.opt(key)
                    map[key] = when (v) {
                        is JSONObject -> v.optString("value", v.optString("description", key))
                        else -> v?.toString() ?: key
                    }
                }
            }
            return ObdbFormat(
                bix = o.optInt("bix", 0),
                len = len,
                mul = optDouble(o, "mul", 1.0),
                div = optDouble(o, "div", 1.0).takeIf { it != 0.0 } ?: 1.0,
                add = optDouble(o, "add", 0.0),
                unit = o.optString("unit", "scalar").ifBlank { "scalar" },
                min = optDoubleOrNull(o, "min"),
                max = optDoubleOrNull(o, "max"),
                sign = o.optBoolean("sign", false),
                blsb = o.optBoolean("blsb", false),
                nullmin = optDoubleOrNull(o, "nullmin"),
                nullmax = optDoubleOrNull(o, "nullmax"),
                map = map,
            )
        }

        private fun optDouble(o: JSONObject, key: String, default: Double): Double =
            try { if (o.has(key)) o.getDouble(key) else default } catch (_: Exception) { default }

        private fun optDoubleOrNull(o: JSONObject, key: String): Double? =
            try { if (o.has(key) && !o.isNull(key)) o.getDouble(key) else null } catch (_: Exception) { null }
    }
}

enum class ObdbSource { VEHICLE, STANDARD }

/** UI'da gösterilecek sade sensör kaydı; ham JSON nesnesi tutulmaz. */
data class ObdbSensorItem(
    val key: String,
    val id: String,
    val name: String,
    val category: String,
    val unit: String,
    val min: Double?,
    val max: Double?,
    val hdr: String,
    val command: ObdbCommand,
    val fmt: ObdbFormat,
    val source: ObdbSource,
) {
    val commandKey: String get() = command.key
    val sourceLabel: String get() = if (source == ObdbSource.VEHICLE) "ARAÇ" else "SAE"
}

/** Komut kuyruğundan dönen ham yanıt (ayrıştırılmaz; parser'a bırakılır). */
data class ObdbRawResult(
    val key: String,
    val hdr: String,
    val raw: String,
    val error: String = "",
)
