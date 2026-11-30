package site.resortpro.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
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
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import site.resortpro.android.R
import site.resortpro.android.feature.auth.RolePolicy
import site.resortpro.android.feature.rooms.RoomDetailsSelection
import site.resortpro.android.feature.rooms.RoomsUiState
import site.resortpro.android.feature.rooms.selectRoomDetails
import site.resortpro.android.ui.theme.ResortSpacing

@Composable
fun RoomDetailsScreen(state: RoomsUiState, roomId: String, role: String, onBack: () -> Unit) {
    if (!RolePolicy.canViewRooms(role)) return
    RoomDetailsContent(selectRoomDetails(state, roomId), onBack)
}

@Composable
internal fun RoomDetailsContent(selection: RoomDetailsSelection?, onBack: () -> Unit) {
    Scaffold(modifier = Modifier.statusBarsPadding()) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).testTag("roomDetailsList"),
            contentPadding = PaddingValues(ResortSpacing.Space20),
            verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space16),
        ) {
            item {
                TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                Text(stringResource(R.string.room_details_title), style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold)
            }
            if (selection == null) {
                item { Text(stringResource(R.string.room_details_missing)) }
            } else {
                val room = selection.room
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Column(Modifier.padding(ResortSpacing.Space20),
                            verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space8)) {
                            Text(stringResource(R.string.rooms_room_number, room.number),
                                style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                            Text(room.name, style = MaterialTheme.typography.titleLarge)
                            Text(stringResource(R.string.room_details_current_status),
                                style = MaterialTheme.typography.labelLarge)
                            Text(roomStatus(room.status), style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                item {
                    val timestamp = selection.checkedAt?.let {
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
                    }
                    if (selection.availabilityDates != null) {
                        val (checkIn, checkOut) = selection.availabilityDates
                        DetailNote(
                            stringResource(R.string.room_details_selected_dates, checkIn, checkOut),
                            timestamp?.let { stringResource(R.string.room_details_dates_checked, it) },
                        )
                    } else if (selection.fromCache) {
                        DetailNote(
                            if (timestamp == null) stringResource(R.string.room_details_cached_unknown)
                            else stringResource(R.string.room_details_cached, timestamp),
                            null,
                        )
                    } else if (timestamp != null) {
                        Text(stringResource(R.string.room_details_updated, timestamp),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(ResortSpacing.Space20),
                            verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space12)) {
                            RoomDetailLine(stringResource(R.string.room_details_type), roomType(room.type))
                            RoomDetailLine(stringResource(R.string.room_details_capacity),
                                if (room.maxOccupancy >= 0) room.maxOccupancy.toString()
                                else stringResource(R.string.room_details_value_unavailable))
                            room.floor?.let { RoomDetailLine(stringResource(R.string.room_details_floor), it.toString()) }
                            val rate = if (room.basePrice.isFinite() && room.basePrice >= 0.0)
                                NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }.format(room.basePrice)
                            else stringResource(R.string.room_details_value_unavailable)
                            RoomDetailLine(stringResource(R.string.room_details_base_rate), rate)
                            Text(stringResource(R.string.room_details_currency_note), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                room.description?.takeIf { it.isNotBlank() }?.let { description ->
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(ResortSpacing.Space20), verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space8)) {
                                Text(stringResource(R.string.room_details_description), style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold)
                                Text(description)
                            }
                        }
                    }
                }
                item {
                    val amenities = room.amenities.filter { it.isNotBlank() }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(ResortSpacing.Space20), verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space8)) {
                            Text(stringResource(R.string.room_details_amenities), style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold)
                            if (amenities.isEmpty()) Text(stringResource(R.string.room_details_no_amenities),
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            else amenities.forEach { Text("• $it") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailNote(title: String, detail: String?) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(ResortSpacing.Space16), verticalArrangement = Arrangement.spacedBy(ResortSpacing.Space4)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun RoomDetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun roomStatus(status: String): String = stringResource(
    when (status) {
        "AVAILABLE" -> R.string.room_details_status_available
        "OCCUPIED" -> R.string.room_details_status_occupied
        "CLEANING" -> R.string.room_details_status_cleaning
        "MAINTENANCE" -> R.string.room_details_status_maintenance
        "RESERVED" -> R.string.room_details_status_reserved
        else -> R.string.room_details_status_unknown
    },
)

@Composable
private fun roomType(type: String): String = when (type) {
    "STANDARD" -> stringResource(R.string.room_type_standard)
    "DELUXE" -> stringResource(R.string.room_type_deluxe)
    "SUITE" -> stringResource(R.string.room_type_suite)
    "VILLA" -> stringResource(R.string.room_type_villa)
    "COTTAGE" -> stringResource(R.string.room_type_cottage)
    "BUNGALOW" -> stringResource(R.string.room_type_bungalow)
    else -> type.takeIf { it.isNotBlank() } ?: stringResource(R.string.room_details_value_unavailable)
}
