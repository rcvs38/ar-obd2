package com.arobd2.app

import android.content.Context
import com.arobd2.app.data.obdb.ObdbRepository
import com.arobd2.app.data.obdb.ObdbVehicle

/**
 * VinAutoMatcher.kt - v3.3.0 "Professional Core"
 *
 * ECU baglantisi kurulduktan sonra Mode 09 PID 02 / UDS 22 F1 90 ile 17 haneli
 * VIN okur; WMI (ilk 3 karakter) ve 10. karakter (model yili) cozumler.
 * OBDb vehicles_index.json icindeki 931 araci, WMI -> marka eslesmesi ve
 * model ailesi ipucu ile puanlanarak en iyi aday secilir.
 */
object VinAutoMatcher {

    data class VinInfo(
        val vin: String,
        val wmi: String,
        val brand: String,
        val modelYear: Int?,
        val modelHint: String,
        val raw: String,
    ) {
        val isValid: Boolean get() = vin.length == 17
    }

    data class VinMatch(
        val vin: String,
        val wmi: String,
        val brand: String,
        val modelYear: Int?,
        val vehicle: ObdbVehicle?,
        val score: Int,
        val suggestionText: String,
    )

    /** ISO 3779 / SAE J2735 - 30 yillik model yili dongusu. */
    private val YEAR_CHARS = "ABCDEFGHJKLMNPRSTVWXY1234567890"

    fun decode(vinRaw: String, raw: String = ""): VinInfo? {
        val vin = vinRaw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (vin.length != 17 || vin.any { it !in 'A'..'Z' && it !in '0'..'9' }) return null
        val wmi = vin.substring(0, 3)
        val brand = Vehicles.brandFromVin(vin)
            ?: Vehicles.brandsMatching(wmi).firstOrNull()
            ?: ""
        val yearChar = vin[9]
        val modelYear = YEAR_CHARS.indexOf(yearChar).takeIf { it >= 0 }?.let { 2010 + it }
        val modelHint = vin.substring(3, 8)
        return VinInfo(vin, wmi, brand, modelYear, modelHint, raw)
    }

    /**
     * VIN'i OBDb indeksiyle eslestirir. vehicles_index.json yalnizca ad/file/
     * url tasiyicidir; WMI'dan marka, VIN VDS'den model ailesi ipucu cikarilir.
     * Puanlama: marka on eki + yil uyumu + VDS model ipucu + marka govdesi.
     */
    suspend fun match(
        context: Context,
        info: VinInfo,
        candidates: List<ObdbVehicle>? = null,
    ): VinMatch {
        val vehicleList = candidates ?: loadVehicles(context)
        val normalizedBrand = normalize(info.brand)
        fun score(v: ObdbVehicle): Int {
            val name = normalize(v.name)
            var s = 0
            if (normalizedBrand.isNotBlank() && name.startsWith(normalizedBrand)) s += 60
            val tokens = name.split('-', ' ').filter { it.length >= 3 }
            if (tokens.any { it.length >= 4 && info.modelHint.contains(it, true) }) s += 30
            if (v.name.equals(info.brand, true)) s += 20
            if (name.contains(normalize(info.modelHint))) s += 10
            // Marka govdesi (ornek "BMW") her zaman tek basina adaydir.
            if (normalizedBrand.isNotBlank() && name == normalizedBrand) s += 15
            return s
        }
        val best = vehicleList.maxByOrNull { score(it) }?.takeIf { score(it) > 0 }
        val label = best?.label ?: info.brand.ifBlank { "Bilinmeyen" }
        val detail = buildString {
            append("Araciniz tespit edildi: ")
            append(label)
            if (info.modelYear != null) append(" (${info.modelYear})")
        }
        return VinMatch(
            vin = info.vin, wmi = info.wmi, brand = info.brand,
            modelYear = info.modelYear, vehicle = best,
            score = best?.let { score(it) } ?: 0,
            suggestionText = "$detail - Secilsin mi?",
        )
    }

    private suspend fun loadVehicles(context: Context): List<ObdbVehicle> {
        if (!ObdbRepository.indexLoaded.value) ObdbRepository.ensureIndex(context)
        return ObdbRepository.vehicles.toList()
    }

