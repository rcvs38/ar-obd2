package com.arobd2.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * NetworkManager.kt — AR-OBD2 v2.6.0 "Pro Edition"
 * 
 * 🌐 AKILLI İNTERNET YÖNLENDİRME VE AĞ DURUMU GÖSTERGESİ
 * 
 * Android'de ELM327 Wi-Fi adaptörüne bağlıyken bile internet aramaları 
 * ve YouTube tamir videoları için sistemin Mobil Veri (Cellular Network) 
 * kanalını otomatik kullanabilmesini sağlar.
 * 
 * Özellikler:
 * - Wi-Fi / Mobil Veri / Çevrimdışı durumu gerçek zamanlı izleme
 * - ELM327 Wi-Fi adaptörü tespiti (192.168.0.x, 192.168.4.x)
 * - Mobil veri üzerinden internet erişimi zorunlu yönlendirme
 * - Üst bar durum rozeti (live indicator)
 */

enum class NetworkType {
    WIFI,           // Wi-Fi bağlantısı
    CELLULAR,       // Mobil veri (4G/5G)
    ETHERNET,       // Kablolu (nadir)
    OFFLINE,        // İnternet yok
    ELM_WIFI        // ELM327 Wi-Fi adaptörü (internetsiz)
}

data class NetworkStatus(
    val type: NetworkType = NetworkType.OFFLINE,
    val isElmWifi: Boolean = false,
    val hasInternet: Boolean = false,
    val cellularAvailable: Boolean = false,
    val wifiSsid: String? = null,
    val signalStrength: Int = 0
)

/**
 * NetworkManager — Ağ durumu yönetimi ve akıllı yönlendirme
 */
@RequiresApi(Build.VERSION_CODES.LOLLIPOP)
object NetworkManager {
    
    private var connectivityManager: ConnectivityManager? = null
    private var cellularCallback: ConnectivityManager.NetworkCallback? = null
    private var cellularNetwork: Network? = null
    
