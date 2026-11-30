package com.example.gymloop.application.auth

import com.example.gymloop.domain.auth.AuthError
import com.example.gymloop.domain.auth.AuthResult
import com.example.gymloop.domain.auth.AuthenticatedUser
import com.example.gymloop.domain.auth.UserId
import com.example.gymloop.domain.auth.UserRepository

class GetCurrentUserUseCase(
    private val userRepository: UserRepository,
) {
    suspend operator fun invoke(userId: UserId): AuthResult<AuthenticatedUser> {
        val user = userRepository.findById(userId)
            ?: return AuthResult.Failure(AuthError.Unauthorized)
        return AuthResult.Success(AuthenticatedUser(id = user.id, email = user.email))
    }
}
