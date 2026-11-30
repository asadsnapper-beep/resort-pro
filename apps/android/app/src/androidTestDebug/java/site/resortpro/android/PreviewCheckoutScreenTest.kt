package site.resortpro.android

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.core.network.BookingDetailsDto
import site.resortpro.android.core.network.BookingGuestDto
import site.resortpro.android.core.network.GuestBookingRoomDto
import site.resortpro.android.feature.guests.BookingDetailsState
import site.resortpro.android.ui.BookingDetailsContent
import site.resortpro.android.ui.PreviewCheckoutContent
import site.resortpro.android.ui.sampleCheckoutBill
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class PreviewCheckoutScreenTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    private fun booking(status: String) = BookingDetailsDto(
        "sample-booking-2", "SAMPLE-002", status, "2026-11-20", "2026-11-21", 1, 0,
        BookingGuestDto("Rafi", "Sample"), GuestBookingRoomDto("102", "Lake View"),
        "PAID", 4300.0, 4300.0,
    )

    @Test fun sampleBillIsShownButCheckoutIsDisabled() {
        compose.setContent { ResortProTheme { PreviewCheckoutContent(sampleCheckoutBill) {} } }
        compose.onNodeWithTag("previewCheckoutDue").assertIsDisplayed()
        compose.onNodeWithTag("previewCheckoutList").performScrollToNode(hasTestTag("previewCheckoutComplete"))
        compose.onNodeWithTag("previewCheckoutComplete").assertIsNotEnabled()
        val notice = context.getString(R.string.preview_checkout_disabled)
        compose.onNodeWithTag("previewCheckoutList").performScrollToNode(hasText(notice))
        compose.onNodeWithText(notice).assertIsDisplayed()
    }

    @Test fun unknownBookingDoesNotShowAnySampleBillOrCheckoutAction() {
        compose.setContent { ResortProTheme { PreviewCheckoutContent(null) {} } }
        compose.onNodeWithText(context.getString(R.string.preview_checkout_unavailable)).assertIsDisplayed()
        compose.onNodeWithTag("previewCheckoutDue").assertDoesNotExist()
        compose.onNodeWithTag("previewCheckoutComplete").assertDoesNotExist()
    }

    @Test fun checkedInBookingOpensMatchingPreview() {
        var opened: String? = null
        compose.setContent {
            ResortProTheme {
                BookingDetailsContent(BookingDetailsState(booking = booking("CHECKED_IN")), {}, {}, true, onOpenCheckoutPreview = { opened = it })
            }
        }
        val action = context.getString(R.string.preview_checkout_open)
        compose.onNodeWithTag("bookingDetailsList").performScrollToNode(hasText(action))
        compose.onNodeWithText(action).assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals("sample-booking-2", opened) }
    }

    @Test fun confirmedBookingDoesNotOfferCheckout() {
        compose.setContent {
            ResortProTheme {
                BookingDetailsContent(BookingDetailsState(booking = booking("CONFIRMED")), {}, {}, true, onOpenCheckoutPreview = {})
            }
        }
        compose.onNodeWithText(context.getString(R.string.preview_checkout_open)).assertDoesNotExist()
    }

    @Test fun hiddenPaymentCannotOfferCheckout() {
        compose.setContent {
            ResortProTheme {
                BookingDetailsContent(BookingDetailsState(booking = booking("CHECKED_IN")), {}, {}, false, onOpenCheckoutPreview = {})
            }
        }
        compose.onNodeWithText(context.getString(R.string.preview_checkout_open)).assertDoesNotExist()
    }
}
