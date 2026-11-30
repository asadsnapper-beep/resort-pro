package site.resortpro.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import site.resortpro.android.ui.sampleCheckoutBill
import site.resortpro.android.ui.sampleCheckoutFor

class PreviewCheckoutSampleTest {
    @Test fun sampleAmountsAreInternallyConsistent() {
        val bill = sampleCheckoutBill
        assertEquals(bill.totalCents, bill.roomCents + bill.foodCents + bill.extrasCents + bill.taxCents)
        assertEquals(bill.dueCents, bill.totalCents - bill.paidCents)
    }

    @Test fun sampleBillNeverAppearsForAnotherBooking() {
        assertSame(sampleCheckoutBill, sampleCheckoutFor("sample-booking-2"))
        assertNull(sampleCheckoutFor("sample-booking-1"))
        assertNull(sampleCheckoutFor("real-booking-id"))
    }
}
