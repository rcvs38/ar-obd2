package com.arobd2.app

/**
 * FuseDatabase.kt — marka bazlı sigorta (Sicherung) ve röle referans haritası.
 *
 * ÖNEMLİ: Sigorta numaraları kasa/motor/donanım seviyesine göre değişebilir.
 * Bu harita, seçilen markanın yaygın kasa tipleri için doğru DEVRE eşleştirmesini
 * yapar; kullanıcıya kutuyu, sigorta numarasını, amperini ve test edilecek devreyi
 * gösterir. Araç veritabanındaki gerçek sigorta sayıları (fuse_layout) ayrıca
 * başlıkta gösterilir.
 */
data class FuseEntry(
    val box: String,
    val no: String,
    val amp: String,
    val tag: String,
    val tr: String,
    val de: String,
)

data class FuseMatch(
    val entry: FuseEntry,
    val reasonTr: String,
    val reasonDe: String,
)

data class BrandFuseMap(
    val brand: String,
    val noteTr: String,
    val noteDe: String,
    val boxes: LinkedHashMap<String, List<FuseEntry>>,
)

object FuseDatabase {

    private fun f(box: String, no: String, amp: String, tag: String, tr: String, de: String) =
        FuseEntry(box, no, amp, tag, tr, de)

    private fun map(
        brand: String,
        noteTr: String,
        noteDe: String,
        vararg boxes: Pair<String, List<FuseEntry>>,
    ): BrandFuseMap {
        val m = LinkedHashMap<String, List<FuseEntry>>()
        boxes.forEach { m[it.first] = it.second }
        return BrandFuseMap(brand, noteTr, noteDe, m)
    }

    private val GENERIC_ENGINE = listOf(
        f("engine", "F1", "30A", "abs", "ABS/ESP pompası ve valf bloğu", "ABS/ESP-Pumpe und Ventilblock"),
        f("engine", "F2", "15A", "fuel_pump", "Yakıt pompası / yakıt kontrol modülü", "Kraftstoffpumpe / Kraftstoffsteuermodul"),
        f("engine", "F3", "10A", "injector", "Enjektörler ve ateşleme bobinleri", "Einspritzventile und Zündspulen"),
        f("engine", "F4", "7.5A", "o2", "Oksijen sensörü ısıtıcıları", "Lambdasonden-Heizung"),
        f("engine", "F5", "5A", "ecm", "Motor kontrol ünitesi (ECM/PCM) beslemesi", "Motorsteuergerät (ECM/PCM) Versorgung"),
        f("engine", "F6", "20A", "wiper", "Ön silecek motoru / far yıkama", "Scheibenwischermotor / Scheinwerferreinigung"),
        f("engine", "F7", "10A", "charging", "Alternatör uyarma / şarj devresi", "Lichtmaschine Erregung / Ladekreis"),
        f("engine", "F8", "10A", "obd", "OBD-II teşhis soketi (16 pin) beslemesi", "OBD-II-Diagnosebuchse (Pin 16) Versorgung"),
    )
    private val GENERIC_CABIN = listOf(
        f("cabin", "F10", "5A", "cluster", "Gösterge paneli / kombi gösterge", "Instrumententafel / Kombiinstrument"),
        f("cabin", "F11", "5A", "bcm", "Gövde kontrol modülü (BCM) / konfor", "Karosseriesteuergerät (BCM) / Komfort"),
        f("cabin", "F12", "10A", "srs", "Airbag / SRS kontrol ünitesi", "Airbag / SRS-Steuergerät"),
        f("cabin", "F13", "10A", "tcm", "Şanzıman kontrol ünitesi (TCM)", "Getriebesteuergerät (TCM)"),
        f("cabin", "F14", "15A", "brake", "Fren lambası / fren pedal sensörü", "Bremsleuchte / Bremspedalsensor"),
        f("cabin", "F15", "20A", "light", "Far / aydınlatma devresi", "Scheinwerfer / Beleuchtungskreis"),
        f("cabin", "F16", "10A", "obd", "OBD soketi ve teşhis hattı", "OBD-Buchse und Diagnoseleitung"),
    )
    private val GENERIC_MAIN = listOf(
        f("main", "MAIN", "80-150A", "main", "Ana akü sigortası / ön dağıtım bloğu", "Hauptbatterie-Sicherung / Vorsicherungsblock"),
        f("main", "F20", "40A", "abs", "ABS/ESP ana besleme", "ABS/ESP-Hauptversorgung"),
        f("main", "F21", "50A", "charging", "Alternatör B+ hattı", "Lichtmaschine B+-Leitung"),
        f("main", "F22", "30A", "ecm", "Motor bölmesi röle panosu beslemesi", "Motorraum-Relaisplatte Versorgung"),
    )

