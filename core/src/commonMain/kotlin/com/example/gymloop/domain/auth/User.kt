package com.example.gymloop.domain.auth

data class User(
    val id: UserId,
    val email: Email,
    val passwordHash: PasswordHash,
)

data class AuthenticatedUser(
    val id: UserId,
    val email: Email,
)

data class AuthSession(
    val user: AuthenticatedUser,
    val token: AuthToken,
)
