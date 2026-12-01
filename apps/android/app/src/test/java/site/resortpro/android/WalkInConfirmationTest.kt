package site.resortpro.android

import org.junit.Assert.*
import org.junit.Test
import site.resortpro.android.core.network.WalkInBookingDto
import site.resortpro.android.feature.walkin.CapturedDocument
import site.resortpro.android.feature.walkin.DocumentUploadOutcome
import site.resortpro.android.feature.walkin.withDocumentOutcome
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

    @Test fun successfulUploadHasAnOutcomeButNoDocumentDoesNot() {
        val initial = WalkInUiState(documents = listOf(CapturedDocument("/id", "NATIONAL_ID"))).withConfirmedBooking(booking)
        val sent = initial.withDocumentOutcome(DocumentUploadOutcome(total = 1))
        assertEquals(0, sent.documentOutcome?.failed)
        assertEquals(1, sent.documentOutcome?.total)
        assertNull(WalkInUiState().withConfirmedBooking(booking).documentOutcome)
    }

    @Test fun retrySuccessDoesNotHideAnEarlierUnreadableImage() {
        val pending = CapturedDocument("/network", "NATIONAL_ID")
        val first = WalkInUiState(createdBooking = booking).withDocumentOutcome(
            DocumentUploadOutcome(pending = listOf(pending), failed = 2, total = 2),
        )
        val retried = first.withDocumentOutcome(DocumentUploadOutcome(total = 1))
        assertEquals(1, retried.documentOutcome?.failed)
        assertTrue(retried.documents.isEmpty())
    }
}
