package site.resortpro.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import site.resortpro.android.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.NumberFormat
import java.text.DateFormat
import java.util.Date
import site.resortpro.android.core.network.RoomDto
import site.resortpro.android.feature.auth.AuthenticatedSession
import site.resortpro.android.feature.rooms.RoomsMode
import site.resortpro.android.feature.rooms.RoomsViewModel

@Composable
fun RoomsScreen(
    viewModel: RoomsViewModel,
    session: AuthenticatedSession,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onOpenRoom: ((String) -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val roomError = state.errorMessage
    val availabilityError = state.availabilityError
    val availableRooms = state.availableRooms
    var query by rememberSaveable { mutableStateOf("") }
    val visibleRooms = state.rooms.filter { it.number.contains(query.trim(), ignoreCase = true) || it.name.contains(query.trim(), ignoreCase = true) || it.type.contains(query.trim(), ignoreCase = true) }
    val tenantId = session.user.tenantId ?: session.tenant?.id ?: return
    LaunchedEffect(tenantId) { viewModel.loadRooms(tenantId) }

    Scaffold(modifier = Modifier.statusBarsPadding()) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onBack) { Text(stringResource(R.string.rooms_back)) }
                    TextButton(onClick = onLogout) { Text(stringResource(R.string.action_sign_out)) }
                }
                Text(
                    text = stringResource(R.string.rooms_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = session.tenant?.name ?: "ResortPro",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.syncedAt?.let { syncedAt ->
                    Text(
                        text = if (state.fromCache) {
                            "Offline · Last synced ${formatSyncTime(syncedAt)}"
                        } else {
                            "Updated ${formatSyncTime(syncedAt)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = state.mode == RoomsMode.ALL,
                        onClick = { viewModel.selectMode(RoomsMode.ALL) },
                        label = { Text(stringResource(R.string.rooms_all)) },
                    )
                    FilterChip(
                        selected = state.mode == RoomsMode.AVAILABILITY,
                        onClick = { viewModel.selectMode(RoomsMode.AVAILABILITY) },
                        label = { Text(stringResource(R.string.rooms_availability)) },
                    )
                }
            }

            if (state.mode == RoomsMode.ALL) {
                item {
                    OutlinedTextField(value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text(stringResource(R.string.rooms_search)) })
                }
                when {
                    state.isLoading -> item { RoomsLoadingCard(stringResource(R.string.rooms_loading)) }
                    roomError != null -> item {
                        RoomsErrorCard(roomError)
                        TextButton(onClick = { viewModel.loadRooms(tenantId, force = true) }) { Text(stringResource(R.string.action_try_again)) }
                    }
                    state.rooms.isEmpty() -> item {
                        RoomsMessageCard(stringResource(R.string.rooms_empty_title), stringResource(R.string.rooms_empty_body))
                    }
                    else -> {
                        item {
                            Text(
                                pluralStringResource(R.plurals.rooms_shown_count, visibleRooms.size, visibleRooms.size),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (state.truncated) {
                            item {
                                RoomsMessageCard(
                                    "Showing the first ${state.rooms.size}",
                                    "Use availability search to query the complete live inventory.",
                                )
                            }
                        }
                        if (visibleRooms.isEmpty()) item { RoomsMessageCard(stringResource(R.string.rooms_no_matches), stringResource(R.string.rooms_no_matches_help)) }
                        items(visibleRooms, key = RoomDto::id) { room -> RoomCard(room, availabilityResult = false, onOpenRoom = onOpenRoom) }
                    }
                }
            } else {
                item {
                    AvailabilityForm(
                        checkIn = state.checkIn,
                        checkOut = state.checkOut,
                        checkInError = state.validation.checkInError,
                        checkOutError = state.validation.checkOutError,
                        isLoading = state.isAvailabilityLoading,
                        onCheckInChange = viewModel::updateCheckIn,
                        onCheckOutChange = viewModel::updateCheckOut,
                        onSubmit = viewModel::checkAvailability,
                    )
                }
                when {
                    availabilityError != null -> item { RoomsErrorCard(availabilityError) }
                    availableRooms != null -> {
                        item {
                            Text(
                                pluralStringResource(R.plurals.rooms_available_count, availableRooms.size, availableRooms.size),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (availableRooms.isEmpty()) {
                            item {
                                RoomsMessageCard(
                                    "No availability",
                                    "Try another date range. Availability is confirmed by the server.",
                                )
                            }
                        } else {
                            items(availableRooms, key = RoomDto::id) { room -> RoomCard(room, availabilityResult = true, onOpenRoom = onOpenRoom) }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

private fun formatSyncTime(timestamp: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(timestamp))

@Composable
internal fun AvailabilityForm(
    checkIn: String,
    checkOut: String,
    checkInError: String?,
    checkOutError: String?,
    isLoading: Boolean,
    onCheckInChange: (String) -> Unit,
    onCheckOutChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.rooms_check_stay), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(R.string.rooms_date_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = checkIn,
                onValueChange = onCheckInChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.rooms_check_in)) },
                supportingText = checkInError?.let { { Text(it) } },
                isError = checkInError != null,
                enabled = !isLoading,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            )
            OutlinedTextField(
                value = checkOut,
                onValueChange = onCheckOutChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.rooms_check_out)) },
                supportingText = checkOutError?.let { { Text(it) } },
                isError = checkOutError != null,
                enabled = !isLoading,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            )
            Button(
                onClick = onSubmit,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = !isLoading,
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.height(22.dp), strokeWidth = 2.dp)
                else Text(stringResource(R.string.rooms_check_action))
            }
        }
    }
}

@Composable
private fun RoomCard(room: RoomDto, availabilityResult: Boolean, onOpenRoom: ((String) -> Unit)?) {
    Card(onClick = { onOpenRoom?.invoke(room.id) }, enabled = onOpenRoom != null && room.id.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.rooms_room_number, room.number), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(room.name, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(if (availabilityResult) stringResource(R.string.rooms_dates_available) else room.status.toDisplayLabel(), color = if (availabilityResult) MaterialTheme.colorScheme.primary else statusColor(room.status), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
            }
            Text("${room.type.toDisplayLabel()} · Up to ${room.maxOccupancy} guests${room.floor?.let { " · Floor $it" } ?: ""}")
            Text(stringResource(R.string.rooms_base_price, formatRoomPrice(room.basePrice)), style = MaterialTheme.typography.titleMedium)
            if (onOpenRoom != null && room.id.isNotBlank()) Text(stringResource(R.string.room_details_open),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun RoomsLoadingCard(message: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.height(24.dp))
            Text(message)
        }
    }
}

@Composable
private fun RoomsErrorCard(message: String) {
    RoomsMessageCard(stringResource(R.string.rooms_error), message, isError = true)
}

@Composable
private fun RoomsMessageCard(title: String, message: String, isError: Boolean = false) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                fontWeight = FontWeight.SemiBold,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun statusColor(status: String) = when (status) {
    "AVAILABLE" -> MaterialTheme.colorScheme.primary
    "MAINTENANCE" -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun String.toDisplayLabel(): String = lowercase()
    .replace('_', ' ')
    .replaceFirstChar { it.titlecase() }

private fun formatRoomPrice(value: Double): String {
    val formatter = NumberFormat.getNumberInstance()
    formatter.maximumFractionDigits = 2
    return formatter.format(value)
}
