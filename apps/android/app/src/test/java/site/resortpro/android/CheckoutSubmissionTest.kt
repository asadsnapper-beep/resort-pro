package site.resortpro.android

import java.math.BigDecimal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test
import site.resortpro.android.core.network.BookingBillDto
import site.resortpro.android.core.network.BookingDetailsDto
import site.resortpro.android.core.network.BookingGuestDto
import site.resortpro.android.core.network.GuestBookingRoomDto
import site.resortpro.android.feature.checkout.*
import site.resortpro.android.feature.guests.BillState

class CheckoutSubmissionTest {
    private val booking = BookingDetailsDto("b1", "R1", "CHECKED_IN", "2026-12-01", "2026-12-02", 1, 0, BookingGuestDto("Test", "Guest"), GuestBookingRoomDto("101", "Garden"))
    private val bill = BookingBillDto("b1", "USD", emptyList(), 120.0, 0.0, 0.0, 120.0, 0.0, 120.0, 0.0, "GUEST", emptyList())
    private inner class Fake : CheckoutActions {
        var submits = 0
        var reconciles = 0
        var outcome: CheckoutResult = CheckoutResult.Success(CheckoutSummary("b1", "USD", 120.0, 50.0, 70.0))
        var reconciliation = CheckoutReconciliation.Unknown
        var wait: CompletableDeferred<Unit>? = null
        override suspend fun submit(bookingId: String, amount: String, method: String, balance: BigDecimal, currency: String): CheckoutResult {
            submits++
            assertEquals("b1", bookingId)
            assertEquals("USD", currency)
            wait?.await()
            return outcome
        }
        override suspend fun reconcile(bookingId: String): CheckoutReconciliation { reconciles++; return reconciliation }
    }
    private fun model(fake: Fake, scope: CoroutineScope, role: String = "OWNER", status: String = "CHECKED_IN") =
        CheckoutReviewViewModel(booking.copy(status = status), role, BillState(bill = bill), false, fake, scope)

    @Test fun successUsesServerBalanceAndRecordsSelectedAmountMethod() = runBlocking {
        val f = Fake(); val m = model(f, this)
        m.setAmount("50"); m.setMethod(CheckoutMethod.CARD); m.confirm(); yield()
        val result = m.state.value.outcome as CheckoutOutcome.Success
        assertEquals(70.0, result.summary.balanceDue, 0.0)
        assertEquals("50", result.amount); assertEquals(CheckoutMethod.CARD, result.method)
        assertEquals(1, f.submits); assertEquals(0, f.reconciles)
    }

    @Test fun doubleTapSubmitsOnceAndLocksEditsUntilResponse() = runBlocking {
        val f = Fake(); f.wait = CompletableDeferred(); val m = model(f, this)
        m.confirm(); m.confirm(); yield()
        assertTrue(m.state.value.isSubmitting); assertFalse(m.state.value.canConfirm); assertEquals(1, f.submits)
        m.setAmount("10"); assertEquals("120.00", m.state.value.amount)
        f.wait!!.complete(Unit); yield()
        assertFalse(m.state.value.isSubmitting); assertTrue(m.state.value.outcome is CheckoutOutcome.Success)
        m.confirm(); yield(); assertEquals(1, f.submits)
    }

    @Test fun ambiguousResultsReconcileWithoutRetryOrPaymentClaims() = runBlocking {
        val ambiguous = listOf(CheckoutResult.Uncertain, CheckoutResult.AlreadyCheckedOut("conflict"), CheckoutResult.Failed("server", true))
        for (result in ambiguous) for (status in CheckoutReconciliation.entries) {
            val f = Fake(); f.outcome = result; f.reconciliation = status
            val m = model(f, this); m.confirm(); yield()
            val expected = if (status == CheckoutReconciliation.ConfirmedCheckedOut) CheckoutOutcome.ConfirmedAfterProblem else CheckoutOutcome.Unknown
            assertEquals(expected, m.state.value.outcome)
            assertEquals(1, f.submits); assertEquals(1, f.reconciles)
            m.confirm(); yield(); assertEquals(1, f.submits)
        }
    }

    @Test fun sessionAndRoleFailuresAreDistinctAndNeverReconcile() = runBlocking {
        for ((result, expected) in listOf(CheckoutResult.SessionExpired to CheckoutOutcome.SessionExpired, CheckoutResult.SessionRefreshed to CheckoutOutcome.SessionRefreshed, CheckoutResult.NotAllowed to CheckoutOutcome.NotAllowed)) {
            val f = Fake(); f.outcome = result; val m = model(f, this)
            m.confirm(); yield(); assertEquals(expected, m.state.value.outcome); assertEquals(0, f.reconciles); assertEquals(1, f.submits)
        }
    }

    @Test fun validationErrorStaysOnReviewAndDisplaysServerMessage() = runBlocking {
        val f = Fake(); f.outcome = CheckoutResult.NotCheckedIn("Invalid payment")
        val m = model(f, this); m.confirm(); yield()
        assertNull(m.state.value.outcome); assertEquals("Invalid payment", m.state.value.serverError); assertEquals(0, f.reconciles)
    }

    @Test fun failedBeforeSendStaysOnReview() = runBlocking {
        val f = Fake(); f.outcome = CheckoutResult.Failed("Unable to connect")
        val m = model(f, this); m.confirm(); yield()
        assertNull(m.state.value.outcome); assertEquals("Unable to connect", m.state.value.serverError); assertEquals(0, f.reconciles)
    }

    @Test fun disallowedRolesStatusesOrInvalidAmountsNeverSubmit() = runBlocking {
        for ((role, status) in listOf("STAFF" to "CHECKED_IN", "SHAREHOLDER" to "CHECKED_IN", "OWNER" to "CHECKED_OUT")) {
            val f = Fake(); val m = model(f, this, role, status); m.confirm(); yield(); assertEquals(0, f.submits)
        }
        val f = Fake(); val m = model(f, this); m.setAmount("121"); m.confirm(); yield(); assertEquals(0, f.submits)
    }
}