    private val MAPS: Map<String, BrandFuseMap> = mapOf(
        "Mercedes-Benz" to map(
            "Mercedes-Benz",
            "Referans: W205/C205 (2014+) SAM Vorne + SAM Heck. Kasa tipine göre numara değişebilir.",
            "Referenz: W205/C205 (2014+) SAM Vorne + SAM Heck. Nummern können je nach Baureihe abweichen.",
            "SAM Vorne (Motorraum)" to listOf(
                f("sam_front", "F46", "15A", "fuel_pump", "Yakıt pompası / yakıt kontrol ünitesi", "Kraftstoffpumpe / Kraftstoffsteuergerät"),
                f("sam_front", "F39", "7.5A", "ecm", "Motor kontrol ünitesi (ME/CDI) beslemesi", "Motorsteuergerät (ME/CDI) Versorgung"),
                f("sam_front", "F25", "10A", "o2", "Oksijen sensörü ısıtıcıları", "Lambdasonden-Heizungen"),
                f("sam_front", "F26", "15A", "injector", "Enjektörler / ateşleme çıkışları", "Einspritzventile / Zündausgänge"),
                f("sam_front", "F45", "10A", "abs", "ABS/ESP kontrol ünitesi beslemesi", "ABS/ESP-Steuergerät Versorgung"),
                f("sam_front", "F32", "7.5A", "brake", "Fren pedal sensörü / fren lambası", "Bremspedalsensor / Bremsleuchte"),
                f("sam_front", "F44", "20A", "wiper", "Silecek motoru / cam yıkama", "Wischermotor / Scheibenwaschanlage"),
                f("sam_front", "F58", "10A", "light", "Far / aydınlatma rölesi", "Scheinwerfer / Lichtrelais"),
            ),
            "SAM Heck (Innenraum/Kofferraum)" to listOf(
                f("sam_rear", "F3", "5A", "cluster", "Gösterge paneli / kombi", "Instrumententafel / Kombiinstrument"),
                f("sam_rear", "F52", "7.5A", "obd", "OBD-II teşhis soketi beslemesi", "OBD-II-Diagnosebuchse Versorgung"),
                f("sam_rear", "F4", "10A", "bcm", "Gövde/konfor (SAM) kontrol ünitesi", "Karosserie/Komfort (SAM) Steuergerät"),
                f("sam_rear", "F6", "10A", "srs", "Airbag/SRS kontrol ünitesi", "Airbag/SRS-Steuergerät"),
                f("sam_rear", "F7", "10A", "tcm", "Şanzıman kontrol ünitesi (VGS/TCM)", "Getriebesteuergerät (VGS/TCM)"),
            ),
            "Batterie-Plus (Vorsicherung)" to listOf(
                f("main", "F1", "80A", "main", "Ana akü ön sigortası", "Batterie-Hauptsicherung vorne"),
                f("main", "F2", "150A", "charging", "Alternatör / marş ana hattı", "Lichtmaschine / Anlasser Hauptleitung"),
                f("main", "F3", "40A", "abs", "ABS/ESP ana besleme", "ABS/ESP-Hauptversorgung"),
            ),
        ),
        "BMW" to map(
            "BMW",
            "Referans: F30/F31 (2012+) ön sigorta taşıyıcı + arka güç dağıtımı.",
            "Referenz: F30/F31 (2012+) vorderer Sicherungsträger + hintere Stromverteilung.",
            "Front Sicherungsträger (Motorraum)" to listOf(
                f("front", "F01", "30A", "abs", "ABS/DSC pompası", "ABS/DSC-Pumpe"),
                f("front", "F02", "15A", "fuel_pump", "Yakıt pompası / EKP modülü", "Kraftstoffpumpe / EKP-Modul"),
                f("front", "F03", "10A", "injector", "Enjektörler / ateşleme", "Einspritzventile / Zündung"),
                f("front", "F04", "7.5A", "o2", "Oksijen sensörü ısıtıcıları", "Lambdasonden-Heizung"),
                f("front", "F05", "5A", "ecm", "DME/DDE motor kontrol ünitesi", "DME/DDE Motorsteuergerät"),
                f("front", "F06", "20A", "wiper", "Silecek motoru", "Wischermotor"),
                f("front", "F07", "10A", "charging", "Akü şarj / alternatör devresi", "Batterieladung / Lichtmaschine"),
                f("front", "F08", "10A", "obd", "OBD-II soketi", "OBD-II-Buchse"),
            ),
            "Rear Power Distribution (Innenraum)" to listOf(
                f("rear", "F30", "5A", "cluster", "Gösterge paneli / KOMBI", "Instrumentenkombi / KOMBI"),
                f("rear", "F31", "10A", "bcm", "FEM/BDC gövde kontrol ünitesi", "FEM/BDC Karosseriesteuergerät"),
                f("rear", "F32", "10A", "srs", "Airbag/SRS", "Airbag/SRS"),
                f("rear", "F33", "10A", "tcm", "Şanzıman kontrol ünitesi (EGS)", "Getriebesteuergerät (EGS)"),
            ),
            "Batterie-Plus (Sicherungsblock)" to listOf(
                f("main", "F40", "80A", "main", "Ana akü sigortası", "Batterie-Hauptsicherung"),
                f("main", "F41", "150A", "charging", "Alternatör B+ hattı", "Lichtmaschine B+"),
            ),
        ),
        "Volkswagen" to map(
            "Volkswagen",
            "Referans: Golf VII / MQB (2013+) SB motor bölmesi + SC iç kabin.",
            "Referenz: Golf VII / MQB (2013+) SB Motorraum + SC Innenraum.",
            "SB Motorraum" to listOf(
                f("sb", "SB1", "30A", "abs", "ABS/ESP pompası", "ABS/ESP-Pumpe"),
                f("sb", "SB2", "15A", "fuel_pump", "Yakıt pompası / yakıt modülü", "Kraftstoffpumpe / Kraftstoffmodul"),
                f("sb", "SB3", "10A", "injector", "Enjektörler / ateşleme bobinleri", "Einspritzventile / Zündspulen"),
                f("sb", "SB4", "7.5A", "o2", "Oksijen sensörü ısıtıcıları", "Lambdasonden-Heizung"),
                f("sb", "SB5", "5A", "ecm", "Motor kontrol ünitesi (ECM)", "Motorsteuergerät (ECM)"),
                f("sb", "SB6", "20A", "wiper", "Silecek motoru", "Wischermotor"),
                f("sb", "SB7", "10A", "charging", "Alternatör / şarj devresi", "Lichtmaschine / Ladekreis"),
                f("sb", "SB8", "10A", "obd", "OBD-II soketi", "OBD-II-Buchse"),
            ),
            "SC Innenraum" to listOf(
                f("sc", "SC1", "5A", "cluster", "Gösterge paneli", "Instrumententafel"),
                f("sc", "SC2", "10A", "bcm", "BCM / konfor kontrol ünitesi", "BCM / Komfortsteuergerät"),
                f("sc", "SC3", "10A", "srs", "Airbag/SRS", "Airbag/SRS"),
                f("sc", "SC4", "10A", "tcm", "DSG/şanzıman kontrol ünitesi", "DSG/Getriebesteuergerät"),
            ),
            "Batterie-Plus" to listOf(
                f("main", "SA1", "80A", "main", "Ana akü sigortası", "Batterie-Hauptsicherung"),
                f("main", "SA2", "150A", "charging", "Alternatör B+", "Lichtmaschine B+"),
            ),
        ),
        "Audi" to map(
            "Audi",
            "Referans: A3/A4 MQB/MLB (2012+) motor bölmesi + gösterge paneli sigorta taşıyıcısı.",
            "Referenz: A3/A4 MQB/MLB (2012+) Motorraum + Instrumententafel-Sicherungsträger.",
            "Motorraum" to listOf(
                f("engine", "F1", "30A", "abs", "ABS/ESP pompası", "ABS/ESP-Pumpe"),
                f("engine", "F2", "15A", "fuel_pump", "Yakıt pompası", "Kraftstoffpumpe"),
                f("engine", "F3", "10A", "injector", "Enjektörler / ateşleme", "Einspritzventile / Zündung"),
                f("engine", "F4", "7.5A", "o2", "Oksijen sensörü ısıtıcıları", "Lambdasonden-Heizung"),
                f("engine", "F5", "5A", "ecm", "Motor kontrol ünitesi", "Motorsteuergerät"),
                f("engine", "F6", "10A", "obd", "OBD-II soketi", "OBD-II-Buchse"),
            ),
            "Innenraum" to listOf(
                f("cabin", "F10", "5A", "cluster", "Gösterge paneli", "Instrumententafel"),
                f("cabin", "F11", "10A", "bcm", "BCM / konfor", "BCM / Komfort"),
                f("cabin", "F12", "10A", "srs", "Airbag/SRS", "Airbag/SRS"),
                f("cabin", "F13", "10A", "tcm", "Şanzıman kontrol ünitesi", "Getriebesteuergerät"),
            ),
            "Batterie-Plus" to GENERIC_MAIN,
        ),
        "Opel" to map(
            "Opel",
            "Referans: Astra J / Insignia (2009+) motor bölmesi sigorta kutusu + iç kabin.",
            "Referenz: Astra J / Insignia (2009+) Motorraum-Sicherungskasten + Innenraum.",
            "Motorraum" to GENERIC_ENGINE,
            "Innenraum" to GENERIC_CABIN,
            "Batterie-Plus" to GENERIC_MAIN,
        ),
        "Ford" to map(
            "Ford",
            "Referans: Focus Mk3 / Kuga (2011+) motor bölmesi sigorta kutusu + iç kabin.",
            "Referenz: Focus Mk3 / Kuga (2011+) Motorraum-Sicherungskasten + Innenraum.",
            "Motorraum" to GENERIC_ENGINE,
            "Innenraum" to GENERIC_CABIN,
            "Batterie-Plus" to GENERIC_MAIN,
        ),
    )

