package site.resortpro.android

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import site.resortpro.android.feature.rooms.AvailabilityRequestVersion

class RoomsAvailabilityRequestTest {
    @Test fun changingDatesInvalidatesPendingRequest() {
        val requests = AvailabilityRequestVersion()
        val original = requests.next()
        assertTrue(requests.isCurrent(original))
        requests.next()
        assertFalse(requests.isCurrent(original))
    }

    @Test fun newerSearchWinsEvenWhenDatesAreChangedBack() {
        val requests = AvailabilityRequestVersion()
        val first = requests.next()
        requests.next()
        val newest = requests.next()
        assertFalse(requests.isCurrent(first))
        assertTrue(requests.isCurrent(newest))
    }
}
