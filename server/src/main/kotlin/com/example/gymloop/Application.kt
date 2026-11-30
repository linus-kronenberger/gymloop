package com.example.gymloop

import com.example.gymloop.api.ErrorResponse
import com.example.gymloop.api.auth.ErrorResponse as AuthErrorResponse
import com.example.gymloop.api.auth.authRoutes
import com.example.gymloop.api.auth.configureJwtAuth
import com.example.gymloop.api.exerciseRoutes
import com.example.gymloop.application.AddPersonalRecordUseCase
import com.example.gymloop.application.CreateExerciseUseCase
import com.example.gymloop.application.GetExerciseUseCase
import com.example.gymloop.application.ListExercisesUseCase
import com.example.gymloop.application.auth.GetCurrentUserUseCase
import com.example.gymloop.application.auth.LoginUserUseCase
import com.example.gymloop.application.auth.RegisterUserUseCase
import com.example.gymloop.domain.DomainError
import com.example.gymloop.domain.DomainException
import com.example.gymloop.domain.ExerciseRepository
import com.example.gymloop.domain.auth.UserRepository
import com.example.gymloop.infrastructure.auth.InMemoryUserRepository
import com.example.gymloop.infrastructure.auth.JwtConfig
import com.example.gymloop.infrastructure.auth.JwtTokenProvider
import com.example.gymloop.infrastructure.auth.Pbkdf2PasswordHasher
import com.example.gymloop.infrastructure.auth.UuidUserIdGenerator
import com.example.gymloop.infrastructure.persistence.DatabaseFactory
import com.example.gymloop.infrastructure.persistence.PostgresExerciseRepository
import com.example.gymloop.protein.api.proteinRoutes
import com.example.gymloop.protein.domain.ProteinRepository
import com.example.gymloop.protein.persistence.InMemoryProteinRepository
import com.example.gymloop.protein.persistence.PostgresProteinRepository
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
    repository = null,
    jwtConfig = JwtConfig.fromEnvironment(),
    userRepository = InMemoryUserRepository(),
    proteinRepository = defaultProteinRepository(),
)

fun Application.module(
    repository: ExerciseRepository? = null,
    jwtConfig: JwtConfig = JwtConfig.fromEnvironment(),
    userRepository: UserRepository = InMemoryUserRepository(),
    proteinRepository: ProteinRepository = defaultProteinRepository(),
) {
    val activeRepository = repository ?: defaultExerciseRepository()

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
            },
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
        exception<DomainException> { call, cause ->
            val status = when (cause.error) {
                is DomainError.ExerciseNotFound -> HttpStatusCode.NotFound
                is DomainError.DuplicateExerciseName -> HttpStatusCode.Conflict
                else -> HttpStatusCode.BadRequest
            }
            call.respond(status, ErrorResponse(cause.error.message))
        }
        exception<IllegalArgumentException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(cause.message ?: "Invalid request"))
        }
        exception<BadRequestException> { call, _ ->
            call.respond(
                HttpStatusCode.BadRequest,
                AuthErrorResponse(
                    code = "BAD_REQUEST",
                    message = "Ungültige Anfrage.",
                ),
            )
        }
    }

    configureJwtAuth(jwtConfig = jwtConfig, tokenProvider = tokenProvider)

    val listExercises = ListExercisesUseCase(activeRepository)
    val getExercise = GetExerciseUseCase(activeRepository)
    val createExercise = CreateExerciseUseCase(activeRepository)
    val addPersonalRecord = AddPersonalRecordUseCase(activeRepository)

    routing {
        get("/") {
            call.respondText(sayHello("Ktor"))
        }
        get("/health") {
            call.respondText("OK")
        }
        authRoutes(
            registerUserUseCase = registerUserUseCase,
            loginUserUseCase = loginUserUseCase,
            getCurrentUserUseCase = getCurrentUserUseCase,
        )
        exerciseRoutes(
            listExercises = listExercises,
            getExercise = getExercise,
            createExercise = createExercise,
            addPersonalRecord = addPersonalRecord,
        )
        proteinRoutes(repository = proteinRepository)
    }
}

private fun defaultExerciseRepository(): ExerciseRepository {
    val postgresUrl = System.getenv("POSTGRES_URL")
    return if (!postgresUrl.isNullOrBlank()) {
        PostgresExerciseRepository(DatabaseFactory.init())
    } else {
        val db = DatabaseFactory.init(
            jdbcUrl = "jdbc:h2:mem:gymloop_default_${System.nanoTime()};MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
            user = "sa",
            password = "",
            driverClassName = "org.h2.Driver",
        )
        PostgresExerciseRepository(db)
    }
}

private fun defaultProteinRepository(): ProteinRepository {
    val dbUrl = System.getenv("DATABASE_URL") ?: System.getenv("POSTGRES_URL")
    return if (!dbUrl.isNullOrBlank()) {
        PostgresProteinRepository(
            jdbcUrl = dbUrl,
            user = System.getenv("DATABASE_USER") ?: System.getenv("POSTGRES_USER") ?: "gymloop",
            password = System.getenv("DATABASE_PASSWORD") ?: System.getenv("POSTGRES_PASSWORD") ?: "gymloop",
        )
    } else {
        InMemoryProteinRepository()
    }
}