    private val ALIASES = mapOf(
        "VW" to "Volkswagen",
        "Mercedes" to "Mercedes-Benz",
        "Mercedes Benz" to "Mercedes-Benz",
        "Vauxhall" to "Opel",
        "Audi" to "Audi",
    )

    fun mapFor(brand: String): BrandFuseMap {
        val key = ALIASES[brand] ?: brand
        return MAPS[key] ?: map(
            key,
            "Genel referans haritası. Kesin numara için araç kullanım kılavuzundaki sigorta şemasına bakın.",
            "Allgemeine Referenz. Genaue Nummer siehe Sicherungsplan in der Betriebsanleitung.",
            "Motorraum" to GENERIC_ENGINE,
            "Innenraum" to GENERIC_CABIN,
            "Batterie-Plus" to GENERIC_MAIN,
        )
    }

    fun allFuses(brand: String): List<FuseEntry> = mapFor(brand).boxes.values.flatten()

    fun boxName(brand: String, box: String): L8 {
        val b = mapFor(brand).boxes.keys.firstOrNull { it == box }
            ?: return L8(box, box)
        val de = when {
            box.contains("SAM Vorne", true) || box.contains("Motorraum", true) ||
                box.contains("SB ", true) || box.contains("Front", true) -> b
            box.contains("SAM Heck", true) || box.contains("Innenraum", true) ||
                box.contains("Rear", true) || box.contains("SC ", true) -> b
            box.contains("Batterie", true) -> b
            else -> b
        }
        return L8(b, de)
    }

