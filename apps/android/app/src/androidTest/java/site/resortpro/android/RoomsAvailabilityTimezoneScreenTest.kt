package site.resortpro.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.Calendar
import java.util.TimeZone
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.feature.rooms.initialRoomsState
import site.resortpro.android.ui.AvailabilityForm
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class RoomsAvailabilityTimezoneScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun availabilityFormShowsResortDefaultDates() {
        val instant = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear(); set(2026, Calendar.NOVEMBER, 30, 20, 0, 0)
        }.timeInMillis
        val state = initialRoomsState("America/New_York", { instant }, TimeZone.getTimeZone("Asia/Dhaka"))
        compose.setContent { ResortProTheme {
            AvailabilityForm(checkIn = state.checkIn, checkOut = state.checkOut,
                checkInError = null, checkOutError = null, isLoading = false,
                onCheckInChange = {}, onCheckOutChange = {}, onSubmit = {})
        } }
        compose.onNodeWithText("2026-12-01").assertIsDisplayed()
        compose.onNodeWithText("2026-12-02").assertIsDisplayed()
    }
}
