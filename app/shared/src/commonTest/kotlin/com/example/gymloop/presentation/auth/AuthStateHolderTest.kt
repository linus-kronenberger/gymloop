package com.example.gymloop.presentation.auth

import com.example.gymloop.domain.auth.AuthError
import com.example.gymloop.domain.auth.AuthGateway
import com.example.gymloop.domain.auth.AuthResult
import com.example.gymloop.domain.auth.AuthSession
import com.example.gymloop.domain.auth.AuthToken
import com.example.gymloop.domain.auth.AuthenticatedUser
import com.example.gymloop.domain.auth.Email
import com.example.gymloop.domain.auth.RawPassword
import com.example.gymloop.domain.auth.UserId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AuthStateHolderTest {

    @Test
    fun submitValidatesInputsAndCompletesRegistrationAndLogout() = runTest {
        val gateway = FakeAuthGateway()
        val holder = AuthStateHolder(gateway, this)

        holder.onModeChange(AuthMode.REGISTER)
        holder.onEmailChange("invalid")
        holder.onPasswordChange("123")
        holder.submit()
        assertNotNull(holder.uiState.value.errorMessage)
        assertNull(holder.uiState.value.authenticatedUser)

        holder.onEmailChange("athlete@gymloop.de")
        holder.onPasswordChange("StrongPass123")
        holder.submit()
        advanceUntilIdle()

        assertNull(holder.uiState.value.errorMessage)
        assertEquals(Email.of("athlete@gymloop.de"), holder.uiState.value.authenticatedUser?.email)
        assertEquals("", holder.uiState.value.password)

        holder.refreshProfile()
        advanceUntilIdle()
        assertTrue(gateway.fetchCurrentUserCalled)

        holder.logout()
        assertTrue(gateway.logoutCalled)
        assertNull(holder.uiState.value.authenticatedUser)
    }

    private class FakeAuthGateway : AuthGateway {
        var fetchCurrentUserCalled = false
        var logoutCalled = false

        override suspend fun register(email: Email, password: RawPassword): AuthResult<AuthSession> =
            AuthResult.Success(
                AuthSession(
                    user = AuthenticatedUser(UserId("u-1"), email),
                    token = AuthToken("jwt-1"),
                )
            )

        override suspend fun login(email: Email, password: RawPassword): AuthResult<AuthSession> =
            AuthResult.Failure(AuthError.InvalidCredentials)

        override suspend fun fetchCurrentUser(): AuthResult<AuthenticatedUser> {
            fetchCurrentUserCalled = true
            return AuthResult.Success(AuthenticatedUser(UserId("u-1"), Email.of("athlete@gymloop.de")))
        }

        override fun logout() {
            logoutCalled = true
        }
    }
}
