package site.resortpro.android.ui

import android.net.Uri

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextAlign
import site.resortpro.android.BuildConfig
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import site.resortpro.android.R
import site.resortpro.android.core.AppContainer
import site.resortpro.android.feature.auth.AuthViewModel
import site.resortpro.android.feature.auth.HomeKind
import site.resortpro.android.feature.auth.RolePolicy
import site.resortpro.android.feature.frontdesk.FrontDeskViewModel
import site.resortpro.android.feature.frontdesk.FrontDeskTab
import site.resortpro.android.feature.guests.GuestsViewModel
import site.resortpro.android.feature.guests.GuestDetailsViewModel
import site.resortpro.android.feature.guests.BookingDetailsViewModel
import site.resortpro.android.feature.guests.BillViewModel
import site.resortpro.android.feature.housekeeping.HousekeepingViewModel
import site.resortpro.android.feature.rooms.RoomsViewModel
import site.resortpro.android.feature.walkin.WalkInViewModel
import site.resortpro.android.feature.checkout.CheckoutReviewViewModel
import site.resortpro.android.feature.checkout.CheckoutActions
import site.resortpro.android.feature.checkout.CheckoutResult
import site.resortpro.android.feature.checkout.CheckoutReconciliation
import java.math.BigDecimal
import site.resortpro.android.ui.components.LoadingScreen

private object Route {
    const val HOME = "home"
    const val FRONT_DESK = "front-desk"
    const val ROOMS = "rooms"
    const val ROOM_DETAILS = "room/{roomId}"
    const val GUESTS = "guests"
    const val GUEST_DETAILS = "guest/{guestId}"
    const val BOOKING_DETAILS = "booking/{bookingId}"
    const val BILL = "bill/{bookingId}"
    const val CHECKOUT_REVIEW = "checkout-review/{bookingId}"
    const val PREVIEW_CHECKOUT = "preview-checkout/{bookingId}"
    const val PREVIEW_ANALYTICS = "preview-analytics"
    const val HOUSEKEEPING = "housekeeping"
    const val WALK_IN = "walk-in"
}

