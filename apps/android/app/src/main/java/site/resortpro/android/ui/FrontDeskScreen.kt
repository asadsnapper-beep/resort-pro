package site.resortpro.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.DateFormat
import java.util.Date
import site.resortpro.android.R
import site.resortpro.android.feature.auth.RolePolicy
import site.resortpro.android.feature.frontdesk.FrontDeskBooking
import site.resortpro.android.feature.frontdesk.FrontDeskError
import site.resortpro.android.feature.frontdesk.FrontDeskState
import site.resortpro.android.feature.frontdesk.FrontDeskTab
import site.resortpro.android.feature.frontdesk.FrontDeskViewModel
import site.resortpro.android.feature.frontdesk.filterFrontDeskBookings
import site.resortpro.android.feature.frontdesk.frontDeskNights
import site.resortpro.android.ui.theme.ResortSpacing

/** Screen-only measurements; spacing and theme colors remain shared tokens. */
private object FrontDeskDimensions {
    val tabHeight = 48.dp
    val rowHeight = 56.dp
    val roomBadge = 44.dp
    val listCorner = 16.dp
    val zero = 0.dp
}

@Composable
fun FrontDeskScreen(
    viewModel: FrontDeskViewModel,
    role: String,
    onBack: () -> Unit,
    onOpenBooking: ((String) -> Unit)? = null,
    onTabSelected: (FrontDeskTab) -> Unit = {},
) {
    if (!RolePolicy.canViewFrontDesk(role)) return
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.load() }
    FrontDeskContent(state, role, onBack, onOpenBooking, onRetry = viewModel::load,
        onSelectTab = { tab -> viewModel.select(tab); onTabSelected(tab) })
}

@Composable
internal fun FrontDeskContent(
    state: FrontDeskState,
    role: String,
    onBack: () -> Unit,
    onOpenBooking: ((String) -> Unit)?,
    onRetry: () -> Unit,
    onSelectTab: (FrontDeskTab) -> Unit,
) {
    if (!RolePolicy.canViewFrontDesk(role)) return
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val current = state.data
    val bookings = when (state.tab) {
        FrontDeskTab.ARRIVALS -> current?.arrivals?.bookings
        FrontDeskTab.IN_HOUSE -> current?.inHouse?.bookings
        FrontDeskTab.DEPARTURES -> current?.departures?.bookings
    }
    val shown = bookings?.let { filterFrontDeskBookings(it, query) }

    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ResortSpacing.Space4),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_frontdesk_back), contentDescription = stringResource(R.string.action_back))
                    }
                    Text(
                        stringResource(R.string.fd_title), modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = {
                        searching = !searching
                        if (!searching) query = ""
                    }) {
                        Icon(
                            painterResource(R.drawable.ic_frontdesk_search),
                            contentDescription = stringResource(if (searching) R.string.fd_close_search else R.string.fd_search),
                        )
                    }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = ResortSpacing.Space16),
        ) {
            item {
                if (searching) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().padding(top = ResortSpacing.Space12),
                        label = { Text(stringResource(R.string.fd_search)) },
                        singleLine = true,
                    )
                }
                FrontDeskTabs(
                    selected = state.tab,
                    arrivals = current?.arrivals?.bookings?.size,
                    inHouse = current?.inHouse?.bookings?.size,
                    departures = current?.departures?.bookings?.size,
                    onSelect = onSelectTab,
                )
                if (current != null) {
                    Text(
                        stringResource(R.string.fd_date, current.date),
                        modifier = Modifier.padding(top = ResortSpacing.Space8),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (state.loading && current == null) {
                item {
                    Text(
                        stringResource(R.string.fd_loading),
                        modifier = Modifier.padding(top = ResortSpacing.Space16),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    repeat(3) {
                        Spacer(
                            Modifier.fillMaxWidth().padding(top = ResortSpacing.Space12)
                                .height(FrontDeskDimensions.rowHeight)
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                    }
                }
            }
            if (state.error != null) item {
                val text = when (state.error) {
                    FrontDeskError.OFFLINE -> if (current != null && state.syncedAt != null)
                        stringResource(R.string.fd_offline_since, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(state.syncedAt!!)))
                    else stringResource(R.string.fd_offline)
                    FrontDeskError.ACCESS -> stringResource(R.string.fd_access)
                    else -> stringResource(if (current != null) R.string.fd_error_stale else R.string.fd_error)
                }
                Card(Modifier.fillMaxWidth().padding(top = ResortSpacing.Space16)) {
                    Column(Modifier.padding(ResortSpacing.Space16)) {
                        Text(text)
                        TextButton(onClick = onRetry, enabled = !state.loading) {
                            Text(stringResource(R.string.action_try_again))
                        }
                    }
                }
            }
            if (current != null && state.tab == FrontDeskTab.IN_HOUSE && current.inHouse == null) item {
                Text(stringResource(R.string.fd_inhouse_unavailable), modifier = Modifier.padding(top = ResortSpacing.Space20))
                TextButton(onClick = onRetry, enabled = !state.loading) { Text(stringResource(R.string.action_try_again)) }
            }
            if (shown != null) {
                item {
                    val heading = stringResource(
                        when (state.tab) {
                            FrontDeskTab.ARRIVALS -> R.string.fd_pending_arrivals
                            FrontDeskTab.IN_HOUSE -> R.string.fd_in_house
                            FrontDeskTab.DEPARTURES -> R.string.fd_pending_departures
                        },
                    )
                    Text(
                        stringResource(R.string.fd_section_count, heading, shown.size),
                        modifier = Modifier.padding(top = ResortSpacing.Space20, bottom = ResortSpacing.Space8),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (shown.isEmpty()) item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
                        Text(
                            stringResource(
                                if (query.isNotBlank()) R.string.fd_empty_search
                                else when (state.tab) {
                                    FrontDeskTab.ARRIVALS -> R.string.fd_empty_arrivals
                                    FrontDeskTab.IN_HOUSE -> R.string.fd_empty_in_house
                                    FrontDeskTab.DEPARTURES -> R.string.fd_empty_departures
                                },
                            ),
                            modifier = Modifier.fillMaxWidth().padding(ResortSpacing.Space16),
                        )
                    }
                }
                itemsIndexed(shown, key = { _, booking -> booking.id }) { index, booking ->
                    FrontDeskRow(
                        booking, first = index == 0, last = index == shown.lastIndex,
                        onOpenBooking = onOpenBooking.takeIf { RolePolicy.canViewGuests(role) },
                        showCheckOut = state.tab == FrontDeskTab.IN_HOUSE,
                    )
                }
            }
            item { Spacer(Modifier.height(ResortSpacing.Space24)) }
        }
    }
}

