package site.resortpro.android

import java.io.IOException
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED
import kotlin.coroutines.resumeWithException
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import site.resortpro.android.core.network.ApiEnvelope
import site.resortpro.android.core.network.AuthApi
import site.resortpro.android.feature.frontdesk.FrontDeskList
import site.resortpro.android.feature.frontdesk.FrontDeskLoad
import site.resortpro.android.feature.frontdesk.FrontDeskRepository
import site.resortpro.android.feature.frontdesk.FrontDeskToday

class FrontDeskRepositoryTest {
    private fun api(handler: () -> Any): AuthApi = Proxy.newProxyInstance(
        AuthApi::class.java.classLoader,
        arrayOf(AuthApi::class.java),
    ) { _, method, _ ->
        if (method.name == "frontDeskToday") handler() else error("Unexpected API call: ${method.name}")
    } as AuthApi

    @Test
    fun successfulResponseReturnsServerData() = runBlocking {
        val today = FrontDeskToday("2026-11-20", FrontDeskList(), FrontDeskList())
        val repository = FrontDeskRepository(api { Response.success(ApiEnvelope(success = true, data = today)) })
        assertEquals(FrontDeskLoad.Success(today), repository.load())
    }

    @Test
    fun forbiddenResponseNeverReturnsData() = runBlocking {
        val repository = FrontDeskRepository(api {
            Response.error<ApiEnvelope<FrontDeskToday>>(403, "{}".toResponseBody("application/json".toMediaType()))
        })
        assertEquals(FrontDeskLoad.Unauthorized, repository.load())
    }

    @Test
    fun connectionFailureIsReportedAsOffline() = runBlocking {
        val offlineApi = Proxy.newProxyInstance(
            AuthApi::class.java.classLoader, arrayOf(AuthApi::class.java),
        ) { _, _, args ->
            @Suppress("UNCHECKED_CAST")
            (args.last() as Continuation<Any?>).resumeWithException(IOException("offline"))
            COROUTINE_SUSPENDED
        } as AuthApi
        val repository = FrontDeskRepository(offlineApi)
        assertTrue(repository.load() is FrontDeskLoad.Offline)
    }
}
