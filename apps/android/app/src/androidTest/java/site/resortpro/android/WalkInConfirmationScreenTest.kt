package site.resortpro.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.core.network.WalkInBookingDto
import site.resortpro.android.feature.walkin.CapturedDocument
import site.resortpro.android.feature.walkin.WalkInUiState
import site.resortpro.android.ui.WalkInSuccessScreen
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class WalkInConfirmationScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun successAppearsWhileDocumentsAreUploading() {
        val state = WalkInUiState(
            createdBooking = WalkInBookingDto("b1", "g1", "SAMPLE-123", "CHECKED_IN", 5000.0),
            documents = listOf(CapturedDocument("/sample/id.jpg", "NATIONAL_ID")),
            isUploadingDocuments = true,
        )
        compose.setContent { ResortProTheme { WalkInSuccessScreen(state, {}, {}, {}) } }
        compose.onNodeWithText("Guest checked in").assertIsDisplayed()
        compose.onNodeWithText("SAMPLE-123").assertIsDisplayed()
        compose.onNodeWithText("Check-in is complete. Uploading documents; please wait.").assertIsDisplayed()
        compose.onNodeWithText("Create another walk-in").assertIsNotEnabled()
        compose.onNodeWithText("Back to dashboard").assertIsNotEnabled()
    }
}
