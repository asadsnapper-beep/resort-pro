package site.resortpro.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import site.resortpro.android.core.network.RoomDto
import site.resortpro.android.feature.walkin.WalkInValidator
import site.resortpro.android.feature.walkin.WalkInUiState
import site.resortpro.android.feature.walkin.CapturedDocument

class WalkInValidatorTest {
    @Test
    fun dirtyStateTracksChangesAndReturnsToCleanWhenReverted() {
        val initial = WalkInUiState(checkIn = "2026-11-30", checkOut = "2026-12-01", selectedRoomId = "r1")
        assertFalse(initial.isDirty)
        listOf(
            initial.copy(guestName = "Sample"),
            initial.copy(guestPhone = "123"),
            initial.copy(checkIn = "2026-11-29"),
            initial.copy(checkOut = "2026-12-02"),
            initial.copy(selectedRoomId = "r2"),
            initial.copy(paymentMethod = "CARD"),
            initial.copy(hasPreviewGuestPhoto = true),
            initial.copy(documents = listOf(CapturedDocument("/sample/id", "NATIONAL_ID"))),
            initial.copy(adults = 2), initial.copy(children = 1),
            initial.copy(roomNotes = "note"), initial.copy(advanceAmount = "100"),
            initial.copy(documentType = "PASSPORT"),
        ).forEach { assertTrue(it.isDirty) }
        assertFalse(initial.copy(paymentMethod = "CARD").copy(paymentMethod = "CASH").isDirty)
    }

    @Test
    fun automaticRoomSelectionMatchesInitialBaseline() {
        val state = WalkInUiState().copy(selectedRoomId = "r1", initialSelectedRoomId = "r1", initialRoomCaptured = true)
        assertFalse(state.isDirty)
        assertTrue(state.copy(selectedRoomId = "r2").isDirty)
    }

    @Test
    fun validWalkInPasses() {
        assertTrue(validate().isValid)
    }

    @Test
    fun roomCapacityIsEnforced() {
        assertEquals(
            "This room allows up to 2 guests.",
            validate(adults = 2, children = 1).occupancyError,
        )
    }

    @Test
    fun advanceCannotExceedQuote() {
        assertEquals(
            "Advance cannot exceed the estimated total.",
            validate(advance = "5001", total = 5000.0).advanceError,
        )
    }

    @Test
    fun nonFiniteAdvanceIsRejected() {
        assertEquals("Enter a valid amount.", validate(advance = "NaN").advanceError)
        assertEquals("Enter a valid amount.", validate(advance = "Infinity").advanceError)
    }

    @Test
    fun payLaterRejectsStaleAdvance() {
        assertEquals(
            "Advance is not used for Pay later.",
            validate(payment = "LATER", advance = "100").advanceError,
        )
    }

    private fun validate(
        adults: Int = 1,
        children: Int = 0,
        payment: String = "CASH",
        advance: String = "",
        total: Double = 5000.0,
    ) = WalkInValidator.validate(
        guestName = "Rahman Ahmed",
        checkIn = "2026-09-01",
        checkOut = "2026-09-02",
        room = RoomDto(
            id = "room-1",
            number = "101",
            name = "Sea View",
            type = "STANDARD",
            maxOccupancy = 2,
            basePrice = 5000.0,
            status = "AVAILABLE",
        ),
        adults = adults,
        children = children,
        paymentMethod = payment,
        advanceText = advance,
        estimatedTotal = total,
    )
}