@Composable
fun ResortProApp(viewModel: AuthViewModel, container: AppContainer, activity: FragmentActivity) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val session = state.session

    // The lock has to re-arm when the app is put away, not only on a cold
    // start — otherwise pressing home and reopening walks straight past it.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onBackgrounded()
                Lifecycle.Event.ON_START -> viewModel.onForegrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column {
            if (BuildConfig.OFFLINE_UI_PREVIEW) Text(
                text = stringResource(R.string.offline_ui_preview_banner),
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primary).statusBarsPadding().padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
            )
            if (BuildConfig.OFFLINE_UI_PREVIEW && session != null) {
                PreviewRoleSelector(session.user.role, viewModel::selectOfflinePreviewRole)
            }
            Box(Modifier.weight(1f)) {
        when {
            state.isRestoring -> LoadingScreen("Restoring your secure session…")
            state.restoreNeedsConnection -> SessionRestoreScreen(
                onRetry = viewModel::retryRestore,
                onSignOut = viewModel::logout,
            )
            state.lockedSession != null -> {
                // Raised as soon as the locked state appears, so the usual path
                // is: open app, thumb, in. Keyed on lockPromptPending so that
                // dismissing it does not immediately raise it again, and
                // pressing Unlock does.
                if (state.lockPromptPending) {
                    // Read outside the effect: stringResource is a composable.
                    val promptTitle = stringResource(R.string.lock_prompt_title)
                    val promptSubtitle = stringResource(R.string.lock_prompt_subtitle)
                    LaunchedEffect(state.lockedSession, state.lockPromptPending) {
                        val unlocked = container.appLock.authenticate(
                            activity = activity,
                            title = promptTitle,
                            subtitle = promptSubtitle,
                        )
                        if (unlocked) viewModel.unlocked() else viewModel.lockRefused()
                    }
                }
                LockedScreen(
                    onUnlock = viewModel::retryUnlock,
                    onSignOut = viewModel::signOutFromLock,
                )
            }
            session == null -> LoginScreen(
                state = state,
                onSlugChange = viewModel::updateSlug,
                onEmailChange = viewModel::updateEmail,
                onPasswordChange = viewModel::updatePassword,
                onTogglePassword = viewModel::togglePasswordVisibility,
                onSubmit = viewModel::submitLogin,
            )
            else -> {
                key(session.user.role) {
                val navController = rememberNavController()
                var frontDeskTab by remember(session.user.id) { mutableStateOf(FrontDeskTab.ARRIVALS) }
                // Housekeeping is not a place staff navigate to — it is their
                // whole job. Their old home screen existed only to say "Open
                // Housekeeping to view and update your assigned tasks", which
                // is a signpost standing where the thing itself should be.
                val isFieldStaff = RolePolicy.homeKind(session.user.role) == HomeKind.STAFF
                val startDestination = if (isFieldStaff) Route.HOUSEKEEPING else Route.HOME
                NavHost(navController = navController, startDestination = startDestination) {
                    composable(Route.HOME) {
                        val homeDeskModel: FrontDeskViewModel? = if (RolePolicy.canViewFrontDesk(session.user.role)) {
                            viewModel(factory = FrontDeskViewModel.Factory(container.frontDeskRepository))
                        } else null
                        val homeDeskState = homeDeskModel?.state?.collectAsStateWithLifecycle()?.value
                        LaunchedEffect(homeDeskModel) { homeDeskModel?.load() }
                        HomeScreen(
                            state = state,
                            session = session,
                            onRetry = viewModel::retryHome,
                            onOpenFrontDesk = permitted(RolePolicy.canViewFrontDesk(session.user.role)) {
                                frontDeskTab = FrontDeskTab.ARRIVALS
                                navController.navigate(Route.FRONT_DESK)
                            },
                            onOpenDepartures = permitted(RolePolicy.canViewFrontDesk(session.user.role)) {
                                frontDeskTab = FrontDeskTab.DEPARTURES
                                navController.navigate(Route.FRONT_DESK)
                            },
                            frontDeskState = homeDeskState,
                            onRetryFrontDesk = { homeDeskModel?.load() },
                            onOpenGuests = permitted(RolePolicy.canViewGuests(session.user.role)) { navController.navigate(Route.GUESTS) },
                            onOpenAnalytics = permitted(BuildConfig.OFFLINE_UI_PREVIEW && RolePolicy.canViewAnalytics(session.user.role)) {
                                navController.navigate(Route.PREVIEW_ANALYTICS)
                            },
                            onOpenRooms = permitted(RolePolicy.canViewRooms(session.user.role)) {
                                navController.navigate(Route.ROOMS)
                            },
                            onOpenHousekeeping = permitted(RolePolicy.canViewHousekeeping(session.user.role)) {
                                navController.navigate(Route.HOUSEKEEPING)
                            },
                            onOpenWalkIn = permitted(RolePolicy.canCreateWalkIn(session.user.role)) {
                                navController.navigate(Route.WALK_IN)
                            },
                            onEnableAppLock = viewModel::enableAppLock,
                            onDeclineAppLock = viewModel::declineAppLock,
                            onLogout = viewModel::logout,
                        )
                    }
                    composable(Route.FRONT_DESK) {
                        if (!RolePolicy.canViewFrontDesk(session.user.role)) {
                            navController.popBackStack()
                            return@composable
                        }
                        val screenModel: FrontDeskViewModel = viewModel(
                            factory = FrontDeskViewModel.Factory(container.frontDeskRepository),
                        )
                        LaunchedEffect(screenModel, frontDeskTab) { screenModel.select(frontDeskTab) }
                        FrontDeskScreen(
                            viewModel = screenModel,
                            role = session.user.role,
                            onBack = navController::navigateUp,
                            onOpenBooking = if (RolePolicy.canViewGuests(session.user.role)) {
                                { id -> navController.navigate("booking/${Uri.encode(id)}") }
                            } else null,
                            onTabSelected = { frontDeskTab = it },
                        )
                    }
                    composable(Route.ROOMS) {
                        if (!RolePolicy.canViewRooms(session.user.role)) {
                            navController.popBackStack()
                            return@composable
                        }
                        val screenModel: RoomsViewModel = viewModel(
                            factory = RoomsViewModel.Factory(container.roomsRepository, session.tenant?.timezone),
                        )
                        RoomsScreen(screenModel, session, navController::navigateUp, viewModel::logout) { id ->
                            navController.navigate("room/${Uri.encode(id)}")
                        }
                    }
                    composable(Route.ROOM_DETAILS) { entry ->
                        if (!RolePolicy.canViewRooms(session.user.role)) { navController.popBackStack(); return@composable }
                        val roomId = entry.arguments?.getString("roomId") ?: return@composable
                        val parentEntry = remember(entry) {
                            runCatching { navController.getBackStackEntry(Route.ROOMS) }.getOrNull()
                        }
                        if (parentEntry == null) { navController.popBackStack(); return@composable }
                        val roomsModel: RoomsViewModel = viewModel(
                            viewModelStoreOwner = parentEntry,
                            factory = RoomsViewModel.Factory(container.roomsRepository, session.tenant?.timezone),
                        )
                        val roomsState by roomsModel.state.collectAsStateWithLifecycle()
                        RoomDetailsScreen(roomsState, roomId, session.user.role, navController::navigateUp)
                    }
                    composable(Route.HOUSEKEEPING) {
                        if (!RolePolicy.canViewHousekeeping(session.user.role)) {
                            navController.popBackStack()
                            return@composable
                        }
                        val screenModel: HousekeepingViewModel = viewModel(
                            factory = HousekeepingViewModel.Factory(container.housekeepingRepository),
                        )
                        HousekeepingScreen(
                            viewModel = screenModel,
                            session = session,
                            onBack = if (isFieldStaff) null else { { navController.navigateUp() } },
                            onLogout = viewModel::logout,
                        )
                    }
                    composable(Route.GUESTS) {
                        if (!RolePolicy.canViewGuests(session.user.role)) { navController.popBackStack(); return@composable }
                        val model: GuestsViewModel = viewModel(factory = GuestsViewModel.Factory(container.guestsRepository))
                        GuestsScreen(model, session.user.role, navController::navigateUp) { id -> navController.navigate("guest/${Uri.encode(id)}") }
                    }
                    composable(Route.GUEST_DETAILS) { entry ->
                        if (!RolePolicy.canViewGuests(session.user.role)) { navController.popBackStack(); return@composable }
                        val id = entry.arguments?.getString("guestId") ?: return@composable
                        val model: GuestDetailsViewModel = viewModel(factory = GuestDetailsViewModel.Factory(container.guestsRepository, id))
                        GuestDetailsScreen(model, session.user.role, navController::navigateUp) { id -> navController.navigate("booking/${Uri.encode(id)}") }
                    }
                    composable(Route.BOOKING_DETAILS) { entry ->
                        if (!RolePolicy.canViewGuests(session.user.role)) { navController.popBackStack(); return@composable }
                        val id = entry.arguments?.getString("bookingId") ?: return@composable
                        val model: BookingDetailsViewModel = viewModel(factory = BookingDetailsViewModel.Factory(container.guestsRepository, id))
                        BookingDetailsScreen(
                            model, session.user.role, navController::navigateUp, true,
                            onOpenBill = { id -> navController.navigate("bill/${Uri.encode(id)}") },
                            onOpenCheckoutPreview = if (BuildConfig.OFFLINE_UI_PREVIEW) {
                                { id -> navController.navigate("preview-checkout/${Uri.encode(id)}") }
                            } else null,
                        )
                    }
                    composable(Route.BILL) { entry ->
                        if (!RolePolicy.canViewGuests(session.user.role)) { navController.popBackStack(); return@composable }
                        val id = entry.arguments?.getString("bookingId") ?: return@composable
                        val model: BillViewModel = viewModel(factory = BillViewModel.Factory(container.guestsRepository, id))
                        val parent = remember(entry) { runCatching { navController.getBackStackEntry(Route.BOOKING_DETAILS) }.getOrNull() }
                        val bookingModel: BookingDetailsViewModel? = parent?.let {
                            viewModel(viewModelStoreOwner = it, factory = BookingDetailsViewModel.Factory(container.guestsRepository, id))
                        }
                        val bookingState = bookingModel?.state?.collectAsStateWithLifecycle()?.value
                        BillScreen(model, session.user.role, navController::navigateUp,
                            booking = bookingState?.booking?.takeIf { bookingState.loading.not() && bookingState.error == null },
                            onOpenCheckout = if (!BuildConfig.OFFLINE_UI_PREVIEW) { { navController.navigate("checkout-review/${Uri.encode(id)}"); Unit } } else null)
                    }
                    composable(Route.CHECKOUT_REVIEW) { entry ->
                        if (BuildConfig.OFFLINE_UI_PREVIEW || !RolePolicy.canViewGuests(session.user.role)) { navController.popBackStack(); return@composable }
                        val id = entry.arguments?.getString("bookingId") ?: return@composable
                        // Re-read both booking and bill; do not trust a possibly old details screen.
                        val bookingModel: BookingDetailsViewModel = viewModel(factory = BookingDetailsViewModel.Factory(container.guestsRepository, id))
                        val billModel: BillViewModel = viewModel(factory = BillViewModel.Factory(container.guestsRepository, id))
                        val bookingState by bookingModel.state.collectAsStateWithLifecycle()
                        val billState by billModel.state.collectAsStateWithLifecycle()
                        val booking = bookingState.booking
                        if (bookingState.loading || billState.loading) {
                            LoadingScreen(stringResource(R.string.checkout_loading))
                        } else if (booking == null || bookingState.error != null || !RolePolicy.canCheckOut(session.user.role, id, booking.status, billState, billIsStale = false)) {
                            Column(Modifier.padding(20.dp)) {
                                Text(stringResource(R.string.checkout_review_unavailable))
                                androidx.compose.material3.TextButton(onClick = navController::navigateUp) { Text(stringResource(R.string.action_back)) }
                            }
                        } else {
                            val review: CheckoutReviewViewModel = viewModel(factory = object : ViewModelProvider.Factory {
                                @Suppress("UNCHECKED_CAST")
                                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                    require(modelClass.isAssignableFrom(CheckoutReviewViewModel::class.java))
                                    return CheckoutReviewViewModel(booking, session.user.role, billState, false, object : CheckoutActions {
                                        override suspend fun submit(bookingId: String, amount: String, method: String, balance: BigDecimal, currency: String): CheckoutResult =
                                            container.checkoutRepository.checkOut(bookingId, amount, method, balance, currency)
                                        override suspend fun reconcile(bookingId: String): CheckoutReconciliation = container.checkoutReconciler.reconcile(bookingId)
                                    }) as T
                                }
                            })
                            CheckoutReviewScreen(review, onBack = navController::navigateUp, onDone = {
                                frontDeskTab = FrontDeskTab.IN_HOUSE
                                navController.navigate(Route.FRONT_DESK) { popUpTo(Route.HOME) { inclusive = false }; launchSingleTop = true }
                            }, onOpenBooking = {
                                val parent = runCatching { navController.getBackStackEntry(Route.BOOKING_DETAILS) }.getOrNull()
                                if (parent != null) {
                                    ViewModelProvider(parent, BookingDetailsViewModel.Factory(container.guestsRepository, id))[BookingDetailsViewModel::class.java].retry()
                                    navController.popBackStack(Route.BOOKING_DETAILS, false)
                                } else navController.navigate("booking/${Uri.encode(id)}")
                            })
                        }
                    }
                    composable(Route.PREVIEW_ANALYTICS) {
                        // The real endpoint currently uses requireAuth without a financial-role gate.
                        // Do not connect real analytics until server-side authorization is enforced.
                        if (!BuildConfig.OFFLINE_UI_PREVIEW || !RolePolicy.canViewAnalytics(session.user.role)) {
                            navController.popBackStack()
                            return@composable
                        }
                        PreviewAnalyticsScreen(session.user.role, navController::navigateUp)
                    }
                    composable(Route.PREVIEW_CHECKOUT) { entry ->
                        if (!BuildConfig.OFFLINE_UI_PREVIEW || !RolePolicy.canViewGuests(session.user.role)) {
                            navController.popBackStack()
                            return@composable
                        }
                        val id = entry.arguments?.getString("bookingId") ?: return@composable
                        PreviewCheckoutScreen(id, session.user.role, navController::navigateUp)
                    }
                    composable(Route.WALK_IN) {
                        if (!RolePolicy.canCreateWalkIn(session.user.role)) {
                            navController.popBackStack()
                            return@composable
                        }
                        val screenModel: WalkInViewModel = viewModel(
                            factory = WalkInViewModel.Factory(container.walkInRepository, session.tenant?.timezone),
                        )
                        WalkInScreen(screenModel, session, navController::navigateUp, viewModel::logout)
                    }
                }
                }
            }
        }
            }
        }
    }
}

private fun permitted(allowed: Boolean, action: () -> Unit): (() -> Unit)? =
    action.takeIf { allowed }
