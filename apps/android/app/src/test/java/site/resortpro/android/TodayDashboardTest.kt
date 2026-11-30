package site.resortpro.android

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import site.resortpro.android.feature.frontdesk.FrontDeskToday
import site.resortpro.android.ui.currentOccupancy

class TodayDashboardTest {
    @Test fun occupancyHandlesMissingAndInconsistentValues() {
        assertEquals(75, currentOccupancy(4, 3))
        assertEquals(0, currentOccupancy(4, 0))
        assertNull(currentOccupancy(0, 0))
        assertNull(currentOccupancy(4, 5))
        assertNull(currentOccupancy(4, -1))
    }

    @Test fun readsLiveRoomAndGuestTotals() {
        val json = Json { ignoreUnknownKeys = true }
        val data = json.decodeFromString<FrontDeskToday>(
            """{"date":"2026-11-21","arrivals":{"bookings":[]},"departures":{"bookings":[]},"roomStats":{"total":12,"occupied":3,"available":9},"totalGuests":5}"""
        )
        assertEquals(12, data.roomStats?.total)
        assertEquals(3, data.roomStats?.occupied)
        assertEquals(5, data.totalGuests)
    }

    @Test fun olderResponsesDoNotInventMetrics() {
        val json = Json { ignoreUnknownKeys = true }
        val data = json.decodeFromString<FrontDeskToday>(
            """{"date":"2026-11-21","arrivals":{"bookings":[]},"departures":{"bookings":[]}}"""
        )
        assertNull(data.roomStats)
        assertNull(data.totalGuests)
    }
}
