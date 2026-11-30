package site.resortpro.android.core.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SessionStore {
    @Volatile
    private var token: String? = null
    private val invalidationCounter = MutableStateFlow(0L)
    val invalidations = invalidationCounter.asStateFlow()

    fun accessToken(): String? = token

    fun setAccessToken(value: String) {
        token = value
    }

    fun clear() {
        token = null
    }

    /** A server-confirmed invalid session, distinct from an explicit logout. */
    fun invalidate() {
        token = null
        invalidationCounter.update { it + 1 }
    }
}