    /** Ornek: WBA -> BMW, WVW -> Volkswagen; known WMI table in Vehicles object. */
    fun brandFromWmi(wmi: String): String? = Vehicles.brandsMatching(wmi.uppercase()).firstOrNull()

    private fun normalize(s: String): String = s.trim()
        .replace(Regex("[^A-Za-z0-9]+"), "")
        .lowercase()

    /** Test/edilmis VIN ornekleri icin hafif dogrulama. */
    fun isValidVin(vin: String): Boolean = vin.length == 17 &&
        vin.none { it in "IOQioq" } && vin.count { it.isDigit() } >= 6

    /**
     * Birleşik seçim: OBDb aracı + eski araç DB (banner/sigorta) + VIN kaydı.
     * - OBDb sensör dosyası (931 araç indeksi) Prefs.setObdbVehicle ile seçilir.
     * - Banner'daki araç adı Prefs.selectedVehicle üzerinden güncellenir.
     * - Sigorta eşleşmesi marka üzerinden FuseDatabase.matchDtc/matchModule ile çalışır.
     */
    fun applySelection(
        context: Context,
        obdbVehicle: ObdbVehicle?,
        vin: String? = null,
        brandHint: String? = null,
        modelYear: Int? = null,
    ): VehicleDef? {
        if (obdbVehicle != null) {
            Prefs.setObdbVehicle(obdbVehicle.name)
        }
        val vinClean = vin?.trim()?.uppercase()?.takeIf { it.length == 17 }
        if (vinClean != null) Prefs.persistVehicleVin(vinClean)

        val brand = brandHint?.takeIf { it.isNotBlank() }
            ?: vinClean?.let { Vehicles.brandFromVin(it) }
            ?: obdbVehicle?.name?.substringBefore('-')?.let { token ->
                Vehicles.brands.firstOrNull { it.equals(token, true) || normalize(it) == normalize(token) }
            }
            ?: ""

        val oldMatch = findBestVehicleDef(brand, obdbVehicle?.label ?: obdbVehicle?.name ?: "", modelYear)
        if (oldMatch != null) {
            Prefs.setVehicle(oldMatch.id)
            if (brand.isNotBlank()) Prefs.persistLastBrand(brand)
        } else if (brand.isNotBlank()) {
            // Marka biliniyorsa en azından marka bazlı ilk kaydı seç (banner/sigorta için).
            val byBrand = Vehicles.byBrand(brand).firstOrNull()
            if (byBrand != null) {
                Prefs.setVehicle(byBrand.id)
                Prefs.persistLastBrand(brand)
            }
        }
        return oldMatch ?: Prefs.selectedVehicle.takeIf { it.id.isNotBlank() }
    }

    private fun findBestVehicleDef(brand: String, label: String, modelYear: Int?): VehicleDef? {
        val candidates = if (brand.isNotBlank()) Vehicles.byBrand(brand) else Vehicles.all
        if (candidates.isEmpty()) return null
        val labelN = normalize(label)
        val yearStr = modelYear?.toString()
        return candidates.maxByOrNull { v ->
            var s = 0
            val modelN = normalize(v.model)
            val genN = normalize(v.generationLabel)
            val hay = modelN + " " + genN
            // Model adı token eşleşmesi
            labelN.split('-', ' ', '_').filter { it.length >= 3 }.forEach { tok ->
                if (hay.contains(tok)) s += 10
                if (modelN == tok) s += 20
            }
            if (yearStr != null && (v.yearLabel.contains(yearStr) || v.year.contains(yearStr))) s += 15
            if (brand.isNotBlank() && v.brand.equals(brand, true)) s += 5
            s
        }?.takeIf {
            // En azından marka eşleşmesi veya anlamlı skor olsun
            (brand.isNotBlank() && it.brand.equals(brand, true)) || findScore(it, labelN) > 0
        } ?: if (brand.isNotBlank()) candidates.firstOrNull() else null
    }

    private fun findScore(v: VehicleDef, labelN: String): Int {
        val hay = normalize(v.model) + " " + normalize(v.generationLabel)
        return labelN.split('-', ' ', '_').filter { it.length >= 3 }.count { hay.contains(it) }
    }
}
