package com.yosrhammami.socialclub.ui.guestDetail
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yosrhammami.socialclub.R
import com.yosrhammami.socialclub.domain.model.Attendee
import com.yosrhammami.socialclub.domain.model.ContactRequestButtonState
import com.yosrhammami.socialclub.domain.model.ContactRequestStatus
import com.yosrhammami.socialclub.ui.components.AppAvatar
import com.yosrhammami.socialclub.ui.components.AppPrimaryButton
import com.yosrhammami.socialclub.ui.components.AppSecondaryButton
import com.yosrhammami.socialclub.ui.components.AppTopBar
import com.yosrhammami.socialclub.ui.components.BodyText
import com.yosrhammami.socialclub.ui.components.CaptionText
import com.yosrhammami.socialclub.ui.components.ErrorText
import com.yosrhammami.socialclub.ui.components.LabelText
import com.yosrhammami.socialclub.ui.components.TitleText
import com.yosrhammami.socialclub.ui.theme.SocialClubTheme
import com.yosrhammami.socialclub.ui.theme.Spacing
import com.yosrhammami.socialclub.ui.theme.preview.ThemePreviews

// Stateful — used by navigation, connects to the real ViewModel
@Composable
fun AttendeeDetailScreen(
    onBackClick: () -> Unit,
    onMessageClick: (receiverUid: String, receiverName: String, receiverPhotoUrl: String?) -> Unit,
    viewModel: AttendeeDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.errorEvent.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
    AttendeeDetailContent(
        uiState = uiState,
        onSendRequestClick = viewModel::onSendRequestClick,
        onRespondToRequest = viewModel::updateContactRequest,
        // ← MODIFIÉ: the Message button only exists in Success + Accepted, so the attendee is
        // loaded.
        // authUid (not id): the conversation id is built from auth UIDs, like the ContactRequest
        // id.
        // Blank photoUrl → null, so the chat avatar falls back to initials.
        onMessageClick = {
            (uiState as? AttendeeDetailUiState.Success)?.guestAttendee?.let { attendee ->
                onMessageClick(
                    attendee.authUid,
                    attendee.fullName,
                    attendee.photoUrl.ifBlank { null }
                )
            }
        },
        onBackClick = onBackClick
    )
}

// Stateless — pure UI, previewable, no ViewModel/Hilt involved
@Composable
fun AttendeeDetailContent(
    uiState: AttendeeDetailUiState,
    onSendRequestClick: () -> Unit,
    onRespondToRequest: (ContactRequestStatus) -> Unit,
    onMessageClick: () -> Unit,
    onBackClick: (() -> Unit)? = null
) {
    Column(Modifier.fillMaxSize()) {
        // Back only, no title: the guest's name is already the large title under the avatar,
        // repeating it in the bar would just be noise. Outside the Crossfade so it never fades.
        AppTopBar(title = "", onBackClick = onBackClick)
        Crossfade(
            targetState = uiState,
            modifier = Modifier.weight(1f),
            label = "guest detail"
        ) { state ->
            when (state) {
                is AttendeeDetailUiState.Loading -> {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is AttendeeDetailUiState.Success -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(Spacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppAvatar(
                            name = state.guestAttendee.fullName,
                            photoUrl = state.guestAttendee.photoUrl,
                            size = 120.dp
                        )

                        Spacer(Modifier.height(Spacing.md))

                        TitleText(
                            text = state.guestAttendee.fullName,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(Spacing.xs))

                        // CaptionText(text = state.guestAttendee.email)

                        Spacer(Modifier.height(Spacing.lg))

                        HorizontalDivider(modifier = Modifier.fillMaxWidth())

                        Spacer(Modifier.height(Spacing.lg))

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start
                        ) {
                            LabelText(text = "About")
                            Spacer(Modifier.height(Spacing.xs))
                            BodyText(text = state.guestAttendee.prompt)

                            if (state.guestAttendee.tags.isNotEmpty()) {
                                Spacer(Modifier.height(Spacing.md))
                                LabelText(text = "Tags")
                                Spacer(Modifier.height(Spacing.xs))
                                TagRow(tags = state.guestAttendee.tags)
                            }
                        }

                        Spacer(Modifier.height(Spacing.lg))
                        ContactActionButtons(
                            contactButtonState = state.contactButtonState,
                            guestName = state.guestAttendee.fullName,
                            onClick = onSendRequestClick,
                            onClickListener = onRespondToRequest,
                            onMessageClick = onMessageClick
                        )
                    }
                }

                is AttendeeDetailUiState.Error -> {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        ErrorText(state.message)
                    }
                }

                AttendeeDetailUiState.AttendeeNotFound -> {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        BodyText("Attendee not found")
                    }
                }

                AttendeeDetailUiState.Idle -> {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagRow(tags: List<String>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        tags.forEach { tag ->
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                CaptionText(
                    text = tag,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(
                        horizontal = Spacing.sm,
                        vertical = 4.dp
                    )
                )
            }
        }
    }
}

