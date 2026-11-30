package com.example.gymloop.api.auth

import com.example.gymloop.application.auth.GetCurrentUserUseCase
import com.example.gymloop.application.auth.LoginUserUseCase
import com.example.gymloop.application.auth.RegisterUserUseCase
import com.example.gymloop.domain.auth.AuthError
import com.example.gymloop.domain.auth.AuthResult
import com.example.gymloop.domain.auth.UserId
import com.example.gymloop.infrastructure.auth.JwtConfig
import com.example.gymloop.infrastructure.auth.JwtTokenProvider
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Application.configureJwtAuth(
    jwtConfig: JwtConfig,
    tokenProvider: JwtTokenProvider,
) {
    install(Authentication) {
        jwt(JwtConfig.AUTH_JWT_NAME) {
            realm = jwtConfig.realm
            verifier(tokenProvider.verifier())
            validate { credential ->
                val userId = credential.payload.getClaim(JwtConfig.CLAIM_USER_ID).asString()
                if (!userId.isNullOrBlank()) {
                    JWTPrincipal(credential.payload)
                } else {
                    null
                }
            }
            challenge { _, _ ->
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ErrorResponse(
                        code = "UNAUTHORIZED",
                        message = "Ungültiges oder fehlendes JWT-Token.",
                    ),
                )
            }
        }
    }
}

fun Route.authRoutes(
    registerUserUseCase: RegisterUserUseCase,
    loginUserUseCase: LoginUserUseCase,
    getCurrentUserUseCase: GetCurrentUserUseCase,
) {
    route("/api/v1/auth") {
        post("/register") {
            val request = call.receive<RegisterRequest>()
            when (val result = registerUserUseCase(request.email, request.password)) {
                is AuthResult.Success -> call.respond(
                    HttpStatusCode.Created,
                    AuthResponse(
                        userId = result.value.user.id.value,
                        email = result.value.user.email.value,
                        token = result.value.token.value,
                    ),
                )
                is AuthResult.Failure -> call.respondAuthError(result.error)
            }
        }

        post("/login") {
            val request = call.receive<LoginRequest>()
            when (val result = loginUserUseCase(request.email, request.password)) {
                is AuthResult.Success -> call.respond(
                    HttpStatusCode.OK,
                    AuthResponse(
                        userId = result.value.user.id.value,
                        email = result.value.user.email.value,
                        token = result.value.token.value,
                    ),
                )
                is AuthResult.Failure -> call.respondAuthError(result.error)
            }
        }

        authenticate(JwtConfig.AUTH_JWT_NAME) {
            get("/me") {
                val principal = call.principal<JWTPrincipal>()
                val rawUserId = principal?.payload?.getClaim(JwtConfig.CLAIM_USER_ID)?.asString()
                if (rawUserId.isNullOrBlank()) {
                    call.respondAuthError(AuthError.Unauthorized)
                    return@get
                }

                when (val result = getCurrentUserUseCase(UserId(rawUserId))) {
                    is AuthResult.Success -> call.respond(
                        HttpStatusCode.OK,
                        UserProfileResponse(
                            userId = result.value.id.value,
                            email = result.value.email.value,
                        ),
                    )
                    is AuthResult.Failure -> call.respondAuthError(result.error)
                }
            }
        }
    }
}

private suspend fun ApplicationCall.respondAuthError(error: AuthError) {
    val (status, response) = when (error) {
        is AuthError.InvalidEmail -> HttpStatusCode.BadRequest to ErrorResponse("INVALID_EMAIL", error.reason)
        is AuthError.WeakPassword -> HttpStatusCode.BadRequest to ErrorResponse("WEAK_PASSWORD", error.reason)
        AuthError.EmailAlreadyRegistered -> HttpStatusCode.Conflict to ErrorResponse(
            code = "EMAIL_ALREADY_REGISTERED",
            message = "Diese E-Mail-Adresse ist bereits registriert.",
        )
        AuthError.InvalidCredentials -> HttpStatusCode.Unauthorized to ErrorResponse(
            code = "INVALID_CREDENTIALS",
            message = "E-Mail oder Passwort ist ungültig.",
        )
        AuthError.Unauthorized -> HttpStatusCode.Unauthorized to ErrorResponse(
            code = "UNAUTHORIZED",
            message = "Nicht autorisiert.",
        )
        is AuthError.NetworkError -> HttpStatusCode.InternalServerError to ErrorResponse(
            code = "INTERNAL_ERROR",
            message = error.message,
        )
    }
    respond(status, response)
}
