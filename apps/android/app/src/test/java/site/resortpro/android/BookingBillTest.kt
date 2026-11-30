package site.resortpro.android

import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import site.resortpro.android.core.network.*
import site.resortpro.android.feature.guests.GuestsRepository

class BookingBillTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val payload = """{"success":true,"data":{"bookingId":"b1","currency":"BDT","lines":[{"sourceType":"ROOM","description":"Room","total":"4300.00"}],"subtotal":4300,"discountAmount":0,"taxAmount":430,"grandTotal":4730,"paidAmount":3000,"balanceDue":1730,"deposit":100,"billedTo":"CORPORATE","warnings":[{"kind":"UNDELIVERED_FOOD","description":"Order pending","amount":200}]}}"""

    @Test fun decodesAuthoritativeAmountsAndWarningsWithoutRecalculating() {
        val bill = json.decodeFromString<ApiEnvelope<BookingBillDto>>(payload).data!!
        assertEquals("BDT", bill.currency)
        assertEquals(1730.0, bill.balanceDue, 0.001)
        assertEquals(100.0, bill.deposit, 0.001)
        assertEquals("CORPORATE", bill.billedTo)
        assertEquals("UNDELIVERED_FOOD", bill.warnings.single().kind)
        assertTrue(bill.isUsable())
        assertFalse(bill.copy(balanceDue = Double.NaN).isUsable())
    }

    @Test fun missingFinancialFieldFailsInsteadOfInventingZero() {
        val missing = payload.replace("\"balanceDue\":1730,", "")
        assertNotNull(runCatching { json.decodeFromString<ApiEnvelope<BookingBillDto>>(missing) }.exceptionOrNull())
    }

    @Test fun repositoryRejectsBillForAnotherBooking() = runBlocking {
        val bill = json.decodeFromString<ApiEnvelope<BookingBillDto>>(payload)
        val api = Proxy.newProxyInstance(AuthApi::class.java.classLoader, arrayOf(AuthApi::class.java)) { _, method, _ ->
            if (method.name == "bookingBill") Response.success(bill) else error("Unexpected request")
        } as AuthApi
        val error = runCatching { GuestsRepository(api).bill("different-booking") }.exceptionOrNull()
        assertTrue(error is ApiException && error.status == 409)
    }
}
