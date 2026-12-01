package site.resortpro.android

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.core.network.RateQuoteDto
import site.resortpro.android.core.network.WalkInBookingDto
import site.resortpro.android.feature.walkin.CapturedDocument
import site.resortpro.android.feature.walkin.DocumentUploadOutcome
import site.resortpro.android.feature.walkin.WalkInUiState
import site.resortpro.android.ui.WalkInQuoteCard
import site.resortpro.android.ui.WalkInSuccessScreen
import site.resortpro.android.ui.WalkInExitGuard
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class WalkInConfirmationScreenTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var backDispatcher: OnBackPressedDispatcher

    private fun showForm(initial: WalkInUiState = WalkInUiState(), onLeave: () -> Unit) {
        compose.setContent {
            var state by remember { mutableStateOf(initial) }
            backDispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            ResortProTheme {
                WalkInExitGuard(state, onLeave) { requestBack ->
                    Column {
                        TextButton(onClick = requestBack) { Text("Up") }
                        TextButton(onClick = { state = state.copy(paymentMethod = "CARD") }) { Text("Card") }
                        Text("Payment: ${state.paymentMethod}")
                    }
                }
            }
        }
    }

    private fun click(label: String) {
        compose.onNodeWithText(label).assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.waitForIdle()
    }

    @Test fun untouchedSystemBackLeavesWithoutDialog() {
        var leaves = 0
        showForm { leaves++ }
        compose.runOnIdle { backDispatcher.onBackPressed() }
        compose.runOnIdle { assertEquals(1, leaves) }
        compose.onNodeWithText("Discard this walk-in?").assertDoesNotExist()
    }

    @Test fun dirtyUpAndKeepEditingPreservesPayment() {
        var leaves = 0
        showForm { leaves++ }
        click("Card")
        click("Up")
        compose.onNodeWithText("Discard this walk-in?").assertIsDisplayed()
        compose.onNodeWithText("The guest details you entered will be lost.").assertIsDisplayed()
        click("Keep editing")
        compose.onNodeWithText("Discard this walk-in?").assertDoesNotExist()
        compose.onNodeWithText("Payment: CARD").assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, leaves) }
    }

    @Test fun dirtySystemBackAndDiscardLeaves() {
        var leaves = 0
        showForm { leaves++ }
        click("Card")
        compose.runOnIdle { backDispatcher.onBackPressed() }
        compose.onNodeWithText("Discard this walk-in?").assertIsDisplayed()
        click("Discard")
        compose.runOnIdle { assertEquals(1, leaves) }
    }

    @Test fun submittingBackAndUpDoNothing() {
        var leaves = 0
        showForm(WalkInUiState(paymentMethod = "CARD", isSubmitting = true)) { leaves++ }
        compose.runOnIdle { backDispatcher.onBackPressed() }
        click("Up")
        compose.onNodeWithText("Discard this walk-in?").assertDoesNotExist()
        compose.onNodeWithText("Payment: CARD").assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, leaves) }
    }

    @Test fun successfulBookingUpLeavesWithoutDialog() {
        var leaves = 0
        val booking = WalkInBookingDto("b1", "g1", "SAMPLE-123", "CHECKED_IN", 5000.0)
        showForm(WalkInUiState(paymentMethod = "CARD", createdBooking = booking)) { leaves++ }
        click("Up")
        compose.onNodeWithText("Discard this walk-in?").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, leaves) }
    }

    @Test fun usdQuoteAndConfirmationUseCurrency() {
        val state = WalkInUiState(
            checkIn = "2026-12-01", checkOut = "2026-12-02",
            quote = RateQuoteDto("r1", 120.0, effectivePrice = 120.0),
            createdBooking = WalkInBookingDto("b1", "g1", "TEST-123", "CHECKED_IN", 120.0),
        )
        compose.setContent { ResortProTheme {
            Column {
                WalkInQuoteCard(state, "USD")
                WalkInSuccessScreen(state, {}, {}, {}, "USD")
            }
        } }
        compose.onNodeWithText("USD 120.00").assertIsDisplayed()
        compose.onNodeWithText("Room — · USD 120.00").assertIsDisplayed()
    }

    @Test fun bdtConfirmationUsesCurrency() {
        val state = WalkInUiState(createdBooking = WalkInBookingDto("b1", "g1", "TEST-123", "CHECKED_IN", 120.0))
        compose.setContent { ResortProTheme { WalkInSuccessScreen(state, {}, {}, {}, "BDT") } }
        compose.onNodeWithText("Room — · BDT 120.00").assertIsDisplayed()
    }

    @Test fun successAppearsWhileDocumentsAreUploading() {
        val state = WalkInUiState(
            createdBooking = WalkInBookingDto("b1", "g1", "SAMPLE-123", "CHECKED_IN", 5000.0),
            documents = listOf(CapturedDocument("/sample/id.jpg", "NATIONAL_ID")),
            isUploadingDocuments = true,
        )
        compose.setContent { ResortProTheme { WalkInSuccessScreen(state, {}, {}, {}) } }
        compose.onNodeWithText("Guest checked in").assertIsDisplayed()
        compose.onNodeWithText("SAMPLE-123").assertIsDisplayed()
        compose.onNodeWithText("Uploading ID document…").assertIsDisplayed()
        compose.onNodeWithTag("documentUploadProgress").assertIsDisplayed()
        compose.onNodeWithText("Create another walk-in").assertIsNotEnabled()
        compose.onNodeWithText("Back to dashboard").assertIsNotEnabled()
    }

    @Test fun savedDocumentShowsCheckAndBooking() {
        val state = WalkInUiState(
            createdBooking = WalkInBookingDto("b1", "g1", "SAMPLE-123", "CHECKED_IN", 120.0),
            documentOutcome = DocumentUploadOutcome(total = 1),
        )
        compose.setContent { ResortProTheme { WalkInSuccessScreen(state, {}, {}, {}) } }
        compose.onNodeWithText("Guest checked in").assertIsDisplayed()
        compose.onNodeWithText("SAMPLE-123").assertIsDisplayed()
        compose.onNodeWithText("ID document saved").assertIsDisplayed()
        compose.onNodeWithTag("documentSavedIcon").assertIsDisplayed()
        compose.onNodeWithText("ID document not saved").assertDoesNotExist()
    }

    @Test fun failedDocumentShowsRetryAndBooking() {
        val doc = CapturedDocument("/sample/id.jpg", "NATIONAL_ID")
        val state = WalkInUiState(
            createdBooking = WalkInBookingDto("b1", "g1", "SAMPLE-123", "CHECKED_IN", 120.0),
            documents = listOf(doc), documentOutcome = DocumentUploadOutcome(listOf(doc), failed = 1, total = 1),
        )
        var retries = 0
        compose.setContent { ResortProTheme { WalkInSuccessScreen(state, {}, { retries++ }, {}) } }
        compose.onNodeWithText("Guest checked in").assertIsDisplayed()
        compose.onNodeWithText("SAMPLE-123").assertIsDisplayed()
        compose.onNodeWithText("ID document not saved").assertIsDisplayed()
        compose.onNodeWithText("ID document saved").assertDoesNotExist()
        click("Retry the photo")
        compose.runOnIdle { assertEquals(1, retries) }
    }

    @Test fun unreadableDocumentIsNotDescribedAsSavedOrRetryable() {
        val state = WalkInUiState(
            createdBooking = WalkInBookingDto("b1", "g1", "SAMPLE-123", "CHECKED_IN", 120.0),
            documentOutcome = DocumentUploadOutcome(failed = 1, total = 1),
        )
        compose.setContent { ResortProTheme { WalkInSuccessScreen(state, {}, {}, {}) } }
        compose.onNodeWithText("ID document not saved").assertIsDisplayed()
        compose.onNodeWithText("Some photos could not be read.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Retry the photo").assertDoesNotExist()
        compose.onNodeWithText("ID document saved").assertDoesNotExist()
    }

    @Test fun noDocumentShowsOnlyBooking() {
        val state = WalkInUiState(createdBooking = WalkInBookingDto("b1", "g1", "SAMPLE-123", "CHECKED_IN", 120.0))
        compose.setContent { ResortProTheme { WalkInSuccessScreen(state, {}, {}, {}) } }
        compose.onNodeWithText("Guest checked in").assertIsDisplayed()
        compose.onNodeWithText("SAMPLE-123").assertIsDisplayed()
        compose.onNodeWithText("Uploading ID document…").assertDoesNotExist()
        compose.onNodeWithText("ID document saved").assertDoesNotExist()
        compose.onNodeWithText("ID document not saved").assertDoesNotExist()
        compose.onNodeWithTag("documentSavedIcon").assertDoesNotExist()
    }
}
