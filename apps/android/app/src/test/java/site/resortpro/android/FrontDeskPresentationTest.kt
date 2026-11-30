package site.resortpro.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import site.resortpro.android.feature.frontdesk.FrontDeskBooking
import site.resortpro.android.feature.frontdesk.FrontDeskGuest
import site.resortpro.android.feature.frontdesk.FrontDeskRoom
import site.resortpro.android.feature.frontdesk.filterFrontDeskBookings
import site.resortpro.android.feature.frontdesk.frontDeskNights

class FrontDeskPresentationTest {
    private val first = FrontDeskBooking(
        id = "1", status = "CONFIRMED", guest = FrontDeskGuest("Nadia", "Rahman"),
        room = FrontDeskRoom("204", "Deluxe"), checkIn = "2026-11-20T00:00:00.000Z",
        checkOut = "2026-11-22T00:00:00.000Z",
    )
    private val second = FrontDeskBooking(
        id = "2", status = "PENDING", guest = FrontDeskGuest("রিনা", "আক্তার"),
        room = FrontDeskRoom("311", "Twin"),
    )

    @Test fun searchMatchesNameRoomAndBanglaWithoutChangingTheSource() {
        val rows = listOf(first, second)
        assertEquals(listOf(first), filterFrontDeskBookings(rows, " rahman "))
        assertEquals(listOf(first), filterFrontDeskBookings(rows, "204"))
        assertEquals(listOf(second), filterFrontDeskBookings(rows, "রিনা"))
        assertEquals(rows, filterFrontDeskBookings(rows, " "))
        assertEquals(emptyList<FrontDeskBooking>(), filterFrontDeskBookings(rows, "not found"))
    }

    @Test fun stayLengthUsesServerDatesAndRejectsBadDates() {
        assertEquals(2, frontDeskNights(first))
        assertNull(frontDeskNights(second))
        assertNull(frontDeskNights(first.copy(checkOut = "2026-11-19")))
        assertNull(frontDeskNights(first.copy(checkOut = "2026-13-22")))
    }
}
