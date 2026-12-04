package com.am.passwordtester

import com.am.passwordtester.domain.NetworkBand
import com.am.passwordtester.domain.WifiSecurityType
import com.am.passwordtester.utils.WifiFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WifiFormattersTest {

    @Test
    fun `parseSecurityType identifies WPA3 WPA2 WEP EAP and Open accurately`() {
        assertEquals(
            WifiSecurityType.WPA3_SAE,
            WifiFormatters.parseSecurityType("[WPA3-SAE-CCMP][ESS]")
        )
        assertEquals(
            WifiSecurityType.WPA2_WPA3_TRANSITION,
            WifiFormatters.parseSecurityType("[WPA2-PSK+SAE-CCMP][RSN-PSK+SAE-CCMP][ESS]")
        )
        assertEquals(
            WifiSecurityType.WPA2_PSK,
            WifiFormatters.parseSecurityType("[WPA2-PSK-CCMP][ESS]")
        )
        assertEquals(
            WifiSecurityType.WPA_PSK,
            WifiFormatters.parseSecurityType("[WPA-PSK-TKIP][ESS]")
        )
        assertEquals(
            WifiSecurityType.WEP,
            WifiFormatters.parseSecurityType("[WEP][ESS]")
        )
        assertEquals(
            WifiSecurityType.WPA_EAP,
            WifiFormatters.parseSecurityType("[WPA2-EAP/SHA1-CCMP][ESS]")
        )
        assertEquals(
            WifiSecurityType.OPEN,
            WifiFormatters.parseSecurityType("[ESS]")
        )
    }

    @Test
    fun `frequencyToBand and channel map 2_4GHz 5GHz and 6GHz correctly`() {
        assertEquals(NetworkBand.BAND_2_4_GHZ, WifiFormatters.frequencyToBand(2437))
        assertEquals(6, WifiFormatters.frequencyToChannel(2437))

        assertEquals(NetworkBand.BAND_5_GHZ, WifiFormatters.frequencyToBand(5180))
        assertEquals(36, WifiFormatters.frequencyToChannel(5180))

        assertEquals(NetworkBand.BAND_6_GHZ, WifiFormatters.frequencyToBand(5975))
        assertEquals(5, WifiFormatters.frequencyToChannel(5975))
    }

    @Test
    fun `validateWpaPassword enforces non-empty 8 to 63 chars and supported protocol`() {
        assertNotNull(WifiFormatters.validateWpaPassword("", WifiSecurityType.WPA2_PSK))
        assertNotNull(WifiFormatters.validateWpaPassword("short", WifiSecurityType.WPA2_PSK))
        assertNotNull(WifiFormatters.validateWpaPassword("a".repeat(64), WifiSecurityType.WPA3_SAE))
        assertNotNull(WifiFormatters.validateWpaPassword("12345678", WifiSecurityType.OPEN))
        assertNotNull(WifiFormatters.validateWpaPassword("12345678", WifiSecurityType.WEP))
        assertNull(WifiFormatters.validateWpaPassword("CorrectPass123", WifiSecurityType.WPA2_PSK))
        assertNull(WifiFormatters.validateWpaPassword("CorrectPass123", WifiSecurityType.WPA3_SAE))
    }
}
