package site.resortpro.android

import java.util.Calendar
import java.util.TimeZone
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import site.resortpro.android.core.network.TenantDto
import site.resortpro.android.feature.walkin.initialWalkInState

class WalkInTimezoneTest {
    private val dhaka = TimeZone.getTimeZone("Asia/Dhaka")
    // 2026-12-01 02:00 in Dhaka is 2026-11-30 20:00 UTC.
    private val instant = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear(); set(2026, Calendar.NOVEMBER, 30, 20, 0, 0)
    }.timeInMillis

    @Test fun differentZoneUsesResortDate() {
        val state = initialWalkInState("America/New_York", { instant }, dhaka)
        assertEquals("2026-11-30", state.checkIn)
        assertEquals("2026-12-01", state.checkOut)
        assertFalse(state.isDirty)
    }

    @Test fun sameZoneUsesLocalDate() {
        val state = initialWalkInState("Asia/Dhaka", { instant }, dhaka)
        assertEquals("2026-12-01", state.checkIn)
        assertEquals("2026-12-02", state.checkOut)
    }

    @Test fun timezoneSurvivesTenantCacheRoundTrip() {
        val json = Json { ignoreUnknownKeys = true }
        val raw = """{"id":"t1","name":"Test","slug":"test","plan":"STARTER","currency":"USD","timezone":"America/New_York","isActive":true}"""
        val tenant = json.decodeFromString<TenantDto>(raw)
        val cached = json.encodeToString(TenantDto.serializer(), tenant)
        assertEquals("America/New_York", json.decodeFromString<TenantDto>(cached).timezone)
    }

    @Test fun oldCachedTenantWithoutTimezoneFallsBackToDevice() {
        val old = """{"id":"t1","name":"Test","slug":"test","plan":"STARTER","currency":"USD","isActive":true}"""
        val tenant = Json { ignoreUnknownKeys = true }.decodeFromString<TenantDto>(old)
        val state = initialWalkInState(tenant.timezone, { instant }, dhaka)
        assertEquals("2026-12-01", state.checkIn)
        assertEquals("2026-12-02", state.checkOut)
    }

    @Test fun invalidZoneFallsBackToDevice() {
        val state = initialWalkInState("Invalid/Zone", { instant }, dhaka)
        assertEquals("2026-12-01", state.checkIn)
        assertEquals("2026-12-02", state.checkOut)
    }
}
