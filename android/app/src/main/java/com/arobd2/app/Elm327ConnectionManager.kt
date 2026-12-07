package com.arobd2.app

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.hardware.usb.UsbManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.hoho.android.usbserial.driver.UsbSerialProber
import kotlinx.coroutines.*
import java.io.InputStream
import java.io.OutputStream
import java.net.Socket
import java.util.UUID

/**
 * Elm327ConnectionManager.kt — 3'lü bağlantı motoru (USB / Bluetooth / Wi-Fi) + Demo.
 * ELM327 başlatma dizisi: ATZ -> ATE0 -> ATL0 -> ATS0 -> ATH1 -> ATSP6 -> ATCAF1 -> ATAT1
 * Sorgular arası 40ms tampon koruması, 7F 22 31 hata yanıtında otomatik alt_pid geçişi.
 */
enum class ConnectMode { USB, BLUETOOTH, WIFI, DEMO }

data class PidReading(val id: String, val value: Double, val raw: String)

class Elm327ConnectionManager(
    private val context: Context,
    private val mode: ConnectMode,
    private val onStatus: (Boolean, Boolean, String) -> Unit, // (elm, ecu, log)
    private val onData: (PidReading) -> Unit,
) {
    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        val INIT_SEQ = listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH1", "ATSP6", "ATCAF1", "ATAT1")
    }

    private var scope: CoroutineScope? = null
    private var input: InputStream? = null
    private var output: OutputStream? = null
    private var usbPort: com.hoho.android.usbserial.driver.UsbSerialPort? = null
    private var bluetoothSocket: BluetoothSocket? = null
    private var tcpSocket: Socket? = null
    private var running = false

    var wifiHost: String = "192.168.0.10"
    var wifiPort: Int = 35000
    var btAddress: String = "" // "00:1A:7D:DA:71:13"

    fun start() {
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        running = true
        scope?.launch {
            try {
                when (mode) {
                    ConnectMode.DEMO -> { onStatus(true, true, "Demo modu başlatıldı"); demoLoop() }
                    ConnectMode.USB -> connectUsb()
                    ConnectMode.BLUETOOTH -> connectBluetooth()
                    ConnectMode.WIFI -> connectWifi()
                }
            } catch (e: Exception) {
                onStatus(false, false, "Bağlantı hatası: ${e.message}")
            }
        }
    }

    private suspend fun demoLoop() {
        while (running) {
            val wave = (System.currentTimeMillis() % 4000) / 4000.0
            onData(PidReading("SPEED", (60 + 60 * wave), ""))
            onData(PidReading("RPM", 850 + 2200 * wave, ""))
            onData(PidReading("COOLANT_TEMP", 86 + (4 * wave), ""))
            onData(PidReading("BATT_VOLT", 12.6 + 0.3 * kotlin.math.sin(System.currentTimeMillis() / 9000.0), ""))
            onData(PidReading("BATT_CURR", -3 + (13 * wave) - 3, ""))
            onData(PidReading("MAF", 2 + 22 * wave, ""))
            delay(700)
        }
    }

    // ----------------------- USB OTG -----------------------
    private suspend fun connectUsb() {
        val manager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val available = UsbSerialProber.getDefaultProber().findAllDrivers(manager)
        if (available.isEmpty()) throw IllegalStateException("USB ELM cihazı bulunamadı. FTDI/CP210x/CH340/PL2303 gerekli.")
        val driver = available[0]
        val connection = manager.openDevice(driver.device) ?: throw IllegalStateException("USB izni alınamadı")
        val port = driver.ports[0]
        port.open(connection)
        port.setParameters(38400, 8, com.hoho.android.usbserial.driver.UsbSerialPort.STOPBITS_1,
            com.hoho.android.usbserial.driver.UsbSerialPort.PARITY_NONE)
        usbPort = port
        initElm()
        runReadLoop()
    }

    // ----------------------- Bluetooth SPP -----------------------
    private suspend fun connectBluetooth() {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: throw IllegalStateException("Bluetooth yok")
        val device: BluetoothDevice = if (btAddress.isNotBlank())
            adapter.getRemoteDevice(btAddress)
        else
            adapter.bondedDevices.firstOrNull()
                ?: throw IllegalStateException("Eşleşmiş ELM (SPP) cihazı bulunamadı")
        bluetoothSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
        bluetoothSocket?.connect()
        input = bluetoothSocket?.inputStream
        output = bluetoothSocket?.outputStream
        initElm()
        runReadLoop()
    }

    // ----------------------- Wi-Fi / WLAN -----------------------
    private suspend fun connectWifi() {
        tcpSocket = Socket(wifiHost, wifiPort)
        tcpSocket?.soTimeout = 3000
        input = tcpSocket?.getInputStream()
        output = tcpSocket?.getOutputStream()
        initElm()
        runReadLoop()
    }

    // ----------------------- ELM327 başlatma ---------------
    private suspend fun initElm() {
        for (cmd in INIT_SEQ) {
            write(cmd)
            delay(40) // 40ms tampon koruması
        }
        write("ATRV")
        delay(80)
        val v = readUntil()
        onStatus(true, false, "ELM32xx bağlandı · $v")
        // ECU pingi (0100): 7E8 / 41 00 yanıtı beklenir
        write("0100")
        delay(120)
        val ping = readUntil()
        if (ping.contains("7E8") || ping.contains("41 00")) {
            onStatus(true, true, "ECU bağlı (PCM 7E8)")
        } else {
            onStatus(true, false, "ECU yanıt vermiyor")
        }
    }

    // ----------------------- PID okuma -------------------------
    suspend fun readPid(def: PidDef): PidReading {
        if (mode == ConnectMode.DEMO) return PidReading(def.id, Double.NaN, "")
        write("ATSH ${def.header}")
        delay(40)
        val cmd = when {
            def.mode == "01" && def.pid.length == 1 -> "01${def.pid}"
            def.mode == "01" -> "01 ${def.pid}"
            def.mode == "22" -> "22 ${def.pid.take(2)} ${def.pid.drop(2)}"
            else -> "${def.mode} ${def.pid}"
        }
        write(cmd)
        delay(80)
        val raw = readUntil()
        // 7F 22 31 / 7F 22 12 hatalı yanıt: otomatik alt_pid'e geç
        if ((raw.contains("7F 22") || raw.contains("7F 03")) && def.altPid != null) {
            val alt = "22 ${def.altPid.take(2)} ${def.altPid.drop(2)}"
            write(alt)
            delay(80)
            readUntil().also { return parsePid(def, it, altPid = true) }
        }
        return parsePid(def, raw)
    }

    private fun parsePid(def: PidDef, raw: String, altPid: Boolean = false): PidReading {
        val data = parseHexBytes(raw)
        if (data.size < 5) return PidReading(def.id, Double.NaN, raw)
        val a = data[data.size - 4]
        val b = data[data.size - 3]
        val c = data[data.size - 2]
        val d = data[data.size - 1]
        val v = FormulaEngine.evaluate(def.formula, a, b, c, d)
        return PidReading(def.id, v, raw)
    }

    /** Ham yanıttan hex baytları çıkarır: '7E8 04 41 0C 1F 40' için [0x7e,0x04,0x41,0x0c,0x1f,0x40] */
    private fun parseHexBytes(raw: String): List<Int> {
        val tokens = raw.replace(Regex("[^0-9a-fA-F\\s]"), " ").trim().split(Regex("\\s+"))
        return tokens.mapNotNull { it.toIntOrNull(16) }
    }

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
        val port = usbPort
        if (port != null) {
            try {
                port.write((cmd + "\r").toByteArray(), 1000)
            } catch (_: Exception) {}
        }
    }

    /** Ham ELM komutu gönderir ve yanıtı döndürür (VIN okuma gibi özel sorgular için). */
    suspend fun queryRaw(cmd: String, timeoutMs: Long = 1600): String {
        write(cmd)
        kotlinx.coroutines.delay(120)
        return readUntil(timeoutMs)
    }

    private fun readUntil(timeoutMs: Long = 1200): String {
        val port = usbPort
        if (port != null) {
            return readUntilUsb(port, timeoutMs)
        }
        val inp = input ?: return ""
        val sb = StringBuilder()
        val start = System.currentTimeMillis()
        try {
            while (System.currentTimeMillis() - start < timeoutMs) {
                val avail = inp.available()
                if (avail > 0) {
                    val buf = ByteArray(avail)
                    val n = inp.read(buf, 0, avail)
                    if (n > 0) sb.append(String(buf, 0, n))
                } else {
                    Thread.sleep(20)
                }
            }
        } catch (_: Exception) {}
        return sb.toString().replace(">", "").replace("\r", "\n").trim()
    }

    private fun readUntilUsb(port: com.hoho.android.usbserial.driver.UsbSerialPort,
                             timeoutMs: Long): String {
        val sb = StringBuilder()
        val start = System.currentTimeMillis()
        val buf = ByteArray(512)
        try {
            while (System.currentTimeMillis() - start < timeoutMs) {
                val n = port.read(buf, 100)
                if (n > 0) sb.append(String(buf, 0, n))
                else Thread.sleep(20)
            }
        } catch (_: Exception) {}
        return sb.toString().replace(">", "").replace("\r", "\n").trim()
    }

    private suspend fun runReadLoop() {
        while (running) {
            // Ana menüdeki canlı akış: ana PID'ler
            val ids = listOf("SPEED", "RPM", "MAF", "COOLANT_TEMP", "BATT_VOLT", "BATT_CURR")
            for (id in ids) {
                val def = AppDatabase.pids.firstOrNull { it.id == id } ?: continue
                val r = readPid(def)
                onData(r)
                delay(60)
            }
            delay(100)
        }
    }

    fun stop() {
        running = false
        try { input?.close() } catch (_: Exception) {}
        try { output?.close() } catch (_: Exception) {}
        try { usbPort?.close() } catch (_: Exception) {}
        try { bluetoothSocket?.close() } catch (_: Exception) {}
        try { tcpSocket?.close() } catch (_: Exception) {}
        scope?.cancel()
    }

    fun hasWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}
