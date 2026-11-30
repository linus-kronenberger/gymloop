package com.example.gymloop

import com.example.gymloop.api.auth.ErrorResponse
import com.example.gymloop.api.auth.authRoutes
import com.example.gymloop.api.auth.configureJwtAuth
import com.example.gymloop.application.auth.GetCurrentUserUseCase
import com.example.gymloop.application.auth.LoginUserUseCase
import com.example.gymloop.application.auth.RegisterUserUseCase
import com.example.gymloop.domain.auth.UserRepository
import com.example.gymloop.infrastructure.auth.InMemoryUserRepository
import com.example.gymloop.infrastructure.auth.JwtConfig
import com.example.gymloop.infrastructure.auth.JwtTokenProvider
import com.example.gymloop.infrastructure.auth.Pbkdf2PasswordHasher
import com.example.gymloop.infrastructure.auth.UuidUserIdGenerator
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json

fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module() = module(
    jwtConfig = JwtConfig.fromEnvironment(),
    userRepository = InMemoryUserRepository(),
)

fun Application.module(
    jwtConfig: JwtConfig,
    userRepository: UserRepository = InMemoryUserRepository(),
) {
    val tokenProvider = JwtTokenProvider(jwtConfig)
    val passwordHasher = Pbkdf2PasswordHasher()
    val userIdGenerator = UuidUserIdGenerator()

    val registerUserUseCase = RegisterUserUseCase(
        userRepository = userRepository,
        passwordHasher = passwordHasher,
        tokenProvider = tokenProvider,
        userIdGenerator = userIdGenerator,
    )
    val loginUserUseCase = LoginUserUseCase(
        userRepository = userRepository,
        passwordHasher = passwordHasher,
        tokenProvider = tokenProvider,
    )
    val getCurrentUserUseCase = GetCurrentUserUseCase(
        userRepository = userRepository,
    )

    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }
        )
    }

    install(CORS) {
        anyHost()
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.Authorization)
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Options)
    }

    install(StatusPages) {
        exception<BadRequestException> { call, _ ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(
                    code = "BAD_REQUEST",
                    message = "Ungültige Anfrage.",
                ),
            )
        }
    }

    configureJwtAuth(jwtConfig = jwtConfig, tokenProvider = tokenProvider)

    routing {
        get("/") {
            call.respondText(sayHello("Ktor"))
        }
        authRoutes(
            registerUserUseCase = registerUserUseCase,
            loginUserUseCase = loginUserUseCase,
            getCurrentUserUseCase = getCurrentUserUseCase,
        )
    }
}