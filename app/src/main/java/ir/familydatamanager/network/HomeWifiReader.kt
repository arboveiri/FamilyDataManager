package ir.familydatamanager.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat

class HomeWifiReader(private val context: Context) {
    @Suppress("DEPRECATION")
    fun readSsid(): String {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES)
                != PackageManager.PERMISSION_GRANTED
        ) return "مجوز Nearby devices لازم است"

        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val info = wifi.connectionInfo
        val ssid = info?.ssid?.removeSurrounding("\"")?.trim()

        return when {
            ssid.isNullOrBlank() || ssid == "<unknown ssid>" -> "نامشخص؛ مجوز/تنظیمات مکان و وای‌فای را بررسی کن"
            else -> ssid
        }
    }
}
