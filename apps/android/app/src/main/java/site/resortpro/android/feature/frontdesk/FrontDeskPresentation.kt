package site.resortpro.android.feature.frontdesk

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/** Searches only the loaded resort list; names and room numbers are never sent elsewhere. */
fun filterFrontDeskBookings(bookings: List<FrontDeskBooking>, query: String): List<FrontDeskBooking> {
    val search = query.trim()
    if (search.isEmpty()) return bookings
    return bookings.filter { booking ->
        val name = listOfNotNull(booking.guest?.firstName, booking.guest?.lastName).joinToString(" ")
        name.contains(search, ignoreCase = true) ||
            booking.room?.number?.contains(search, ignoreCase = true) == true ||
            booking.room?.name?.contains(search, ignoreCase = true) == true
    }
}

/** Dates are server-resolved calendar days; never infer check-in times or prices. */
fun frontDeskNights(booking: FrontDeskBooking): Int? {
    val start = booking.checkIn?.take(10) ?: return null
    val end = booking.checkOut?.take(10) ?: return null
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
        isLenient = false
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return try {
        val from = format.parse(start) ?: return null
        val to = format.parse(end) ?: return null
        val nights = TimeUnit.MILLISECONDS.toDays(to.time - from.time)
        nights.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt()
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: java.text.ParseException) {
        null
    }
}
