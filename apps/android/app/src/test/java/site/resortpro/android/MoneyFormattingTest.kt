package site.resortpro.android

import java.util.Locale
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import site.resortpro.android.core.network.TenantDto
import site.resortpro.android.ui.formatMoney

class MoneyFormattingTest {
    @Test fun usdAndBdtUseBillFormat() {
        assertEquals("USD 120.00", formatMoney(120.0, "USD", Locale.US))
        assertEquals("BDT 120.00", formatMoney(120.0, "BDT", Locale.US))
    }

    @Test fun unknownCurrencyIsNotInvented() {
        assertEquals("120.00", formatMoney(120.0, null, Locale.US))
    }

    @Test fun tenantCurrencySurvivesJsonRoundTripAndOldPayloads() {
        val tenant = TenantDto("t1", "Test", "test", "STARTER", currency = "USD", isActive = true)
        val json = Json { ignoreUnknownKeys = true }
        assertEquals("USD", json.decodeFromString<TenantDto>(json.encodeToString(TenantDto.serializer(), tenant)).currency)
        val old = """{"id":"t1","name":"Test","slug":"test","plan":"STARTER","isActive":true}"""
        assertEquals(null, json.decodeFromString<TenantDto>(old).currency)
    }
}
