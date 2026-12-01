package site.resortpro.android

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okio.ByteString.Companion.encodeUtf8
import org.junit.Assert.*
import org.junit.Test
import site.resortpro.android.core.network.BookingBillDto
import site.resortpro.android.core.network.BookingDetailsDto
import site.resortpro.android.core.network.BookingGuestDto
import site.resortpro.android.core.network.GuestBookingRoomDto
import site.resortpro.android.feature.auth.RolePolicy
import site.resortpro.android.feature.checkout.CheckoutReconciler
import site.resortpro.android.feature.checkout.CheckoutReconciliation
import site.resortpro.android.feature.checkout.checkoutReconciliation
import site.resortpro.android.feature.checkout.sameCheckoutIdentity
import site.resortpro.android.feature.guests.BillState
import site.resortpro.android.feature.guests.GuestError

class CheckoutPolicyTest {
    private val bill = BookingBillDto(
        bookingId = "booking-1", currency = "USD", lines = emptyList(),
        subtotal = 120.0, discountAmount = 0.0, taxAmount = 0.0,
        grandTotal = 120.0, paidAmount = 0.0, balanceDue = 120.0,
        deposit = 0.0, billedTo = "GUEST", warnings = emptyList(),
    )
    private fun can(role: String = "OWNER", status: String? = "CHECKED_IN", state: BillState = BillState(bill = bill), stale: Boolean = false, id: String = "booking-1") =
        RolePolicy.canCheckOut(role, id, status, state, stale)

    @Test fun onlyPermittedRolesWithCheckedInBookingAndFreshBillPass() {
        for (role in listOf("OWNER", "MANAGER", "RECEPTIONIST")) assertTrue(role, can(role = role))
        for (role in listOf("STAFF", "SHAREHOLDER", "UNKNOWN", "")) assertFalse(role, can(role = role))
        for (status in listOf(null, "CONFIRMED", "CHECKED_OUT", "CANCELLED")) assertFalse(can(status = status))
        assertFalse(can(stale = true))
        assertFalse(can(state = BillState()))
        assertFalse(can(state = BillState(bill = bill, loading = true)))
        assertFalse(can(state = BillState(bill = bill, error = GuestError.FromServer("failed"))))
        assertFalse(can(state = BillState(bill = bill.copy(currency = ""))))
        assertFalse(can(id = "another-booking"))
        assertFalse(can(id = ""))
    }

    @Test fun refreshIdentityMustMatchUserAndTenant() {
        fun token(payload: String) = "header.${payload.encodeUtf8().base64Url().trimEnd('=')}.signature"
        val original = token("""{"sub":"u1","tenantId":"t1","exp":1}""")
        assertTrue(sameCheckoutIdentity(original, token("""{"sub":"u1","tenantId":"t1","exp":2}""")))
        assertFalse(sameCheckoutIdentity(original, token("""{"sub":"u2","tenantId":"t1"}""")))
        assertFalse(sameCheckoutIdentity(original, token("""{"sub":"u1","tenantId":"t2"}""")))
        assertFalse(sameCheckoutIdentity(original, token("""{"sub":"u1"}""")))
        assertFalse(sameCheckoutIdentity(original, "not-a-jwt"))
    }

    private fun booking(id: String = "booking-1", status: String) = BookingDetailsDto(
        id = id, confirmationNo = "R-1", status = status, checkIn = "2026-12-01", checkOut = "2026-12-02",
        adults = 1, children = 0, guest = BookingGuestDto("Test", "Guest"), room = GuestBookingRoomDto("101", "Room"),
    )

    @Test fun mapsCheckedOutCheckedInAndUnknownStatuses() {
        assertEquals(CheckoutReconciliation.ConfirmedCheckedOut, checkoutReconciliation("CHECKED_OUT"))
        assertEquals(CheckoutReconciliation.StillCheckedIn, checkoutReconciliation("CHECKED_IN"))
        assertEquals(CheckoutReconciliation.Unknown, checkoutReconciliation("CONFIRMED"))
        assertEquals(CheckoutReconciliation.Unknown, checkoutReconciliation(null))
    }

    @Test fun reconciliationRefetchesBookingAndNeverSendsPayment() = runBlocking {
        var calls = 0
        var status = "CHECKED_OUT"
        val reconciler = CheckoutReconciler { id -> calls++; booking(id, status) }
        assertEquals(CheckoutReconciliation.ConfirmedCheckedOut, reconciler.reconcile("booking-1"))
        status = "CHECKED_IN"
        assertEquals(CheckoutReconciliation.StillCheckedIn, reconciler.reconcile("booking-1"))
        status = "CANCELLED"
        assertEquals(CheckoutReconciliation.Unknown, reconciler.reconcile("booking-1"))
        assertEquals(3, calls)
        assertEquals(CheckoutReconciliation.Unknown, reconciler.reconcile(""))
        assertEquals(3, calls)
    }

    @Test fun failedOrMismatchedFetchIsUnknown() = runBlocking {
        assertEquals(CheckoutReconciliation.Unknown, CheckoutReconciler { throw IllegalStateException("offline") }.reconcile("booking-1"))
        assertEquals(CheckoutReconciliation.Unknown, CheckoutReconciler { booking("other", "CHECKED_OUT") }.reconcile("booking-1"))
    }

    @Test fun cancellationIsNotSwallowed() = runBlocking {
        try {
            CheckoutReconciler { throw CancellationException("cancelled") }.reconcile("booking-1")
            fail("Cancellation should propagate")
        } catch (_: CancellationException) { }
    }
}
