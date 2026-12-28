package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class NetworkType(val label: String) {
    WIFI("Wi-Fi"),
    CELLULAR("Seluler"),
    ETHERNET("Ethernet"),
    OFFLINE("Offline");

    val isOnline: Boolean get() = this != OFFLINE
}

data class DeviceTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val networkType: NetworkType = NetworkType.WIFI,
    val timeShort: String = "00:00",
    val timeFull: String = "00:00:00",
    val dateLabel: String = "",
)

sealed interface ServerCheckState {
    data object Idle : ServerCheckState
    data object Checking : ServerCheckState
    data class Online(val latencyMs: Long, val statusCode: Int) : ServerCheckState
    data class Error(val message: String) : ServerCheckState
}

class DeviceTelemetryMonitor(private val context: Context) {

    private val indonesianLocale = Locale("id", "ID")

    private val batteryFlow: Flow<Pair<Int, Boolean>> = callbackFlow {
        fun readBattery(intent: Intent?): Pair<Int, Boolean> {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val percent = if (level >= 0 && scale > 0) (level * 100 / scale) else 100
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            return percent.coerceIn(0, 100) to charging
        }

        val initialIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        trySend(readBattery(initialIntent))

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(readBattery(intent))
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    private val networkFlow: Flow<NetworkType> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        fun currentType(): NetworkType {
            val active = cm.activeNetwork ?: return NetworkType.OFFLINE
            val caps = cm.getNetworkCapabilities(active) ?: return NetworkType.OFFLINE
            return when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkType.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.CELLULAR
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkType.ETHERNET
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> NetworkType.WIFI
                else -> NetworkType.OFFLINE
            }
        }

        trySend(currentType())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(currentType())
            }

            override fun onLost(network: Network) {
                trySend(currentType())
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(currentType())
            }
        }

        runCatching { cm.registerDefaultNetworkCallback(callback) }
        awaitClose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }

    private val clockFlow: Flow<Triple<String, String, String>> = flow {
        val shortFmt = SimpleDateFormat("HH:mm", indonesianLocale)
        val fullFmt = SimpleDateFormat("HH:mm:ss", indonesianLocale)
        val dateFmt = SimpleDateFormat("EEEE, d MMM yyyy", indonesianLocale)
        while (true) {
            val now = Date()
            emit(Triple(shortFmt.format(now), fullFmt.format(now), dateFmt.format(now)))
            delay(1000L)
        }
    }

    val telemetryFlow: Flow<DeviceTelemetry> = combine(
        batteryFlow,
        networkFlow,
        clockFlow,
    ) { (percent, charging), network, (shortTime, fullTime, dateLabel) ->
        DeviceTelemetry(
            batteryPercent = percent,
            isCharging = charging,
            networkType = network,
            timeShort = shortTime,
            timeFull = fullTime,
            dateLabel = dateLabel,
        )
    }
}

class PortalHealthChecker {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun pingPortal(url: String): ServerCheckState = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        try {
            val request = Request.Builder()
                .url(url)
                .head()
                .header("Cache-Control", "no-cache")
                .build()
            client.newCall(request).execute().use { response ->
                val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                if (response.isSuccessful || response.code in 300..399) {
                    ServerCheckState.Online(latencyMs = elapsed, statusCode = response.code)
                } else {
                    // Some static servers reject HEAD; retry with lightweight GET
                    val getReq = Request.Builder().url(url).get().build()
                    client.newCall(getReq).execute().use { getRes ->
                        val getElapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                        if (getRes.isSuccessful) {
                            ServerCheckState.Online(latencyMs = getElapsed, statusCode = getRes.code)
                        } else {
                            ServerCheckState.Error("Server merespons kode ${getRes.code}")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            ServerCheckState.Error("Tidak dapat terhubung ke server LMS")
        }
    }
}
