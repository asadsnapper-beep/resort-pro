package site.resortpro.android.feature.checkout

import java.io.IOException
import java.math.BigDecimal
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import site.resortpro.android.core.network.ApiEnvelope
import site.resortpro.android.core.network.CheckoutApi
import site.resortpro.android.core.network.CheckoutAttempt
import site.resortpro.android.core.network.CheckoutRequest

enum class CheckoutMethod { CASH, CARD, BANK_TRANSFER }

sealed interface CheckoutValidation {
    data class Valid(val amount: BigDecimal, val method: CheckoutMethod) : CheckoutValidation
    data class Invalid(val reason: String) : CheckoutValidation
}

/** Decimal input is kept exact until it is converted for the server's JSON number. */
fun validateCheckout(amount: String, balanceDue: BigDecimal, method: String): CheckoutValidation {
    if (!amount.matches(Regex("[0-9]+(\\.[0-9]{1,2})?"))) return CheckoutValidation.Invalid("Enter a non-negative amount with at most two decimal places")
    val value = amount.toBigDecimalOrNull() ?: return CheckoutValidation.Invalid("Invalid amount")
    if (balanceDue.signum() < 0 || value > balanceDue || !value.toDouble().isFinite()) return CheckoutValidation.Invalid("Amount exceeds the current balance due")
    val selected = CheckoutMethod.entries.firstOrNull { it.name == method }
        ?: return CheckoutValidation.Invalid("Unsupported payment method")
    return CheckoutValidation.Valid(value, selected)
}

data class CheckoutSummary(val bookingId: String, val currency: String, val grandTotal: Double, val paidAmount: Double, val balanceDue: Double)

sealed interface CheckoutResult {
    data class Success(val summary: CheckoutSummary) : CheckoutResult
    /** A server 409, not proof of the booking status: reconcile before showing a final result. */
    data class AlreadyCheckedOut(val message: String?) : CheckoutResult
    data object SessionExpired : CheckoutResult
    data object NotAllowed : CheckoutResult
    data class NotCheckedIn(val message: String) : CheckoutResult
    data object Uncertain : CheckoutResult
    // Even an HTTP 5xx can occur after commit. A caller must reconcile first.
    data class Failed(val message: String, val mayHaveCommitted: Boolean = false) : CheckoutResult
}

interface CheckoutCredentials {
    fun accessToken(): String?
    suspend fun refresh(failedToken: String): String?
}

class CheckoutRepository(private val api: CheckoutApi, private val json: Json, private val credentials: CheckoutCredentials) {
    suspend fun checkOut(bookingId: String, amount: String, method: String, balanceDue: BigDecimal, currency: String): CheckoutResult {
        val validation = validateCheckout(amount, balanceDue, method)
        if (validation is CheckoutValidation.Invalid) return CheckoutResult.NotCheckedIn(validation.reason)
        if (bookingId.isBlank() || currency.isBlank()) return CheckoutResult.NotCheckedIn("Booking and bill currency are required")
        validation as CheckoutValidation.Valid
        val token = credentials.accessToken()?.takeIf { it.isNotBlank() } ?: return CheckoutResult.SessionExpired
        var attempt = CheckoutAttempt()
        return try {
            val request = CheckoutRequest(validation.amount.toDouble(), validation.method.name)
            var response = api.checkOut(bookingId, request, "Bearer $token", attempt)
            if (response.code() == 401) {
                // This route's 401 is produced by its pre-handler, before any checkout work.
                response.errorBody()?.close()
                val refreshed = try {
                    credentials.refresh(token)?.takeIf { it.isNotBlank() }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                } ?: return CheckoutResult.SessionExpired
                // Only retry the pre-handler 401, once, with the same authenticated principal.
                if (!sameCheckoutIdentity(token, refreshed) || credentials.accessToken() != refreshed) return CheckoutResult.SessionExpired
                attempt = CheckoutAttempt()
                response = api.checkOut(bookingId, request, "Bearer $refreshed", attempt)
            }
            if (response.isSuccessful) {
                val data = response.body()?.takeIf { it.success }?.data
                val summary = data?.checkoutSummary
                if (data?.id != bookingId || data.status != "CHECKED_OUT" || summary == null ||
                    listOf(summary.grandTotal, summary.paidAmount, summary.balanceDue).any { !it.isFinite() || it < 0 }) {
                    CheckoutResult.Uncertain
                } else {
                    CheckoutResult.Success(CheckoutSummary(bookingId, currency, summary.grandTotal, summary.paidAmount, summary.balanceDue))
                }
            } else {
                val message = response.errorBody()?.string()?.let { raw ->
                    runCatching { json.decodeFromString<ApiEnvelope<Unit>>(raw).error }.getOrNull()
                }
                when (response.code()) {
                    401 -> CheckoutResult.SessionExpired
                    403 -> CheckoutResult.NotAllowed
                    408 -> CheckoutResult.Uncertain
                    409 -> CheckoutResult.AlreadyCheckedOut(message)
                    in 400..499 -> CheckoutResult.NotCheckedIn(message ?: "Checkout was rejected")
                    else -> CheckoutResult.Failed(message ?: "Checkout failed; verify booking status before retrying", mayHaveCommitted = true)
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: IOException) {
            if (attempt.mayHaveBeenSent.get()) CheckoutResult.Uncertain else CheckoutResult.Failed("Unable to connect")
        } catch (error: Exception) {
            // A malformed response can arrive after the transaction committed.
            if (attempt.mayHaveBeenSent.get()) CheckoutResult.Uncertain else CheckoutResult.Failed("Unable to prepare checkout")
        }
    }
}
