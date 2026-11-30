package com.example.gymloop.infrastructure.auth

import com.example.gymloop.domain.auth.AuthError
import com.example.gymloop.domain.auth.AuthResult
import com.example.gymloop.domain.auth.AuthSession
import com.example.gymloop.domain.auth.AuthToken
import com.example.gymloop.domain.auth.AuthenticatedUser
import com.example.gymloop.domain.auth.Email
import com.example.gymloop.domain.auth.RawPassword
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class KtorAuthGatewayTest {

    @Test
    fun registerStoresJwtAndAutomaticallySendsBearerHeaderOnSubsequentRequests() = runTest {
        val capturedAuthHeaders = mutableListOf<String?>()
        val engine = MockEngine { request ->
            capturedAuthHeaders += request.headers[HttpHeaders.Authorization]
            when (request.url.encodedPath) {
                "/api/v1/auth/register" -> respond(
                    content = """{"userId":"u-1","email":"athlete@gymloop.de","token":"jwt-token-123"}""",
                    status = HttpStatusCode.Created,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
                "/api/v1/auth/me" -> respond(
                    content = """{"userId":"u-1","email":"athlete@gymloop.de"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
                else -> respond("", HttpStatusCode.NotFound)
            }
        }

        val tokenStorage = InMemoryTokenStorage()
        val client = createAuthenticatedHttpClient(
            baseUrl = "http://localhost:8080",
            tokenStorage = tokenStorage,
            engine = engine,
        )
        val gateway = KtorAuthGateway(client, tokenStorage)

        val registerResult = gateway.register(
            Email.of("athlete@gymloop.de"),
            RawPassword.of("StrongPass123"),
        )
        val session = assertIs<AuthResult.Success<AuthSession>>(registerResult).value
        assertEquals(AuthToken("jwt-token-123"), session.token)
        assertEquals(AuthToken("jwt-token-123"), tokenStorage.getToken())

        val meResult = gateway.fetchCurrentUser()
        val user = assertIs<AuthResult.Success<AuthenticatedUser>>(meResult).value
        assertEquals("u-1", user.id.value)

        // First call (/register) had no token yet; second call (/me) automatically attached Bearer JWT
        assertEquals(listOf(null, "Bearer jwt-token-123"), capturedAuthHeaders)

        // Logout clears token so subsequent calls no longer attach Authorization
        gateway.logout()
        assertNull(tokenStorage.getToken())
        gateway.fetchCurrentUser()
        assertEquals(listOf(null, "Bearer jwt-token-123", null), capturedAuthHeaders)

        client.close()
    }

    @Test
    fun unauthorizedResponseClearsStoredJwt() = runTest {
        val engine = MockEngine {
            respond(
                content = """{"code":"UNAUTHORIZED","message":"Expired token"}""",
                status = HttpStatusCode.Unauthorized,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }

        val tokenStorage = InMemoryTokenStorage().apply {
            saveToken(AuthToken("expired-jwt"))
        }
        val client = createAuthenticatedHttpClient(
            baseUrl = "http://localhost:8080",
            tokenStorage = tokenStorage,
            engine = engine,
        )
        val gateway = KtorAuthGateway(client, tokenStorage)

        val result = assertIs<AuthResult.Failure>(gateway.fetchCurrentUser())
        assertEquals(AuthError.Unauthorized, result.error)
        assertNull(tokenStorage.getToken())

        client.close()
    }
}
