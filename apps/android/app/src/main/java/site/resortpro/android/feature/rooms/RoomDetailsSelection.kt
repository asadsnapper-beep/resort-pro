package site.resortpro.android.feature.rooms

import site.resortpro.android.core.network.RoomDto

data class RoomDetailsSelection(
    val room: RoomDto,
    val availabilityDates: Pair<String, String>?,
    val checkedAt: Long?,
    val fromCache: Boolean,
)

/** Select only from the source the user opened; never invent an availability result. */
fun selectRoomDetails(state: RoomsUiState, roomId: String): RoomDetailsSelection? {
    if (roomId.isBlank()) return null
    return when (state.mode) {
        RoomsMode.ALL -> state.rooms.firstOrNull { it.id == roomId }?.let {
            RoomDetailsSelection(it, null, state.syncedAt, state.fromCache)
        }
        RoomsMode.AVAILABILITY -> {
            val checkedAt = state.availabilityCheckedAt ?: return null
            state.availableRooms?.firstOrNull { it.id == roomId }?.let {
                RoomDetailsSelection(it, state.checkIn to state.checkOut, checkedAt, false)
            }
        }
    }
}
