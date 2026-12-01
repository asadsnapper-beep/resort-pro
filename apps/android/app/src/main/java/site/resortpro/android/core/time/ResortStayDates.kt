package site.resortpro.android.core.time

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Derive both stay dates from one instant in the resort zone, or the device zone if unavailable. */
internal fun resortStayDates(
    resortTimezone: String?,
    checkInOffset: Int,
    clock: () -> Long = System::currentTimeMillis,
    deviceZone: TimeZone = TimeZone.getDefault(),
): Pair<String, String> {
    val id = resortTimezone?.trim()
    val zone = if (!id.isNullOrEmpty() && id in TimeZone.getAvailableIDs()) TimeZone.getTimeZone(id) else deviceZone
    val calendar = Calendar.getInstance(zone).apply {
        timeInMillis = clock()
        add(Calendar.DAY_OF_YEAR, checkInOffset)
    }
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = zone }
    val checkIn = format.format(calendar.time)
    calendar.add(Calendar.DAY_OF_YEAR, 1)
    return checkIn to format.format(calendar.time)
}
