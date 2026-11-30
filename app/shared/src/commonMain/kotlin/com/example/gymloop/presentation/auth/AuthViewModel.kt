package com.example.gymloop.presentation.auth

import com.example.gymloop.domain.auth.AuthError
import com.example.gymloop.domain.auth.AuthGateway
import com.example.gymloop.domain.auth.AuthResult
import com.example.gymloop.domain.auth.AuthenticatedUser
import com.example.gymloop.domain.auth.Email
import com.example.gymloop.domain.auth.RawPassword
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    LOGIN,
    REGISTER,
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val authenticatedUser: AuthenticatedUser? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

class AuthStateHolder(
    private val authGateway: AuthGateway,
    private val scope: CoroutineScope,
) {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun onModeChange(mode: AuthMode) {
        _uiState.update { it.copy(mode = mode, errorMessage = null, statusMessage = null) }
    }

    fun submit() {
        val current = _uiState.value
        val email = when (val result = Email.parse(current.email)) {
            is AuthResult.Success -> result.value
            is AuthResult.Failure -> {
                _uiState.update { it.copy(errorMessage = formatError(result.error)) }
                return
            }
        }
        val password = when (val result = RawPassword.parse(current.password)) {
            is AuthResult.Success -> result.value
            is AuthResult.Failure -> {
                _uiState.update { it.copy(errorMessage = formatError(result.error)) }
                return
            }
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
        scope.launch {
            val result = when (current.mode) {
                AuthMode.REGISTER -> authGateway.register(email, password)
                AuthMode.LOGIN -> authGateway.login(email, password)
            }
            when (result) {
                is AuthResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        password = "",
                        authenticatedUser = result.value.user,
                        statusMessage = if (current.mode == AuthMode.REGISTER) {
                            "Registrierung erfolgreich. JWT aktiv."
                        } else {
                            "Anmeldung erfolgreich. JWT aktiv."
                        },
                    )
                }
                is AuthResult.Failure -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = formatError(result.error),
                    )
                }
            }
        }
    }

    fun refreshProfile() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
        scope.launch {
            when (val result = authGateway.fetchCurrentUser()) {
                is AuthResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        authenticatedUser = result.value,
                        statusMessage = "Profil erfolgreich über geschützten JWT-Endpunkt geladen.",
                    )
                }
                is AuthResult.Failure -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        authenticatedUser = if (result.error == AuthError.Unauthorized) null else it.authenticatedUser,
                        errorMessage = formatError(result.error),
                    )
                }
            }
        }
    }

    fun logout() {
        authGateway.logout()
        _uiState.update {
            AuthUiState(
                mode = AuthMode.LOGIN,
                statusMessage = "Erfolgreich abgemeldet.",
            )
        }
    }

    private fun formatError(error: AuthError): String = when (error) {
        is AuthError.InvalidEmail -> error.reason
        is AuthError.WeakPassword -> error.reason
        AuthError.EmailAlreadyRegistered -> "Diese E-Mail-Adresse ist bereits registriert."
        AuthError.InvalidCredentials -> "E-Mail oder Passwort ist ungültig."
        AuthError.Unauthorized -> "Sitzung abgelaufen oder ungültiges JWT. Bitte erneut anmelden."
        is AuthError.NetworkError -> error.message
    }
}
