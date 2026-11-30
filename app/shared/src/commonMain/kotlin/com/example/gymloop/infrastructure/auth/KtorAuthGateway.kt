package com.example.gymloop.infrastructure.auth

import com.example.gymloop.domain.auth.AuthError
import com.example.gymloop.domain.auth.AuthGateway
import com.example.gymloop.domain.auth.AuthResult
import com.example.gymloop.domain.auth.AuthSession
import com.example.gymloop.domain.auth.AuthToken
import com.example.gymloop.domain.auth.AuthenticatedUser
import com.example.gymloop.domain.auth.Email
import com.example.gymloop.domain.auth.RawPassword
import com.example.gymloop.domain.auth.TokenStorage
import com.example.gymloop.domain.auth.UserId
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess

class KtorAuthGateway(
    private val httpClient: HttpClient,
    private val tokenStorage: TokenStorage,
) : AuthGateway {

    override suspend fun register(email: Email, password: RawPassword): AuthResult<AuthSession> {
        return executeAuthCall {
            val response = httpClient.post("/api/v1/auth/register") {
                setBody(RegisterRequestDto(email = email.value, password = password.value))
            }
            handleAuthResponse(response)
        }
    }

    override suspend fun login(email: Email, password: RawPassword): AuthResult<AuthSession> {
        return executeAuthCall {
            val response = httpClient.post("/api/v1/auth/login") {
                setBody(LoginRequestDto(email = email.value, password = password.value))
            }
            handleAuthResponse(response)
        }
    }

    override suspend fun fetchCurrentUser(): AuthResult<AuthenticatedUser> {
        return executeAuthCall {
            val response = httpClient.get("/api/v1/auth/me")
            if (response.status.isSuccess()) {
                val dto = response.body<UserProfileResponseDto>()
                AuthResult.Success(
                    AuthenticatedUser(
                        id = UserId(dto.userId),
                        email = Email.of(dto.email),
                    )
                )
            } else {
                if (response.status == HttpStatusCode.Unauthorized) {
                    tokenStorage.clearToken()
                }
                AuthResult.Failure(mapErrorResponse(response))
            }
        }
    }

    override fun logout() {
        tokenStorage.clearToken()
    }

    private suspend fun handleAuthResponse(response: HttpResponse): AuthResult<AuthSession> {
        if (response.status.isSuccess()) {
            val dto = response.body<AuthResponseDto>()
            val token = AuthToken(dto.token)
            tokenStorage.saveToken(token)
            return AuthResult.Success(
                AuthSession(
                    user = AuthenticatedUser(
                        id = UserId(dto.userId),
                        email = Email.of(dto.email),
                    ),
                    token = token,
                )
            )
        }
        return AuthResult.Failure(mapErrorResponse(response))
    }

    private suspend fun mapErrorResponse(response: HttpResponse): AuthError {
        val errorDto = runCatching { response.body<ErrorResponseDto>() }.getOrNull()
        return when (errorDto?.code) {
            "INVALID_EMAIL" -> AuthError.InvalidEmail(errorDto.message)
            "WEAK_PASSWORD" -> AuthError.WeakPassword(errorDto.message)
            "EMAIL_ALREADY_REGISTERED" -> AuthError.EmailAlreadyRegistered
            "INVALID_CREDENTIALS" -> AuthError.InvalidCredentials
            "UNAUTHORIZED" -> AuthError.Unauthorized
            else -> when (response.status) {
                HttpStatusCode.Unauthorized -> AuthError.Unauthorized
                HttpStatusCode.Conflict -> AuthError.EmailAlreadyRegistered
                else -> AuthError.NetworkError(errorDto?.message ?: "HTTP ${response.status.value}")
            }
        }
    }

    private suspend fun <T> executeAuthCall(block: suspend () -> AuthResult<T>): AuthResult<T> {
        return try {
            block()
        } catch (e: Exception) {
            AuthResult.Failure(AuthError.NetworkError(e.message ?: "Verbindung zum Backend fehlgeschlagen."))
        }
    }
}
