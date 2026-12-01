package site.resortpro.android

import java.math.BigDecimal
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.ByteString.Companion.encodeUtf8
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import site.resortpro.android.core.network.CheckoutApi
import site.resortpro.android.core.network.checkoutClient
import site.resortpro.android.feature.checkout.CheckoutRepository
import site.resortpro.android.feature.checkout.CheckoutCredentials
import site.resortpro.android.feature.checkout.CheckoutResult
import site.resortpro.android.feature.checkout.CheckoutValidation
import site.resortpro.android.feature.checkout.validateCheckout

class CheckoutRepositoryTest {
    private val server = MockWebServer()
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true }
    private lateinit var repository: CheckoutRepository
    private fun token(user: String = "u1", tenant: String = "t1", version: Int = 1) =
        "header.${"""{"sub":"$user","tenantId":"$tenant","exp":$version}""".encodeUtf8().base64Url().trimEnd('=')}.signature"
    private val oldToken = token()
    private val freshToken = token(version = 2)
    private val credentials = object : CheckoutCredentials {
        var token: String? = oldToken
        var refreshCalls = 0
        var refreshAction: (String) -> String? = { null }
        override fun accessToken(): String? = token
        override suspend fun refresh(failedToken: String): String? {
            refreshCalls++
            return refreshAction(failedToken).also { token = it }
        }
    }

    @Before fun setup() {
        server.start()
        val base = OkHttpClient.Builder().readTimeout(250, TimeUnit.MILLISECONDS)
            // A base authenticator must never replay a checkout on a 401.
            .authenticator(Authenticator { _, response -> response.request.newBuilder().header("Authorization", "Bearer retry").build() })
            .build()
        val api = Retrofit.Builder().baseUrl(server.url("/"))
            .client(checkoutClient(base))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build().create(CheckoutApi::class.java)
        repository = CheckoutRepository(api, json, credentials)
    }

    @After fun tearDown() { server.shutdown() }

    private fun success(balance: Int) = MockResponse().setResponseCode(200)
        .setHeader("Content-Type", "application/json")
        .setBody("""{"success":true,"data":{"id":"booking-1","status":"CHECKED_OUT","ignored":true,"checkoutSummary":{"grandTotal":120,"paidAmount":${120 - balance},"balanceDue":$balance,"unbilled":[]}}}""")

    private suspend fun submit(amount: String = "120", method: String = "CASH") =
        repository.checkOut("booking-1", amount, method, BigDecimal("120.00"), "USD")

    @Test fun fullPaymentAndExactRequestContract() = runBlocking {
        server.enqueue(success(0))
        val result = submit("120.00", "CARD") as CheckoutResult.Success
        assertEquals("USD", result.summary.currency)
        assertEquals(0.0, result.summary.balanceDue, 0.0)
        val request = server.takeRequest(1, TimeUnit.SECONDS)!!
        assertEquals("PATCH", request.method)
        assertEquals("/api/bookings/booking-1/check-out", request.path)
        assertEquals(json.parseToJsonElement("""{"additionalPayment":120.0,"paymentMethod":"CARD"}"""), json.parseToJsonElement(request.body.readUtf8()))
        assertEquals(1, server.requestCount)
    }

    @Test fun partialPaymentRetainsServerBalance() = runBlocking {
        server.enqueue(success(70))
        val result = submit("50", "BANK_TRANSFER") as CheckoutResult.Success
        assertEquals(70.0, result.summary.balanceDue, 0.0)
        assertEquals(50.0, result.summary.paidAmount, 0.0)
        assertTrue(server.takeRequest().body.readUtf8().contains("BANK_TRANSFER"))
    }

    @Test fun zeroPaymentIsSent() = runBlocking {
        server.enqueue(success(120))
        val result = submit("0") as CheckoutResult.Success
        assertEquals(120.0, result.summary.balanceDue, 0.0)
        assertEquals(json.parseToJsonElement("""{"additionalPayment":0.0,"paymentMethod":"CASH"}"""), json.parseToJsonElement(server.takeRequest().body.readUtf8()))
    }

    @Test fun conflictIsReturnedWithoutRetry() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"success":false,"error":"Guest must be checked in to check out"}"""))
        assertTrue(submit() is CheckoutResult.AlreadyCheckedOut)
        assertEquals(1, server.requestCount)
    }

    @Test fun forbiddenDoesNotRefreshOrReplay() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(403))
        assertEquals(CheckoutResult.NotAllowed, submit())
        assertEquals(1, server.requestCount)
        assertEquals(0, credentials.refreshCalls)
    }

    @Test fun unauthorizedRefreshesAndResendsExactlyOnce() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setResponseCode(200).setBody(freshToken))
        server.enqueue(success(0))
        credentials.refreshAction = { failed ->
            assertEquals(oldToken, failed)
            val refresh = Request.Builder().url(server.url("/api/auth/refresh")).post("{}".toRequestBody()).build()
            checkoutClient(OkHttpClient()).newCall(refresh).execute().use { if (it.isSuccessful) it.body.string() else null }
        }
        assertTrue(submit() is CheckoutResult.Success)
        assertEquals(1, credentials.refreshCalls)
        assertEquals(3, server.requestCount)
        val first = server.takeRequest()
        val refresh = server.takeRequest()
        val second = server.takeRequest()
        assertEquals("/api/auth/refresh", refresh.path)
        assertEquals("/api/bookings/booking-1/check-out", first.path)
        assertEquals(first.path, second.path)
        assertEquals("PATCH", second.method)
        assertEquals("Bearer $oldToken", first.getHeader("Authorization"))
        assertEquals("Bearer $freshToken", second.getHeader("Authorization"))
        assertEquals(first.body.readUtf8(), second.body.readUtf8())
    }

    @Test fun failedRefreshReturnsSessionExpiredWithoutResend() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setResponseCode(401))
        credentials.refreshAction = {
            val refresh = Request.Builder().url(server.url("/api/auth/refresh")).post("{}".toRequestBody()).build()
            checkoutClient(OkHttpClient()).newCall(refresh).execute().use { if (it.isSuccessful) it.body.string() else null }
        }
        assertEquals(CheckoutResult.SessionExpired, submit())
        assertEquals(1, credentials.refreshCalls)
        assertEquals(2, server.requestCount)
        assertEquals("/api/bookings/booking-1/check-out", server.takeRequest().path)
        assertEquals("/api/auth/refresh", server.takeRequest().path)
    }

    @Test fun retryableRefreshFailureDoesNotReplayRefreshOrCheckout() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setResponseCode(503).setHeader("Retry-After", "0"))
        server.enqueue(success(0))
        credentials.refreshAction = {
            val refresh = Request.Builder().url(server.url("/api/auth/refresh")).post("{}".toRequestBody()).build()
            checkoutClient(OkHttpClient()).newCall(refresh).execute().use { if (it.isSuccessful) it.body.string() else null }
        }
        assertEquals(CheckoutResult.SessionExpired, submit())
        assertEquals(1, credentials.refreshCalls)
        assertEquals(2, server.requestCount)
        assertEquals("/api/bookings/booking-1/check-out", server.takeRequest().path)
        assertEquals("/api/auth/refresh", server.takeRequest().path)
    }

    @Test fun repeated401DoesNotRefreshOrResendAgain() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setResponseCode(401))
        credentials.refreshAction = { freshToken }
        assertEquals(CheckoutResult.SessionExpired, submit())
        assertEquals(1, credentials.refreshCalls)
        assertEquals(2, server.requestCount)
    }

    @Test fun timeoutAfterResendIsUncertainAndNeverResendsAgain() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        credentials.refreshAction = { freshToken }
        assertEquals(CheckoutResult.Uncertain, submit())
        assertEquals(1, credentials.refreshCalls)
        assertEquals(2, server.requestCount)
    }

    @Test fun serverFailureAfterResendIsNotRetriedAgain() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setResponseCode(503).setHeader("Retry-After", "0"))
        server.enqueue(success(0))
        credentials.refreshAction = { freshToken }
        val result = submit()
        assertTrue(result is CheckoutResult.Failed && result.mayHaveCommitted)
        assertEquals(1, credentials.refreshCalls)
        assertEquals(2, server.requestCount)
    }

    @Test fun differentUserOrTenantNeverResends() = runBlocking {
        for (other in listOf(token(user = "u2"), token(tenant = "t2"), "malformed")) {
            credentials.token = oldToken
            credentials.refreshAction = { other }
            server.enqueue(MockResponse().setResponseCode(401))
            val before = server.requestCount
            assertEquals(CheckoutResult.SessionExpired, submit())
            assertEquals(before + 1, server.requestCount)
        }
    }

    @Test fun missingSessionDoesNotSend() = runBlocking {
        credentials.token = null
        assertEquals(CheckoutResult.SessionExpired, submit())
        assertEquals(0, server.requestCount)
        assertEquals(0, credentials.refreshCalls)
    }

    @Test fun badRequestIncludesMessage() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"success":false,"error":"Invalid payment"}"""))
        assertEquals(CheckoutResult.NotCheckedIn("Invalid payment"), submit())
    }

    @Test fun timeoutAfterRequestIsUncertainAndNotRetried() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        assertEquals(CheckoutResult.Uncertain, submit())
        assertEquals(1, server.requestCount)
        assertEquals("PATCH", server.takeRequest(1, TimeUnit.SECONDS)?.method)
    }

    @Test fun httpTimeoutIsUncertainAndNotReplayed() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(408))
        server.enqueue(success(0))
        assertEquals(CheckoutResult.Uncertain, submit())
        assertEquals(1, server.requestCount)
    }

    @Test fun retryableServerStatusIsNotReplayed() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(503).setHeader("Retry-After", "0"))
        server.enqueue(success(0))
        assertTrue(submit() is CheckoutResult.Failed)
        assertEquals(1, server.requestCount)
    }

    @Test fun redirectsAreNotFollowed() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(307).setHeader("Location", "/other"))
        server.enqueue(success(0))
        assertTrue(submit() is CheckoutResult.Failed)
        assertEquals(1, server.requestCount)
    }

    @Test fun connectionFailureBeforeSendIsFailed() = runBlocking {
        val noDns = OkHttpClient.Builder().dns { throw UnknownHostException("simulated") }.build()
        val api = Retrofit.Builder().baseUrl(server.url("/"))
            .client(checkoutClient(noDns))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build().create(CheckoutApi::class.java)
        val result = CheckoutRepository(api, json, credentials).checkOut("booking-1", "0", "CASH", BigDecimal("120"), "USD")
        assertTrue(result is CheckoutResult.Failed && !result.mayHaveCommitted)
        assertEquals(0, server.requestCount)
    }

    @Test fun serverFailureRequiresReconciliation() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"success":false,"error":"Internal error"}"""))
        val result = submit()
        assertTrue(result is CheckoutResult.Failed && result.mayHaveCommitted)
        assertEquals(1, server.requestCount)
    }

    @Test fun invalidOrMismatchedSuccessIsUncertain() = runBlocking {
        server.enqueue(MockResponse().setHeader("Content-Type", "application/json").setBody("""{"success":true,"data":{"id":"other","status":"CHECKED_OUT","checkoutSummary":{"grandTotal":120,"paidAmount":120,"balanceDue":0}}}"""))
        assertEquals(CheckoutResult.Uncertain, submit())
    }

    @Test fun validationIsExactAndRejectsInvalidValuesWithoutSending() = runBlocking {
        val due = BigDecimal("120.00")
        for (amount in listOf("0", "0.01", "120.00")) assertTrue(validateCheckout(amount, due, "CASH") is CheckoutValidation.Valid)
        for (amount in listOf("-1", "120.01", "1.001", "1.000", "NaN", "1e2", "", ".50")) assertTrue(amount, validateCheckout(amount, due, "CASH") is CheckoutValidation.Invalid)
        for (method in listOf("CASH", "CARD", "BANK_TRANSFER")) assertTrue(validateCheckout("1", due, method) is CheckoutValidation.Valid)
        assertTrue(validateCheckout("1", due, "BKASH") is CheckoutValidation.Invalid)
        assertTrue(repository.checkOut("booking-1", "121", "CASH", due, "USD") is CheckoutResult.NotCheckedIn)
        assertEquals(0, server.requestCount)
    }
}
