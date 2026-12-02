package com.example.gymloop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.gymloop.infrastructure.auth.InMemoryTokenStorage
import com.example.gymloop.infrastructure.auth.KtorAuthGateway
import com.example.gymloop.infrastructure.auth.createAuthenticatedHttpClient
import com.example.gymloop.presentation.auth.AuthScreen
import com.example.gymloop.presentation.auth.AuthStateHolder
import com.example.gymloop.protein.data.HttpProteinRepository
import com.example.gymloop.protein.presentation.ProteinTrackerStateHolder
import com.example.gymloop.protein.ui.ProteinTrackerScreen
import com.example.gymloop.ui.GymLoopScreen
import com.example.gymloop.ui.theme.DesignStyle
import com.example.gymloop.ui.theme.GlassFloatingTabBar
import com.example.gymloop.ui.theme.GlassSecondaryButton
import com.example.gymloop.ui.theme.GlassSegmentedControl
import com.example.gymloop.ui.theme.GlassTabItem
import com.example.gymloop.ui.theme.GlassTopBar
import com.example.gymloop.ui.theme.GymLoopTheme
import com.example.gymloop.ui.theme.LiquidGlassBackdrop
import com.example.gymloop.ui.theme.defaultDesignStyle
import com.example.gymloop.ui.theme.isLiquidGlass

private enum class AppDestination(val label: String, val icon: String) {
    EXERCISES("Übungen", "🏋️"),
    PROTEIN("Proteine", "🥩"),
}

@Composable
@Preview
fun App(
    baseUrl: String = defaultApiBaseUrl(),
    designStyle: DesignStyle = defaultDesignStyle(),
) {
    GymLoopTheme(designStyle = designStyle) {
        val scope = rememberCoroutineScope()
        val tokenStorage = remember { InMemoryTokenStorage() }
        val httpClient = remember(baseUrl) {
            createAuthenticatedHttpClient(
                baseUrl = baseUrl,
                tokenStorage = tokenStorage,
            )
        }
        val authStateHolder = remember(httpClient) {
            AuthStateHolder(
                authGateway = KtorAuthGateway(
                    httpClient = httpClient,
                    tokenStorage = tokenStorage,
                ),
                scope = scope,
            )
        }
        val proteinStateHolder = remember(httpClient) {
            ProteinTrackerStateHolder(
                repository = HttpProteinRepository(httpClient = httpClient),
            )
        }

        DisposableEffect(httpClient) {
            onDispose {
                httpClient.close()
            }
        }

        val authState by authStateHolder.uiState.collectAsState()
        val currentUser = authState.authenticatedUser

        if (currentUser == null) {
            AuthScreen(stateHolder = authStateHolder)
        } else {
            GymLoopAuthenticatedShell(
                userEmail = currentUser.email.value,
                proteinStateHolder = proteinStateHolder,
                onLogout = authStateHolder::logout,
            )
        }
    }
}

@Composable
private fun GymLoopAuthenticatedShell(
    userEmail: String,
    proteinStateHolder: ProteinTrackerStateHolder,
    onLogout: () -> Unit,
) {
    var selectedDestination by remember { mutableStateOf(AppDestination.EXERCISES) }
    val liquidGlass = isLiquidGlass()

    LiquidGlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideViewport = maxWidth >= 720.dp

            Scaffold(
                containerColor = if (liquidGlass) Color.Transparent else MaterialTheme.colorScheme.background,
                topBar = {
                    if (liquidGlass) {
                        GlassTopBar {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = "gymloop",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (isWideViewport) {
                                    GlassSegmentedControl(
                                        options = AppDestination.entries.map { it.label },
                                        selectedIndex = selectedDestination.ordinal,
                                        onSelect = { selectedDestination = AppDestination.entries[it] },
                                        modifier = Modifier.widthIn(max = 260.dp),
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (isWideViewport) {
                                    Text(
                                        text = userEmail,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                GlassSecondaryButton(onClick = onLogout) {
                                    Text("Abmelden")
                                }
                            }
                        }
                    } else {
                        Surface(tonalElevation = 2.dp) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = "gymloop",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        if (isWideViewport) {
                                            SingleChoiceSegmentedButtonRow {
                                                AppDestination.entries.forEachIndexed { index, destination ->
                                                    SegmentedButton(
                                                        selected = selectedDestination == destination,
                                                        onClick = { selectedDestination = destination },
                                                        shape = SegmentedButtonDefaults.itemShape(
                                                            index = index,
                                                            count = AppDestination.entries.size,
                                                        ),
                                                        label = { Text(destination.label) },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        if (isWideViewport) {
                                            Text(
                                                text = userEmail,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        OutlinedButton(onClick = onLogout) {
                                            Text("Abmelden")
                                        }
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!isWideViewport) {
                        if (liquidGlass) {
                            GlassFloatingTabBar(
                                items = AppDestination.entries.map {
                                    GlassTabItem(id = it.name, label = it.label, icon = it.icon)
                                },
                                selectedId = selectedDestination.name,
                                onSelect = { id ->
                                    selectedDestination = AppDestination.valueOf(id)
                                },
                            )
                        } else {
                            NavigationBar {
                                AppDestination.entries.forEach { destination ->
                                    NavigationBarItem(
                                        selected = selectedDestination == destination,
                                        onClick = { selectedDestination = destination },
                                        icon = {
                                            Text(
                                                text = destination.icon,
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                        },
                                        label = { Text(destination.label) },
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    when (selectedDestination) {
                        AppDestination.EXERCISES -> GymLoopScreen(showTopBar = !liquidGlass)
                        AppDestination.PROTEIN -> ProteinTrackerScreen(stateHolder = proteinStateHolder)
                    }
                }
            }
        }
    }
}
