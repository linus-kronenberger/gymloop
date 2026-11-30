package com.example.gymloop.domain.auth

sealed interface AuthError {
    data class InvalidEmail(val reason: String) : AuthError
    data class WeakPassword(val reason: String) : AuthError
    data object EmailAlreadyRegistered : AuthError
    data object InvalidCredentials : AuthError
    data object Unauthorized : AuthError
    data class NetworkError(val message: String) : AuthError
}

sealed interface AuthResult<out T> {
    data class Success<T>(val value: T) : AuthResult<T>
    data class Failure(val error: AuthError) : AuthResult<Nothing>
}
