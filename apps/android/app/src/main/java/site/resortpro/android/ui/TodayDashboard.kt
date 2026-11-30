package site.resortpro.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale
import site.resortpro.android.R
import site.resortpro.android.BuildConfig
import site.resortpro.android.feature.auth.AuthUiState
import site.resortpro.android.feature.auth.AuthenticatedSession
import site.resortpro.android.feature.auth.HomeContent
import site.resortpro.android.feature.auth.RolePolicy
import site.resortpro.android.feature.frontdesk.FrontDeskError
import site.resortpro.android.feature.frontdesk.FrontDeskState

/** Current occupancy only; unavailable or inconsistent server values are never shown as zero. */
internal fun currentOccupancy(total: Int, occupied: Int): Int? =
    if (total <= 0 || occupied < 0 || occupied > total) null
    else kotlin.math.round(occupied.toDouble() * 100.0 / total).toInt()

@Composable
internal fun TodayDashboard(
    auth: AuthUiState,
    session: AuthenticatedSession,
    desk: FrontDeskState,
    onRefresh: () -> Unit,
    onRetryHome: () -> Unit,
    onArrivals: (() -> Unit)?,
    onDepartures: (() -> Unit)?,
    onRooms: (() -> Unit)?,
    onGuests: (() -> Unit)?,
    onHousekeeping: (() -> Unit)?,
    onWalkIn: (() -> Unit)?,
    onAnalytics: (() -> Unit)?,
    onLogout: () -> Unit,
    onEnableLock: () -> Unit,
    onDeclineLock: () -> Unit,
) {
    var moreOpen by remember { mutableStateOf(false) }
    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = true, onClick = {}, icon = { Text("◉") },
                    label = { Text(stringResource(R.string.today_title)) })
                if (onRooms != null) NavigationBarItem(selected = false, onClick = onRooms,
                    icon = { Text("▦") }, label = { Text(stringResource(R.string.today_rooms)) })
                if (onGuests != null) NavigationBarItem(selected = false, onClick = onGuests,
                    icon = { Text("♙") }, label = { Text(stringResource(R.string.today_guests)) })
                NavigationBarItem(selected = false, onClick = { moreOpen = true }, icon = {
                    Box {
                        Text("•••")
                        DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                            if (onHousekeeping != null) DropdownMenuItem(
                                text = { Text(stringResource(R.string.today_housekeeping)) },
                                onClick = { moreOpen = false; onHousekeeping() })
                            if (onWalkIn != null) DropdownMenuItem(
                                text = { Text(stringResource(R.string.today_walk_in)) },
                                onClick = { moreOpen = false; onWalkIn() })
                            if (BuildConfig.OFFLINE_UI_PREVIEW && onAnalytics != null &&
                                RolePolicy.canViewAnalytics(session.user.role)) DropdownMenuItem(
                                text = { Text(stringResource(R.string.preview_analytics_title)) },
                                onClick = { moreOpen = false; onAnalytics() })
                            if (!BuildConfig.OFFLINE_UI_PREVIEW) DropdownMenuItem(text = { Text(stringResource(R.string.action_sign_out)) },
                                enabled = !auth.isSubmitting,
                                onClick = { moreOpen = false; onLogout() })
                        }
                    }
                }, label = { Text(stringResource(R.string.today_more)) })
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(session.tenant?.name ?: "ResortPro", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.today_title), style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold)
                    desk.data?.date?.let { Text(stringResource(R.string.fd_date, it), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    desk.syncedAt?.let {
                        Text(stringResource(R.string.today_updated, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it))),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (auth.offerAppLock) item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.lock_offer_title), fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.lock_offer_body), style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onEnableLock) { Text(stringResource(R.string.lock_offer_enable)) }
                            TextButton(onClick = onDeclineLock) { Text(stringResource(R.string.lock_offer_decline)) }
                        }
                    }
                }
            }
            if (desk.error != null) item {
                val message = when (desk.error) {
                    FrontDeskError.OFFLINE -> if (desk.data != null && desk.syncedAt != null)
                        stringResource(R.string.fd_offline_since, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(desk.syncedAt)))
                        else stringResource(R.string.fd_offline)
                    FrontDeskError.ACCESS -> stringResource(R.string.fd_access)
                    FrontDeskError.FAILED -> if (desk.data != null) stringResource(R.string.fd_error_stale) else stringResource(R.string.fd_error)
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(message, color = MaterialTheme.colorScheme.onSurface)
                        TextButton(onClick = onRefresh) { Text(stringResource(R.string.action_try_again)) }
                    }
                }
            }
            if (desk.data == null && desk.error == null) item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(Modifier.size(24.dp))
                    Text(stringResource(R.string.today_loading))
                }
            }
            desk.data?.let { data ->
                item {
                    val rooms = data.roomStats
                    val percent = rooms?.let { currentOccupancy(it.total, it.occupied) }
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.today_rooms_occupied), style = MaterialTheme.typography.titleMedium)
                            Text(percent?.let { "$it%" } ?: stringResource(R.string.today_not_available),
                                style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                            if (percent != null && rooms != null) {
                                LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.secondary)
                                Text(stringResource(R.string.today_room_fraction, rooms.occupied, rooms.total),
                                    style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                item { Text(stringResource(R.string.today_the_day), style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant) }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column {
                            DayRow(stringResource(R.string.fd_arrivals), stringResource(R.string.fd_pending_arrivals),
                                data.arrivals.bookings.size.toString(), onArrivals)
                            HorizontalDivider()
                            DayRow(stringResource(R.string.fd_departures), stringResource(R.string.fd_pending_departures),
                                data.departures.bookings.size.toString(), onDepartures)
                            HorizontalDivider()
                            DayRow(stringResource(R.string.today_in_house), stringResource(R.string.today_guests_present),
                                data.totalGuests?.toString() ?: stringResource(R.string.today_not_available), null)
                        }
                    }
                }
                if (onArrivals != null) item {
                    Button(onClick = onArrivals, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.today_view_arrivals))
                    }
                }
            }
            val operations = auth.home as? HomeContent.Operations
            if (operations?.showFinancials == true) item {
                val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-BD")).apply { maximumFractionDigits = 0 }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(20.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.today_revenue))
                            Text("৳${formatter.format(operations.dashboard.stats.monthlyRevenue)}", fontWeight = FontWeight.Bold)
                        }
                        if (auth.homeFromCache) Text(stringResource(R.string.today_cached),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (auth.homeError != null) item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.today_revenue_error), Modifier.weight(1f))
                    TextButton(onClick = onRetryHome) { Text(stringResource(R.string.action_try_again)) }
                }
            }
        }
    }
}

@Composable
private fun DayRow(title: String, subtitle: String, value: String, onClick: (() -> Unit)?) {
    val action = if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)
    Row(Modifier.fillMaxWidth().then(action).padding(18.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        if (onClick != null) Text("  ›", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
