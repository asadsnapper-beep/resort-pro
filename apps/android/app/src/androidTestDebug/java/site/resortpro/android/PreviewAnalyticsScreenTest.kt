package site.resortpro.android

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.resortpro.android.ui.PreviewAnalyticsContent
import site.resortpro.android.ui.PreviewAnalyticsScreen
import site.resortpro.android.ui.sampleAnalytics
import site.resortpro.android.ui.theme.ResortProTheme

@RunWith(AndroidJUnit4::class)
class PreviewAnalyticsScreenTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Test fun sampleMetricsAndFictionalDataWarningAreVisible() {
        compose.setContent { ResortProTheme { PreviewAnalyticsContent(sampleAnalytics) {} } }
        compose.onNodeWithText(context.getString(R.string.preview_analytics_subtitle)).assertIsDisplayed()
        compose.onNodeWithTag("sampleMonthlyRevenue").assertIsDisplayed()
        val warning = context.getString(R.string.preview_analytics_notice)
        compose.onNodeWithTag("previewAnalyticsList").performScrollToNode(hasText(warning))
        compose.onNodeWithText(warning).assertIsDisplayed()
    }

    @Test fun receptionistCannotOpenFinancialAnalytics() {
        compose.setContent { ResortProTheme { PreviewAnalyticsScreen("RECEPTIONIST") {} } }
        compose.onNodeWithText(context.getString(R.string.preview_analytics_title)).assertDoesNotExist()
    }

    @Test fun shareholderCannotOpenFinancialAnalytics() {
        compose.setContent { ResortProTheme { PreviewAnalyticsScreen("SHAREHOLDER") {} } }
        compose.onNodeWithText(context.getString(R.string.preview_analytics_title)).assertDoesNotExist()
    }
}
