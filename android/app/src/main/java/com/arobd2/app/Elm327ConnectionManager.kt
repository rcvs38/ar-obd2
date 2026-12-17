package com.arobd2.app

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.hardware.usb.UsbManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.arobd2.app.data.obdb.ObdbCommand
import com.arobd2.app.data.obdb.ObdbRawResult
import com.hoho.android.usbserial.driver.UsbSerialProber
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.InputStream
import java.io.OutputStream
import java.net.Socket
import java.util.Locale
import java.util.UUID

/**
 * Elm327ConnectionManager.kt — GERÇEK ELM327 bağlantı motoru (USB / Bluetooth / Wi-Fi).
 *
 * v2.8.1 — ELM327 → ECU el sıkışma düzeltmesi:
 *  • ATZ sonrası '>' gelene kadar 4 sn beklenir (klon v2.1 yavaş açılır).
 *  • ATL0 / ATS0 gibi klonların desteklemediği komutlar "en iyi çaba" ile gönderilir;
 *    '?' veya ERROR dönse bile akış bozulmaz. ATS0 ayrıca boşlukları kapattığı için
 *    yanıt ayrıştırıcıyı bozuyordu → yerine ATS1 (boşluklar açık) kullanılır.
 *  • ATSP0 "SEARCHING..." aşaması 8 sn'ye kadar beklenir. ECU yanıt yoksa
 *    ATSP6 → ATSP3 → ATSP4 → ATSP5 sırayla denenir.
 *  • 0100 el sıkışması gerçek "41 00" / 7E8 yanıtı aranarak doğrulanır.
 *  • Satır sonu '\r' korunur; okuma '>' görüldüğünde erken sonlanır.
 *  • Demo veri üreticisi YOKTUR; desteklenmeyen sensör Double.NaN döner.
 */
enum class ConnectMode { USB, BLUETOOTH, WIFI, DEMO }

data class PidReading(val id: String, val value: Double, val raw: String)

data class ObdResponse(
    val service: Int,
    val pid: String,
    val data: List<Int>,
    val raw: String,
    val noData: Boolean,
)

