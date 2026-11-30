package site.resortpro.android.feature.guests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import site.resortpro.android.R
import site.resortpro.android.core.network.BookingBillDto

data class BillState(val loading: Boolean = false, val bill: BookingBillDto? = null, val error: GuestError? = null)

class BillViewModel(private val repository: GuestsRepository, private val id: String) : ViewModel() {
    private val mutableState = MutableStateFlow(BillState())
    val state = mutableState.asStateFlow()
    init { retry() }
    fun retry() {
        if (mutableState.value.loading) return
        mutableState.update { BillState(loading = true) }
        viewModelScope.launch {
            try {
                val bill = repository.bill(id)
                mutableState.update { BillState(bill = bill) }
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { mutableState.update { BillState(error = error.toGuestError(R.string.bill_load_error)) } }
        }
    }
    class Factory(private val repository: GuestsRepository, private val id: String) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST") override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(BillViewModel::class.java))
            return BillViewModel(repository, id) as T
        }
    }
}
