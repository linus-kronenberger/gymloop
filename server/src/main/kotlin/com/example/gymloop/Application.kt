package com.example.gymloop

import com.example.gymloop.protein.api.proteinRoutes
import com.example.gymloop.protein.domain.ProteinRepository
import com.example.gymloop.protein.persistence.InMemoryProteinRepository
import com.example.gymloop.protein.persistence.PostgresProteinRepository
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json

fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module(
    proteinRepository: ProteinRepository = defaultProteinRepository(),
) {
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            },
        )
    }
    install(CORS) {
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowHeader(HttpHeaders.ContentType)
        anyHost()
    }

    routing {
        get("/") {
            call.respondText(sayHello("Ktor"))
        }
        proteinRoutes(repository = proteinRepository)
    }
}

private fun defaultProteinRepository(): ProteinRepository {
    val dbUrl = System.getenv("DATABASE_URL")
    return if (!dbUrl.isNullOrBlank()) {
        PostgresProteinRepository(
            jdbcUrl = dbUrl,
            user = System.getenv("DATABASE_USER") ?: "gymloop",
            password = System.getenv("DATABASE_PASSWORD") ?: "gymloop",
        )
    } else {
        InMemoryProteinRepository()
    }
}