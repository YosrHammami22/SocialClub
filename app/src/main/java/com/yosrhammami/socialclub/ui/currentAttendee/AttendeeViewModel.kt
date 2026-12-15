package com.yosrhammami.socialclub.ui.currentAttendee

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yosrhammami.socialclub.core.util.Logger
import com.yosrhammami.socialclub.data.session.SessionManager
import com.yosrhammami.socialclub.domain.model.AttendeeWithRegistrationsResult
import com.yosrhammami.socialclub.domain.usecase.GetAttendeeWithRegistrationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class AttendeeViewModel @Inject constructor(
    private val getAttendeeWithRegistrationsUseCase: GetAttendeeWithRegistrationsUseCase,
    private val sessionManager: SessionManager,
    private val logger: Logger,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val email: String = checkNotNull(savedStateHandle["email"])
    private val _uiState = MutableStateFlow<AttendeeUiState>(AttendeeUiState.Idle)
    val uiState: StateFlow<AttendeeUiState> = _uiState.asStateFlow()
    init {
        logger.d("AttendeeViewModel: init email $email")
        loadAttendee(email)
    }

    private fun loadAttendee(email: String) {
        viewModelScope.launch {
            _uiState.value = AttendeeUiState.Loading
            try {
                when (val result = getAttendeeWithRegistrationsUseCase(email)) {
                    is AttendeeWithRegistrationsResult.Found -> {
                        /* sets the session once loaded successfully
                        App-flow/UI-context-dependent side effects belongs in the ViewModel
                        (e.g., "loading the attendee on THIS screen means logging them in" —
                        that's true only in this specific screen's context, not an inherent
                        property of "fetching an attendee")*/
                        sessionManager.setCurrentAttendee(result.attendee)
                        _uiState.value =
                            AttendeeUiState.Success(
                                attendee = result.attendee,
                                registrations = result.registrations
                            )
                    }

                    is AttendeeWithRegistrationsResult.AttendeeNotFound ->
                        _uiState.value =
                            AttendeeUiState.AttendeeNotFound
                }
            } catch (e: Exception) {
                logger.e(
                    "AttendeeViewModel loadAttendee : Error loading attendee",
                    e
                )
                _uiState.value = AttendeeUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
