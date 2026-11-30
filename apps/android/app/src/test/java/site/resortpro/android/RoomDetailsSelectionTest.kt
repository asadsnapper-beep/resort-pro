package site.resortpro.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import site.resortpro.android.core.network.RoomDto
import site.resortpro.android.feature.rooms.RoomsMode
import site.resortpro.android.feature.rooms.RoomsUiState
import site.resortpro.android.feature.rooms.selectRoomDetails

class RoomDetailsSelectionTest {
    private fun room(id: String) = RoomDto(
        id = id, number = "101", name = "Sample", type = "DELUXE",
        maxOccupancy = 2, basePrice = 1000.0, status = "AVAILABLE",
    )

    @Test fun savedRoomKeepsOfflineAndSyncInformationWithoutAvailabilityClaim() {
        val state = RoomsUiState(rooms = listOf(room("r1")), syncedAt = 123L, fromCache = true)
        val selection = requireNotNull(selectRoomDetails(state, "r1"))
        assertTrue(selection.fromCache)
        assertEquals(123L, selection.checkedAt)
        assertNull(selection.availabilityDates)
    }

    @Test fun checkedDatesComeOnlyFromTheMatchingAvailabilityResult() {
        val state = RoomsUiState(
            mode = RoomsMode.AVAILABILITY, rooms = listOf(room("r1")),
            availableRooms = listOf(room("r2")), availabilityCheckedAt = 456L,
            checkIn = "2026-11-22", checkOut = "2026-11-24", fromCache = true,
        )
        val selection = requireNotNull(selectRoomDetails(state, "r2"))
        assertEquals("2026-11-22" to "2026-11-24", selection.availabilityDates)
        assertEquals(456L, selection.checkedAt)
        assertFalse(selection.fromCache)
        assertNull(selectRoomDetails(state, "r1"))
    }

    @Test fun missingCheckTimeOrIdCannotClaimAvailability() {
        val state = RoomsUiState(mode = RoomsMode.AVAILABILITY, availableRooms = listOf(room("r1")))
        assertNull(selectRoomDetails(state, "r1"))
        assertNull(selectRoomDetails(state, ""))
    }
}
