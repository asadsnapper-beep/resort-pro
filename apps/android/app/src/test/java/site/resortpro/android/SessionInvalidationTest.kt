package site.resortpro.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import site.resortpro.android.core.security.SessionStore

class SessionInvalidationTest {
    @Test fun confirmedInvalidationClearsTokenAndNotifiesOnce() {
        val store = SessionStore()
        store.setAccessToken("test-token")
        store.invalidate()
        assertNull(store.accessToken())
        assertEquals(1L, store.invalidations.value)
    }

    @Test fun normalClearDoesNotReportServerRevocation() {
        val store = SessionStore()
        store.setAccessToken("test-token")
        store.clear()
        assertNull(store.accessToken())
        assertEquals(0L, store.invalidations.value)
    }
}
