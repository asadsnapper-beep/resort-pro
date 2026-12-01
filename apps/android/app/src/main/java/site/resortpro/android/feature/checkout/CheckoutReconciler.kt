package site.resortpro.android.feature.checkout

import kotlinx.coroutines.CancellationException
import site.resortpro.android.core.network.BookingDetailsDto

enum class CheckoutReconciliation { ConfirmedCheckedOut, StillCheckedIn, Unknown }

/** Status alone cannot say whether the payment was collected; this never resends it. */
fun checkoutReconciliation(status: String?): CheckoutReconciliation = when (status) {
    "CHECKED_OUT" -> CheckoutReconciliation.ConfirmedCheckedOut
    "CHECKED_IN" -> CheckoutReconciliation.StillCheckedIn
    else -> CheckoutReconciliation.Unknown
}

class CheckoutReconciler(private val fetchBooking: suspend (String) -> BookingDetailsDto) {
    suspend fun reconcile(bookingId: String): CheckoutReconciliation {
        if (bookingId.isBlank()) return CheckoutReconciliation.Unknown
        return try {
            val booking = fetchBooking(bookingId)
            if (booking.id != bookingId) CheckoutReconciliation.Unknown else checkoutReconciliation(booking.status)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            CheckoutReconciliation.Unknown
        }
    }
}
