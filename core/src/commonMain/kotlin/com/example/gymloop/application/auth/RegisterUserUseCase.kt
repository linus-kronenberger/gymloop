package com.example.gymloop.application.auth

import com.example.gymloop.domain.auth.AuthError
import com.example.gymloop.domain.auth.AuthResult
import com.example.gymloop.domain.auth.AuthSession
import com.example.gymloop.domain.auth.AuthenticatedUser
import com.example.gymloop.domain.auth.Email
import com.example.gymloop.domain.auth.PasswordHasher
import com.example.gymloop.domain.auth.RawPassword
import com.example.gymloop.domain.auth.TokenProvider
import com.example.gymloop.domain.auth.User
import com.example.gymloop.domain.auth.UserIdGenerator
import com.example.gymloop.domain.auth.UserRepository

class RegisterUserUseCase(
    private val userRepository: UserRepository,
    private val passwordHasher: PasswordHasher,
    private val tokenProvider: TokenProvider,
    private val userIdGenerator: UserIdGenerator,
) {
    suspend operator fun invoke(rawEmail: String, rawPassword: String): AuthResult<AuthSession> {
        val email = when (val result = Email.parse(rawEmail)) {
            is AuthResult.Success -> result.value
            is AuthResult.Failure -> return result
        }
        val password = when (val result = RawPassword.parse(rawPassword)) {
            is AuthResult.Success -> result.value
            is AuthResult.Failure -> return result
        }

        if (userRepository.findByEmail(email) != null) {
            return AuthResult.Failure(AuthError.EmailAlreadyRegistered)
        }

        val user = User(
            id = userIdGenerator.nextId(),
            email = email,
            passwordHash = passwordHasher.hash(password),
        )
        val savedUser = userRepository.save(user)
        val token = tokenProvider.generateToken(savedUser)

        return AuthResult.Success(
            AuthSession(
                user = AuthenticatedUser(id = savedUser.id, email = savedUser.email),
                token = token,
            )
        )
    }
}