    fun initialize(context: Context) {
        connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    
    /**
     * Mevcut ağ durumunu al
     */
    fun getNetworkStatus(context: Context): NetworkStatus {
        val cm = connectivityManager ?: return NetworkStatus()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val activeNetwork = cm.activeNetwork
            val capabilities = cm.getNetworkCapabilities(activeNetwork)
            
            if (capabilities == null) {
                return NetworkStatus(type = NetworkType.OFFLINE)
            }
            
            val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            
            val type = when {
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.CELLULAR
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                    // Wi-Fi'nin ELM327 adaptörü olup olmadığını kontrol et
                    if (isElmWifiNetwork(context)) {
                        NetworkType.ELM_WIFI
                    } else {
                        NetworkType.WIFI
                    }
                }
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkType.ETHERNET
                else -> NetworkType.OFFLINE
            }
            
            return NetworkStatus(
                type = type,
                isElmWifi = type == NetworkType.ELM_WIFI,
                hasInternet = hasInternet,
                cellularAvailable = isCellularAvailable(cm),
                wifiSsid = if (type == NetworkType.WIFI || type == NetworkType.ELM_WIFI) getWifiSsid(context) else null
            )
        } else {
            // API < 23 fallback
            val activeNetworkInfo = cm.activeNetworkInfo
            return NetworkStatus(
                type = when (activeNetworkInfo?.type) {
                    ConnectivityManager.TYPE_WIFI -> NetworkType.WIFI
                    ConnectivityManager.TYPE_MOBILE -> NetworkType.CELLULAR
                    else -> NetworkType.OFFLINE
                },
                hasInternet = activeNetworkInfo?.isConnected == true
            )
        }
    }
    
    /**
     * ELM327 Wi-Fi adaptörü mü kontrol et
     */
    private fun isElmWifiNetwork(context: Context): Boolean {
        val ssid = getWifiSsid(context) ?: return false
        
        // Tipik ELM327 SSID pattern'leri
        val elmPatterns = listOf(
            "ELM327",
            "OBDII",
            "OBD2",
            "WiFi_OBDII",
            "VGATE",
            "VEEPEAK",
            "CARISTA",
            "192.168.0.",  // Tipik IP aralığı
            "192.168.4."   // AP mode
        )
        
        return elmPatterns.any { ssid.contains(it, ignoreCase = true) }
    }
    
    /**
     * Wi-Fi SSID'sini al
     */
    private fun getWifiSsid(context: Context): String? {
        return try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
            val connectionInfo = wifiManager.connectionInfo
            connectionInfo.ssid?.replace("\"", "")
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Mobil veri kullanılabilir mi?
     */
    @RequiresApi(Build.VERSION_CODES.M)
    private fun isCellularAvailable(cm: ConnectivityManager): Boolean {
        return cm.allNetworks.any { network ->
            cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        }
    }
    
    /**
     * İnternet aramaları için mobil veriyi zorla kullan
     * (ELM327 Wi-Fi'ye bağlıyken bile YouTube ve web aramaları çalışsın)
     */
    @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
    fun requestCellularForInternet(context: Context, callback: (success: Boolean) -> Unit) {
        val cm = connectivityManager ?: run {
            callback(false)
            return
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            
            cellularCallback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    cellularNetwork = network
                    // Bu network'ü internet istekleri için kullan
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        cm.bindProcessToNetwork(network)
                    }
                    callback(true)
                }
                
                override fun onUnavailable() {
                    callback(false)
                }
            }
            
            cm.requestNetwork(request, cellularCallback!!)
        } else {
            callback(false)
        }
    }
    
    /**
     * Mobil veri zorlamasını kaldır (normal duruma dön)
     */
    @RequiresApi(Build.VERSION_CODES.M)
    fun releaseCellularBinding() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            connectivityManager?.bindProcessToNetwork(null)
        }
        cellularCallback?.let { 
            connectivityManager?.unregisterNetworkCallback(it)
        }
        cellularNetwork = null
        cellularCallback = null
    }
    
    /**
     * Internet araması için doğru network'ü kullan
     */
    fun openUrl(context: Context, url: String) {
        val status = getNetworkStatus(context)
        
        // ELM327 Wi-Fi'ye bağlıysa ve mobil veri varsa, mobil veriyi kullan
        if (status.isElmWifi && status.cellularAvailable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requestCellularForInternet(context) { success ->
                if (success) {
                    // Mobil veri üzerinden aç
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                    intent.flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                    context.startActivity(intent)
                    
                    // 5 saniye sonra binding'i kaldır
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        releaseCellularBinding()
                    }, 5000)
                }
            }
        } else {
            // Normal şekilde aç
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
            intent.flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(intent)
        }
    }
}

/**
 * Ağ durumu rozeti (üst bar için)
 */
@Composable
fun NetworkStatusBadge(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var networkStatus by remember { mutableStateOf(NetworkStatus()) }
    
    // Periyodik güncelleme
    LaunchedEffect(Unit) {
        NetworkManager.initialize(context)
        while (true) {
            networkStatus = NetworkManager.getNetworkStatus(context)
            kotlinx.coroutines.delay(3000) // Her 3 saniyede bir güncelle
        }
    }
    
    val (icon, color, text) = when (networkStatus.type) {
        NetworkType.WIFI -> Triple(
            Icons.Default.Wifi,
            Color(0xFF4CAF50),
            "Wi-Fi"
        )
        NetworkType.CELLULAR -> Triple(
            Icons.Default.SignalCellularAlt,
            Color(0xFF2196F3),
            if (Lang.current == "tr") "Mobil Veri" else "Mobilnetz"
        )
        NetworkType.ELM_WIFI -> Triple(
            Icons.Default.SettingsInputAntenna,
            Color(0xFFFF9800),
            "ELM327"
        )
        NetworkType.OFFLINE -> Triple(
            Icons.Default.SignalCellularConnectedNoInternet0Bar,
            Color(0xFFFF5252),
            if (Lang.current == "tr") "Çevrimdışı" else "Offline"
        )
        else -> Triple(
            Icons.Default.Language,
            Color.Gray,
            "?"
        )
    }
    
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.1f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
        
        // ELM Wi-Fi + Mobil veri varsa göster
        if (networkStatus.isElmWifi && networkStatus.cellularAvailable) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4CAF50))
            )
        }
    }
}

