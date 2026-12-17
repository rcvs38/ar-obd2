package com.arobd2.app

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * PidSupportScanner.kt - v3.3.0 "Professional Core"
 *
 * Baglanti aninda 0100 / 0120 / 0140 / 0160 bitmask sorgularinin sonuclarini
 * cozerek desteklenen Mode 01 PID'leri onbellege alir. Ayrica secili OBDb
 * aracinin komutlari (mode 01/22/21) icin "NO DATA" / ERROR filtresi uygulanir.
 */
object PidSupportScanner {
    /** ELM327 komutlari: 4er baytlik destek bitmask'i (PID 01-20, 21-40, ...). */
    val BITMASK_COMMANDS = listOf("0100", "0120", "0140", "0160")

    private data class MaskEntry(val mode: Int, val startPid: Int, val bits: Int)

    private val supported = ConcurrentHashMap<String, Boolean>()
    @Volatile var scanComplete: Boolean = false
        private set
    @Volatile var bitmaskRaw: String = ""
        private set
    @Volatile var supportedCount: Int = 0
        private set

    fun reset() {
        supported.clear()
        scanComplete = false
        bitmaskRaw = ""
        supportedCount = 0
    }

    /** Bitmask yanitlarindan (41 00 BE 3E B8 13 gibi) desteklenen PID'leri kaydeder. */
    fun ingest(raw: String) {
        if (raw.isBlank()) return
        bitmaskRaw = (bitmaskRaw + "\n" + raw).takeLast(4000).trimStart('\n')
        val up = raw.uppercase(Locale.ROOT).replace(">".toRegex(), "")
        // Tum satirlardaki 41 xx yy yy yy yy dizilerini tara.
        val regex = Regex("41\\s*([0-9A-F]{2})((?:\\s*[0-9A-F]{2}){4})")
        regex.findAll(up).forEach { m ->
            val startHex = m.groupValues[1]
            val start = startHex.toIntOrNull(16)?.let { base ->
                // 00 -> PID 01-20, 20 -> 21-40, 40 -> 41-60 ...
                (base / 0x20) * 0x20 + 1
            } ?: return@forEach
            val bytes = m.groupValues[2].replace(Regex("\\s+"), "").chunked(2)
                .mapNotNull { it.toIntOrNull(16) }
            if (bytes.size < 4) return@forEach
            var mask = 0
            for (b in bytes) mask = (mask shl 8) or b
            // MSB = en kucuk PID, LSB = en buyuk PID.
            for (bit in 0 until 32) {
                val pid = start + bit
                val ok = (mask and (1 shl (31 - bit))) != 0
                supported["01:${"%02X".format(pid)}"] = ok
            }
        }
        supportedCount = supported.count { it.value }
    }

    fun markComplete() { scanComplete = true }

    fun isSupported(mode: String, pid: String): Boolean {
        val key = "${mode.trim().uppercase(Locale.ROOT)}:${pid.replace(" ", "").uppercase(Locale.ROOT)}"
        if (mode.equals("01", true)) {
            // Bitmask taramasi yapilmadiysa (eski adaptor) soruyu engelleme: acik birak.
            return supported[key] ?: true
        }
        return supported[key] ?: true // 22/21 UDS komutlari bitmask disinda; varsayilan izinli
    }

    /** OBDb komutunu desteklenmiyorsa "bilinmiyor" isaretler; bozuk adaptorde bloklamaz. */
    fun markUnsupported(mode: String, pid: String) {
        val key = "${mode.uppercase(Locale.ROOT)}:${pid.uppercase(Locale.ROOT)}"
        supported.putIfAbsent(key, false)
    }

    fun isObdbCommandSupported(mode: String, parameter: String): Boolean =
        isSupported(mode, parameter)

    fun summary(): String = if (scanComplete)
        "PID destek: $supportedCount (${BITMASK_COMMANDS.joinToString(" / ")})"
    else "PID destek taramasi bekliyor"
}
