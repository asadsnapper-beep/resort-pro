package site.resortpro.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import site.resortpro.android.BuildConfig
import site.resortpro.android.R
import site.resortpro.android.feature.auth.RolePolicy
import site.resortpro.android.ui.theme.ResortSpacing

/** Fictional data for visual review only; no analytics endpoint is called. */
internal data class SampleAnalytics(
    val monthlyRevenue: Long,
    val occupiedRooms: Int,
    val totalRooms: Int,
    val bookingsLast30Days: Int,
    val revenueByMonth: List<Long>,
)

internal val sampleAnalytics = SampleAnalytics(
    monthlyRevenue = 185000,
    occupiedRooms = 4,
    totalRooms = 12,
    bookingsLast30Days = 18,
    revenueByMonth = listOf(120000, 145000, 132000, 160000, 170000, 185000),
)

@Composable
internal fun PreviewAnalyticsScreen(role: String, onBack: () -> Unit) {
    if (!BuildConfig.OFFLINE_UI_PREVIEW || !RolePolicy.canViewAnalytics(role)) return
    PreviewAnalyticsContent(sampleAnalytics, onBack)
}

@Composable
internal fun PreviewAnalyticsContent(sample: SampleAnalytics, onBack: () -> Unit) {
    Scaffold(modifier = Modifier.statusBarsPadding()) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).testTag("previewAnalyticsList"),
            contentPadding = PaddingValues(ResortSpacing.Space20),
            verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space16),
        ) {
            item {
                TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                Text(stringResource(R.string.preview_analytics_title), style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.preview_analytics_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(ResortSpacing.Space20), verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space8)) {
                        Text(stringResource(R.string.preview_analytics_revenue), style = MaterialTheme.typography.titleMedium)
                        Text("BDT ${sampleNumber(sample.monthlyRevenue)}", style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold, modifier = Modifier.testTag("sampleMonthlyRevenue"))
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ResortSpacing.Space8)) {
                    Card(Modifier.weight(1f)) {
                        Column(Modifier.padding(ResortSpacing.Space16), verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space8)) {
                            Text(stringResource(R.string.preview_analytics_current_occupancy), style = MaterialTheme.typography.labelLarge)
                            Text(currentOccupancy(sample.totalRooms, sample.occupiedRooms)?.let { "$it%" } ?: "—",
                                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.preview_analytics_occupied_rooms, sample.occupiedRooms, sample.totalRooms),
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Card(Modifier.weight(1f)) {
                        Column(Modifier.padding(ResortSpacing.Space16), verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space8)) {
                            Text(stringResource(R.string.preview_analytics_bookings), style = MaterialTheme.typography.labelLarge)
                            Text(sample.bookingsLast30Days.toString(), style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(ResortSpacing.Space20), verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space12)) {
                        Text(stringResource(R.string.preview_analytics_chart), style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold)
                        SampleRevenueChart(sample.revenueByMonth)
                    }
                }
            }
            item {
                Text(stringResource(R.string.preview_analytics_notice), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SampleRevenueChart(values: List<Long>) {
    val maxValue = values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val color = MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ResortSpacing.Space4)) {
        values.forEachIndexed { index, value ->
            val month = sampleMonth(index - (values.size - 1))
            val description = stringResource(R.string.preview_analytics_chart_description, month, sampleNumber(value))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space4)) {
                Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth(0.65f).height((96f * (value.toFloat() / maxValue)).coerceAtLeast(4f).dp)
                        .background(color, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .semantics { contentDescription = description })
                }
                Text(month, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun sampleMonth(offset: Int): String {
    val zone = TimeZone.getTimeZone("Asia/Dhaka")
    val date = Calendar.getInstance(zone).apply {
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, offset)
    }.time
    return SimpleDateFormat("MMM", Locale.getDefault()).apply { timeZone = zone }.format(date)
}

private fun sampleNumber(value: Long): String = NumberFormat.getIntegerInstance().format(value)
