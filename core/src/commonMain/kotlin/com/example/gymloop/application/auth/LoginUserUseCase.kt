package com.example.gymloop.application.auth

import com.example.gymloop.domain.auth.AuthError
import com.example.gymloop.domain.auth.AuthResult
import com.example.gymloop.domain.auth.AuthSession
import com.example.gymloop.domain.auth.AuthenticatedUser
import com.example.gymloop.domain.auth.Email
import com.example.gymloop.domain.auth.PasswordHasher
import com.example.gymloop.domain.auth.RawPassword
import com.example.gymloop.domain.auth.TokenProvider
import com.example.gymloop.domain.auth.UserRepository

class LoginUserUseCase(
    private val userRepository: UserRepository,
    private val passwordHasher: PasswordHasher,
    private val tokenProvider: TokenProvider,
) {
    suspend operator fun invoke(rawEmail: String, rawPassword: String): AuthResult<AuthSession> {
        val email = when (val result = Email.parse(rawEmail)) {
            is AuthResult.Success -> result.value
            is AuthResult.Failure -> return AuthResult.Failure(AuthError.InvalidCredentials)
        }
        val password = when (val result = RawPassword.parse(rawPassword)) {
            is AuthResult.Success -> result.value
            is AuthResult.Failure -> return AuthResult.Failure(AuthError.InvalidCredentials)
        }

        val user = userRepository.findByEmail(email)
            ?: return AuthResult.Failure(AuthError.InvalidCredentials)

        if (!passwordHasher.verify(password, user.passwordHash)) {
            return AuthResult.Failure(AuthError.InvalidCredentials)
        }

        val token = tokenProvider.generateToken(user)
        return AuthResult.Success(
            AuthSession(
                user = AuthenticatedUser(id = user.id, email = user.email),
                token = token,
            )
        )
    }
}
