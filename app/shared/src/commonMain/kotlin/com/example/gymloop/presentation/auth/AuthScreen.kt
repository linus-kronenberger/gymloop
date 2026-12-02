package com.example.gymloop.presentation.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.gymloop.domain.auth.AuthenticatedUser
import com.example.gymloop.ui.theme.GlassCard
import com.example.gymloop.ui.theme.GlassPrimaryButton
import com.example.gymloop.ui.theme.GlassSecondaryButton
import com.example.gymloop.ui.theme.GlassSegmentedControl
import com.example.gymloop.ui.theme.LiquidGlassBackdrop
import com.example.gymloop.ui.theme.LocalLiquidGlassPalette
import com.example.gymloop.ui.theme.isLiquidGlass

@Composable
fun AuthScreen(
    stateHolder: AuthStateHolder,
    modifier: Modifier = Modifier,
) {
    val state by stateHolder.uiState.collectAsState()

    LiquidGlassBackdrop(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeContentPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            val isWideViewport = maxWidth >= 600.dp

            if (isWideViewport) {
                Row(
                    modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BrandHeader(
                        modifier = Modifier.weight(1f),
                        centered = false,
                    )
                    AuthCard(
                        state = state,
                        stateHolder = stateHolder,
                        modifier = Modifier.weight(1f).widthIn(max = 440.dp),
                    )
                }
            } else {
                Column(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    BrandHeader(
                        modifier = Modifier.fillMaxWidth(),
                        centered = true,
                    )
                    AuthCard(
                        state = state,
                        stateHolder = stateHolder,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandHeader(
    modifier: Modifier = Modifier,
    centered: Boolean,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "gymloop",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Übungen verwalten, Rekorde erfassen und Fortschritt sicher synchronisieren.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AuthCard(
    state: AuthUiState,
    stateHolder: AuthStateHolder,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier,
        elevated = true,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val user = state.authenticatedUser
            if (user != null) {
                AuthenticatedSessionContent(
                    user = user,
                    isLoading = state.isLoading,
                    statusMessage = state.statusMessage,
                    errorMessage = state.errorMessage,
                    onRefreshProfile = stateHolder::refreshProfile,
                    onLogout = stateHolder::logout,
                )
            } else {
                CredentialsFormContent(
                    state = state,
                    stateHolder = stateHolder,
                )
            }
        }
    }
}

@Composable
private fun CredentialsFormContent(
    state: AuthUiState,
    stateHolder: AuthStateHolder,
) {
    val liquidGlass = isLiquidGlass()
    val inputShape = RoundedCornerShape(LocalLiquidGlassPalette.current.inputCornerRadius)
    val modes = listOf(AuthMode.LOGIN to "Anmelden", AuthMode.REGISTER to "Registrieren")

    if (liquidGlass) {
        GlassSegmentedControl(
            options = modes.map { it.second },
            selectedIndex = modes.indexOfFirst { it.first == state.mode }.coerceAtLeast(0),
            onSelect = { index -> stateHolder.onModeChange(modes[index].first) },
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            modes.forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                    selected = state.mode == mode,
                    onClick = { stateHolder.onModeChange(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                ) {
                    Text(label)
                }
            }
        }
    }

    OutlinedTextField(
        value = state.email,
        onValueChange = stateHolder::onEmailChange,
        label = { Text("E-Mail") },
        singleLine = true,
        enabled = !state.isLoading,
        shape = if (liquidGlass) inputShape else MaterialTheme.shapes.extraSmall,
        modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
        value = state.password,
        onValueChange = stateHolder::onPasswordChange,
        label = { Text("Passwort (mind. 8 Zeichen)") },
        singleLine = true,
        enabled = !state.isLoading,
        visualTransformation = PasswordVisualTransformation(),
        shape = if (liquidGlass) inputShape else MaterialTheme.shapes.extraSmall,
        modifier = Modifier.fillMaxWidth(),
    )

    state.errorMessage?.let { error ->
        Text(
            text = error,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    state.statusMessage?.let { status ->
        Text(
            text = status,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    GlassPrimaryButton(
        onClick = stateHolder::submit,
        enabled = !state.isLoading,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
            )
        } else {
            Text(if (state.mode == AuthMode.REGISTER) "Konto erstellen" else "Anmelden")
        }
    }
}

@Composable
private fun AuthenticatedSessionContent(
    user: AuthenticatedUser,
    isLoading: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onRefreshProfile: () -> Unit,
    onLogout: () -> Unit,
) {
    Text(
        text = "Angemeldet",
        style = MaterialTheme.typography.titleLarge,
    )
    Text(
        text = "E-Mail: ${user.email.value}",
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        text = "User-ID: ${user.id.value}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    statusMessage?.let { status ->
        Text(
            text = status,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    errorMessage?.let { error ->
        Text(
            text = error,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    Spacer(modifier = Modifier.height(4.dp))

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassPrimaryButton(
                onClick = onRefreshProfile,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Profil mit JWT prüfen (/me)")
            }
            GlassSecondaryButton(
                onClick = onLogout,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Abmelden")
            }
        }
    }
}
