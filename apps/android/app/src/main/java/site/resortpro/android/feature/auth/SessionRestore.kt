package site.resortpro.android.feature.auth

import java.io.IOException
import kotlinx.coroutines.CancellationException
import site.resortpro.android.core.network.ApiException

sealed interface SessionRestoreResult {
    data class Restored(val session: AuthenticatedSession) : SessionRestoreResult
    data object SignedOut : SessionRestoreResult
    data object Retry : SessionRestoreResult
}

/** A temporary outage is not an instruction to forget an encrypted session. */
internal suspend fun restoreSavedSession(
    hasCookie: () -> Boolean,
    refresh: () -> Boolean,
    loadSession: suspend () -> AuthenticatedSession,
    clearSession: () -> Unit,
): SessionRestoreResult {
    if (!hasCookie()) return SessionRestoreResult.SignedOut
    if (!refresh()) {
        return if (hasCookie()) SessionRestoreResult.Retry else SessionRestoreResult.SignedOut
    }
    return try {
        SessionRestoreResult.Restored(loadSession())
    } catch (_: IOException) {
        SessionRestoreResult.Retry
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: ApiException) {
        if (error.status in setOf(400, 401, 403)) {
            clearSession()
            SessionRestoreResult.SignedOut
        } else {
            SessionRestoreResult.Retry
        }
    } catch (_: Exception) {
        SessionRestoreResult.Retry
    }
}
