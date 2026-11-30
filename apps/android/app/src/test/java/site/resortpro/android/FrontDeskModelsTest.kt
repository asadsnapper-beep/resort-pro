package site.resortpro.android

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import site.resortpro.android.core.network.ApiEnvelope
import site.resortpro.android.feature.auth.RolePolicy
import site.resortpro.android.feature.frontdesk.FrontDeskToday

class FrontDeskModelsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesServerFrontDeskResponseWithoutTreatingAmountsAsNumbers() {
        val response = json.decodeFromString<ApiEnvelope<FrontDeskToday>>(
            """{"success":true,"data":{"date":"2026-11-20","arrivals":{"count":1,"bookings":[{"id":"b1","status":"CONFIRMED","totalAmount":"9000.00","guest":{"firstName":"A","lastName":"B","phone":"hidden"},"room":{"number":"204","name":"Deluxe","floor":2}}]},"departures":{"count":0,"bookings":[]}}}""",
        )
        val data = requireNotNull(response.data)
        assertEquals("2026-11-20", data.date)
        assertEquals("A", data.arrivals.bookings.single().guest?.firstName)
        assertEquals("204", data.arrivals.bookings.single().room?.number)
        assertTrue(data.departures.bookings.isEmpty())
    }

    @Test
    fun frontDeskRoleGateMatchesServer() {
        listOf("OWNER", "MANAGER", "RECEPTIONIST").forEach { assertTrue(RolePolicy.canViewFrontDesk(it)) }
        listOf("STAFF", "SHAREHOLDER", "UNKNOWN").forEach { assertFalse(RolePolicy.canViewFrontDesk(it)) }
    }
}
