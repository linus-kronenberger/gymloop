package com.example.gymloop

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.tooling.preview.Preview
import com.example.gymloop.infrastructure.auth.InMemoryTokenStorage
import com.example.gymloop.infrastructure.auth.KtorAuthGateway
import com.example.gymloop.infrastructure.auth.createAuthenticatedHttpClient
import com.example.gymloop.presentation.auth.AuthScreen
import com.example.gymloop.presentation.auth.AuthStateHolder

@Composable
@Preview
fun App(baseUrl: String = defaultApiBaseUrl()) {
    MaterialTheme {
        val scope = rememberCoroutineScope()
        val tokenStorage = remember { InMemoryTokenStorage() }
        val httpClient = remember(baseUrl) {
            createAuthenticatedHttpClient(
                baseUrl = baseUrl,
                tokenStorage = tokenStorage,
            )
        }
        val stateHolder = remember(httpClient) {
            AuthStateHolder(
                authGateway = KtorAuthGateway(
                    httpClient = httpClient,
                    tokenStorage = tokenStorage,
                ),
                scope = scope,
            )
        }

        DisposableEffect(httpClient) {
            onDispose {
                httpClient.close()
            }
        }

        AuthScreen(stateHolder = stateHolder)
    }
}