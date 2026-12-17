package com.arobd2.app

import java.util.Locale

/**
 * ElmCommandFormatter.kt - v3.3.0 "Professional Core"
 *
 * Tek satirlik standart sorgularin sonuna beklenen yanit sayisini ekler
 * (ornek "010C 1"). Orijinal ELM327 hizli yanit verir; klon v2.1 gibi
 * adaptorler '?' veya ERROR donerse otomatik olarak normal moda (sayisiz)
 * dusulur ve sonraki tum komutlar normal bicimde gonderilir.
 */
object ElmCommandFormatter {
    @Volatile var fastCountEnabled: Boolean = true
        private set

    private val warned = mutableSetOf<String>()

    fun reset() {
        fastCountEnabled = true
        warned.clear()
    }

    fun disable() { fastCountEnabled = false }

    /**
     * Beklenen yanit sayisi eklenebilir mi? Yalnizca tek satirlik, mode 01/09
     * gibi standalone OBD komutlari; AT komutlari ve cok satirli UDS (22 F1 90)
     * asla degistirilmez.
     */
    fun canFastCount(cmd: String): Boolean {
        if (!fastCountEnabled) return false
        val t = cmd.trim().uppercase(Locale.ROOT)
        if (t.startsWith("AT")) return false
        if (t.contains(" ")) return false // 09 02, 22 F1 90 gibi komutlar
        return Regex("^(01|03|07|0A|09)[0-9A-F]{2}$").matches(t)
    }

    /** "010C" -> "010C 1". Hizli mod kapaliysa aynen dondurur. */
    fun format(cmd: String): String = if (canFastCount(cmd)) "${cmd.trim()} 1" else cmd.trim()

    /**
     * Ham yanitta klon hatasi varsa hizli modu kalici olarak kapatir.
     * '?' tek basina bazen veri yok anlamina gelebilir; bu nedenle ERROR/
     * UNABLE/BUSY veya '?' iceren bos yanit kesin kabul edilir.
     */
    fun observe(cmd: String, raw: String) {
        if (!fastCountEnabled) return
        if (!canFastCount(cmd)) return
        val up = raw.uppercase(Locale.ROOT)
        val bad = up.contains("ERROR") || up.contains("UNABLE") ||
            up.contains("BUS INIT") || up.trim() == "?" || up.contains("?\r") ||
            up.contains("?\n")
        if (bad) {
            fastCountEnabled = false
            warned.add(cmd)
        }
    }

    fun lastWarnings(): List<String> = warned.toList()
}
