package site.resortpro.android

import org.junit.Assert.*
import org.junit.Test
import site.resortpro.android.core.network.WalkInBookingDto
import site.resortpro.android.feature.walkin.CapturedDocument
import site.resortpro.android.feature.walkin.WalkInUiState
import site.resortpro.android.feature.walkin.withConfirmedBooking

class WalkInConfirmationTest {
    private val booking = WalkInBookingDto("booking-1", "guest-1", "SAMPLE-1", "CHECKED_IN", 5000.0)

    @Test fun confirmationIsVisibleBeforeDocumentUploadFinishes() {
        val state = WalkInUiState(
            isSubmitting = true,
            documents = listOf(CapturedDocument("/sample/private-id.jpg", "NATIONAL_ID")),
        ).withConfirmedBooking(booking)

        assertEquals(booking, state.createdBooking)
        assertFalse(state.isSubmitting)
        assertTrue(state.isUploadingDocuments)
        assertEquals(1, state.documents.size)
    }

    @Test fun confirmationWithoutDocumentsNeedsNoUpload() {
        val state = WalkInUiState(isSubmitting = true).withConfirmedBooking(booking)
        assertEquals(booking, state.createdBooking)
        assertFalse(state.isSubmitting)
        assertFalse(state.isUploadingDocuments)
    }
}
