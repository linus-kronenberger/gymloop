package com.example.gymloop

import com.example.gymloop.api.auth.AuthResponse
import com.example.gymloop.api.auth.ErrorResponse
import com.example.gymloop.api.auth.LoginRequest
import com.example.gymloop.api.auth.RegisterRequest
import com.example.gymloop.api.auth.UserProfileResponse
import com.example.gymloop.domain.auth.RawPassword
import com.example.gymloop.infrastructure.auth.InMemoryUserRepository
import com.example.gymloop.infrastructure.auth.JwtConfig
import com.example.gymloop.infrastructure.auth.Pbkdf2PasswordHasher
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class AuthRoutesTest {

    private val testJwtConfig = JwtConfig(
        secret = "test-secret-key-with-at-least-32-characters",
        issuer = "gymloop-test-issuer",
        audience = "gymloop-test-audience",
        realm = "gymloop-test",
        expirationMillis = 60_000L,
    )

    @Test
    fun registerLoginAndAccessProtectedEndpointWithJwt() = testApplication {
        application {
            module(jwtConfig = testJwtConfig, userRepository = InMemoryUserRepository())
        }
        val jsonClient = createClient {
            install(ContentNegotiation) { json() }
        }

        // 1. Register
        val registerResponse = jsonClient.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("athlete@gymloop.de", "StrongPass123"))
        }
        assertEquals(HttpStatusCode.Created, registerResponse.status)
        val registered = registerResponse.body<AuthResponse>()
        assertEquals("athlete@gymloop.de", registered.email)
        assertTrue(registered.token.isNotBlank())

        // 2. Access protected /me with JWT from registration
        val meAfterRegister = jsonClient.get("/api/v1/auth/me") {
            header(HttpHeaders.Authorization, "Bearer ${registered.token}")
        }
        assertEquals(HttpStatusCode.OK, meAfterRegister.status)
        val profile = meAfterRegister.body<UserProfileResponse>()
        assertEquals(registered.userId, profile.userId)
        assertEquals("athlete@gymloop.de", profile.email)

        // 3. Login with same credentials
        val loginResponse = jsonClient.post("/api/v1/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("ATHLETE@gymloop.de", "StrongPass123"))
        }
        assertEquals(HttpStatusCode.OK, loginResponse.status)
        val loggedIn = loginResponse.body<AuthResponse>()
        assertEquals(registered.userId, loggedIn.userId)
        assertTrue(loggedIn.token.isNotBlank())

        // 4. Access protected /me with JWT from login
        val meAfterLogin = jsonClient.get("/api/v1/auth/me") {
            header(HttpHeaders.Authorization, "Bearer ${loggedIn.token}")
        }
        assertEquals(HttpStatusCode.OK, meAfterLogin.status)
        assertEquals(profile, meAfterLogin.body<UserProfileResponse>())
    }

    @Test
    fun duplicateRegistrationAndValidationErrorsReturnExpectedStatuses() = testApplication {
        application {
            module(jwtConfig = testJwtConfig, userRepository = InMemoryUserRepository())
        }
        val jsonClient = createClient {
            install(ContentNegotiation) { json() }
        }

        val badEmail = jsonClient.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("not-an-email", "StrongPass123"))
        }
        assertEquals(HttpStatusCode.BadRequest, badEmail.status)
        assertEquals("INVALID_EMAIL", badEmail.body<ErrorResponse>().code)

        val weakPassword = jsonClient.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("athlete@gymloop.de", "12345"))
        }
        assertEquals(HttpStatusCode.BadRequest, weakPassword.status)
        assertEquals("WEAK_PASSWORD", weakPassword.body<ErrorResponse>().code)

        val first = jsonClient.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("athlete@gymloop.de", "StrongPass123"))
        }
        assertEquals(HttpStatusCode.Created, first.status)

        val duplicate = jsonClient.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("athlete@gymloop.de", "AnotherPass123"))
        }
        assertEquals(HttpStatusCode.Conflict, duplicate.status)
        assertEquals("EMAIL_ALREADY_REGISTERED", duplicate.body<ErrorResponse>().code)
    }

    @Test
    fun protectedEndpointRejectsMissingOrInvalidJwtAndWrongLoginCredentials() = testApplication {
        application {
            module(jwtConfig = testJwtConfig, userRepository = InMemoryUserRepository())
        }
        val jsonClient = createClient {
            install(ContentNegotiation) { json() }
        }

        val missingToken = jsonClient.get("/api/v1/auth/me")
        assertEquals(HttpStatusCode.Unauthorized, missingToken.status)
        assertEquals("UNAUTHORIZED", missingToken.body<ErrorResponse>().code)

        val invalidToken = jsonClient.get("/api/v1/auth/me") {
            header(HttpHeaders.Authorization, "Bearer invalid.jwt.token")
        }
        assertEquals(HttpStatusCode.Unauthorized, invalidToken.status)
        assertEquals("UNAUTHORIZED", invalidToken.body<ErrorResponse>().code)

        jsonClient.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("athlete@gymloop.de", "StrongPass123"))
        }

        val wrongPassword = jsonClient.post("/api/v1/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("athlete@gymloop.de", "WrongPass123"))
        }
        assertEquals(HttpStatusCode.Unauthorized, wrongPassword.status)
        assertEquals("INVALID_CREDENTIALS", wrongPassword.body<ErrorResponse>().code)
    }

    @Test
    fun pbkdf2HasherSaltsAndVerifiesPasswords() {
        val hasher = Pbkdf2PasswordHasher(iterations = 10_000)
        val password = RawPassword.of("StrongPass123")

        val hash1 = hasher.hash(password)
        val hash2 = hasher.hash(password)

        assertNotEquals(hash1, hash2)
        assertTrue(hasher.verify(password, hash1))
        assertTrue(hasher.verify(password, hash2))
        assertFalse(hasher.verify(RawPassword.of("DifferentPass123"), hash1))
    }
}
