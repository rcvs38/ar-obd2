package com.arobd2.app.data.obdb

import kotlin.math.max
import kotlin.math.min

/**
 * OBDbSignalParser — ham ELM327 hex yanıtını gerçek sayısal değere çevirir.
 *
 * • Boşluklu ("7E8 04 62 F1 90 01 2C") ve boşluksuz ("7E80462F190012C") yanıtları destekler.
 * • CAN başlığını (7E8 / 18DAF110) ve ISO-TP PCI baytlarını (04 / 10 0A / 21) atar.
 * • OBDb v3 `fmt`alanlarını uygular: bix, len, blsb, sign, mul, div, add, min/max,
 *   nullmin/nullmax ve enum `map`. Bit sıralaması MSB-first (OBDb .schemas ile aynı).
 */
object ObdbSignalParser {

    data class Parsed(
        val value: Double?,
        val text: String,
        val rawBytes: List<Int>,
        val enumText: String? = null,
        val error: String = "",
    ) {
        val isValid: Boolean get() = value != null
    }

    /** Bir komut yanıtından ilgili sinyali okur. */
    fun parse(raw: String, command: ObdbCommand, fmt: ObdbFormat): Parsed {
        val mode = command.mode
        val payload = decodePayload(raw, mode, command.parameter)
        if (payload.isEmpty()) {
            return Parsed(null, "—", emptyList(), error = errorOf(raw))
        }
        val bitCount = fmt.bix + fmt.len
        if (fmt.bix < 0 || bitCount > payload.size * 8) {
            return Parsed(null, "—", payload, error = "Veri kısa (${payload.size} bayt)")
        }
        val rawValue = extractBits(payload, fmt.bix, fmt.len, fmt.blsb)
        val enumText = fmt.map[rawValue.toString()]
        val signed = if (fmt.sign && fmt.len < 64 && (rawValue and (1L shl (fmt.len - 1))) != 0L) {
            rawValue - (1L shl fmt.len)
        } else rawValue

        val scaled = (signed.toDouble() * fmt.mul / fmt.div) + fmt.add
        val clamped = if (fmt.max != null && fmt.min != null && fmt.max!! > fmt.min!!) {
            max(fmt.min!!, min(fmt.max!!, scaled))
        } else scaled
        val eps = 1e-12
        val isNull = (fmt.nullmin != null && clamped <= fmt.nullmin!! + eps) ||
            (fmt.nullmax != null && clamped >= fmt.nullmax!! - eps)
        if (isNull) return Parsed(null, "—", payload, enumText, "Geçersiz (null)")

        val text = if (enumText != null) enumText else formatNumber(clamped) + " " + unitLabel(fmt.unit)
        return Parsed(clamped, text.trim(), payload, enumText)
    }

    /** Yanıttaki servis + PID eşleşmesinden sonraki veri baytlarını çıkarır. */
    fun decodePayload(raw: String, mode: String, parameter: String): List<Int> {
        if (raw.isBlank()) return emptyList()
        val upper = raw.uppercase()
        if (listOf("NO DATA", "UNABLE TO CONNECT", "STOPPED", "ERROR", "BUS INIT").any { upper.contains(it) }) {
            return emptyList()
        }
        val withPci = mutableListOf<Int>()
        val lines = raw.replace(">", "\n").split(Regex("[\\r\\n]+"))
        for (line in lines) {
            val clean = line.trim()
            if (clean.isEmpty()) continue
            if (listOf("NO DATA", "SEARCHING", "STOPPED", "ERROR", "UNABLE", "ATSH", "ATZ").any { clean.contains(it, true) }) continue
            val bytes = tokenBytes(clean)
            if (bytes.isEmpty()) continue
            withPci.addAll(bytes)
        }
        if (withPci.isEmpty()) return emptyList()

        val service = try {
            if (mode.isBlank()) -1 else (mode.toInt(16) + 0x40) and 0xFF
        } catch (_: Exception) { -1 }
        if (service < 0) return emptyList()
        val pidBytes = parameter.replace(" ", "").chunked(2).mapNotNull { it.toIntOrNull(16) }

        // PCI'siz ve PCI'li yorumları dene; bazı klonlar ISO-TP baytlarını hiç göndermez,
        // bazıları extended addressing kullanır. İkisi de güvenle çözümlenir.
        val stripped = stripPciPerLine(raw)
        for (candidate in listOf(stripped, withPci)) {
            findData(candidate, service, pidBytes)?.let { return it }
        }
        return emptyList()
    }

