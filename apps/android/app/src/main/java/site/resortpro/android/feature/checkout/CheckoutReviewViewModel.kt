package site.resortpro.android.feature.checkout

import androidx.lifecycle.ViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import site.resortpro.android.core.network.BookingDetailsDto
import site.resortpro.android.feature.auth.RolePolicy
import site.resortpro.android.feature.guests.BillState

data class CheckoutReviewState(
    val booking: BookingDetailsDto,
    val role: String,
    val billState: BillState = BillState(loading = true),
    val billIsStale: Boolean = true,
    val amount: String = "",
    val initialAmount: String = "",
    val method: CheckoutMethod = CheckoutMethod.CASH,
) {
    private val balance: BigDecimal?
        get() = billState.bill?.balanceDue?.takeIf { it.isFinite() }?.let {
            runCatching { BigDecimal.valueOf(it).setScale(2, RoundingMode.UNNECESSARY) }.getOrNull()
        }
    val validation: CheckoutValidation?
        get() = balance?.let { validateCheckout(amount, it, method.name) }
    val hasAmountError: Boolean get() = validation is CheckoutValidation.Invalid
    val remaining: BigDecimal?
        get() = (validation as? CheckoutValidation.Valid)?.let { balance?.subtract(it.amount) }
    val showMethod: Boolean get() = amount.toBigDecimalOrNull()?.compareTo(BigDecimal.ZERO) != 0
    val isDirty: Boolean get() = amount != initialAmount || method != CheckoutMethod.CASH
    val canConfirm: Boolean get() = validation is CheckoutValidation.Valid &&
        RolePolicy.canCheckOut(role, booking.id, booking.status, billState, billIsStale)
}

/** Review only: no checkout API or repository is reachable from this model. */
class CheckoutReviewViewModel(
    booking: BookingDetailsDto,
    role: String,
    billState: BillState = BillState(loading = true),
    billIsStale: Boolean = true,
) : ViewModel() {
    private val mutableState = MutableStateFlow(CheckoutReviewState(booking, role))
    val state = mutableState.asStateFlow()

    init { updateBill(billState, billIsStale) }

    fun updateBill(billState: BillState, stale: Boolean) = mutableState.update { current ->
        val bill = billState.bill
        val validForBooking = !stale && !billState.loading && billState.error == null &&
            bill != null && bill.bookingId == current.booking.id && bill.isUsable()
        val prefill = if (validForBooking && bill.balanceDue >= 0) runCatching {
            BigDecimal.valueOf(bill.balanceDue).setScale(2, RoundingMode.UNNECESSARY).toPlainString()
        }.getOrNull() else null
        // A refresh updates an untouched prefill but never overwrites an amount being edited.
        if (prefill != null && current.amount == current.initialAmount) {
            current.copy(billState = billState, billIsStale = stale, amount = prefill, initialAmount = prefill)
        } else current.copy(billState = billState, billIsStale = stale)
    }

    fun setAmount(value: String) = mutableState.update { it.copy(amount = value) }
    fun setMethod(value: CheckoutMethod) = mutableState.update { it.copy(method = value) }

    /** Intentionally a stub until a later build step wires the operation. */
    fun confirm() = Unit
}
