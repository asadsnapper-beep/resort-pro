package site.resortpro.android.feature.rooms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.util.TimeZone
import site.resortpro.android.core.time.resortStayDates
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import site.resortpro.android.core.network.RoomDto

enum class RoomsMode { ALL, AVAILABILITY }

data class RoomsUiState(
    val mode: RoomsMode = RoomsMode.ALL,
    val rooms: List<RoomDto> = emptyList(),
    val availableRooms: List<RoomDto>? = null,
    val availabilityCheckedAt: Long? = null,
    val checkIn: String = resortStayDates(null, 1).first,
    val checkOut: String = resortStayDates(null, 1).second,
    val validation: AvailabilityValidation = AvailabilityValidation(),
    val isLoading: Boolean = false,
    val isAvailabilityLoading: Boolean = false,
    val errorMessage: String? = null,
    val availabilityError: String? = null,
    val syncedAt: Long? = null,
    val fromCache: Boolean = false,
    val truncated: Boolean = false,
)

/** Invalidates responses when dates change or a newer search starts. */
internal class AvailabilityRequestVersion {
    private var version = 0
    fun next(): Int = ++version
    fun isCurrent(request: Int): Boolean = request == version
}

class RoomsViewModel(
    private val repository: RoomsRepository,
    resortTimezone: String? = null,
    clock: () -> Long = System::currentTimeMillis,
    deviceZone: TimeZone = TimeZone.getDefault(),
) : ViewModel() {
    private val mutableState = MutableStateFlow(initialRoomsState(resortTimezone, clock, deviceZone))
    val state: StateFlow<RoomsUiState> = mutableState.asStateFlow()
    private val availabilityVersion = AvailabilityRequestVersion()

    fun loadRooms(tenantId: String, force: Boolean = false) {
        if (mutableState.value.isLoading || (!force && mutableState.value.rooms.isNotEmpty())) return
        viewModelScope.launch {
            mutableState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { repository.loadRooms(tenantId) }
                .onSuccess { result ->
                    mutableState.update {
                        it.copy(
                            isLoading = false,
                            rooms = result.rooms,
                            syncedAt = result.syncedAt,
                            fromCache = result.fromCache,
                            truncated = result.truncated,
                        )
                    }
                }
                .onFailure { error ->
                    mutableState.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Could not load rooms.")
                    }
                }
        }
    }

    fun selectMode(mode: RoomsMode) {
        mutableState.update { it.copy(mode = mode) }
    }

    fun updateCheckIn(value: String) {
        availabilityVersion.next()
        mutableState.update {
            it.copy(
                checkIn = value.take(10),
                availableRooms = null,
                availabilityCheckedAt = null,
                isAvailabilityLoading = false,
                validation = it.validation.copy(checkInError = null),
                availabilityError = null,
            )
        }
    }

    fun updateCheckOut(value: String) {
        availabilityVersion.next()
        mutableState.update {
            it.copy(
                checkOut = value.take(10),
                availableRooms = null,
                availabilityCheckedAt = null,
                isAvailabilityLoading = false,
                validation = it.validation.copy(checkOutError = null),
                availabilityError = null,
            )
        }
    }

    fun checkAvailability() {
        val current = mutableState.value
        if (current.isAvailabilityLoading) return
        val validation = AvailabilityValidator.validate(current.checkIn, current.checkOut)
        if (!validation.isValid) {
            mutableState.update { it.copy(validation = validation) }
            return
        }

        val version = availabilityVersion.next()
        viewModelScope.launch {
            mutableState.update {
                it.copy(
                    availableRooms = null,
                    availabilityCheckedAt = null,
                    isAvailabilityLoading = true,
                    availabilityError = null,
                    validation = validation,
                )
            }
            runCatching { repository.checkAvailability(current.checkIn, current.checkOut) }
                .onSuccess { rooms ->
                    if (!availabilityVersion.isCurrent(version)) return@onSuccess
                    mutableState.update {
                        it.copy(isAvailabilityLoading = false, availableRooms = rooms, availabilityCheckedAt = System.currentTimeMillis())
                    }
                }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    if (!availabilityVersion.isCurrent(version)) return@onFailure
                    mutableState.update {
                        it.copy(
                            isAvailabilityLoading = false,
                            availabilityError = error.message ?: "Could not check availability.",
                        )
                    }
                }
        }
    }

    class Factory(
        private val repository: RoomsRepository,
        private val resortTimezone: String? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(RoomsViewModel::class.java))
            return RoomsViewModel(repository, resortTimezone) as T
        }
    }
}

internal fun initialRoomsState(
    resortTimezone: String?,
    clock: () -> Long,
    deviceZone: TimeZone,
): RoomsUiState {
    val (checkIn, checkOut) = resortStayDates(resortTimezone, 1, clock, deviceZone)
    return RoomsUiState(checkIn = checkIn, checkOut = checkOut)
}
