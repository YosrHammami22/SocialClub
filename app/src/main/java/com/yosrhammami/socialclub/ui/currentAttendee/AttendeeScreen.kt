package com.yosrhammami.socialclub.ui.currentAttendee

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yosrhammami.socialclub.R
import com.yosrhammami.socialclub.domain.model.Attendee
import com.yosrhammami.socialclub.domain.model.Event
import com.yosrhammami.socialclub.domain.model.Gender
import com.yosrhammami.socialclub.domain.model.PaymentStatus
import com.yosrhammami.socialclub.domain.model.Registration
import com.yosrhammami.socialclub.domain.model.RegistrationWithEvent
import com.yosrhammami.socialclub.ui.components.AppAvatar
import com.yosrhammami.socialclub.ui.components.AppNavigationBar
import com.yosrhammami.socialclub.ui.components.AppNavigationBarItem
import com.yosrhammami.socialclub.ui.components.BodyText
import com.yosrhammami.socialclub.ui.components.ErrorText
import com.yosrhammami.socialclub.ui.components.TitleText
import com.yosrhammami.socialclub.ui.theme.SocialClubTheme
import com.yosrhammami.socialclub.ui.theme.Spacing
import com.yosrhammami.socialclub.ui.theme.preview.ThemePreviews
import com.yosrhammami.socialclub.ui.util.toPlaceholderDrawable

@Composable
fun AttendeeScreen(
    viewModel: AttendeeViewModel = hiltViewModel(),
    onEventClick: (eventId: String) -> Unit,
    onSettingsClick: () -> Unit,
    onNavigationItemClick: (AppNavigationBarItem) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AttendeeContent(
        uiState = uiState,
        onEventClick = onEventClick,
        onSettingsClick = onSettingsClick,
        onNavigationItemClick = onNavigationItemClick
    )
}

/**
 * Stateless half of [AttendeeScreen]: plain parameters, no Hilt, so previews can render it.
 */
@Composable
fun AttendeeContent(
    uiState: AttendeeUiState,
    onEventClick: (eventId: String) -> Unit,
    onSettingsClick: () -> Unit,
    onNavigationItemClick: (AppNavigationBarItem) -> Unit = {}
) {
    Scaffold(
        bottomBar = {
            // The screen only reports which item was tapped; the NavHost decides where it goes.
            AppNavigationBar(
                selectedItem = AppNavigationBarItem.Home,
                onItemClick = onNavigationItemClick
            )
        }
        // Default contentWindowInsets (system bars): innerPadding.top is the real status bar
        // height, so the header clears it on any device, unlike a fixed dp value. The bottom
        // inset is not doubled: with a bottomBar, innerPadding.bottom is the bar's height, which
        // already includes the system navigation bar inset.
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(top = Spacing.sm),
            contentAlignment = Alignment.Center
        ) {
            when (val state = uiState) {
                is AttendeeUiState.Idle, is AttendeeUiState.Loading -> {
                    CircularProgressIndicator()
                }

                is AttendeeUiState.Success -> {
                    Column(
                        Modifier.fillMaxSize()
                    ) {
                        AttendeeHeader(
                            state.attendee,
                            onSettingsClick = onSettingsClick
                        )
                        RegistrationList(
                            state.registrations,
                            onCardClick = onEventClick
                        )
                    }
                }

                is AttendeeUiState.AttendeeNotFound -> {
                    BodyText(stringResource(R.string.attendee_not_found))
                }

                is AttendeeUiState.Error -> {
                    ErrorText("Error: ${state.message}")
                }
            }
        }
    }
}

@Composable
fun AttendeeHeader(attendee: Attendee, onSettingsClick: () -> Unit) {
    val placeholder = attendee.gender.toPlaceholderDrawable()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically

    ) {
        TitleText(
            modifier = Modifier.padding(top = Spacing.xs),
            text = "Hello, ${attendee.fullName.substringBefore(" ")}"
        )
       /* Row(verticalAlignment = Alignment.CenterVertically) {
            // Entry point to Settings (and so to Logout). The avatar is the button, so it carries
            // the "Settings" name: TalkBack announces "Settings, button" with a photo or initials.
            AppAvatar(
                name = attendee.fullName,
                placeholder = placeholder,
                onClick = onSettingsClick,
                contentDescription = stringResource(R.string.settings_open)
            )
        }*/
    }
}

@ThemePreviews
@Composable
fun AttendeeScreenPreviews() {
    val attendee = Attendee(
        id = "id",
        fullName = "Jane ",
        email = "email",
        age = 29,
        prompt = "prompt",
        tags = listOf(
            "tag1",
            "tag2"
        )
    )
    AttendeeHeader(
        attendee,
        onSettingsClick = {}
    )
}

/**
 * Full screen with a list longer than the viewport, to check that the list scrolls and that its
 * last item ends above the navigation bar instead of behind it.
 */
@ThemePreviews
@Composable
fun AttendeeContentManyRegistrationsPreview() {
    val attendee = Attendee(
        id = "att_001",
        fullName = "Amira Ben Salah",
        email = "amira.bensalah@example.com",
        age = 29,
        gender = Gender.FEMALE,
        photoUrl = "https://randomuser.me/api/portraits/women/44.jpg"
    )
    val events = listOf(
        "Singles Mixer" to "8 Rue Habib Thameur, Carthage",
        "Rooftop Speed Dating" to "Avenue Habib Bourguiba, Tunis",
        "Wine & Talk Evening" to "Les Berges du Lac, Tunis",
        "Board Games Night" to "Rue de Marseille, Tunis",
        "Sunset Beach Walk" to "Plage de Gammarth, La Marsa",
        "Cooking Class Meetup" to "Rue d'Alger, Tunis",
        "Jazz Night Social" to "Sidi Bou Said",
        "Book Club Brunch" to "Rue Ibn Khaldoun, Ariana",
        "Salsa for Beginners" to "Centre Urbain Nord, Tunis",
        "Art Gallery Tour" to "Medina of Tunis",
        "Hiking Day Trip" to "Parc National de Boukornine",
        "Quiz Night" to "La Soukra, Ariana"
    )
    // One day apart from a fixed date, so the preview renders the same every time.
    val firstEventDate = 1_785_456_000_000L // 31 Jul 2026
    val dayMillis = 86_400_000L
    val registrations = events.mapIndexed { index, (name, location) ->
        val eventId = "evt_${index + 1}"
        RegistrationWithEvent(
            registration = Registration(
                id = "reg_${index + 1}",
                personId = attendee.id,
                eventId = eventId,
                paymentStatus = if (index % 3 == 0) PaymentStatus.PENDING else PaymentStatus.PAID,
                qrCode = "QR-$eventId",
                registeredAt = firstEventDate - 30 * dayMillis
            ),
            event = Event(
                id = eventId,
                name = name,
                date = firstEventDate + index * dayMillis,
                location = location
            )
        )
    }
    SocialClubTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AttendeeContent(
                uiState = AttendeeUiState.Success(attendee, registrations),
                onEventClick = {},
                onSettingsClick = {}
            )
        }
    }
}
