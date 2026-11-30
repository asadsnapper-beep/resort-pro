package site.resortpro.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.resortpro.android.ui.currentOccupancy
import site.resortpro.android.ui.sampleAnalytics

class SampleAnalyticsTest {
    @Test fun sampleChartAndDashboardFiguresAreConsistent() {
        assertEquals(6, sampleAnalytics.revenueByMonth.size)
        assertEquals(sampleAnalytics.monthlyRevenue, sampleAnalytics.revenueByMonth.last())
        assertEquals(33, currentOccupancy(sampleAnalytics.totalRooms, sampleAnalytics.occupiedRooms))
        assertTrue(sampleAnalytics.revenueByMonth.all { it >= 0 })
    }
}
