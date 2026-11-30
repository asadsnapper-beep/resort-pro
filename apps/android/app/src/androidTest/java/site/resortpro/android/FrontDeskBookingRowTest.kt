package site.resortpro.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.feature.frontdesk.FrontDeskBooking
import site.resortpro.android.feature.frontdesk.FrontDeskGuest
import site.resortpro.android.feature.frontdesk.FrontDeskRoom
import site.resortpro.android.ui.FrontDeskRow
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class FrontDeskBookingRowTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun booking(id: String) = FrontDeskBooking(
        id = id, status = "CONFIRMED",
        guest = FrontDeskGuest("Nabila", "Sample"), room = FrontDeskRoom("101", "Garden"),
    )

    @Test fun tappingBookingOpensTheMatchingId() {
        var opened: String? = null
        compose.setContent {
            ResortProTheme {
                FrontDeskRow(booking("sample-booking-1"), first = true, last = true) { opened = it }
            }
        }
        compose.onNodeWithText(context.getString(R.string.fd_open_booking)).assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals("sample-booking-1", opened) }
    }

    @Test fun unavailableBookingDoesNotOfferANavigationAction() {
        var opened: String? = null
        compose.setContent {
            ResortProTheme {
                FrontDeskRow(booking(""), first = true, last = true) { opened = it }
            }
        }
        compose.onNodeWithText(context.getString(R.string.fd_open_booking)).assertDoesNotExist()
        compose.runOnIdle { assertNull(opened) }
    }
}
