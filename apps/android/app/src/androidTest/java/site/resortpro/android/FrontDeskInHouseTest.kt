package site.resortpro.android

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.core.network.BookingDetailsDto
import site.resortpro.android.core.network.BookingGuestDto
import site.resortpro.android.core.network.GuestBookingRoomDto
import site.resortpro.android.feature.frontdesk.FrontDeskBooking
import site.resortpro.android.feature.frontdesk.FrontDeskGuest
import site.resortpro.android.feature.frontdesk.FrontDeskList
import site.resortpro.android.feature.frontdesk.FrontDeskRoom
import site.resortpro.android.feature.frontdesk.FrontDeskState
import site.resortpro.android.feature.frontdesk.FrontDeskTab
import site.resortpro.android.feature.frontdesk.FrontDeskToday
import site.resortpro.android.feature.guests.BookingDetailsState
import site.resortpro.android.ui.BookingDetailsContent
import site.resortpro.android.ui.FrontDeskContent
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class FrontDeskInHouseTest {
    @get:Rule val compose = createComposeRule()
    private fun booking(id: String, lastName: String = "Guest") = FrontDeskBooking(
        id = id, status = "CHECKED_IN", checkIn = "2026-12-01", checkOut = "2026-12-02T00:00:00.000Z",
        guest = FrontDeskGuest("Test", lastName), room = FrontDeskRoom("201", "Ocean"),
    )
    private fun data(inHouse: FrontDeskList?) = FrontDeskToday(
        date = "2026-12-01", arrivals = FrontDeskList(listOf(booking("a"))),
        departures = FrontDeskList(listOf(booking("d"))), inHouse = inHouse,
    )

    @Test fun countsDefaultTabAndCheckoutDate() {
        var tab by mutableStateOf(FrontDeskTab.ARRIVALS)
        val sample = data(FrontDeskList(listOf(booking("one", "One"), booking("two", "Two"))))
        compose.setContent { ResortProTheme {
            FrontDeskContent(FrontDeskState(tab = tab, data = sample), "RECEPTIONIST", {}, {}, {}, { tab = it })
        } }
        compose.onNodeWithText("Arrivals · 1").assertIsSelected()
        compose.onNodeWithText("In-house · 2").assertIsDisplayed().performClick()
        compose.onNodeWithText("Departures · 1").assertIsDisplayed()
        compose.onNodeWithText("Test One").assertIsDisplayed()
        compose.onNodeWithText("Test Two").assertIsDisplayed()
        compose.onAllNodesWithText("Check-out: 2026-12-02", useUnmergedTree = true).assertCountEquals(2)
    }

    @Test fun emptyInHouseDoesNotShowArrivals() {
        var tab by mutableStateOf(FrontDeskTab.ARRIVALS)
        compose.setContent { ResortProTheme {
            FrontDeskContent(FrontDeskState(tab = tab, data = data(FrontDeskList())), "OWNER", {}, {}, {}, { tab = it })
        } }
        compose.onNodeWithText("In-house · 0").performClick()
        compose.onNodeWithText("No guests in house").assertIsDisplayed()
    }

    @Test fun missingInHouseIsUnavailableNotEmptyAndCanRetry() {
        var retries = 0
        compose.setContent { ResortProTheme {
            FrontDeskContent(FrontDeskState(tab = FrontDeskTab.IN_HOUSE, data = data(null)), "OWNER", {}, {}, { retries++ }, {})
        } }
        compose.onNodeWithText("In-house bookings are unavailable. Try refreshing.").assertIsDisplayed()
        compose.onNodeWithText("No guests in house").assertDoesNotExist()
        compose.onNodeWithText("Try again").performClick()
        compose.runOnIdle { assertEquals(1, retries) }
    }

    @Test fun tapInHouseOpensMatchingBookingDetailsAndBillAction() {
        var tab by mutableStateOf(FrontDeskTab.ARRIVALS)
        var selected by mutableStateOf<String?>(null)
        compose.setContent { ResortProTheme {
            if (selected == null) {
                FrontDeskContent(FrontDeskState(tab = tab, data = data(FrontDeskList(listOf(booking("b3", "Guest 3"))))),
                    "RECEPTIONIST", {}, { selected = it }, {}, { tab = it })
            } else {
                val booking = BookingDetailsDto(selected!!, "TEST-3", "CHECKED_IN", "2026-12-01", "2026-12-02",
                    1, 0, BookingGuestDto("Test", "Guest 3"), GuestBookingRoomDto("201", "Ocean"))
                BookingDetailsContent(BookingDetailsState(booking = booking), {}, {}, true, onOpenBill = {})
            }
        } }
        compose.onNodeWithText("In-house · 1").performClick()
        compose.onNodeWithText("View booking details").performClick()
        compose.onNodeWithText("Booking details").assertIsDisplayed()
        compose.onNodeWithText("Booking TEST-3").assertIsDisplayed()
        compose.onNodeWithTag("bookingDetailsList").performScrollToNode(hasText("View current bill"))
        compose.onNodeWithText("View current bill").assertIsDisplayed()
        compose.runOnIdle { assertEquals("b3", selected) }
    }
}
