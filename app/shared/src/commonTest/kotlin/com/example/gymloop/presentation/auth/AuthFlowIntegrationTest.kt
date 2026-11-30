package com.example.gymloop.presentation.auth

import com.example.gymloop.infrastructure.auth.InMemoryTokenStorage
import com.example.gymloop.infrastructure.auth.KtorAuthGateway
import com.example.gymloop.infrastructure.auth.createAuthenticatedHttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AuthFlowIntegrationTest {

    @Test
    fun registerStoresJwtAttachesBearerHeaderAndLogoutClearsSession() = runTest {
        var lastAuthHeaderOnMe: String? = null
        val tokenStorage = InMemoryTokenStorage()

        val engine = MockEngine { request ->
            when {
                request.method == HttpMethod.Post && request.url.encodedPath == "/api/v1/auth/register" -> {
                    respond(
                        content = """{"userId":"u-1","email":"max@gymloop.app","token":"jwt-demo-token-123"}""",
                        status = HttpStatusCode.Created,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }

                request.method == HttpMethod.Get && request.url.encodedPath == "/api/v1/auth/me" -> {
                    lastAuthHeaderOnMe = request.headers[HttpHeaders.Authorization]
                    if (lastAuthHeaderOnMe == "Bearer jwt-demo-token-123") {
                        respond(
                            content = """{"userId":"u-1","email":"max@gymloop.app"}""",
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                        )
                    } else {
                        respond(
                            content = """{"code":"UNAUTHORIZED","message":"Ungültiges Token"}""",
                            status = HttpStatusCode.Unauthorized,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                        )
                    }
                }

                else -> error("Unexpected request: ${request.method} ${request.url.encodedPath}")
            }
        }

        val httpClient = createAuthenticatedHttpClient(
            baseUrl = "http://localhost:8080",
            tokenStorage = tokenStorage,
            engine = engine,
        )
        val gateway = KtorAuthGateway(httpClient = httpClient, tokenStorage = tokenStorage)
        val stateHolder = AuthStateHolder(authGateway = gateway, scope = backgroundScope)

        stateHolder.onModeChange(AuthMode.REGISTER)
        stateHolder.onEmailChange("max@gymloop.app")
        stateHolder.onPasswordChange("SecurePassword123!")
        stateHolder.submit()
        val afterRegister = stateHolder.uiState.first { !it.isLoading && (it.authenticatedUser != null || it.errorMessage != null) }

        val user = assertNotNull(
            afterRegister.authenticatedUser,
            "Expected authenticated user, got error: ${afterRegister.errorMessage}",
        )
        assertEquals("max@gymloop.app", user.email.value)
        assertEquals("jwt-demo-token-123", tokenStorage.getToken()?.value)

        // Verify JWT plugin automatically attaches Authorization: Bearer header
        stateHolder.refreshProfile()
        stateHolder.uiState.first { !it.isLoading && it.statusMessage?.contains("Profil") == true }
        assertEquals("Bearer jwt-demo-token-123", lastAuthHeaderOnMe)

        // Logout clears token and resets user state
        stateHolder.logout()
        assertNull(stateHolder.uiState.value.authenticatedUser)
        assertNull(tokenStorage.getToken())
    }
}
