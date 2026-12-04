package com.am.passwordtester.permissions

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.am.passwordtester.domain.PermissionStatusSnapshot

class PermissionManager(private val context: Context) {

    fun requiredRuntimePermissions(): List<String> {
        return buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    fun getStatusSnapshot(
        activity: Activity? = null,
        hasPromptedBefore: Boolean = false
    ): PermissionStatusSnapshot {
        val required = requiredRuntimePermissions()
        val missing = required.filter { perm ->
            ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
        }

        // On Android 13+, Wi-Fi scan results require FINE_LOCATION (unless neverForLocation, which blocks scan results)
        // plus NEARBY_WIFI_DEVICES.
        val allGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.NEARBY_WIFI_DEVICES
            ) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }

        val permanentlyDenied = if (!allGranted && hasPromptedBefore && activity != null) {
            missing.any { perm ->
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
            }
        } else {
            false
        }

        return PermissionStatusSnapshot(
            allRequiredPermissionsGranted = allGranted,
            missingPermissions = missing,
            isPermanentlyDenied = permanentlyDenied,
            isLocationEnabled = isLocationServicesEnabled(),
            isWifiEnabled = isWifiEnabled()
        )
    }

    fun isLocationServicesEnabled(): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            locationManager.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    fun isWifiEnabled(): Boolean {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return false
        return wifiManager.isWifiEnabled
    }

    fun createEnableWifiIntent(): Intent {
        return Intent(Settings.Panel.ACTION_WIFI).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createWifiSettingsFallbackIntent(): Intent {
        return Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createLocationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createAppDetailsSettingsIntent(): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun permissionExplanation(permission: String): String {
        return when (permission) {
            Manifest.permission.NEARBY_WIFI_DEVICES ->
                "Nearby Wi-Fi Devices allows AM Password Tester to discover nearby wireless routers and initiate authorized connection checks on Android 13+."
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION ->
                "Android requires Location permission and enabled Location Services to read nearby Wi-Fi SSIDs and signal telemetry."
            else -> "Required by Android for Wi-Fi network scanning."
        }
    }
}
