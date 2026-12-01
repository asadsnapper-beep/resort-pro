package site.resortpro.android.feature.frontdesk

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FrontDeskTab { ARRIVALS, IN_HOUSE, DEPARTURES }
enum class FrontDeskError { OFFLINE, ACCESS, FAILED }

data class FrontDeskState(
    val tab: FrontDeskTab = FrontDeskTab.ARRIVALS,
    val loading: Boolean = false,
    val data: FrontDeskToday? = null,
    val syncedAt: Long? = null,
    val error: FrontDeskError? = null,
)

class FrontDeskViewModel(private val repository: FrontDeskRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(FrontDeskState())
    val state: StateFlow<FrontDeskState> = mutableState.asStateFlow()

    fun select(tab: FrontDeskTab) { mutableState.update { it.copy(tab = tab) } }

    fun load() {
        if (mutableState.value.loading) return
        mutableState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val result = try {
                repository.load()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                FrontDeskLoad.Failed
            }
            mutableState.update { current ->
                when (result) {
                    is FrontDeskLoad.Success -> current.copy(
                        loading = false, data = result.data, syncedAt = System.currentTimeMillis(), error = null,
                    )
                    FrontDeskLoad.Offline -> current.copy(loading = false, error = FrontDeskError.OFFLINE)
                    FrontDeskLoad.Unauthorized -> current.copy(
                        loading = false, data = null, syncedAt = null, error = FrontDeskError.ACCESS,
                    )
                    FrontDeskLoad.Failed -> current.copy(loading = false, error = FrontDeskError.FAILED)
                }
            }
        }
    }

    class Factory(private val repository: FrontDeskRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(FrontDeskViewModel::class.java))
            return FrontDeskViewModel(repository) as T
        }
    }
}
