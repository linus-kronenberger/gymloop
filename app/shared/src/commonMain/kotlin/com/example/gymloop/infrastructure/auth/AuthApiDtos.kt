package com.example.gymloop.infrastructure.auth

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequestDto(
    val email: String,
    val password: String,
)

@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String,
)

@Serializable
data class AuthResponseDto(
    val userId: String,
    val email: String,
    val token: String,
)

@Serializable
data class UserProfileResponseDto(
    val userId: String,
    val email: String,
)

@Serializable
data class ErrorResponseDto(
    val code: String = "UNKNOWN",
    val message: String = "Unbekannter Fehler.",
)
