package site.resortpro.android

import java.lang.reflect.Proxy
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.resortpro.android.core.network.OfflinePreviewInterceptor

class OfflinePreviewInterceptorTest {
    private fun execute(request: Request): okhttp3.Response {
        val chain = Proxy.newProxyInstance(
            Interceptor.Chain::class.java.classLoader, arrayOf(Interceptor.Chain::class.java),
        ) { _, method, _ ->
            when (method.name) {
                "request" -> request
                "proceed" -> error("Offline preview must never open a network connection")
                else -> error("Unexpected call: ${method.name}")
            }
        } as Interceptor.Chain
        return OfflinePreviewInterceptor().intercept(chain)
    }

    @Test fun searchReturnsOnlySyntheticResultsWithoutNetwork() {
        val request = Request.Builder().url("https://offline-preview.invalid/api/mobile/guests/search")
            .post("""{"search":"Nabila"}""".toRequestBody("application/json".toMediaType())).build()
        execute(request).use {
            assertEquals(200, it.code)
            assertTrue(it.body.string().contains("sample-guest-1"))
        }
    }

    @Test fun sampleHousekeepingIncludesMultipleStatuses() {
        val request = Request.Builder().url("https://offline-preview.invalid/api/housekeeping").build()
        execute(request).use {
            assertEquals(200, it.code)
            val body = it.body.string()
            assertTrue(body.contains("sample-task-1"))
            assertTrue(body.contains("IN_PROGRESS"))
            assertTrue(body.contains("COMPLETED"))
        }
    }

    @Test fun housekeepingUpdatesAreBlockedWithoutNetwork() {
        val request = Request.Builder().url("https://offline-preview.invalid/api/housekeeping/sample-task-1/status")
            .patch("{}".toRequestBody("application/json".toMediaType())).build()
        execute(request).use { assertEquals(403, it.code) }
    }

    @Test fun arrivalAndDepartureHaveMatchingReadOnlyBookingDetails() {
        val list = Request.Builder().url("https://offline-preview.invalid/api/front-desk/today").build()
        execute(list).use {
            val body = it.body.string()
            assertEquals(200, it.code)
            assertTrue(body.contains("sample-booking-1"))
            assertTrue(body.contains("sample-booking-2"))
        }
        listOf("sample-booking-1", "sample-booking-2").forEach { id ->
            val details = Request.Builder().url("https://offline-preview.invalid/api/mobile/bookings/$id").build()
            execute(details).use {
                assertEquals(200, it.code)
                assertTrue(it.body.string().contains(id))
            }
        }
    }

    @Test fun bookingWritesAreBlockedWithoutNetwork() {
        val request = Request.Builder().url("https://offline-preview.invalid/api/bookings/walk-in")
            .post("{}".toRequestBody("application/json".toMediaType())).build()
        execute(request).use {
            assertEquals(403, it.code)
            assertTrue(it.body.string().contains("Nothing was sent or saved"))
        }
    }

    @Test fun sampleBillIsReadOnlyAndContainsOnlyFixtureData() {
        val request = Request.Builder().url("https://offline-preview.invalid/api/bookings/sample-booking-2/bill").build()
        execute(request).use {
            assertEquals(200, it.code)
            val body = it.body.string()
            assertTrue(body.contains("sample-booking-2"))
            assertTrue(body.contains("\"balanceDue\":1750"))
        }
    }

    @Test fun liveAnalyticsIsNotQueriedFromOfflinePreview() {
        val request = Request.Builder().url("https://offline-preview.invalid/api/dashboard/analytics").build()
        execute(request).use { assertEquals(403, it.code) }
    }

    @Test fun unknownHostsAndRoutesCannotReachNetwork() {
        val request = Request.Builder().url("https://example.com/private").build()
        execute(request).use { assertEquals(403, it.code) }
    }
}
