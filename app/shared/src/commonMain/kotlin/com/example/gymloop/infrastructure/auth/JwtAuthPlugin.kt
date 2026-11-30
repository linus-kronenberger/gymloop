package com.example.gymloop.infrastructure.auth

import com.example.gymloop.domain.auth.TokenStorage
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class JwtBearerPluginConfig {
    lateinit var tokenStorage: TokenStorage
}

/**
 * Automatically attaches the stored JWT as a Bearer token on every outgoing request.
 */
val JwtBearerPlugin = createClientPlugin("JwtBearerPlugin", ::JwtBearerPluginConfig) {
    val storage = pluginConfig.tokenStorage
    onRequest { request, _ ->
        val token = storage.getToken()
        if (token != null && !request.headers.contains(HttpHeaders.Authorization)) {
            request.header(HttpHeaders.Authorization, "Bearer ${token.value}")
        }
    }
}

fun createAuthenticatedHttpClient(
    baseUrl: String,
    tokenStorage: TokenStorage,
    engine: HttpClientEngine? = null,
): HttpClient {
    val configure: HttpClientConfig<*>.() -> Unit = {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    encodeDefaults = true
                }
            )
        }
        install(JwtBearerPlugin) {
            this.tokenStorage = tokenStorage
        }
        defaultRequest {
            url(baseUrl)
            contentType(ContentType.Application.Json)
        }
    }
    return if (engine != null) {
        HttpClient(engine, configure)
    } else {
        HttpClient(configure)
    }
}
