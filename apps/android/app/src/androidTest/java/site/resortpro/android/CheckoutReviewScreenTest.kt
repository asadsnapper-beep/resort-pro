package site.resortpro.android

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso.pressBack
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.core.network.BillWarningDto
import site.resortpro.android.core.network.BookingBillDto
import site.resortpro.android.core.network.BookingDetailsDto
import site.resortpro.android.core.network.BookingGuestDto
import site.resortpro.android.core.network.GuestBookingRoomDto
import site.resortpro.android.feature.checkout.CheckoutReviewViewModel
import site.resortpro.android.feature.guests.BillState
import site.resortpro.android.ui.CheckoutReviewScreen
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class CheckoutReviewScreenTest {
    @get:Rule val compose = createComposeRule()
    private val booking = BookingDetailsDto("b1", "R1", "CHECKED_IN", "2026-12-01", "2026-12-02", 1, 0, BookingGuestDto("Test", "Guest"), GuestBookingRoomDto("101", "Garden"))
    private fun model(currency: String = "USD", role: String = "OWNER", stale: Boolean = false): CheckoutReviewViewModel {
        val bill = BookingBillDto("b1", currency, emptyList(), 120.0, 0.0, 0.0, 120.0, 0.0, 120.0, 0.0, "GUEST", listOf(BillWarningDto("FOOD", "Pending meal", 5.0)))
        return CheckoutReviewViewModel(booking, role, BillState(bill = bill), stale)
    }
    private fun render(model: CheckoutReviewViewModel, onBack: () -> Unit = {}) {
        compose.setContent { ResortProTheme { CheckoutReviewScreen(model, onBack) } }
    }
    private fun scroll(text: String) = compose.onNodeWithTag("checkoutReviewList").performScrollToNode(hasText(text))

    @Test fun usdPartialWarningAndBillSummary() {
        val m = model()
        render(m)
        compose.onNodeWithText("Test Guest").assertIsDisplayed()
        compose.onNodeWithText("Room 101 · Garden").assertIsDisplayed()
        compose.onAllNodesWithText("USD 120.00").onFirst().assertIsDisplayed()
        compose.onNodeWithText("Pending meal").assertIsDisplayed()
        compose.runOnIdle { m.setAmount("50") }
        scroll("Guest will check out with an unpaid balance of USD 70.00.")
        compose.onNodeWithText("Remaining after checkout: USD 70.00").assertIsDisplayed()
        compose.onNodeWithText("Guest will check out with an unpaid balance of USD 70.00.").assertIsDisplayed()
        // A UI-test artifact only; no gallery content or real data is included.
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val output = File(instrumentation.targetContext.getExternalFilesDir(null), "step3-usd-review.png")
        instrumentation.uiAutomation.takeScreenshot().let { bitmap -> output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle() }
    }

    @Test fun bdtBillUsesItsCurrency() {
        render(model("BDT"))
        compose.onAllNodesWithText("BDT 120.00").onFirst().assertIsDisplayed()
        scroll("Remaining after checkout: BDT 0.00")
        compose.onNodeWithText("Remaining after checkout: BDT 0.00").assertIsDisplayed()
    }

    @Test fun overpaymentShowsErrorAndDisablesConfirm() {
        val m = model()
        render(m)
        compose.onNodeWithTag("checkoutAmount").performTextClearance()
        compose.onNodeWithTag("checkoutAmount").performTextInput("121")
        scroll("Enter an amount between zero and the balance due, with at most 2 decimal places.")
        compose.onNodeWithText("Enter an amount between zero and the balance due, with at most 2 decimal places.").assertIsDisplayed()
        scroll("Confirm check-out")
        compose.onNodeWithTag("checkoutConfirm").assertIsNotEnabled()
    }

    @Test fun gatingAndStaleBillDisableConfirm() {
        val m = model(role = "STAFF")
        render(m)
        scroll("Confirm check-out")
        compose.onNodeWithTag("checkoutConfirm").assertIsNotEnabled()
        compose.runOnIdle { m.updateBill(BillState(bill = m.state.value.billState.bill), true) }
        compose.onNodeWithTag("checkoutConfirm").assertIsNotEnabled()
    }

    @Test fun staleBillDisablesAnOtherwisePermittedOwner() {
        val m = model()
        render(m)
        scroll("Confirm check-out")
        compose.onNodeWithTag("checkoutConfirm").assertIsEnabled()
        compose.runOnIdle { m.updateBill(BillState(bill = m.state.value.billState.bill), true) }
        compose.onNodeWithTag("checkoutConfirm").assertIsNotEnabled()
    }

    @Test fun zeroAmountHidesPaymentMethodAndKeepsConfirmEnabled() {
        val m = model()
        render(m)
        compose.runOnIdle { m.setAmount("0") }
        compose.onNodeWithText("Payment method").assertDoesNotExist()
        scroll("Confirm check-out")
        compose.onNodeWithTag("checkoutConfirm").assertIsEnabled()
    }

    @Test fun systemBackWithEditsPromptsAndUntouchedBackLeaves() {
        var exits = 0
        val m = model()
        render(m) { exits++ }
        pressBack()
        compose.runOnIdle { assertEquals(1, exits); m.setAmount("50") }
        pressBack()
        compose.onNodeWithText("Discard checkout changes?").assertIsDisplayed()
        compose.onNodeWithText("Keep editing").performClick()
        compose.runOnIdle { assertEquals("50", m.state.value.amount); assertEquals(1, exits) }
    }

    @Test fun validConfirmIsStubAndDirtyBackRequiresConfirmation() {
        var exits = 0
        val m = model()
        render(m) { exits++ }
        scroll("Confirm check-out")
        compose.onNodeWithTag("checkoutConfirm").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(0, exits); m.setAmount("50") }
        scroll("Back")
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Discard checkout changes?").assertIsDisplayed()
        compose.onNodeWithText("Keep editing").performClick()
        compose.runOnIdle { assertEquals("50", m.state.value.amount); assertEquals(0, exits) }
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Discard").performClick()
        compose.runOnIdle { assertEquals(1, exits) }
    }
}
