package site.resortpro.android.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.HttpUrl.Companion.toHttpUrl
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import site.resortpro.android.BuildConfig
import site.resortpro.android.core.network.OfflinePreviewInterceptor
import site.resortpro.android.core.network.AuthApi
import site.resortpro.android.core.network.AuthHeaderInterceptor
import site.resortpro.android.core.network.RefreshCoordinator
import site.resortpro.android.core.network.SessionAuthenticator
import site.resortpro.android.core.database.ResortProDatabase
import site.resortpro.android.core.security.AppLock
import site.resortpro.android.core.security.LastResortStore
import site.resortpro.android.core.security.SecureRefreshCookieJar
import site.resortpro.android.core.security.SessionStore
import site.resortpro.android.feature.auth.AuthRepository
import site.resortpro.android.feature.auth.SessionRenewalWorker
import site.resortpro.android.feature.frontdesk.FrontDeskRepository
import site.resortpro.android.feature.rooms.RoomsRepository
import site.resortpro.android.feature.housekeeping.HousekeepingRepository
import site.resortpro.android.feature.housekeeping.HousekeepingSyncWorker
import site.resortpro.android.feature.guests.GuestsRepository
import site.resortpro.android.feature.walkin.WalkInRepository
import site.resortpro.android.core.network.CheckoutApi
import site.resortpro.android.core.network.checkoutClient
import site.resortpro.android.feature.checkout.CheckoutRepository
import site.resortpro.android.feature.checkout.CheckoutCredentials
import site.resortpro.android.feature.checkout.CheckoutReconciler
import site.resortpro.android.feature.checkout.sameCheckoutIdentity

class AppContainer(context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    private val sessionStore = SessionStore()
    private val cookieJar = SecureRefreshCookieJar(context, json)

    /** Which resort was last signed into — see LastResortStore for why it is separate. */
    val lastResortStore = LastResortStore(context)

    /** Guards resuming a session — see AppLock. */
    val appLock = AppLock(context)
    private val baseUrl = BuildConfig.API_BASE_URL.toHttpUrl()
    private val database = ResortProDatabase.create(context)

    private val refreshClient = OkHttpClient.Builder()
        .apply { if (BuildConfig.OFFLINE_UI_PREVIEW) addInterceptor(OfflinePreviewInterceptor()) }
        .cookieJar(cookieJar)
        .build()

    private val refreshCoordinator = RefreshCoordinator(
        client = refreshClient,
        baseUrl = baseUrl,
        json = json,
        sessionStore = sessionStore,
        cookieJar = cookieJar,
    )

    private val authenticatedClient = refreshClient.newBuilder()
        .addInterceptor(AuthHeaderInterceptor(sessionStore))
        .authenticator(SessionAuthenticator(sessionStore, refreshCoordinator))
        .build()

    private val authApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(authenticatedClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(AuthApi::class.java)

    // Checkout must never be replayed by OkHttp, redirects or the authenticator.
    private val checkoutTransport = checkoutClient(refreshClient)
    private val checkoutApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(checkoutTransport)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(CheckoutApi::class.java)

    val checkoutRepository = CheckoutRepository(checkoutApi, json, object : CheckoutCredentials {
        override fun accessToken(): String? = sessionStore.accessToken()
        override suspend fun refresh(failedToken: String): String? = withContext(Dispatchers.IO) {
            // Fail closed if another login changed the session during this request.
            if (sessionStore.accessToken() != failedToken) return@withContext null
            refreshCoordinator.refreshToken(failedToken, checkoutTransport)?.takeIf {
                sessionStore.accessToken() == it && sameCheckoutIdentity(failedToken, it)
            }
        }
    })

    val authRepository = AuthRepository(
        api = authApi,
        baseUrl = baseUrl,
        json = json,
        sessionStore = sessionStore,
        cookieJar = cookieJar,
        refreshCoordinator = refreshCoordinator,
        cacheDao = database.cacheDao(),
        scheduleRenewal = { SessionRenewalWorker.schedule(context) },
        cancelRenewal = { SessionRenewalWorker.cancel(context) },
    )

    val frontDeskRepository = FrontDeskRepository(authApi)

    val roomsRepository = RoomsRepository(
        api = authApi,
        json = json,
        cacheDao = database.cacheDao(),
    )

    val guestsRepository = GuestsRepository(authApi)
    val checkoutReconciler = CheckoutReconciler(guestsRepository::booking)

    val housekeepingRepository = HousekeepingRepository(
        api = authApi,
        json = json,
        cacheDao = database.cacheDao(),
        outboxDao = database.housekeepingOutboxDao(),
        scheduleOutbox = { HousekeepingSyncWorker.enqueue(context) },
    )

    val walkInRepository = WalkInRepository(
        api = authApi,
        json = json,
    )
}
