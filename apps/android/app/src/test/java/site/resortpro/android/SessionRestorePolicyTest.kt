package site.resortpro.android

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import site.resortpro.android.core.network.ApiException
import site.resortpro.android.core.network.UserDto
import site.resortpro.android.feature.auth.AuthenticatedSession
import site.resortpro.android.feature.auth.SessionRestoreResult
import site.resortpro.android.feature.auth.restoreSavedSession

class SessionRestorePolicyTest {
    private val session = AuthenticatedSession(UserDto("id", "test@example.invalid", "A", "B", "MANAGER"))

    @Test
    fun savedValidSessionIsRestored() = runBlocking {
        val result = restoreSavedSession({ true }, { true }, { session }, {})
        assertEquals(SessionRestoreResult.Restored(session), result)
    }

    @Test
    fun offlineRefreshKeepsSessionForRetry() = runBlocking {
        var cleared = false
        val result = restoreSavedSession({ true }, { false }, { session }, { cleared = true })
        assertEquals(SessionRestoreResult.Retry, result)
        assertFalse(cleared)
    }

    @Test
    fun revokedOrMissingCookieRequiresSignIn() = runBlocking {
        val result = restoreSavedSession({ false }, { error("must not refresh") }, { session }, {})
        assertEquals(SessionRestoreResult.SignedOut, result)
    }

    @Test
    fun rejectedUserClearsSessionButServerErrorsDoNot() = runBlocking {
        var cleared = false
        val rejected = restoreSavedSession(
            { true }, { true }, { throw ApiException(403, null, "denied") }, { cleared = true },
        )
        assertEquals(SessionRestoreResult.SignedOut, rejected)
        assertTrue(cleared)
        cleared = false
        val serverError = restoreSavedSession(
            { true }, { true }, { throw ApiException(503, null, "unavailable") }, { cleared = true },
        )
        assertEquals(SessionRestoreResult.Retry, serverError)
        assertFalse(cleared)
    }

    @Test
    fun offlineMeRequestKeepsSessionAndCancellationPropagates() = runBlocking {
        var cleared = false
        val result = restoreSavedSession({ true }, { true }, { throw IOException() }, { cleared = true })
        assertEquals(SessionRestoreResult.Retry, result)
        assertFalse(cleared)
        try {
            restoreSavedSession({ true }, { true }, { throw CancellationException() }, {})
            error("Cancellation must propagate")
        } catch (_: CancellationException) {
            // Expected.
        }
    }

    @Test
    fun refreshRejectionThatClearsCookieRequiresSignIn() = runBlocking {
        var cookiePresent = true
        val result = restoreSavedSession(
            { cookiePresent }, { cookiePresent = false; false }, { session }, {},
        )
        assertEquals(SessionRestoreResult.SignedOut, result)
    }
}
