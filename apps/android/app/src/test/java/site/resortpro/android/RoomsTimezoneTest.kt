package site.resortpro.android

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test
import site.resortpro.android.feature.rooms.initialRoomsState

class RoomsTimezoneTest {
    private val dhaka = TimeZone.getTimeZone("Asia/Dhaka")
    // At 02:00 on 1 December in Dhaka, it is 30 November in New York.
    private val instant = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear(); set(2026, Calendar.NOVEMBER, 30, 20, 0, 0)
    }.timeInMillis

    @Test fun newYorkUsesTomorrowAndNextDayFromResortDate() {
        val state = initialRoomsState("America/New_York", { instant }, dhaka)
        assertEquals("2026-12-01", state.checkIn)
        assertEquals("2026-12-02", state.checkOut)
    }

    @Test fun sameZoneUsesTomorrowAndNextDay() {
        val state = initialRoomsState("Asia/Dhaka", { instant }, dhaka)
        assertEquals("2026-12-02", state.checkIn)
        assertEquals("2026-12-03", state.checkOut)
    }

    @Test fun missingCachedTimezoneFallsBackToDevice() {
        val state = initialRoomsState(null, { instant }, dhaka)
        assertEquals("2026-12-02", state.checkIn)
        assertEquals("2026-12-03", state.checkOut)
    }
}
