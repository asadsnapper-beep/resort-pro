package site.resortpro.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.core.network.BookingBillDto
import site.resortpro.android.core.network.BillLineDto
import site.resortpro.android.core.network.BillWarningDto
import site.resortpro.android.feature.guests.BillState
import site.resortpro.android.ui.BillContent
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class BillScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showsServerBalanceCorporateNoticeAndWarnings() {
        val bill = BookingBillDto(
            bookingId = "b1", currency = "BDT",
            lines = listOf(BillLineDto("ROOM", "Sample room", 4300.0)),
            subtotal = 4300.0, discountAmount = 0.0, taxAmount = 430.0,
            grandTotal = 4730.0, paidAmount = 3000.0, balanceDue = 1730.0, deposit = 100.0,
            billedTo = "CORPORATE", warnings = listOf(BillWarningDto("UNDELIVERED_FOOD", "Order pending", 200.0)),
        )
        compose.setContent { ResortProTheme { BillContent(BillState(bill = bill), {}, {}) } }
        compose.onNodeWithText("BDT 1,730.00").assertIsDisplayed()
        compose.onNodeWithTag("billList").performScrollToNode(hasText("Corporate-billed stay: confirm settlement with the company."))
        compose.onNodeWithText("Corporate-billed stay: confirm settlement with the company.").assertIsDisplayed()
        compose.onNodeWithTag("billList").performScrollToNode(hasText("Order pending"))
        compose.onNodeWithText("Order pending").assertIsDisplayed()
    }
}