    private fun tagsForDtc(code: String): List<String> {
        val c = code.uppercase()
        val out = linkedSetOf<String>()
        when {
            c.startsWith("P0087") || c.startsWith("P0089") || c.startsWith("P0627") ||
                c.startsWith("P0230") || c.startsWith("P0251") || c.startsWith("P0254") ->
                out += listOf("fuel_pump", "ecm")
            c.startsWith("P020") || c.startsWith("P026") || c.startsWith("P027") ->
                out += listOf("injector", "ecm")
            c.startsWith("P030") || c.startsWith("P031") || c.startsWith("P032") ||
                c.startsWith("P033") || c.startsWith("P034") || c.startsWith("P035") ->
                out += listOf("injector", "ecm")
            c.startsWith("P003") || c.startsWith("P013") || c.startsWith("P014") ||
                c.startsWith("P015") || c.startsWith("P016") ->
                out += listOf("o2", "ecm")
            c.startsWith("P040") || c.startsWith("P041") || c.startsWith("P042") ->
                out += listOf("egr", "ecm")
            c.startsWith("P200") || c.startsWith("P242") || c.startsWith("P243") ||
                c.startsWith("P244") || c.startsWith("P245") || c.startsWith("P246") ->
                out += listOf("dpf", "ecm")
            c.startsWith("P0299") || c.startsWith("P0234") || c.startsWith("P2263") ||
                c.startsWith("P2563") || c.startsWith("P00AF") ->
                out += listOf("turbo", "ecm")
            c.startsWith("P0562") || c.startsWith("P0563") || c.startsWith("P0A8D") ||
                c.startsWith("P0683") || c.startsWith("P0615") ->
                out += listOf("charging", "main", "ecm")
            c.startsWith("P0571") || c.startsWith("C003") || c.startsWith("C004") ||
                c.startsWith("C005") || c.startsWith("C011") ->
                out += listOf("brake", "abs")
            c.startsWith("U0100") || c.startsWith("U0101") || c.startsWith("P0600") ->
                out += listOf("ecm", "tcm", "main")
            c.startsWith("U0121") || c.startsWith("C0") || c.startsWith("C1") ->
                out += listOf("abs", "main")
            c.startsWith("U0155") || c.startsWith("B1") || c.startsWith("B0") ->
                out += listOf("bcm", "cluster", "obd")
            c.startsWith("U") -> out += listOf("bcm", "main", "obd")
            c.startsWith("P") -> out += listOf("ecm")
        }
        return out.toList()
    }

