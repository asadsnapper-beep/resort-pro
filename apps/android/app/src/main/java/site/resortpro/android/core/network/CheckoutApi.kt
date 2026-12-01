package site.resortpro.android.core.network

import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.serialization.Serializable
import okhttp3.Authenticator
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okio.BufferedSink
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Tag

@Serializable
data class CheckoutRequest(val additionalPayment: Double, val paymentMethod: String)

@Serializable
data class CheckoutResponse(val id: String, val status: String, val checkoutSummary: CheckoutSummaryDto)

// The server does not return currency here. Use the currency from the bill being settled.
@Serializable
data class CheckoutSummaryDto(
    @Serializable(with = FlexibleDoubleSerializer::class) val grandTotal: Double,
    @Serializable(with = FlexibleDoubleSerializer::class) val paidAmount: Double,
    @Serializable(with = FlexibleDoubleSerializer::class) val balanceDue: Double,
)

class CheckoutAttempt {
    internal val mayHaveBeenSent = AtomicBoolean(false)
}

interface CheckoutApi {
    @PATCH("api/bookings/{id}/check-out")
    suspend fun checkOut(
        @Path("id") bookingId: String,
        @Body request: CheckoutRequest,
        @Header("Authorization") authorization: String,
        @Tag attempt: CheckoutAttempt,
    ): Response<ApiEnvelope<CheckoutResponse>>
}

/** Dedicated client: a checkout write must never be replayed automatically. */
fun checkoutClient(base: OkHttpClient): OkHttpClient = base.newBuilder()
    .retryOnConnectionFailure(false)
    .followRedirects(false)
    .followSslRedirects(false)
    .authenticator(Authenticator.NONE)
    .proxyAuthenticator(Authenticator.NONE)
    .eventListenerFactory {
        object : EventListener() {
            override fun requestHeadersStart(call: Call) {
                // Conservative: once writing can begin we cannot prove the server did not commit.
                call.request().tag(CheckoutAttempt::class.java)?.mayHaveBeenSent?.set(true)
            }
        }
    }
    .addInterceptor { chain ->
        val request = chain.request()
        val body = requireNotNull(request.body)
        // Also prevents OkHttp's HTTP follow-up retries (e.g. 408 / 503).
        val oneShot = object : RequestBody() {
            override fun contentType(): MediaType? = body.contentType()
            override fun contentLength(): Long = body.contentLength()
            override fun isOneShot(): Boolean = true
            override fun writeTo(sink: BufferedSink) = body.writeTo(sink)
        }
        chain.proceed(request.newBuilder().method(request.method, oneShot).build())
    }
    .build()
