package site.resortpro.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import site.resortpro.android.R
import site.resortpro.android.feature.checkout.CheckoutMethod
import site.resortpro.android.feature.checkout.CheckoutReviewState
import site.resortpro.android.feature.checkout.CheckoutReviewViewModel
import site.resortpro.android.ui.theme.WarningDark
import site.resortpro.android.ui.theme.WarningLight
import site.resortpro.android.ui.theme.WarningSoftDark
import site.resortpro.android.ui.theme.WarningSoftLight

/** Standalone review only: no navigation or real checkout is wired in this step. */
@Composable
fun CheckoutReviewScreen(viewModel: CheckoutReviewViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CheckoutReviewContent(state, onBack, viewModel::setAmount, viewModel::setMethod, viewModel::confirm)
}

@Composable
internal fun CheckoutReviewContent(
    state: CheckoutReviewState,
    onBack: () -> Unit,
    onAmount: (String) -> Unit,
    onMethod: (CheckoutMethod) -> Unit,
    onConfirm: () -> Unit,
) {
    var showDiscard by rememberSaveable { mutableStateOf(false) }
    val requestBack: () -> Unit = { if (state.isDirty) showDiscard = true else onBack() }
    BackHandler { requestBack() }
    if (showDiscard) {
        AlertDialog(
            onDismissRequest = { showDiscard = false },
            title = { Text(stringResource(R.string.checkout_review_discard_title)) },
            text = { Text(stringResource(R.string.checkout_review_discard_body)) },
            confirmButton = { TextButton(onClick = { showDiscard = false; onBack() }) { Text(stringResource(R.string.walk_discard_confirm)) } },
            dismissButton = { TextButton(onClick = { showDiscard = false }) { Text(stringResource(R.string.walk_discard_keep)) } },
        )
    }
    Scaffold(Modifier.statusBarsPadding()) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).testTag("checkoutReviewList"),
            contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                TextButton(onClick = requestBack) { Text(stringResource(R.string.action_back)) }
                Text(stringResource(R.string.checkout_review_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("${state.booking.guest.firstName} ${state.booking.guest.lastName}", style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.checkout_review_room, state.booking.room.number, state.booking.room.name))
                Text(stringResource(R.string.checkout_review_dates, state.booking.checkIn.take(10), state.booking.checkOut.take(10)))
            }
            if (state.billState.loading) item { CircularProgressIndicator() }
            if (state.billIsStale || state.billState.error != null || state.billState.bill == null) item {
                Text(stringResource(R.string.checkout_review_unavailable), color = MaterialTheme.colorScheme.error)
            }
            val bill = state.billState.bill
            if (bill != null) {
                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReviewLine(stringResource(R.string.bill_total), formatMoney(bill.grandTotal, bill.currency))
                            ReviewLine(stringResource(R.string.bill_paid), formatMoney(bill.paidAmount, bill.currency))
                            ReviewLine(stringResource(R.string.bill_balance), formatMoney(bill.balanceDue, bill.currency))
                        }
                    }
                }
                if (bill.warnings.isNotEmpty()) item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.bill_warnings), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        bill.warnings.forEach { ReviewLine(it.description, formatMoney(it.amount, bill.currency)) }
                    }
                }
                item {
                    OutlinedTextField(
                        value = state.amount, onValueChange = onAmount,
                        modifier = Modifier.fillMaxWidth().testTag("checkoutAmount"),
                        label = { Text(stringResource(R.string.checkout_review_collected)) },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = state.hasAmountError,
                        supportingText = { if (state.hasAmountError) Text(stringResource(R.string.checkout_review_amount_error)) },
                    )
                }
                if (state.showMethod) item {
                    Column {
                        Text(stringResource(R.string.checkout_review_method), style = MaterialTheme.typography.titleSmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(CheckoutMethod.CASH to R.string.checkout_review_cash, CheckoutMethod.CARD to R.string.checkout_review_card,
                                CheckoutMethod.BANK_TRANSFER to R.string.checkout_review_bank).forEach { (method, label) ->
                                FilterChip(selected = state.method == method, onClick = { onMethod(method) }, label = { Text(stringResource(label)) })
                            }
                        }
                    }
                }
                state.remaining?.let { remaining ->
                    val formatted = formatMoney(remaining.toDouble(), bill.currency)
                    item { Text(stringResource(R.string.checkout_review_remaining, formatted), fontWeight = FontWeight.SemiBold) }
                    if (remaining.signum() > 0) item {
                        val dark = isSystemInDarkTheme()
                        Card(colors = CardDefaults.cardColors(containerColor = if (dark) WarningSoftDark else WarningSoftLight)) {
                            Text(stringResource(R.string.checkout_review_unpaid, formatted), Modifier.padding(16.dp), color = if (dark) WarningDark else WarningLight)
                        }
                    }
                }
                item { Text(stringResource(R.string.checkout_review_note), style = MaterialTheme.typography.bodySmall) }
            }
            item {
                Button(onClick = onConfirm, enabled = state.canConfirm, modifier = Modifier.fillMaxWidth().testTag("checkoutConfirm")) {
                    Text(stringResource(R.string.checkout_review_confirm))
                }
                Text(stringResource(R.string.checkout_review_stub), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ReviewLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, fontWeight = FontWeight.Medium)
    }
}
