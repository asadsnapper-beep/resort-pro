package site.resortpro.android.feature.frontdesk

import java.io.IOException
import kotlinx.serialization.Serializable
import site.resortpro.android.core.network.AuthApi

@Serializable
data class FrontDeskGuest(val firstName: String = "", val lastName: String = "")

@Serializable
data class FrontDeskRoom(val number: String = "", val name: String = "")

@Serializable
data class FrontDeskBooking(
    val id: String,
    val status: String,
    val checkIn: String? = null,
    val checkOut: String? = null,
    val guest: FrontDeskGuest? = null,
    val room: FrontDeskRoom? = null,
)

@Serializable
data class FrontDeskList(val bookings: List<FrontDeskBooking> = emptyList())

@Serializable
data class FrontDeskRoomStats(val total: Int = 0, val occupied: Int = 0)

@Serializable
data class FrontDeskToday(
    val date: String,
    val arrivals: FrontDeskList,
    val departures: FrontDeskList,
    val roomStats: FrontDeskRoomStats? = null,
    val totalGuests: Int? = null,
    val inHouse: FrontDeskList? = null,
)

sealed interface FrontDeskLoad {
    data class Success(val data: FrontDeskToday) : FrontDeskLoad
    data object Offline : FrontDeskLoad
    data object Unauthorized : FrontDeskLoad
    data object Failed : FrontDeskLoad
}

class FrontDeskRepository(private val api: AuthApi) {
    suspend fun load(): FrontDeskLoad = try {
        val response = api.frontDeskToday()
        val envelope = response.body()
        when {
            response.code() == 401 || response.code() == 403 -> FrontDeskLoad.Unauthorized
            response.isSuccessful && envelope?.success == true && envelope.data != null ->
                FrontDeskLoad.Success(envelope.data)
            else -> FrontDeskLoad.Failed
        }
    } catch (_: IOException) {
        FrontDeskLoad.Offline
    }
}
