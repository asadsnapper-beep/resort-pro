package site.resortpro.android.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import site.resortpro.android.BuildConfig
import site.resortpro.android.core.network.BookingDetailsDto
import site.resortpro.android.R
import site.resortpro.android.feature.auth.RolePolicy
import site.resortpro.android.feature.guests.BillState
import site.resortpro.android.feature.guests.BillViewModel

@Composable
fun BillScreen(viewModel: BillViewModel, role: String, onBack: () -> Unit, booking: BookingDetailsDto? = null, onOpenCheckout: (() -> Unit)? = null) {
    if (!RolePolicy.canViewGuests(role)) return
    val state by viewModel.state.collectAsStateWithLifecycle()
    BillContent(state, onBack, viewModel::retry, role, booking, onOpenCheckout)
}

@Composable
internal fun BillContent(state: BillState, onBack: () -> Unit, onRetry: () -> Unit, role: String = "", booking: BookingDetailsDto? = null, onOpenCheckout: (() -> Unit)? = null) {
    Scaffold(Modifier.statusBarsPadding()) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("billList"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                Text(stringResource(R.string.bill_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.bill_live_note), style = MaterialTheme.typography.bodySmall)
                if (state.bill != null) TextButton(onClick = onRetry) { Text(stringResource(R.string.bill_refresh)) }
            }
            when {
                state.loading -> item { CircularProgressIndicator() }
                state.error != null -> item {
                    Text(state.error.text(), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.action_try_again)) }
                }
                state.bill != null -> {
                    val bill = state.bill
                    fun money(n: Double): String = formatMoney(n, bill.currency)
                    item {
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                            Column(Modifier.padding(20.dp)) {
                                Text(stringResource(R.string.bill_balance), style = MaterialTheme.typography.titleMedium)
                                Text(money(bill.balanceDue), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(stringResource(R.string.bill_lines), style = MaterialTheme.typography.titleMedium)
                                bill.lines.forEach { line -> BillRow(line.description, money(line.total)) }
                                HorizontalDivider()
                                BillRow(stringResource(R.string.bill_subtotal), money(bill.subtotal))
                                BillRow(stringResource(R.string.bill_discount), money(bill.discountAmount))
                                BillRow(stringResource(R.string.bill_tax), money(bill.taxAmount))
                                BillRow(stringResource(R.string.bill_total), money(bill.grandTotal))
                                BillRow(stringResource(R.string.bill_paid), money(bill.paidAmount))
                                BillRow(stringResource(R.string.bill_deposit), money(bill.deposit))
                            }
                        }
                    }
                    if (bill.billedTo == "CORPORATE") item {
                        Text(stringResource(R.string.bill_corporate), color = MaterialTheme.colorScheme.error)
                    }
                    if (bill.warnings.isNotEmpty()) item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.bill_warnings), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            bill.warnings.forEach { warning -> BillRow(warning.description, money(warning.amount)) }
                        }
                    }
                    val checkoutAvailable = !BuildConfig.OFFLINE_UI_PREVIEW && onOpenCheckout != null && booking != null &&
                        RolePolicy.canCheckOut(role, booking.id, booking.status, state, billIsStale = false)
                    if (checkoutAvailable) item {
                        Button(onClick = { onOpenCheckout?.invoke() }, modifier = Modifier.fillMaxWidth().testTag("openCheckout")) {
                            Text(stringResource(R.string.checkout_open))
                        }
                    } else if (onOpenCheckout == null) item { Text(stringResource(R.string.bill_no_checkout), style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

@Composable
private fun BillRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, fontWeight = FontWeight.Medium)
    }
}
