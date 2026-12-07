package ir.familydatamanager.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat

class HomeWifiReader(private val context: Context) {
    @Suppress("DEPRECATION")
    fun readSsid(): String {
        val fineLocationGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val nearbyWifiGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.NEARBY_WIFI_DEVICES
            ) == PackageManager.PERMISSION_GRANTED

        if (!fineLocationGranted || !nearbyWifiGranted) {
            return "مجوز مکان یا دستگاه‌های نزدیک داده نشده است"
        }

        return try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val locationEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                locationManager.isLocationEnabled
            } else {
                locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }
            if (!locationEnabled) return "سرویس مکان گوشی خاموش است؛ آن را روشن کنید"

            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            if (!wifiManager.isWifiEnabled) return "وای‌فای گوشی خاموش است"

            val ssid = wifiManager.connectionInfo?.ssid?.removeSurrounding("\"")?.trim()
            when {
                ssid.isNullOrBlank() || ssid == "<unknown ssid>" ->
                    "نام شبکه در دسترس نیست؛ اتصال وای‌فای و مجوز مکان را بررسی کنید"
                else -> ssid
            }
        } catch (_: SecurityException) {
            "دسترسی به اطلاعات وای‌فای رد شد؛ مجوزها را بررسی کنید"
        } catch (e: Exception) {
            "خطا در خواندن وای‌فای: ${e.localizedMessage ?: "نامشخص"}"
        }
    }
}
