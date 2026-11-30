package com.example.gymloop.api.auth

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class AuthResponse(
    val userId: String,
    val email: String,
    val token: String,
)

@Serializable
data class UserProfileResponse(
    val userId: String,
    val email: String,
)

@Serializable
data class ErrorResponse(
    val code: String,
    val message: String,
)
