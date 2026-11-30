package site.resortpro.android.core.network

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

/**
 * A deliberately offline, read-only UI sandbox.
 *
 * Never calls chain.proceed: unknown routes and all mutations are refused.
 * Only installed in the opt-in, separately packaged debug build. No actual
 * resort, account, guest, network connection or booking is involved.
 */
class OfflinePreviewInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        val method = request.method
        val today = previewDate(0)
        val tomorrow = previewDate(1)
        val yesterday = previewDate(-1)
        val room = """{"id":"sample-room-101","number":"101","name":"Garden Suite","type":"DELUXE","floor":1,"maxOccupancy":2,"basePrice":5500,"status":"AVAILABLE","description":"A quiet sample room for preview.","amenities":["Wi-Fi","Air conditioning"]}"""
        val booking = """{"id":"sample-booking-1","confirmationNo":"SAMPLE-001","status":"CONFIRMED","checkIn":"$today","checkOut":"$tomorrow","adults":2,"children":0,"guest":{"firstName":"Nabila","lastName":"Sample"},"room":{"number":"101","name":"Garden Suite"},"totalAmount":5500,"paidAmount":0,"paymentStatus":"PENDING"}"""
        val departureBooking = """{"id":"sample-booking-2","confirmationNo":"SAMPLE-002","status":"CHECKED_IN","checkIn":"$yesterday","checkOut":"$today","adults":1,"children":0,"guest":{"firstName":"Rafi","lastName":"Sample"},"room":{"number":"102","name":"Lake View"},"totalAmount":4300,"paidAmount":4300,"paymentStatus":"PAID"}"""
        val guest = """{"id":"sample-guest-1","firstName":"Nabila","lastName":"Sample","phone":"0000000000"}"""
        val page = """"pagination":{"page":1,"limit":20,"total":1,"totalPages":1}"""
        val body: String? = when {
            method == "GET" && path == "/api/shareholders/me" ->
                """{"success":true,"data":{"ownershipPercent":10.0,"joinedAt":"2026-01-01","netProfitThisMonth":50000.0,"estimatedShareThisMonth":5000.0}}"""
            method == "GET" && path == "/api/dashboard" ->
                """{"success":true,"data":{"stats":{"totalRooms":12,"availableRooms":8,"occupiedRooms":4,"occupancyRate":33.3,"todayCheckIns":1,"todayCheckOuts":0,"monthlyRevenue":185000}}}"""
            method == "GET" && path == "/api/front-desk/today" ->
                """{"success":true,"data":{"date":"$today","arrivals":{"bookings":[$booking]},"departures":{"bookings":[$departureBooking]},"roomStats":{"total":12,"occupied":4},"totalGuests":6}}"""
            method == "GET" && path == "/api/rooms" ->
                """{"success":true,"data":[$room],$page}"""
            method == "GET" && path == "/api/rooms/availability" ->
                """{"success":true,"data":[$room]}"""
            method == "GET" && path == "/api/rate-plans/resolve" ->
                """{"success":true,"data":{"roomId":"sample-room-101","basePrice":5500,"effectivePrice":5500}}"""
            method == "GET" && path == "/api/housekeeping" ->
                """{"success":true,"data":[{"id":"sample-task-1","roomId":"sample-room-101","type":"CHECKOUT","status":"PENDING","scheduledDate":"$today","notes":"Replace towels","room":{"number":"101","name":"Garden Suite"},"assignedTo":{"id":"sample-assignment-1","userId":"offline-user","user":{"firstName":"Amina","lastName":"Sample"}}},{"id":"sample-task-2","roomId":"sample-room-102","type":"DAILY","status":"IN_PROGRESS","scheduledDate":"$today","room":{"number":"102","name":"Lake View"},"assignedTo":{"id":"sample-assignment-2","userId":"offline-user","user":{"firstName":"Amina","lastName":"Sample"}}},{"id":"sample-task-3","roomId":"sample-room-103","type":"DEEP_CLEAN","status":"COMPLETED","scheduledDate":"$today","room":{"number":"103","name":"Palm Room"}}],"pagination":{"page":1,"limit":20,"total":3,"totalPages":1}}"""
            method == "POST" && path == "/api/mobile/guests/search" -> {
                val query = runCatching {
                    val buffer = Buffer()
                    request.body?.writeTo(buffer)
                    Json.parseToJsonElement(buffer.readUtf8()).jsonObject["search"]?.jsonPrimitive?.content.orEmpty()
                }.getOrDefault("").trim()
                val match = query.length >= 2 && ("nabila sample".contains(query, true) || "0000000000".contains(query))
                val list = if (match) guest else ""
                val count = if (match) 1 else 0
                """{"success":true,"data":[$list],"pagination":{"page":1,"limit":20,"total":$count,"totalPages":1}}"""
            }
            method == "GET" && path == "/api/mobile/guests/sample-guest-1" ->
                """{"success":true,"data":{"id":"sample-guest-1","firstName":"Nabila","lastName":"Sample","phone":"0000000000","bookings":[$booking]}}"""
            method == "GET" && path == "/api/mobile/bookings/sample-booking-1" ->
                """{"success":true,"data":$booking}"""
            method == "GET" && path == "/api/bookings/sample-booking-2/bill" ->
                """{"success":true,"data":{"bookingId":"sample-booking-2","currency":"BDT","lines":[{"sourceType":"ROOM","description":"Lake View — 1 night","total":4300},{"sourceType":"FOOD_ORDER","description":"Sample meal","total":900},{"sourceType":"EXTRA","description":"Sample service","total":300}],"subtotal":5500,"discountAmount":0,"taxAmount":550,"grandTotal":6050,"paidAmount":4300,"balanceDue":1750,"deposit":0,"billedTo":"GUEST","warnings":[]}}"""
            method == "GET" && path == "/api/mobile/bookings/sample-booking-2" ->
                """{"success":true,"data":$departureBooking}"""
            else -> null
        }
        val code = if (body == null) 403 else 200
        val response = body ?: """{"success":false,"error":"Offline preview is read-only. Nothing was sent or saved."}"""
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code == 200) "Preview" else "Blocked")
            .body(response.toResponseBody("application/json".toMediaType()))
            .build()
    }
}

internal fun previewDate(offset: Int): String {
    val timezone = TimeZone.getTimeZone("Asia/Dhaka")
    val calendar = Calendar.getInstance(timezone).apply { add(Calendar.DAY_OF_MONTH, offset) }
    return SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = timezone }.format(calendar.time)
}