    fun matchDtc(brand: String, code: String): List<FuseMatch> {
        val tags = tagsForDtc(code)
        if (tags.isEmpty()) return emptyList()
        return allFuses(brand)
            .filter { it.tag in tags }
            .distinctBy { it.box + it.no }
            .take(8)
            .map {
                FuseMatch(
                    it,
                    "DTC $code bu devreyi besleyen sigortayı işaret eder.",
                    "DTC $code weist auf die Sicherung dieses Stromkreises hin.",
                )
            }
    }

    fun matchModule(brand: String, moduleId: String): List<FuseMatch> {
        val tag = when (moduleId.uppercase()) {
            "ECM", "PCM", "DME", "DDE", "ENGINE" -> "ecm"
            "TCM", "EGS", "TRANSMISSION" -> "tcm"
            "ABS", "ESP", "DSC" -> "abs"
            "SRS", "AIRBAG" -> "srs"
            "BCM", "SAM", "BODY" -> "bcm"
            "CLUSTER", "IC", "KOMBI" -> "cluster"
            "OBD" -> "obd"
            else -> return emptyList()
        }
        return allFuses(brand).filter { it.tag == tag }.take(4).map {
            FuseMatch(
                it,
                "$moduleId modülü çevrimdışı: sigorta ve besleme hattını kontrol edin.",
                "$moduleId offline: Sicherung und Versorgungsleitung prüfen.",
            )
        }
    }

    fun search(brand: String, query: String): List<FuseEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allFuses(brand)
        return allFuses(brand).filter {
            listOf(it.box, it.no, it.amp, it.tr, it.de, it.tag).joinToString(" ")
                .lowercase().contains(q)
        }
    }
}