    private fun stripPciPerLine(raw: String): List<Int> {
        val out = mutableListOf<Int>()
        for (line in raw.replace(">", "\n").split(Regex("[\\r\\n]+"))) {
            val clean = line.trim()
            if (clean.isEmpty() ||
                listOf("NO DATA", "SEARCHING", "STOPPED", "ERROR", "UNABLE", "ATSH", "ATZ")
                    .any { clean.contains(it, true) }
            ) continue
            val bytes = tokenBytes(clean)
            if (bytes.isEmpty()) continue
            val body = when (bytes[0] and 0xF0) {
                0x00 -> bytes.drop(1)          // single frame: [len]
                0x10 -> bytes.drop(3)          // first frame: [1x, size hi, size lo]
                0x20, 0x30 -> bytes.drop(1)    // consecutive / flow control
                else -> bytes                  // ISO-TP olmayan doğrudan yanıt
            }
            out.addAll(body)
        }
        return out
    }

    private fun tokenBytes(line: String): List<Int> {
        val out = mutableListOf<Int>()
        for (piece in line.split(Regex("\\s+"))) {
            val t = piece.trim().uppercase()
            if (t.isEmpty() || !t.all { it.isDigit() || it in 'A'..'F' }) continue
            when {
                t.length == 8 && t.startsWith("18DA") -> continue // 29-bit CAN ID
                t.length == 3 && t.toInt(16) in 0x700..0x7FF -> continue // 11-bit CAN ID
                t.length >= 5 && t.substring(0, 3).toIntOrNull(16) in 0x700..0x7FF -> {
                    var i = 3
                    while (i + 1 < t.length) {
                        out.add(t.substring(i, i + 2).toInt(16))
                        i += 2
                    }
                }
                t.length % 2 == 0 -> {
                    var i = 0
                    while (i < t.length) {
                        out.add(t.substring(i, i + 2).toInt(16))
                        i += 2
                    }
                }
            }
        }
        return out
    }

    private fun findData(bytes: List<Int>, service: Int, pid: List<Int>): List<Int>? {
        for (i in bytes.indices) {
            if (bytes[i] != service) continue
            var j = i + 1
            var ok = true
            for (p in pid) {
                if (j >= bytes.size || bytes[j] != p) { ok = false; break }
                j++
            }
            if (!ok) continue
            // Mode 03/07/0A gibi PID'siz servislerde servis baytından sonrası veridir.
            if (j >= bytes.size) return emptyList()
            return bytes.subList(j, bytes.size)
        }
        return null
    }

    /** OBDb .schemas Scaling._extract_bits ile aynı MSB-first mantığı. */
    private fun extractBits(data: List<Int>, bix: Int, len: Int, bytesLsb: Boolean): Long {
        val bytes = ByteArray(data.size) { data[it].toByte() }
        var working = bytes
        if (bytesLsb && len > 8) {
            val start = bix / 8
            val count = (len + 7) / 8
            val end = min(start + count, bytes.size)
            if (end > start) {
                val reversed = ByteArray(end - start) { bytes[end - 1 - it] }
                val copy = bytes.copyOf()
                reversed.copyInto(copy, start)
                working = copy
            }
        }
        var result = 0L
        for (i in bix until bix + len) {
            val byteIdx = i / 8
            if (byteIdx >= working.size) break
            val bitIdx = 7 - (i % 8)
            if (working[byteIdx].toInt() and (1 shl bitIdx) != 0) {
                result = result or (1L shl (bix + len - i - 1))
            }
        }
        return result
    }

    fun formatNumber(v: Double): String = when {
        v.isNaN() || v.isInfinite() -> "—"
        kotlin.math.abs(v) >= 1000 -> "%.0f".format(v)
        kotlin.math.abs(v) >= 100 -> "%.1f".format(v)
        kotlin.math.abs(v) >= 1 -> "%.2f".format(v)
        else -> "%.3f".format(v)
    }

    fun unitLabel(unit: String): String = when (unit) {
        "celsius" -> "°C"
        "fahrenheit" -> "°F"
        "volts", "voltsDc" -> "V"
        "millivolts" -> "mV"
        "percent" -> "%"
        "rpm", "revolutionsPerMinute" -> "rpm"
        "kilometersPerHour" -> "km/h"
        "milesPerHour" -> "mph"
        "kilometers" -> "km"
        "miles" -> "mi"
        "bars" -> "bar"
        "kilopascal" -> "kPa"
        "psi" -> "psi"
        "amps" -> "A"
        "milliamps" -> "mA"
        "newtonMeters" -> "Nm"
        "seconds" -> "s"
        "milliseconds" -> "ms"
        "liters" -> "L"
        "litersPerHour" -> "L/h"
        "degrees" -> "°"
        "scalar", "unknown", "" -> ""
        else -> unit.replace(Regex("([a-z])([A-Z])"), "$1 $2").lowercase()
    }

    private fun errorOf(raw: String): String = when {
        raw.isBlank() -> "Yanıt yok"
        raw.contains("NO DATA", true) -> "NO DATA"
        raw.contains("ERROR", true) -> "ERROR"
        raw.contains("STOPPED", true) -> "STOPPED"
        else -> "Yanıt ayrıştırılamadı"
    }
}
