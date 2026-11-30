package site.resortpro.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.core.network.ShareholderSummary
import site.resortpro.android.core.network.UserDto
import site.resortpro.android.feature.auth.AuthenticatedSession
import site.resortpro.android.feature.auth.AuthUiState
import site.resortpro.android.feature.auth.HomeContent
import site.resortpro.android.ui.ShareholderDashboard
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class ShareholderDashboardTest {
    @get:Rule val compose = createComposeRule()

    private fun session(role: String) = AuthenticatedSession(
        user = UserDto("id", "test@example.invalid", "Sample", "User", role, "tenant"),
        tenant = null,
    )
    private val state = AuthUiState(isRestoring = false, home = HomeContent.Investment(
        ShareholderSummary(10.0, "2026-01-01", -250.0, 0.0),
    ))

    @Test fun ownSummaryShowsNegativeProfitAndEstimateDisclaimer() {
        compose.setContent { ResortProTheme { ShareholderDashboard(state, session("SHAREHOLDER"), {}, {}, {}, {}) } }
        compose.onNodeWithText("Your investment").assertIsDisplayed()
        compose.onNodeWithText("10%").assertIsDisplayed()
        compose.onNodeWithText("-250").assertIsDisplayed()
        compose.onNodeWithText("This is an estimate, not a payout.", substring = true).assertIsDisplayed()
    }

    @Test fun nonShareholderCannotRenderInvestmentSummary() {
        compose.setContent { ResortProTheme { ShareholderDashboard(state, session("RECEPTIONIST"), {}, {}, {}, {}) } }
        compose.onNodeWithText("Your investment").assertDoesNotExist()
        compose.onNodeWithText("-250").assertDoesNotExist()
    }

    @Test fun errorOffersRetry() {
        compose.setContent { ResortProTheme {
            ShareholderDashboard(AuthUiState(isRestoring = false, homeError = "Offline"), session("SHAREHOLDER"), {}, {}, {}, {})
        } }
        compose.onNodeWithText("Could not load your investment summary").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertIsDisplayed()
    }
}