/**
 * Ağ durumu detay kartı (ayarlar için)
 */
@Composable
fun NetworkStatusDetailCard() {
    val context = LocalContext.current
    var networkStatus by remember { mutableStateOf(NetworkStatus()) }
    
    LaunchedEffect(Unit) {
        NetworkManager.initialize(context)
        while (true) {
            networkStatus = NetworkManager.getNetworkStatus(context)
            kotlinx.coroutines.delay(2000)
        }
    }
    
    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                L8("🌐 Ağ Durumu", "🌐 Netzwerkstatus").get(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(Modifier.height(4.dp))
            
            // Bağlantı tipi
            NetworkInfoRow(
                label = L8("Bağlantı Tipi", "Verbindungstyp").get(),
                value = when(networkStatus.type) {
                    NetworkType.WIFI -> "Wi-Fi"
                    NetworkType.CELLULAR -> L8("Mobil Veri", "Mobilnetz").get()
                    NetworkType.ELM_WIFI -> "ELM327 Wi-Fi"
                    NetworkType.ETHERNET -> "Ethernet"
                    NetworkType.OFFLINE -> L8("Çevrimdışı", "Offline").get()
                },
                icon = when(networkStatus.type) {
                    NetworkType.WIFI -> Icons.Default.Wifi
                    NetworkType.CELLULAR -> Icons.Default.SignalCellularAlt
                    NetworkType.ELM_WIFI -> Icons.Default.SettingsInputAntenna
                    else -> Icons.Default.SignalCellularConnectedNoInternet0Bar
                }
            )
            
            // İnternet durumu
            NetworkInfoRow(
                label = L8("İnternet Erişimi", "Internetzugang").get(),
                value = if (networkStatus.hasInternet)
                    L8("Mevcut", "Verfügbar").get()
                else
                    L8("Yok", "Nicht verfügbar").get(),
                icon = if (networkStatus.hasInternet) Icons.Default.CheckCircle else Icons.Default.Cancel,
                valueColor = if (networkStatus.hasInternet) Color(0xFF4CAF50) else Color.Red
            )
            
            // ELM327 Wi-Fi uyarısı
            if (networkStatus.isElmWifi) {
                androidx.compose.material3.Divider()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF3E0), RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Info, null, tint = Color(0xFFFF9800))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            L8(
                                "ELM327 Wi-Fi adaptörüne bağlısınız. İnternet aramaları için mobil veri otomatik kullanılacak.",
                                "Mit ELM327 Wi-Fi-Adapter verbunden. Mobile Daten werden automatisch für Internetsuchen verwendet."
                            ).get(),
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        if (networkStatus.cellularAvailable) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "✓ " + L8("Mobil veri mevcut", "Mobile Daten verfügbar").get(),
                                fontSize = 12.sp,
                                color = Color(0xFF4CAF50),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            
            // SSID
            networkStatus.wifiSsid?.let { ssid ->
                NetworkInfoRow(
                    label = "SSID",
                    value = ssid,
                    icon = Icons.Default.NetworkWifi
                )
            }
        }
    }
}

@Composable
fun NetworkInfoRow(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    valueColor: Color = Color.Black
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, modifier = Modifier.size(20.dp), tint = Color.Gray)
            Spacer(Modifier.width(8.dp))
            Text(label, fontSize = 14.sp, color = Color.Gray)
        }
        Text(
            value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}
