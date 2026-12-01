package site.resortpro.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.core.network.DashboardData
import site.resortpro.android.core.network.DashboardStats
import site.resortpro.android.core.network.TenantDto
import site.resortpro.android.core.network.UserDto
import site.resortpro.android.feature.auth.AuthenticatedSession
import site.resortpro.android.feature.auth.AuthUiState
import site.resortpro.android.feature.auth.HomeContent
import site.resortpro.android.feature.frontdesk.FrontDeskState
import site.resortpro.android.ui.HomeScreen
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class DashboardCurrencyTest {
    @get:Rule val compose = createComposeRule()

    private fun display(currency: String, today: Boolean) {
        val session = AuthenticatedSession(
            UserDto("u1", "owner@example.test", "Test", "Owner", "OWNER", "t1"),
            TenantDto("t1", "Test resort", "test", "STARTER", currency = currency, isActive = true),
        )
        val state = AuthUiState(isRestoring = false, session = session,
            home = HomeContent.Operations(DashboardData(DashboardStats(monthlyRevenue = 120.0)), true))
        compose.setContent { ResortProTheme {
            HomeScreen(state = state, session = session, onRetry = {}, onOpenRooms = null,
                onOpenHousekeeping = null, onOpenWalkIn = null, onLogout = {},
                onEnableAppLock = {}, onDeclineAppLock = {},
                frontDeskState = if (today) FrontDeskState() else null)
        } }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("$currency 120.00"))
        compose.onNodeWithText("$currency 120.00").assertIsDisplayed()
    }

    @Test fun homeShowsUsd() = display("USD", false)
    @Test fun homeShowsBdt() = display("BDT", false)
    @Test fun todayShowsUsd() = display("USD", true)
    @Test fun todayShowsBdt() = display("BDT", true)
}
