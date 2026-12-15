package com.yosrhammami.socialclub.ui.navigation

import HomeScreen
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.yosrhammami.socialclub.R
import com.yosrhammami.socialclub.core.util.Logger
import com.yosrhammami.socialclub.ui.chat.ChatScreen // ← NOUVEAU
import com.yosrhammami.socialclub.ui.components.AppNavigationBarItem
import com.yosrhammami.socialclub.ui.createPassword.CreatePasswordScreen
import com.yosrhammami.socialclub.ui.currentAttendee.AttendeeScreen
import com.yosrhammami.socialclub.ui.guestDetail.AttendeeDetailScreen
import com.yosrhammami.socialclub.ui.guestList.EventAttendeesScreen
import com.yosrhammami.socialclub.ui.peopleList.PeopleListScreen
import com.yosrhammami.socialclub.ui.personDetail.PersonDetailScreen
import com.yosrhammami.socialclub.ui.settings.SettingsScreen
import com.yosrhammami.socialclub.ui.signIn.SignInScreen

@Composable
fun AppNavHost(
    logger: Logger,
    // Obtained here, outside the NavHost, so it's scoped to the Activity and outlives every screen.
    authObserver: AuthObserverViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val sessionExpiredMessage = stringResource(R.string.session_expired)

    // Every way of being logged out lands here (spec AC1, AC6, AC7). The snackbar lives above the
    // NavHost, so it survives the navigation that destroys the screen the user was on.
    LaunchedEffect(authObserver) {
        authObserver.navigation.collect { navigation ->
            if (navigation is AuthNavigation.ToSignIn) {
                logger.d("Logged out (sessionExpired=${navigation.showSessionExpired}) -> Home")
                navController.navigateToHomeClearingBackStack()
                if (navigation.showSessionExpired) {
                    snackbarHostState.showSnackbar(sessionExpiredMessage)
                }
            }
        }
    }

    // Logs every screen change, in one place
    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            logger.d("Navigation -> ${destination.route}")
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            composable<HomeRoute> {
                // The NavHost only maps outcomes to routes; which outcome applies (session or not)
                // is decided in CheckFirstConnectionUseCase, where it is unit-tested.
                HomeScreen(
                    onValidEmail = { email ->
                        navController.navigateToAttendeeClearingBackStack(email)
                    },
                    onSignInRequired = { email ->
                        navController.navigate(SignInRoute(email = email)) {
                            launchSingleTop = true
                        }
                    },
                    onFirstConnection = { attendeeId, email ->
                        navController.navigate(
                            CreatePasswordRoute(attendeeId = attendeeId, email = email)
                        ) {
                            launchSingleTop = true
                        }
                    },
                    onGetFromApiClick = {
                        navController.navigate(PeopleListRoute)
                    }
                )
            }
            composable<AttendeeRoute> { backStackEntry ->
                val route: AttendeeRoute = backStackEntry.toRoute()
                AttendeeScreen(
                    onEventClick = { eventId ->
                        navController.navigate(EventAttendeesRoute(eventId = eventId))
                    },
                    onSettingsClick = {
                        navController.navigate(SettingsRoute) { launchSingleTop = true }
                    },
                    onNavigationItemClick = { item ->
                        // Exhaustive on purpose (no else): a new bar item won't compile until
                        // it is handled here.
                        when (item) {
                            AppNavigationBarItem.Profile ->
                                navController.navigate(SettingsRoute) { launchSingleTop = true }

                            AppNavigationBarItem.Home, AppNavigationBarItem.Messages ->
                                Unit // not wired yet
                        }
                    }
                )
            }
            composable<SettingsRoute> {
                // No Back button (AC8): the device's Back or the bar's Home tab leaves Settings,
                // and after logout the auth observer above navigates.
                SettingsScreen(
                    onNavigationItemClick = { item ->
                        when (item) {
                            // Pop, not navigate(AttendeeRoute): returns to the existing screen,
                            // with no duplicate on the stack and no email to pass again.
                            AppNavigationBarItem.Home ->
                                navController.popBackStack<AttendeeRoute>(inclusive = false)

                            AppNavigationBarItem.Profile -> Unit

                            // already on Settings
                            AppNavigationBarItem.Messages -> Unit // not wired yet
                        }
                    }
                )
            }
            composable<CreatePasswordRoute> {
                CreatePasswordScreen(onAccountCreated = { email ->
                    // Once identified, Back closes the app: no return to Home or this form
                    // (spec AC9).
                    navController.navigateToAttendeeClearingBackStack(email)
                }) // attendeeId + email come automatically via SavedStateHandle
            }
            composable<SignInRoute> {
                SignInScreen(onSignedIn = { email ->
                    // Same as CreatePassword: Back from the attendee screen closes the app
                    // (spec AC9).
                    navController.navigateToAttendeeClearingBackStack(email)
                }) // email comes automatically via SavedStateHandle
            }
            composable<EventAttendeesRoute> {
                EventAttendeesScreen(
                    onGuestClick = { guestId ->
                        navController.navigate(AttendeeDetailRoute(attendeeId = guestId))
                    },
                    onBackClick = { navController.popBackStack() }
                ) // eventId comes automatically via SavedStateHandle
            }
            // ← MODIFIÉ (bloc remis)
            composable<AttendeeDetailRoute> {
                AttendeeDetailScreen(
                    onBackClick = { navController.popBackStack() },
                    // receiverUid must be the attendee's authUid (not attendeeId): the conversation
                    // id is built from auth UIDs, like the ContactRequest id.
                    onMessageClick = { receiverUid, receiverName, receiverPhotoUrl ->
                        navController.navigate(
                            ChatRoute(
                                receiverUid = receiverUid,
                                receiverName = receiverName,
                                receiverPhotoUrl = receiverPhotoUrl
                            )
                        ) { launchSingleTop = true }
                    }
                )
            }
            // ← NOUVEAU
            composable<ChatRoute> {
                ChatScreen(onBack = { navController.popBackStack() })
                // receiverUid, receiverName, receiverPhotoUrl come automatically via
                // SavedStateHandle
            }
            composable<PeopleListRoute> {
                PeopleListScreen(onPersonClick = { personId ->
                    navController.navigate(PersonDetailRoute(personId))
                })
            }
            composable<PersonDetailRoute> { backStackEntry ->
                val route: PersonDetailRoute = backStackEntry.toRoute()
                PersonDetailScreen(personId = route.personId) // <- explicit, visible value
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
        )
    }
}
