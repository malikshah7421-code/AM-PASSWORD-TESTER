package com.am.passwordtester.utils

import com.am.passwordtester.domain.NetworkBand
import com.am.passwordtester.domain.WifiSecurityType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WifiFormatters {

    fun parseSecurityType(capabilities: String?): WifiSecurityType {
        val caps = capabilities.orEmpty().uppercase(Locale.US)
        return when {
            caps.contains("SAE") && (caps.contains("PSK") || caps.contains("RSN")) && !caps.contains("EAP") -> {
                if (caps.contains("PSK")) WifiSecurityType.WPA2_WPA3_TRANSITION
                else WifiSecurityType.WPA3_SAE
            }
            caps.contains("SAE") -> WifiSecurityType.WPA3_SAE
            caps.contains("EAP") -> WifiSecurityType.WPA_EAP
            caps.contains("WPA2") || caps.contains("RSN") -> {
                if (caps.contains("PSK")) WifiSecurityType.WPA2_PSK
                else if (caps.contains("OWE")) WifiSecurityType.OWE
                else WifiSecurityType.WPA2_PSK
            }
            caps.contains("WPA") && caps.contains("PSK") -> WifiSecurityType.WPA_PSK
            caps.contains("WEP") -> WifiSecurityType.WEP
            caps.contains("OWE") -> WifiSecurityType.OWE
            caps.isBlank() || (!caps.contains("PSK") && !caps.contains("EAP") && !caps.contains("WEP") && !caps.contains("SAE")) -> {
                WifiSecurityType.OPEN
            }
            else -> WifiSecurityType.UNKNOWN
        }
    }

    fun frequencyToBand(frequencyMhz: Int): NetworkBand {
        return when (frequencyMhz) {
            in 2400..2500 -> NetworkBand.BAND_2_4_GHZ
            in 4900..5900 -> NetworkBand.BAND_5_GHZ
            in 5925..7125 -> NetworkBand.BAND_6_GHZ
            else -> NetworkBand.UNKNOWN
        }
    }

    fun frequencyToChannel(frequencyMhz: Int): Int {
        return when {
            frequencyMhz == 2484 -> 14
            frequencyMhz in 2412..2472 -> (frequencyMhz - 2407) / 5
            frequencyMhz in 5170..5885 -> (frequencyMhz - 5000) / 5
            frequencyMhz in 5955..7115 -> (frequencyMhz - 5950) / 5
            else -> 0
        }
    }

    fun rssiToSignalLevel(rssiDbm: Int): Int {
        return when {
            rssiDbm >= -55 -> 4
            rssiDbm >= -66 -> 3
            rssiDbm >= -77 -> 2
            rssiDbm >= -88 -> 1
            else -> 0
        }
    }

    fun rssiToQualityText(rssiDbm: Int): String {
        return when {
            rssiDbm >= -55 -> "Excellent"
            rssiDbm >= -66 -> "Strong"
            rssiDbm >= -77 -> "Fair"
            rssiDbm >= -88 -> "Weak"
            else -> "Very Weak"
        }
    }

    fun cleanSsid(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val trimmed = raw.trim()
        return if (trimmed.length >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            trimmed.substring(1, trimmed.length - 1)
        } else {
            trimmed
        }
    }

    fun validateWpaPassword(password: String, securityType: WifiSecurityType): String? {
        if (password.isEmpty()) return "Password cannot be empty."
        if (!securityType.supportsPasswordTest) {
            return "${securityType.displayLabel} is not supported for passphrase testing."
        }
        if (password.length < 8) {
            return "WPA2/WPA3 passphrases must be at least 8 characters."
        }
        if (password.length > 63) {
            return "WPA2/WPA3 passphrases cannot exceed 63 characters."
        }
        return null
    }

    fun formatTimestamp(millis: Long): String {
        val formatter = SimpleDateFormat("MMM dd, yyyy • HH:mm:ss", Locale.getDefault())
        return formatter.format(Date(millis))
    }

    fun formatShortTime(millis: Long): String {
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return formatter.format(Date(millis))
    }
}
