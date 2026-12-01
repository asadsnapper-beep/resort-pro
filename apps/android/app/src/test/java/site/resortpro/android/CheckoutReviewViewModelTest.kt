package site.resortpro.android

import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Test
import site.resortpro.android.core.network.BookingBillDto
import site.resortpro.android.core.network.BookingDetailsDto
import site.resortpro.android.core.network.BookingGuestDto
import site.resortpro.android.core.network.GuestBookingRoomDto
import site.resortpro.android.feature.checkout.CheckoutMethod
import site.resortpro.android.feature.checkout.CheckoutReviewViewModel
import site.resortpro.android.feature.guests.BillState
import site.resortpro.android.feature.guests.GuestError

class CheckoutReviewViewModelTest {
    private val booking = BookingDetailsDto("b1", "R1", "CHECKED_IN", "2026-12-01", "2026-12-02", 1, 0, BookingGuestDto("Test", "Guest"), GuestBookingRoomDto("101", "Garden"))
    private val bill = BookingBillDto("b1", "USD", emptyList(), 120.0, 0.0, 0.0, 120.0, 0.0, 120.0, 0.0, "GUEST", emptyList())
    private fun model(role: String = "RECEPTIONIST", stale: Boolean = false, status: String = "CHECKED_IN") =
        CheckoutReviewViewModel(booking.copy(status = status), role, BillState(bill = bill), stale)

    @Test fun prefillsFreshBillAndDefaultsToCash() {
        val m = model()
        assertEquals("120.00", m.state.value.amount)
        assertEquals(CheckoutMethod.CASH, m.state.value.method)
        assertTrue(m.state.value.showMethod)
        assertTrue(m.state.value.canConfirm)
        assertFalse(m.state.value.isDirty)
    }

    @Test fun validatesAmountUsingSharedRules() {
        val m = model()
        for (invalid in listOf("-1", "120.01", "1.001", "", "NaN")) {
            m.setAmount(invalid)
            assertTrue(invalid, m.state.value.hasAmountError)
            assertFalse(m.state.value.canConfirm)
            assertNull(m.state.value.remaining)
        }
        m.setAmount("0.01")
        assertFalse(m.state.value.hasAmountError)
        assertTrue(m.state.value.canConfirm)
    }

    @Test fun calculatesFullPartialAndZeroAndHidesMethodAtZero() {
        val m = model()
        assertEquals(0, m.state.value.remaining!!.compareTo(BigDecimal("0")))
        m.setAmount("50.25")
        assertEquals(0, m.state.value.remaining!!.compareTo(BigDecimal("69.75")))
        assertTrue(m.state.value.showMethod)
        m.setAmount("0.00")
        assertEquals(0, m.state.value.remaining!!.compareTo(BigDecimal("120")))
        assertFalse(m.state.value.showMethod)
        assertTrue(m.state.value.canConfirm)
    }

    @Test fun policyAndBillFreshnessDisableConfirm() {
        assertFalse(model(role = "STAFF").state.value.canConfirm)
        assertFalse(model(role = "SHAREHOLDER").state.value.canConfirm)
        assertFalse(model(status = "CHECKED_OUT").state.value.canConfirm)
        val m = model()
        m.updateBill(BillState(bill = bill), stale = true)
        assertFalse(m.state.value.canConfirm)
        m.updateBill(BillState(loading = true), stale = false)
        assertFalse(m.state.value.canConfirm)
        m.updateBill(BillState(error = GuestError.FromServer("offline")), stale = false)
        assertFalse(m.state.value.canConfirm)
        m.updateBill(BillState(bill = bill.copy(bookingId = "other")), stale = false)
        assertFalse(m.state.value.canConfirm)
    }

    @Test fun prefillWaitsForFreshBillAndRefreshPreservesEdits() {
        val m = model(stale = true)
        assertEquals("", m.state.value.amount)
        m.updateBill(BillState(bill = bill), stale = false)
        assertEquals("120.00", m.state.value.amount)
        m.setAmount("20")
        m.setMethod(CheckoutMethod.CARD)
        assertTrue(m.state.value.isDirty)
        m.updateBill(BillState(bill = bill.copy(balanceDue = 100.0)), stale = false)
        assertEquals("20", m.state.value.amount)
        assertEquals(0, m.state.value.remaining!!.compareTo(BigDecimal("80")))
        assertEquals(CheckoutMethod.CARD, m.state.value.method)
    }

    @Test fun editsMadeWhileBillStaleAreDirtyAndSurviveRefresh() {
        val m = model(stale = true)
        m.setMethod(CheckoutMethod.CARD)
        assertTrue(m.state.value.isDirty)
        m.setAmount("25")
        m.updateBill(BillState(bill = bill), stale = false)
        assertEquals("25", m.state.value.amount)
        assertEquals(CheckoutMethod.CARD, m.state.value.method)
        assertTrue(m.state.value.isDirty)
    }

    @Test fun untamperedAmountTracksRefreshedBillAndStubDoesNothing() {
        val m = model()
        m.updateBill(BillState(bill = bill.copy(balanceDue = 80.0)), stale = false)
        assertEquals("80.00", m.state.value.amount)
        assertFalse(m.state.value.isDirty)
        val before = m.state.value
        m.confirm()
        assertEquals(before, m.state.value)
    }
}
