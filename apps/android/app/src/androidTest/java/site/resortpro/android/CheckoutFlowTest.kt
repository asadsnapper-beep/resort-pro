package site.resortpro.android

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import java.math.BigDecimal
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.core.network.*
import site.resortpro.android.feature.checkout.*
import site.resortpro.android.feature.frontdesk.*
import site.resortpro.android.feature.guests.BillState
import site.resortpro.android.feature.guests.BookingDetailsState
import site.resortpro.android.ui.BillContent
import site.resortpro.android.ui.BookingDetailsContent
import site.resortpro.android.ui.CheckoutResultContent
import site.resortpro.android.ui.CheckoutReviewScreen
import site.resortpro.android.ui.FrontDeskContent
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class CheckoutFlowTest {
    @get:Rule val compose = createComposeRule()
    private val booking = BookingDetailsDto("b1", "R1", "CHECKED_IN", "2026-12-01", "2026-12-02", 1, 0, BookingGuestDto("Test", "Guest"), GuestBookingRoomDto("101", "Garden"))
    private val bill = BookingBillDto("b1", "USD", emptyList(), 120.0, 0.0, 0.0, 120.0, 0.0, 120.0, 0.0, "GUEST", emptyList())
    private inner class Fake : CheckoutActions {
        var submits = 0
        var pending: CompletableDeferred<Unit>? = null
        override suspend fun submit(bookingId: String, amount: String, method: String, balance: BigDecimal, currency: String): CheckoutResult {
            submits++; pending?.await()
            return CheckoutResult.Success(CheckoutSummary("b1", "USD", 120.0, 120.0, 0.0))
        }
        override suspend fun reconcile(bookingId: String) = CheckoutReconciliation.Unknown
    }
    private fun frontDesk() = FrontDeskState(tab = FrontDeskTab.IN_HOUSE, data = FrontDeskToday(
        date = "2026-12-01", arrivals = FrontDeskList(), departures = FrontDeskList(),
        inHouse = FrontDeskList(listOf(FrontDeskBooking(id = "b1", status = "CHECKED_IN", checkIn = "2026-12-01", checkOut = "2026-12-02", guest = FrontDeskGuest("Test", "Guest"), room = FrontDeskRoom("101", "Garden"))))))

    @Test fun inHouseToBookingBillReviewAndDone() {
        val fake = Fake()
        val model = CheckoutReviewViewModel(booking, "RECEPTIONIST", BillState(bill = bill), false, fake)
        compose.setContent { ResortProTheme {
            val nav = rememberNavController()
            NavHost(nav, startDestination = "front") {
                composable("front") { FrontDeskContent(frontDesk(), "RECEPTIONIST", {}, { nav.navigate("booking") }, {}, {}) }
                composable("booking") { BookingDetailsContent(BookingDetailsState(booking = booking), {}, {}, true, onOpenBill = { nav.navigate("bill") }) }
                composable("bill") { BillContent(BillState(bill = bill), {}, {}, "RECEPTIONIST", booking) { nav.navigate("review") } }
                composable("review") { CheckoutReviewScreen(model, {}, onDone = { nav.navigate("front") { popUpTo("front") { inclusive = true } } }) }
            }
        } }
        compose.onNodeWithText("View booking details").performClick()
        compose.onNodeWithTag("bookingDetailsList").performScrollToNode(hasText("View current bill"))
        compose.onNodeWithText("View current bill").performClick()
        compose.onNodeWithTag("billList").performScrollToNode(hasText("Check out"))
        compose.onNodeWithText("Check out").performClick()
        compose.onNodeWithTag("checkoutReviewList").performScrollToNode(hasText("Confirm check-out"))
        compose.onNodeWithTag("checkoutConfirm").performClick()
        compose.onNodeWithText("Checked out").assertIsDisplayed()
        compose.onNodeWithText("Recorded: USD 120.00 · Cash").assertIsDisplayed()
        compose.onNodeWithText("Room 101 sent to cleaning.").assertIsDisplayed()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("View booking details").assertIsDisplayed()
        assertEquals(1, fake.submits)
    }

    @Test fun checkedOutBookingCanStillOpenItsReadOnlyBill() {
        var opened = 0
        compose.setContent { ResortProTheme {
            BookingDetailsContent(BookingDetailsState(booking = booking.copy(status = "CHECKED_OUT")), {}, {}, true, onOpenBill = { opened++ })
        } }
        compose.onNodeWithTag("bookingDetailsList").performScrollToNode(hasText("View current bill"))
        compose.onNodeWithText("View current bill").performClick()
        compose.runOnIdle { assertEquals(1, opened) }
    }

    @Test fun billCheckoutButtonHiddenForDisallowedRolesAndBookingStatus() {
        var role by androidx.compose.runtime.mutableStateOf("STAFF")
        var status by androidx.compose.runtime.mutableStateOf("CHECKED_IN")
        compose.setContent { ResortProTheme { BillContent(BillState(bill = bill), {}, {}, role, booking.copy(status = status)) {} } }
        compose.onNodeWithTag("openCheckout").assertDoesNotExist()
        compose.runOnIdle { role = "SHAREHOLDER" }
        compose.onNodeWithTag("openCheckout").assertDoesNotExist()
        compose.runOnIdle { role = "OWNER"; status = "CHECKED_OUT" }
        compose.onNodeWithTag("openCheckout").assertDoesNotExist()
        compose.runOnIdle { status = "CHECKED_IN" }
        compose.onNodeWithTag("billList").performScrollToNode(hasText("Check out"))
        compose.onNodeWithTag("openCheckout").assertIsDisplayed()
    }

    @Test fun submissionBlocksBackAndSecondTap() {
        val fake = Fake(); fake.pending = CompletableDeferred()
        val model = CheckoutReviewViewModel(booking, "OWNER", BillState(bill = bill), false, fake)
        var backs = 0
        compose.setContent { ResortProTheme { CheckoutReviewScreen(model, { backs++ }) } }
        compose.onNodeWithTag("checkoutReviewList").performScrollToNode(hasText("Confirm check-out"))
        compose.onNodeWithTag("checkoutConfirm").performClick()
        compose.onNodeWithText("Checking out…").assertIsDisplayed()
        compose.onNodeWithTag("checkoutConfirm").assertIsNotEnabled()
        compose.runOnIdle { model.confirm() }
        pressBack()
        compose.runOnIdle { assertEquals(0, backs); assertEquals(1, fake.submits); fake.pending!!.complete(Unit) }
        compose.onNodeWithText("Checked out").assertIsDisplayed()
    }

    @Test fun ambiguousAndDeniedResultsDoNotOfferRetry() {
        var outcome by androidx.compose.runtime.mutableStateOf<CheckoutOutcome>(CheckoutOutcome.Unknown)
        val state = CheckoutReviewState(booking, "OWNER", BillState(bill = bill), false)
        compose.setContent { ResortProTheme { CheckoutResultContent(state.copy(outcome = outcome), {}, {}) } }
        compose.onNodeWithText("We could not confirm the result. Check the booking before trying again.").assertIsDisplayed()
        compose.onNodeWithText("Open booking").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        compose.runOnIdle { outcome = CheckoutOutcome.ConfirmedAfterProblem }
        compose.onNodeWithText("Checkout confirmed after a connection problem. Check the bill to verify payment.").assertIsDisplayed()
        compose.onNodeWithText("Recorded:", substring = true).assertDoesNotExist()
        compose.runOnIdle { outcome = CheckoutOutcome.SessionExpired }
        compose.onNodeWithText("Session expired — log in again.").assertIsDisplayed()
        compose.runOnIdle { outcome = CheckoutOutcome.SessionRefreshed }
        compose.onNodeWithText("Session refreshed. Open the booking and review the current bill before trying again.").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        compose.runOnIdle { outcome = CheckoutOutcome.NotAllowed }
        compose.onNodeWithText("You do not have permission to check out this guest.").assertIsDisplayed()
    }

    @Test fun successfulPartialPaymentShowsRemainingWarning() {
        val state = CheckoutReviewState(booking, "OWNER", BillState(bill = bill), false,
            outcome = CheckoutOutcome.Success(CheckoutSummary("b1", "USD", 120.0, 50.0, 70.0), "50", CheckoutMethod.CARD))
        compose.setContent { ResortProTheme { CheckoutResultContent(state, {}, {}) } }
        compose.onNodeWithText("Recorded: USD 50.00 · Card").assertIsDisplayed()
        compose.onNodeWithText("Guest will check out with an unpaid balance of USD 70.00.").assertIsDisplayed()
    }
}
