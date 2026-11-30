package site.resortpro.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import site.resortpro.android.BuildConfig
import site.resortpro.android.R
import site.resortpro.android.core.network.previewDate
import site.resortpro.android.feature.auth.RolePolicy
import site.resortpro.android.ui.theme.ResortSpacing

/** A synthetic fixture only. Amounts are integer minor units and are not calculated from a booking. */
internal data class SampleCheckoutBill(
    val bookingId: String,
    val roomCents: Long,
    val foodCents: Long,
    val extrasCents: Long,
    val taxCents: Long,
    val totalCents: Long,
    val paidCents: Long,
    val dueCents: Long,
)

internal val sampleCheckoutBill = SampleCheckoutBill(
    bookingId = "sample-booking-2",
    roomCents = 430000,
    foodCents = 90000,
    extrasCents = 30000,
    taxCents = 55000,
    totalCents = 605000,
    paidCents = 430000,
    dueCents = 175000,
)

internal fun sampleCheckoutFor(bookingId: String): SampleCheckoutBill? =
    sampleCheckoutBill.takeIf { bookingId == it.bookingId }

@Composable
internal fun PreviewCheckoutScreen(bookingId: String, role: String, onBack: () -> Unit) {
    if (!BuildConfig.OFFLINE_UI_PREVIEW || !RolePolicy.canViewGuests(role)) return
    PreviewCheckoutContent(
        bill = sampleCheckoutFor(bookingId),
        onBack = onBack,
    )
}

@Composable
internal fun PreviewCheckoutContent(bill: SampleCheckoutBill?, onBack: () -> Unit) {
    Scaffold(modifier = Modifier.statusBarsPadding()) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).testTag("previewCheckoutList"),
            contentPadding = PaddingValues(ResortSpacing.Space20),
            verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space16),
        ) {
            item {
                TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                Text(stringResource(R.string.preview_checkout_title), style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.preview_checkout_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (bill == null) {
                item { Text(stringResource(R.string.preview_checkout_unavailable)) }
            } else {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Column(Modifier.padding(ResortSpacing.Space20), verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space8)) {
                            Text(stringResource(R.string.preview_checkout_due), style = MaterialTheme.typography.titleMedium)
                            Text(sampleMoney(bill.dueCents), modifier = Modifier.testTag("previewCheckoutDue"),
                                style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.preview_checkout_sample), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    CheckoutSampleCard(stringResource(R.string.preview_checkout_stay)) {
                        Text("Rafi Sample", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.guest_confirmation, "SAMPLE-002"))
                        Text(stringResource(R.string.guest_room, "102", "Lake View"))
                        Text(stringResource(R.string.guest_dates, previewDate(-1), previewDate(0)))
                        Text(stringResource(R.string.guest_status_checked_in), color = MaterialTheme.colorScheme.primary)
                    }
                }
                item {
                    CheckoutSampleCard(stringResource(R.string.preview_checkout_lines)) {
                        CheckoutSampleLine(stringResource(R.string.preview_checkout_room), bill.roomCents)
                        CheckoutSampleLine(stringResource(R.string.preview_checkout_food), bill.foodCents)
                        CheckoutSampleLine(stringResource(R.string.preview_checkout_extras), bill.extrasCents)
                        CheckoutSampleLine(stringResource(R.string.preview_checkout_tax), bill.taxCents)
                        CheckoutSampleLine(stringResource(R.string.preview_checkout_grand_total), bill.totalCents, strong = true)
                        CheckoutSampleLine(stringResource(R.string.preview_checkout_paid), bill.paidCents)
                        CheckoutSampleLine(stringResource(R.string.preview_checkout_due), bill.dueCents, strong = true)
                    }
                }
                item {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("previewCheckoutComplete"),
                    ) { Text(stringResource(R.string.preview_checkout_complete)) }
                    Text(stringResource(R.string.preview_checkout_disabled),
                        modifier = Modifier.padding(top = ResortSpacing.Space8),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CheckoutSampleCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(ResortSpacing.Space20), verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space8)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun CheckoutSampleLine(label: String, cents: Long, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f))
        Text(sampleMoney(cents), fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal)
    }
}

private fun sampleMoney(cents: Long): String {
    val amount = BigDecimal.valueOf(cents, 2)
    val formatted = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-BD")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }.format(amount)
    return "BDT $formatted"
}