class Elm327ConnectionManager(
    private val context: Context,
    private val mode: ConnectMode,
    private val onStatus: (Boolean, Boolean, String) -> Unit, // (elm, ecu, log)
    private val onData: (PidReading) -> Unit,
) {
    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

        /** Klon ELM327 v2.1'in de güvenle desteklediği çekirdek komutlar. */
        val INIT_SEQ = listOf("ATZ", "ATE0", "ATH1")

        /** Desteklenmeyebilir; hata dönerse sessizce yok sayılır, akış devam eder. */
        val OPTIONAL_INIT = listOf("ATL0", "ATS1")

        /** ATSP0 başarısız olursa sırayla denenecek protokoller. */
        val FALLBACK_PROTOCOLS = listOf("ATSP6", "ATSP3", "ATSP4", "ATSP5")

        const val BOOT_TIMEOUT_MS = 4000L
        const val SEARCH_TIMEOUT_MS = 8000L
    }

    private var scope: CoroutineScope? = null
    /** Tüm ELM komutları (canlı döngü, VIN, DTC ve OBDb kuyruğu) tek sıraya girer. */
    private val commandMutex = Mutex()
    private var input: InputStream? = null
    private var output: OutputStream? = null
    private var usbPort: com.hoho.android.usbserial.driver.UsbSerialPort? = null
    private var bluetoothSocket: BluetoothSocket? = null
    private var tcpSocket: Socket? = null
    private var bleLink: BleLink? = null
    @Volatile private var running = false

    var wifiHost: String = "192.168.0.10"
    var wifiPort: Int = 35000
    var btAddress: String = ""
    var btIsBle: Boolean = false
    var usbBaud: Int = 0
    var usbDeviceId: Int = -1
    var probeOnly: Boolean = false
    @Volatile var lastError: String = ""
    @Volatile var initDone: Boolean = false
    @Volatile var adapterIdentity: String = ""
    @Volatile var protocolString: String = ""
    @Volatile var ecuOnline: Boolean = false
    @Volatile var lastVoltage: Double = Double.NaN
    @Volatile var pollingPaused: Boolean = false
    @Volatile var initLog: String = ""
    @Volatile var activeHeader: String = ""

    private fun note(line: String) {
        initLog = (initLog + "\n" + line).takeLast(1500).trimStart('\n')
    }

    fun start() {
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        running = true
        scope?.launch {
            try {
                connectNow()
            } catch (e: Exception) {
                lastError = e.message ?: e.javaClass.simpleName
                onStatus(false, false, "Bağlantı hatası: $lastError")
            }
        }
    }

    /** Runtime tarafından doğrudan çağrılır; bağlantı + ELM başlatma tamamlanınca döner. */
    suspend fun connectNow(): Boolean {
        if (mode == ConnectMode.DEMO) {
            lastError = "Demo modu devre dışı. Gerçek ELM327 adaptörü bağlayın."
            onStatus(false, false, lastError)
            return false
        }
        running = true
        return try {
            when (mode) {
                ConnectMode.USB -> connectUsb()
                ConnectMode.BLUETOOTH -> connectBluetooth()
                ConnectMode.WIFI -> connectWifi()
                ConnectMode.DEMO -> return false
            }
            true
        } catch (e: Exception) {
            lastError = e.message ?: e.javaClass.simpleName
            onStatus(false, false, "Bağlantı hatası: $lastError")
            false
        }
    }

    // ----------------------- USB OTG -----------------------
    @SuppressLint("MissingPermission")
    private suspend fun connectUsb() {
        val manager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val available = UsbSerialProber.getDefaultProber().findAllDrivers(manager)
        if (available.isEmpty()) throw IllegalStateException("USB ELM cihazı bulunamadı. FTDI/CP210x/CH340/PL2303 gerekli.")
        val driver = available.firstOrNull { it.device.deviceId == usbDeviceId } ?: available[0]
        val connection = manager.openDevice(driver.device) ?: throw IllegalStateException("USB izni alınamadı")
        val port = driver.ports[0]
        port.open(connection)
        val bauds = if (usbBaud > 0) listOf(usbBaud) else listOf(38400, 115200)
        var opened = false
        var last: Exception? = null
        for (baud in bauds) {
            try {
                port.setParameters(
                    baud, 8, com.hoho.android.usbserial.driver.UsbSerialPort.STOPBITS_1,
                    com.hoho.android.usbserial.driver.UsbSerialPort.PARITY_NONE
                )
                opened = true
                onStatus(false, false, "USB açıldı · ${driver.device.deviceName} · $baud baud")
                break
            } catch (e: Exception) {
                last = e
            }
        }
        if (!opened) throw IllegalStateException("USB port açılamadı: ${last?.message}")
        usbPort = port
        initElm()
        if (!probeOnly) scope?.launch { runReadLoop() }
    }

    // ----------------------- Bluetooth SPP + BLE -----------------------
    @SuppressLint("MissingPermission")
    private suspend fun connectBluetooth() {
        val adapter = BluetoothAdapter.getDefaultAdapter()
            ?: (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
            ?: throw IllegalStateException("Bluetooth yok")
        val device: BluetoothDevice = if (btAddress.isNotBlank())
            adapter.getRemoteDevice(btAddress)
        else
            adapter.bondedDevices.firstOrNull()
                ?: throw IllegalStateException("Eşleşmiş ELM (SPP/BLE) cihazı bulunamadı")

        if (btIsBle) {
            val link = BleLink(context, device)
            bleLink = link
            link.connect()
            if (!link.awaitConnected(10_000)) {
                throw IllegalStateException("BLE bağlantısı kurulamadı (FFE0/FFE1). ${link.lastError}")
            }
            onStatus(false, false, "BLE bağlı · ${device.name ?: device.address}")
        } else {
            bluetoothSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            bluetoothSocket?.connect()
            input = bluetoothSocket?.inputStream
            output = bluetoothSocket?.outputStream
            onStatus(false, false, "Bluetooth SPP bağlı · ${device.name ?: device.address}")
        }
        initElm()
        if (!probeOnly) scope?.launch { runReadLoop() }
    }

    // ----------------------- Wi-Fi / WLAN -----------------------
    private suspend fun connectWifi() {
        tcpSocket = Socket()
        tcpSocket?.connect(java.net.InetSocketAddress(wifiHost, wifiPort), 5000)
        tcpSocket?.soTimeout = 3000
        input = tcpSocket?.getInputStream()
        output = tcpSocket?.getOutputStream()
        onStatus(false, false, "Wi-Fi bağlı · $wifiHost:$wifiPort")
        initElm()
        if (!probeOnly) scope?.launch { runReadLoop() }
    }

    // ----------------------- ELM327 başlatma ---------------
    private suspend fun initElm() {
        initDone = false
        ecuOnline = false
        initLog = ""
        activeHeader = ""

        // 1) ATZ — klon v2.1 adaptörler 2-3 sn'de açılır. '>' gelene kadar bekle.
        write("ATZ")
        var boot = readUntil(BOOT_TIMEOUT_MS, stopOnPrompt = true, stripPrompt = false)
        if (!boot.contains(">")) {
            delay(400)
            boot += readUntil(2500, stopOnPrompt = true, stripPrompt = false)
        }
        note("ATZ → ${cleanLine(boot).take(120)}")
        onStatus(false, false, "ELM327 açılıyor… ${cleanLine(boot).take(80)}")

        // 2) Çekirdek komutlar — kısa ama klonlar için yeterli timeout
        for (cmd in INIT_SEQ.drop(1)) safeAt(cmd, 700)

        // 3) Klon uyumsuz komutlar: '?' / ERROR dönerse akış bozulmaz
        for (cmd in OPTIONAL_INIT) safeAt(cmd, 450)

        // 4) Adaptör kimliği, protokol bilgisi ve voltaj (opsiyonel)
        adapterIdentity = cleanLine(safeAt("ATI", 900))
        protocolString = cleanLine(safeAt("ATDP", 900))
        lastVoltage = readVoltage()

        // 5) Protokol seçimi: ATSP0 + SEARCHING..., gerekirse fallback
        val selectedProtocol = establishProtocol()
        protocolString = cleanLine(safeAt("ATDP", 900)).ifBlank { protocolString }

        // 6) 0100 ECU el sıkışması — en az 3 deneme
        var handshakeRaw = ""
        for (attempt in 1..3) {
            handshakeRaw = queryRaw("0100", 2400)
            if (isEcuAlive(handshakeRaw)) break
            delay(150)
        }
        ecuOnline = isEcuAlive(handshakeRaw)

        initDone = true
        val volt = if (lastVoltage.isNaN()) "N/A" else "%.1f V".format(lastVoltage)
        note("Protokol: ${selectedProtocol.ifBlank { "-" }} · ECU: ${if (ecuOnline) "VAR" else "YOK"} · 0100: ${cleanLine(handshakeRaw).take(80)}")
        onStatus(true, ecuOnline,
            "ELM: ${adapterIdentity.ifBlank { "?" }} · Protokol: ${protocolString.ifBlank { selectedProtocol.ifBlank { "?" } }} · $volt · ECU: ${if (ecuOnline) "✅" else "⚠ 0100 yanıt yok"}")
    }

    /** Komutu gönderir; desteklenmeyen komutlardan ('?' / ERROR) gelen hatayı yok sayar. */
    private suspend fun safeAt(cmd: String, timeoutMs: Long): String = commandMutex.withLock {
        write(cmd)
        delay(60)
        val raw = readUntil(timeoutMs, stopOnPrompt = true)
        note("$cmd → ${cleanLine(raw).take(90)}")
        raw
    }

    /**
     * ATSP0 ile otomatik protokol aramasını yürütür. "SEARCHING..." çıkışının
     * tamamlanmasını bekler; ECU yanıtı yoksa alternatif protokolleri dener.
     * @return seçilen protokol komutu (ör. "ATSP6") veya "".
     */
    private suspend fun establishProtocol(): String {
        val auto = safeAt("ATSP0", SEARCH_TIMEOUT_MS)
        note("ATSP0 → ${cleanLine(auto).take(120)}")
        if (isEcuAlive(queryRaw("0100", 2400))) return "ATSP0 (auto)"

        for (proto in FALLBACK_PROTOCOLS) {
            val answer = safeAt(proto, 1200)
            note("$proto → ${cleanLine(answer).take(90)}")
            val ping = queryRaw("0100", 2000)
            if (isEcuAlive(ping)) {
                note("$proto ile ECU yanıtı alındı")
                return proto
            }
        }
        note("Hiçbir protokolde 0100 yanıtı alınamadı")
        return ""
    }

    /** 0100 yanıtında gerçek ECU verisi olup olmadığını kontrol eder. */
    private fun isEcuAlive(raw: String): Boolean {
        if (raw.isBlank()) return false
        val up = raw.replace(Regex("\\s+"), " ").uppercase(Locale.ROOT)
        if (up.contains("NO DATA") || up.contains("UNABLE TO CONNECT") ||
            up.contains("BUS INIT") || up.contains("ERROR")) return false
        return Regex("41\\s+00").containsMatchIn(up) ||
            Regex("\\b7E[89A-F]\\b").containsMatchIn(up) ||
            Regex("\\b18DA[0-9A-F]{4}\\b").containsMatchIn(up)
    }

    private fun cleanLine(raw: String): String =
        raw.replace(">", "").replace(Regex("[\\r\\n]+"), " ").replace(Regex("\\s+"), " ").trim()

    // ----------------------- PID okuma -------------------------
    suspend fun readPid(def: PidDef): PidReading {
        if (mode == ConnectMode.DEMO) return PidReading(def.id, Double.NaN, "")
        val resp = queryObd(def.mode, def.pid, def.header)
        var value = parsePid(def, resp)
        if (value.isNaN() && def.altPid != null) {
            val alt = queryObd("22", def.altPid, def.header)
            value = parsePid(def, alt)
        }
        return PidReading(def.id, value, resp.raw)
    }

    suspend fun readPidById(id: String, header: String = "7E0"): PidReading {
        val def = AppDatabase.pids.firstOrNull { it.id == id }
            ?: return PidReading(id, Double.NaN, "")
        val copy = if (header.isBlank()) def else def.copy(header = header)
        return readPid(copy)
    }

    private fun parsePid(def: PidDef, resp: ObdResponse): Double {
        if (resp.noData || resp.data.isEmpty()) return Double.NaN
        val d = resp.data
        fun byte(i: Int): Int = if (i < d.size) d[i] else 0
        val a = byte(0); val b = byte(1); val c = byte(2); val dd = byte(3)
        val v = FormulaEngine.evaluate(def.formula, a, b, c, dd)
        return if (v.isFinite()) v else Double.NaN
    }

    /**
     * Boşluklu ("7E8 04 41 0C") ve boşluksuz ("7E804410C") ELM yanıtlarının
     * ikisini de baytlara ayırır. Klon adaptörler ATS0'a rağmen boşluk
     * göndermeyebilir; bu yardımcı iki biçimi de güvenle çözer.
     */
    private fun hexTokens(line: String): List<Int> {
        val out = ArrayList<Int>()
        line.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { piece ->
            val t = piece.trim()
            if (!t.all { it.isDigit() || it.uppercaseChar() in 'A'..'F' }) return@forEach
            when {
                t.length <= 2 -> t.toIntOrNull(16)?.let { out.add(it) }
                // 4 bayt ISO-TP CAN kimliği: 18DAF110
                t.length == 8 && t.startsWith("18DA", true) ->
                    t.toIntOrNull(16)?.let { out.add(it) }
                // 3 haneli CAN başlığı + baytlar: 7E804410C1F40
                t.length >= 5 && t.substring(0, 3).toIntOrNull(16) in 0x700..0x7FF -> {
                    out.add(t.substring(0, 3).toInt(16))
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

    /**
     * Ham ELM yanıtından gerçek veri baytlarını çıkarır.
     * Örn: "7E8 04 41 0C 1F 40" → service=0x41, pid="0C", data=[0x1F,0x40]
     * Çok satırlı ve ISO-TP çoklu çerçeve yanıtlarını da tarar.
     */
    fun parseObdResponse(raw: String, mode: String, pid: String): ObdResponse {
        val noData = raw.isBlank() || raw.contains("NO DATA", true) ||
            raw.contains("UNABLE TO CONNECT", true) || raw.contains("ERROR", true) ||
            raw.contains("STOPPED", true) || raw.contains("?", false)
        val lines = raw.replace(">", "").split(Regex("[\\r\\n]+"))
        val all = mutableListOf<Int>()
        for (line in lines) {
            val toks = hexTokens(line)
            if (toks.isEmpty()) continue
            var start = 0
            // CAN başlığını at: 7E8, 7E0, 7DF, 18DAF110 gibi
            val first = toks[0]
            if (first in 0x700..0x7FF || first in 0x18DA0000..0x18DAFFFF) start = 1
            all.addAll(toks.subList(start, toks.size))
        }
        val m = mode.trim().uppercase(Locale.ROOT)
        val service = when (m) {
            "01" -> 0x41
            "02" -> 0x42
            "03" -> 0x43
            "04" -> 0x44
            "06" -> 0x46
            "07" -> 0x47
            "09" -> 0x49
            "0A" -> 0x4A
            "22" -> 0x62
            else -> -1
        }
        if (service < 0) {
            return ObdResponse(-1, pid, emptyList(), raw, noData)
        }
        val pidBytes = pid.replace(" ", "").chunked(2).mapNotNull { it.toIntOrNull(16) }
        var dataFound: List<Int> = emptyList()
        // Birden fazla ECU yanıtı olabilir; her hizmet eşleşmesini tara.
        for (i in all.indices) {
            if (all[i] != service) continue
            var j = i + 1
            var ok = true
            for (pb in pidBytes) {
                if (j >= all.size || all[j] != pb) { ok = false; break }
                j++
            }
            if (!ok) continue
            // Mode 09 cevaplarında PID'den sonra "01" bilgi tipi ve VIN verisi gelir.
            dataFound = all.subList(j, all.size)
            break
        }
        if (dataFound.isEmpty() && (m == "03" || m == "07" || m == "0A")) {
            // DTC yanıtlarında PID yoktur; servis kodundan sonraki tüm baytlar DTC'dir.
            val idx = all.indexOf(service)
            if (idx >= 0) dataFound = all.subList(idx + 1, all.size)
        }
        return ObdResponse(service, pid, dataFound, raw, noData || dataFound.isEmpty())
    }

    suspend fun queryObd(mode: String, pid: String, header: String = ""): ObdResponse =
        commandMutex.withLock { queryObdLocked(mode, pid, header) }

    private suspend fun queryObdLocked(mode: String, pid: String, header: String): ObdResponse {
        if (header.isNotBlank()) ensureHeaderLocked(header)
        val cmd = when {
            mode == "01" -> "01${pid.replace(" ", "")}"
            mode == "22" -> "22 ${pid.replace(" ", "").chunked(2).joinToString(" ")}"
            mode in listOf("03", "04", "06", "07", "0A") ->
                if (pid.isBlank()) mode else "$mode ${pid.replace(" ", "")}"
            else -> if (pid.isBlank()) mode else "$mode ${pid.replace(" ", "")}"
        }
        val raw = queryRawLocked(cmd, if (mode == "09") 3000 else 2200)
        return parseObdResponse(raw, mode, pid)
    }

    /** ATRV ile gerçek akü/alternatör voltajı. */
    suspend fun readVoltage(): Double = commandMutex.withLock {
        val raw = queryRawLocked("ATRV", 1000)
        val m = Regex("([0-9]+[.,][0-9]+)").find(raw)
        lastVoltage = m?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull() ?: Double.NaN
        lastVoltage
    }

    /** Mode 09 PID 02 (VIN) veya UDS 22 F1 90. */
    suspend fun readVin(): String? = commandMutex.withLock {
        val r1 = queryRawLocked("09 02", 2600)
        extractVin(r1)?.let { return@withLock it }
        val r2 = queryRawLocked("22 F1 90", 2200)
        extractVin(r2)
    }

    suspend fun readCalibrationId(): String? = commandMutex.withLock {
        val r = queryRawLocked("09 04", 2200)
        val bytes = canBytes(r)
        val i = indexOf(bytes, listOf(0x49, 0x04))
        if (i < 0) return@withLock null
        val sb = StringBuilder()
        var j = i + 2
        // Bazı adaptörler 01 (CAL ID sayısı) baytı ekler.
        if (j < bytes.size && bytes[j] in 0x01..0x03) j++
        while (j < bytes.size && bytes[j] in 0x20..0x7E && sb.length < 32) {
            sb.append(bytes[j].toChar()); j++
        }
        sb.toString().trim().takeIf { it.length >= 4 }
    }

    /** Mode 03 / 07 / 0A gerçek DTC taraması. */
    suspend fun readDtcCodes(mode: String): List<String> = commandMutex.withLock {
        var raw = queryObdLocked(mode, "", "7DF").raw
        if (raw.isBlank() || raw.contains("NO DATA", true)) {
            raw = queryObdLocked(mode, "", "7E0").raw
        }
        ensureHeaderLocked("7E0")
        parseDtcCodes(raw)
    }

    fun parseDtcCodes(raw: String): List<String> {
        if (raw.isBlank() || raw.contains("NO DATA", true)) return emptyList()
        val out = linkedSetOf<String>()
        val bytes = canBytes(raw)
        var i = 0
        while (i < bytes.size - 1) {
            if (bytes[i] !in listOf(0x43, 0x47, 0x4A)) { i++; continue }
            var j = i + 1
            // CAN/KWP yanıtlarında servis baytından sonra DTC sayısı gelir.
            if (j < bytes.size) {
                val count = bytes[j]
                if (count * 2 <= (bytes.size - j - 1)) j++
            }
            while (j + 1 < bytes.size) {
                val hi = bytes[j]
                val lo = bytes[j + 1]
                if (hi != 0 || lo != 0) {
                    val letterIdx = (hi shr 6) and 0x3
                    val digit1 = (hi shr 4) and 0x3
                    val digit2 = hi and 0xF
                    val digit3 = (lo shr 4) and 0xF
                    val digit4 = lo and 0xF
                    val letter = "PCBU"[letterIdx]
                    val code = "%c%X%X%X%X".format(letter, digit1, digit2, digit3, digit4)
                    if (code[1].isDigit() && code[2].isDigit() &&
                        code[3].isDigit() && code[4].isDigit())
                        out.add(code)
                }
                j += 2
            }
            break
        }
        return out.toList()
    }

    /** Multi-ECU taraması: header yönlendirmesi ile modül var mı? */
    suspend fun probeModule(requestHeader: String, responseHeader: String): Boolean = commandMutex.withLock {
        ensureHeaderLocked(requestHeader)
        val raw = queryRawLocked("0100", 2200)
        val up = raw.uppercase(Locale.ROOT)
        val responded = up.contains(responseHeader.uppercase(Locale.ROOT)) ||
            up.contains("41 00") || up.contains("50 01") || up.contains("62 F1") ||
            (!up.contains("NO DATA") && !up.contains("UNABLE") && up.contains(Regex("[0-9A-F]{2}")))
        ensureHeaderLocked("7E0")
        responded && !up.contains("NO DATA")
    }

    fun extractVin(raw: String): String? {
        val bytes = canBytes(raw)
        for (marker in listOf(listOf(0x49, 0x02, 0x01), listOf(0x62, 0xF1, 0x90))) {
            val i = indexOf(bytes, marker)
            if (i >= 0) {
                var j = i + marker.size
                // Mode 09 çoklu çerçevede VIN sayısı (01) baytı bulunabilir.
                if (j < bytes.size && bytes[j] in 0x01..0x02 && j + 17 < bytes.size) j++
                val sb = StringBuilder()
                var k = j
                while (k < bytes.size && sb.length < 17) {
                    val c = bytes[k].toChar()
                    if (c.isLetterOrDigit()) sb.append(c) else break
                    k++
                }
                if (isVin(sb.toString())) return sb.toString()
            }
        }
        // ASCII VIN fallback (bazı adaptörler ASCII döndürür)
        Regex("[A-HJ-NPR-Z0-9]{17}").find(raw.uppercase(Locale.ROOT))?.let { m ->
            if (isVin(m.value)) return m.value
        }
        return null
    }

    /** Tüm yanıt satırlarından başlık ve ISO-TP çerçeve baytlarını ayıklar. */
    private fun canBytes(raw: String): List<Int> {
        val out = ArrayList<Int>()
        val lines = raw.replace(">", "").split(Regex("[\\r\\n]+"))
        for (line in lines) {
            var toks = hexTokens(line)
            if (toks.isEmpty()) continue
            if (toks[0] in 0x700..0x7FF || toks[0] in 0x18DA0000..0x18DAFFFF) toks = toks.drop(1)
            if (toks.size >= 2 && toks[0] in 0x10..0x1F) toks = toks.drop(2)
            else if (toks.size >= 1 && toks[0] in 0x20..0x2F) toks = toks.drop(1)
            out.addAll(toks)
        }
        return out
    }

    private fun indexOf(haystack: List<Int>, needle: List<Int>): Int {
        if (needle.isEmpty() || haystack.size < needle.size) return -1
        for (i in 0..haystack.size - needle.size) {
            if (needle.indices.all { haystack[i + it] == needle[it] }) return i
        }
        return -1
    }

    private fun isVin(s: String): Boolean =
        s.length == 17 && s.all { it.isLetterOrDigit() } &&
            s.count { it.isDigit() } >= 6 && s.none { it in "IOQioq" }

    // ----------------------- IO temel -------------------------
    private suspend fun write(cmd: String) {
        val out = output
        if (out != null) {
            try {
                out.write((cmd + "\r").toByteArray())
                out.flush()
            } catch (_: Exception) {}
            return
        }
        val ble = bleLink
        if (ble != null) {
            ble.write((cmd + "\r").toByteArray())
            return
        }
        val port = usbPort
        if (port != null) {
            try {
                port.write((cmd + "\r").toByteArray(), 1000)
            } catch (_: Exception) {}
        }
    }

    suspend fun queryRaw(cmd: String, timeoutMs: Long = 1600): String = commandMutex.withLock {
        queryRawLocked(cmd, timeoutMs)
    }

    /** Mutex tutulurken kullanılmalı. */
    private suspend fun queryRawLocked(cmd: String, timeoutMs: Long): String {
        write(cmd)
        delay(100)
        // '>' gelir gelmez dön; SEARCHING... / çok satırlı yanıtlar kesilmesin.
        return readUntil(timeoutMs, stopOnPrompt = true)
    }

    /**
     * Header yalnızca değiştiğinde gönderilir. Farklı ECU modülleri arasında
     * geçişte AT SH komutu aynı mutex altında, sırayla ve tek kez uygulanır.
     */
    private suspend fun ensureHeaderLocked(header: String) {
        val h = header.trim().uppercase(Locale.ROOT)
        if (h.isBlank() || h == activeHeader) return
        write("ATSH $h")
        delay(60)
        readUntil(400, stopOnPrompt = true)
        activeHeader = h
        note("ATSH $h")
    }

    /**
     * OBDb komut kuyruğu: verilen komutları sırayla işler; her hdr değişiminde
     * otomatik AT SH {hdr} gönderir. Kuyruk boyunca canlı PID döngüsü aynı mutex
     * nedeniyle ELM327'ye yazamaz, böylece yanıtlar karışmaz.
     */
    suspend fun runObdbCommands(commands: List<ObdbCommand>, timeoutMs: Long = 2400): List<ObdbRawResult> =
        commandMutex.withLock {
            val results = mutableListOf<ObdbRawResult>()
            try {
                for (command in commands) {
                    val elm = command.toElmCommand()
                    if (elm.isBlank()) continue
                    ensureHeaderLocked(command.hdr)
                    val raw = queryRawLocked(elm, timeoutMs)
                    val error = when {
                        raw.isBlank() -> "Yanıt yok"
                        raw.contains("NO DATA", true) -> "NO DATA"
                        raw.contains("ERROR", true) -> "ERROR"
                        raw.contains("STOPPED", true) -> "STOPPED"
                        else -> ""
                    }
                    results.add(ObdbRawResult(command.key, command.hdr, raw, error))
                }
            } finally {
                // Diğer ekranlar (PID/VIN/DTC) varsayılan ECU'da kalsın.
                ensureHeaderLocked("7E0")
            }
            results
        }

    private fun readUntil(
        timeoutMs: Long = 1200,
        stopOnPrompt: Boolean = false,
        stripPrompt: Boolean = true,
    ): String {
        val ble = bleLink
        if (ble != null) return ble.readBuffer(timeoutMs, stripPrompt)
        val port = usbPort
        if (port != null) return readUntilUsb(port, timeoutMs, stopOnPrompt, stripPrompt)
        val inp = input ?: return ""
        val sb = StringBuilder()
        val start = System.currentTimeMillis()
        try {
            while (System.currentTimeMillis() - start < timeoutMs) {
                val avail = inp.available()
                if (avail > 0) {
                    val buf = ByteArray(avail)
                    val n = inp.read(buf, 0, avail)
                    if (n > 0) {
                        sb.append(String(buf, 0, n))
                        if (stopOnPrompt && sb.indexOf('>') >= 0) break
                    }
                } else {
                    Thread.sleep(15)
                }
            }
        } catch (_: Exception) {}
        val out = sb.toString().replace("\r", "\n").trim()
        return if (stripPrompt) out.replace(">", "") else out
    }

    private fun readUntilUsb(
        port: com.hoho.android.usbserial.driver.UsbSerialPort,
        timeoutMs: Long,
        stopOnPrompt: Boolean = false,
        stripPrompt: Boolean = true,
    ): String {
        val sb = StringBuilder()
        val start = System.currentTimeMillis()
        val buf = ByteArray(512)
        try {
            while (System.currentTimeMillis() - start < timeoutMs) {
                val n = port.read(buf, 100)
                if (n > 0) {
                    sb.append(String(buf, 0, n))
                    if (stopOnPrompt && sb.indexOf('>') >= 0) break
                } else Thread.sleep(15)
            }
        } catch (_: Exception) {}
        val out = sb.toString().replace("\r", "\n").trim()
        return if (stripPrompt) out.replace(">", "") else out
    }

    private suspend fun runReadLoop() {
        while (running) {
            if (pollingPaused) { delay(200); continue }
            val ids = listOf(
                "RPM", "SPEED", "COOLANT_TEMP", "MAP", "THROTTLE",
                "ENGINE_LOAD", "INTAKE_TEMP", "FUEL_LEVEL", "OBD_VOLT"
            )
            for (id in ids) {
                val def = AppDatabase.pids.firstOrNull { it.id == id } ?: continue
                onData(readPid(def))
                delay(50)
            }
            lastVoltage = readVoltage()
            onData(PidReading("AT_VOLT", lastVoltage, ""))
            delay(120)
        }
    }

    /** Bağlantı merkezi için canlı AT testi: her adımın gerçek sonucu. */
    suspend fun runAtTest(): List<Pair<String, String>> = commandMutex.withLock {
        val steps = mutableListOf<Pair<String, String>>()
        for (cmd in listOf("ATZ", "ATI", "ATE0", "ATSP0", "ATDP", "ATRV")) {
            write(cmd)
            delay(if (cmd == "ATZ") 400 else 80)
            val timeout = when (cmd) {
                "ATZ" -> BOOT_TIMEOUT_MS
                "ATSP0" -> SEARCH_TIMEOUT_MS   // SEARCHING... için yeterli süre
                else -> 1200
            }
            val answer = readUntil(timeout, stopOnPrompt = true)
                .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
            steps.add(cmd to answer.ifBlank { "(yanıt yok / keine Antwort)" })
        }
        // Gerçek ECU el sıkışması da test edilsin
        val ping = queryRawLocked("0100", 2400)
        steps.add("0100" to cleanLine(ping).ifBlank { "NO DATA" })
        steps
    }

    fun stop() {
        running = false
        initDone = false
        activeHeader = ""
        try { input?.close() } catch (_: Exception) {}
        try { output?.close() } catch (_: Exception) {}
        try { usbPort?.close() } catch (_: Exception) {}
        try { bluetoothSocket?.close() } catch (_: Exception) {}
        try { tcpSocket?.close() } catch (_: Exception) {}
        try { bleLink?.close() } catch (_: Exception) {}
        bleLink = null
        scope?.cancel()
    }

    fun hasWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}

/**
 * BLE ELM327 taşıyıcısı — yaygın FFE0 servisi / FFE1 karakteristiği.
 */
@SuppressLint("MissingPermission")
class BleLink(
    private val context: Context,
    private val device: BluetoothDevice,
) {
    companion object {
        val SERVICE_UUID: UUID = UUID.fromString("0000FFE0-0000-1000-8000-00805F9B34FB")
        val CHAR_UUID: UUID = UUID.fromString("0000FFE1-0000-1000-8000-00805F9B34FB")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")
    }

    private var gatt: BluetoothGatt? = null
    private var characteristic: BluetoothGattCharacteristic? = null
    private val inbox = StringBuilder()
    @Volatile private var connected = false
    @Volatile var lastError: String = ""

    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                g.discoverServices()
            } else {
                connected = false
                if (status != BluetoothGatt.GATT_SUCCESS) lastError = "GATT status $status"
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            val service = g.getService(SERVICE_UUID)
                ?: g.services.firstOrNull { it.uuid.toString().uppercase().contains("FFE0") }
            val ch = service?.getCharacteristic(CHAR_UUID)
                ?: service?.characteristics?.firstOrNull()
            if (ch == null) {
                lastError = "FFE1 karakteristiği bulunamadı"
                return
            }
            characteristic = ch
            g.setCharacteristicNotification(ch, true)
            val cccd = ch.getDescriptor(CCCD_UUID)
            if (cccd != null) {
                @Suppress("DEPRECATION")
                run {
                    cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    g.writeDescriptor(cccd)
                }
            }
            connected = true
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(g: BluetoothGatt, ch: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            val value = ch.value ?: return
            synchronized(inbox) { inbox.append(String(value)) }
        }
    }

    fun connect() {
        gatt = device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
        if (gatt == null) lastError = "connectGatt başarısız"
    }

    fun awaitConnected(timeoutMs: Long): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (connected) return true
            Thread.sleep(60)
        }
        return connected
    }

    fun write(bytes: ByteArray) {
        val g = gatt ?: return
        val ch = characteristic ?: return
        @Suppress("DEPRECATION")
        run {
            ch.value = bytes
            g.writeCharacteristic(ch)
        }
    }

    fun readBuffer(timeoutMs: Long, stripPrompt: Boolean = true): String {
        val sb = StringBuilder()
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            synchronized(inbox) {
                if (inbox.isNotEmpty()) {
                    sb.append(inbox)
                    inbox.setLength(0)
                }
            }
            if (sb.isNotEmpty() && sb.toString().contains(">")) break
            Thread.sleep(25)
        }
        synchronized(inbox) {
            if (inbox.isNotEmpty()) {
                sb.append(inbox)
                inbox.setLength(0)
            }
        }
        val out = sb.toString().replace("\r", "\n").trim()
        return if (stripPrompt) out.replace(">", "") else out
    }

    fun close() {
        try { gatt?.disconnect() } catch (_: Exception) {}
        try { gatt?.close() } catch (_: Exception) {}
        gatt = null
        characteristic = null
        connected = false
    }
}