@Composable
private fun ContactActionButtons(
    contactButtonState: ContactRequestButtonState,
    guestName: String,
    onClick: () -> Unit,
    onClickListener: (ContactRequestStatus) -> Unit,
    onMessageClick: () -> Unit
) {
    when (contactButtonState) {
        ContactRequestButtonState.NoRequest -> {
            AppPrimaryButton(
                text = stringResource(id = R.string.contact_request_send),
                onClick = onClick,
                modifier = Modifier.fillMaxWidth()
            )
        }

        ContactRequestButtonState.PendingSender -> {
            AppPrimaryButton(
                text = stringResource(id = R.string.contact_request_pending),
                onClick = onClick,
                enabled = false,
                modifier = Modifier.fillMaxWidth()
            )
        }

        ContactRequestButtonState.PendingReceiver -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                AppPrimaryButton(
                    text = stringResource(id = R.string.contact_request_confirm),
                    onClick = { onClickListener(ContactRequestStatus.ACCEPTED) },
                    modifier = Modifier.fillMaxWidth()
                )
                AppSecondaryButton(
                    text = stringResource(id = R.string.contact_request_delete),
                    onClick = { onClickListener(ContactRequestStatus.DECLINED) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        ContactRequestButtonState.Accepted -> {
            // Messaging is only offered once both sides accepted: the contact request is the
            // consent gate, so the button simply doesn't exist in any other state (not disabled).
            val messageDescription =
                stringResource(R.string.chat_message_button_description, guestName)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                BodyText(text = stringResource(id = R.string.contact_request_accepted))
                // "Message" alone is ambiguous for a screen reader user who landed here
                // mid-flow, so TalkBack announces who the message goes to.
                AppPrimaryButton(
                    text = stringResource(id = R.string.chat_message_button),
                    onClick = onMessageClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = messageDescription }
                )
            }
        }

        ContactRequestButtonState.GuestHasNoAccount -> {
            BodyText(text = stringResource(id = R.string.contact_request_guest_has_no_account))
        }

        ContactRequestButtonState.Unknown, ContactRequestButtonState.Declined -> {
            // nothing shown
        }
    }
}

// ---------- Previews ----------

@ThemePreviews
@Composable
fun AttendeeDetailSuccessPreview() {
    SocialClubTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AttendeeDetailContent(
                uiState = AttendeeDetailUiState.Success(
                    guestAttendee = Attendee(
                        id = "1",
                        fullName = "Jane Doe",
                        email = "jane@test.com",
                        photoUrl = "https://randomuser.me/api/portraits/women/44.jpg",
                        prompt = "Android developer who loves hiking, board games, " +
                            "and building side projects on weekends.",
                        tags = listOf("android", "hiking", "boardgames", "kotlin"),
                        age = 22
                    ),
                    contactButtonState = ContactRequestButtonState.NoRequest
                ),
                onSendRequestClick = {},
                onRespondToRequest = {},
                onMessageClick = {},
                onBackClick = {}
            )
        }
    }
}

@ThemePreviews
@Composable
fun AttendeeDetailAcceptedPreview() {
    SocialClubTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AttendeeDetailContent(
                uiState = AttendeeDetailUiState.Success(
                    guestAttendee = Attendee(
                        id = "4",
                        fullName = "Lucas Bernard",
                        email = "lucas.bernard@example.com",
                        photoUrl = "https://randomuser.me/api/portraits/men/32.jpg",
                        age = 29,
                        prompt = "Backend engineer by day, amateur jazz pianist by night. " +
                            "Ask me about sourdough.",
                        tags = listOf("kotlin", "jazz", "cooking"),
                        authUid = "lucasAuthUid123"
                    ),
                    contactButtonState = ContactRequestButtonState.Accepted
                ),
                onSendRequestClick = {},
                onRespondToRequest = {},
                onMessageClick = {},
                onBackClick = {}
            )
        }
    }
}

@ThemePreviews
@Composable
fun AttendeeDetailNoTagsPreview() {
    SocialClubTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AttendeeDetailContent(
                uiState = AttendeeDetailUiState.Success(
                    guestAttendee = Attendee(
                        id = "2",
                        fullName = "John Smith",
                        email = "john@test.com",
                        photoUrl = "",
                        age = 22,
                        prompt = "New here, excited to meet people!",
                        tags = emptyList()
                    ),
                    contactButtonState = ContactRequestButtonState.PendingReceiver
                ),
                onSendRequestClick = {},
                onRespondToRequest = {},
                onMessageClick = {},
                onBackClick = {}
            )
        }
    }
}

@ThemePreviews
@Composable
fun AttendeeDetailGuestHasNoAccountPreview() {
    SocialClubTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AttendeeDetailContent(
                uiState = AttendeeDetailUiState.Success(
                    guestAttendee = Attendee(
                        id = "3",
                        fullName = "Camille Martin",
                        email = "camille.martin@example.com",
                        photoUrl = "https://randomuser.me/api/portraits/women/68.jpg",
                        age = 27,
                        prompt = "UX designer, coffee snob, always up for a museum visit.",
                        tags = listOf("design", "coffee", "art")
                    ),
                    contactButtonState = ContactRequestButtonState.GuestHasNoAccount
                ),
                onSendRequestClick = {},
                onRespondToRequest = {},
                onMessageClick = {},
                onBackClick = {}
            )
        }
    }
}

@ThemePreviews
@Composable
fun AttendeeDetailLoadingPreview() {
    SocialClubTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AttendeeDetailContent(
                uiState = AttendeeDetailUiState.Loading,
                onSendRequestClick = {},
                onRespondToRequest = {},
                onMessageClick = {},
                onBackClick = {}
            )
        }
    }
}

@ThemePreviews
@Composable
fun AttendeeDetailErrorPreview() {
    SocialClubTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AttendeeDetailContent(
                uiState = AttendeeDetailUiState.Error("Network error"),
                onSendRequestClick = {},
                onRespondToRequest = {},
                onMessageClick = {},
                onBackClick = {}
            )
        }
    }
}

@ThemePreviews
@Composable
fun AttendeeDetailNotFoundPreview() {
    SocialClubTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AttendeeDetailContent(
                uiState = AttendeeDetailUiState.AttendeeNotFound,
                onSendRequestClick = {},
                onRespondToRequest = {},
                onMessageClick = {},
                onBackClick = {}
            )
        }
    }
}