@Composable
private fun FrontDeskTabs(selected: FrontDeskTab, arrivals: Int?, inHouse: Int?, departures: Int?, onSelect: (FrontDeskTab) -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = ResortSpacing.Space12)
            .clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)
            .selectableGroup().padding(ResortSpacing.Space4),
    ) {
        listOf(FrontDeskTab.ARRIVALS to arrivals, FrontDeskTab.IN_HOUSE to inHouse, FrontDeskTab.DEPARTURES to departures).forEach { (tab, count) ->
            val isSelected = tab == selected
            val title = stringResource(when (tab) {
                FrontDeskTab.ARRIVALS -> R.string.fd_arrivals
                FrontDeskTab.IN_HOUSE -> R.string.fd_in_house
                FrontDeskTab.DEPARTURES -> R.string.fd_departures
            })
            Box(
                modifier = Modifier.weight(1f).heightIn(min = FrontDeskDimensions.tabHeight)
                    .clip(shape)
                    .background(if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (count == null) title else stringResource(R.string.fd_tab_count, title, count),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun FrontDeskRow(
    booking: FrontDeskBooking,
    first: Boolean,
    last: Boolean,
    showCheckOut: Boolean = false,
    onOpenBooking: ((String) -> Unit)?,
) {
    val canOpen = onOpenBooking != null && booking.id.isNotBlank()
    val actionLabel = stringResource(R.string.fd_open_booking)
    val radius = FrontDeskDimensions.listCorner
    val zero = FrontDeskDimensions.zero
    val shape = RoundedCornerShape(
        topStart = if (first) radius else zero, topEnd = if (first) radius else zero,
        bottomStart = if (last) radius else zero, bottomEnd = if (last) radius else zero,
    )
    Surface(modifier = Modifier.fillMaxWidth(), shape = shape, color = MaterialTheme.colorScheme.surface) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = FrontDeskDimensions.rowHeight)
                    .then(if (canOpen) Modifier.clickable(role = Role.Button, onClickLabel = actionLabel) { onOpenBooking?.invoke(booking.id) } else Modifier)
                    .padding(ResortSpacing.Space12),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ResortSpacing.Space12),
            ) {
                Box(
                    modifier = Modifier.size(FrontDeskDimensions.roomBadge)
                        .clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(booking.room?.number?.takeIf { it.isNotBlank() } ?: "—", fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    val guest = listOfNotNull(booking.guest?.firstName, booking.guest?.lastName)
                        .filter { it.isNotBlank() }.joinToString(" ")
                    Text(guest.ifBlank { stringResource(R.string.fd_guest_unavailable) }, fontWeight = FontWeight.SemiBold)
                    val nights = frontDeskNights(booking)?.let {
                        stringResource(if (it == 1) R.string.fd_one_night else R.string.fd_nights, it)
                    }
                    val detail = listOfNotNull(booking.room?.name?.takeIf { it.isNotBlank() }, nights).joinToString(" · ")
                    if (detail.isNotBlank()) {
                        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (showCheckOut) booking.checkOut?.take(10)?.takeIf { it.isNotBlank() }?.let {
                        Text(stringResource(R.string.fd_checkout_date, it), style = MaterialTheme.typography.bodySmall)
                    }
                    if (canOpen) Text(actionLabel, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary)
                }
                val status = when (booking.status) {
                    "PENDING" -> R.string.fd_status_pending
                    "CONFIRMED" -> R.string.fd_status_confirmed
                    "CHECKED_IN" -> R.string.fd_status_checked_in
                    else -> R.string.fd_status_unknown
                }
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        stringResource(status),
                        modifier = Modifier.padding(horizontal = ResortSpacing.Space8, vertical = ResortSpacing.Space4),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            if (!last) HorizontalDivider()
        }
    }
}
