package site.resortpro.android.feature.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import site.resortpro.android.core.network.BookingDetailsDto
import site.resortpro.android.feature.auth.RolePolicy
import site.resortpro.android.feature.guests.BillState

sealed interface CheckoutOutcome {
    data class Success(val summary: CheckoutSummary, val amount: String, val method: CheckoutMethod) : CheckoutOutcome
    data object ConfirmedAfterProblem : CheckoutOutcome
    data object Unknown : CheckoutOutcome
    data object SessionExpired : CheckoutOutcome
    data object SessionRefreshed : CheckoutOutcome
    data object NotAllowed : CheckoutOutcome
}

interface CheckoutActions {
    suspend fun submit(bookingId: String, amount: String, method: String, balance: BigDecimal, currency: String): CheckoutResult
    suspend fun reconcile(bookingId: String): CheckoutReconciliation
}

data class CheckoutReviewState(
    val booking: BookingDetailsDto,
    val role: String,
    val billState: BillState = BillState(loading = true),
    val billIsStale: Boolean = true,
    val amount: String = "",
    val initialAmount: String = "",
    val method: CheckoutMethod = CheckoutMethod.CASH,
    val isSubmitting: Boolean = false,
    val serverError: String? = null,
    val outcome: CheckoutOutcome? = null,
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
    val canConfirm: Boolean get() = !isSubmitting && outcome == null && validation is CheckoutValidation.Valid &&
        RolePolicy.canCheckOut(role, booking.id, booking.status, billState, billIsStale)
}

/** Checkout is submitted at most once per explicit action; ambiguous outcomes are never replayed. */
class CheckoutReviewViewModel(
    booking: BookingDetailsDto,
    role: String,
    billState: BillState = BillState(loading = true),
    billIsStale: Boolean = true,
    private val actions: CheckoutActions? = null,
    private val testScope: CoroutineScope? = null,
) : ViewModel() {
    private val mutableState = MutableStateFlow(CheckoutReviewState(booking, role))
    val state = mutableState.asStateFlow()

    init { updateBill(billState, billIsStale) }

    fun updateBill(billState: BillState, stale: Boolean) = mutableState.update { current ->
        if (current.isSubmitting || current.outcome != null) return@update current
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

    fun setAmount(value: String) = mutableState.update { if (it.isSubmitting || it.outcome != null) it else it.copy(amount = value, serverError = null) }
    fun setMethod(value: CheckoutMethod) = mutableState.update { if (it.isSubmitting || it.outcome != null) it else it.copy(method = value, serverError = null) }

    fun confirm() {
        val action = actions ?: return
        var snapshot: CheckoutReviewState
        while (true) {
            snapshot = mutableState.value
            if (!snapshot.canConfirm) return
            if (mutableState.compareAndSet(snapshot, snapshot.copy(isSubmitting = true, serverError = null))) break
        }
        val bill = snapshot.billState.bill ?: return
        (testScope ?: viewModelScope).launch {
            val result = try {
                action.submit(snapshot.booking.id, snapshot.amount, snapshot.method.name, BigDecimal.valueOf(bill.balanceDue), bill.currency)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                CheckoutResult.Uncertain
            }
            val outcome = when (result) {
                is CheckoutResult.Success -> CheckoutOutcome.Success(result.summary, snapshot.amount, snapshot.method)
                CheckoutResult.Uncertain, is CheckoutResult.AlreadyCheckedOut -> reconcile(action, snapshot.booking.id)
                is CheckoutResult.Failed -> if (result.mayHaveCommitted) reconcile(action, snapshot.booking.id) else null
                CheckoutResult.SessionExpired -> CheckoutOutcome.SessionExpired
                CheckoutResult.SessionRefreshed -> CheckoutOutcome.SessionRefreshed
                CheckoutResult.NotAllowed -> CheckoutOutcome.NotAllowed
                is CheckoutResult.NotCheckedIn -> null
            }
            val error = when (result) {
                is CheckoutResult.NotCheckedIn -> result.message
                is CheckoutResult.Failed -> if (!result.mayHaveCommitted) result.message else null
                else -> null
            }
            mutableState.update { it.copy(isSubmitting = false, outcome = outcome, serverError = error) }
        }
    }

    private suspend fun reconcile(actions: CheckoutActions, id: String): CheckoutOutcome = try {
        when (actions.reconcile(id)) {
            CheckoutReconciliation.ConfirmedCheckedOut -> CheckoutOutcome.ConfirmedAfterProblem
            // A read can race an in-flight transaction; checked-in does not prove failure.
            CheckoutReconciliation.StillCheckedIn, CheckoutReconciliation.Unknown -> CheckoutOutcome.Unknown
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        CheckoutOutcome.Unknown
    }
}
