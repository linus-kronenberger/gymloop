package com.example.gymloop.protein.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gymloop.protein.domain.DailyProteinLog
import com.example.gymloop.protein.domain.ProteinEntry
import com.example.gymloop.protein.domain.ProteinEntryId
import com.example.gymloop.protein.domain.ProteinGoalStatus
import com.example.gymloop.protein.presentation.ProteinTrackerStateHolder
import com.example.gymloop.protein.presentation.ProteinUiState
import com.example.gymloop.protein.presentation.formatGrams
import kotlinx.coroutines.launch

@Composable
fun ProteinTrackerScreen(
    stateHolder: ProteinTrackerStateHolder,
    modifier: Modifier = Modifier,
) {
    val uiState by stateHolder.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(stateHolder) {
        stateHolder.refresh()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeContentPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isExpanded = maxWidth >= 720.dp
            val horizontalPadding = if (isExpanded) 24.dp else 16.dp

            Column(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxSize()
                    .padding(horizontal = horizontalPadding, vertical = 12.dp),
            ) {
                ProteinHeader(
                    dateText = uiState.selectedDate.isoDate,
                    onPreviousDay = { scope.launch { stateHolder.selectPreviousDay() } },
                    onNextDay = { scope.launch { stateHolder.selectNextDay() } },
                )

                FeedbackBanner(
                    errorMessage = uiState.errorMessage,
                    statusMessage = uiState.statusMessage,
                    onDismiss = stateHolder::dismissMessages,
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (isExpanded) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                        ) {
                            item {
                                ProteinOverviewCard(
                                    dailyLog = uiState.dailyLog,
                                    onEditGoal = stateHolder::openGoalEditor,
                                )
                            }
                            item {
                                AnimatedVisibility(visible = uiState.isEditingGoal) {
                                    GoalEditorCard(
                                        goalInput = uiState.goalInput,
                                        onGoalInputChange = stateHolder::onGoalInputChanged,
                                        onSave = { scope.launch { stateHolder.saveGoal() } },
                                        onCancel = stateHolder::closeGoalEditor,
                                    )
                                }
                            }
                            item {
                                AddProteinCard(
                                    amountInput = uiState.amountInput,
                                    labelInput = uiState.labelInput,
                                    onAmountChange = stateHolder::onAmountInputChanged,
                                    onLabelChange = stateHolder::onLabelInputChanged,
                                    onSubmit = { scope.launch { stateHolder.addEntry() } },
                                    onQuickAdd = { grams, label ->
                                        scope.launch { stateHolder.quickAdd(grams, label) }
                                    },
                                )
                            }
                        }

                        ProteinEntriesCard(
                            entries = uiState.dailyLog.entries,
                            onDeleteEntry = { id -> scope.launch { stateHolder.deleteEntry(id) } },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        )
                    }
                } else {
                    CompactProteinLayout(
                        uiState = uiState,
                        onEditGoal = stateHolder::openGoalEditor,
                        onGoalInputChange = stateHolder::onGoalInputChanged,
                        onSaveGoal = { scope.launch { stateHolder.saveGoal() } },
                        onCancelGoal = stateHolder::closeGoalEditor,
                        onAmountChange = stateHolder::onAmountInputChanged,
                        onLabelChange = stateHolder::onLabelInputChanged,
                        onSubmitEntry = { scope.launch { stateHolder.addEntry() } },
                        onQuickAdd = { grams, label ->
                            scope.launch { stateHolder.quickAdd(grams, label) }
                        },
                        onDeleteEntry = { id -> scope.launch { stateHolder.deleteEntry(id) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactProteinLayout(
    uiState: ProteinUiState,
    onEditGoal: () -> Unit,
    onGoalInputChange: (String) -> Unit,
    onSaveGoal: () -> Unit,
    onCancelGoal: () -> Unit,
    onAmountChange: (String) -> Unit,
    onLabelChange: (String) -> Unit,
    onSubmitEntry: () -> Unit,
    onQuickAdd: (Double, String) -> Unit,
    onDeleteEntry: (ProteinEntryId) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            ProteinOverviewCard(
                dailyLog = uiState.dailyLog,
                onEditGoal = onEditGoal,
            )
        }
        item {
            AnimatedVisibility(visible = uiState.isEditingGoal) {
                GoalEditorCard(
                    goalInput = uiState.goalInput,
                    onGoalInputChange = onGoalInputChange,
                    onSave = onSaveGoal,
                    onCancel = onCancelGoal,
                )
            }
        }
        item {
            AddProteinCard(
                amountInput = uiState.amountInput,
                labelInput = uiState.labelInput,
                onAmountChange = onAmountChange,
                onLabelChange = onLabelChange,
                onSubmit = onSubmitEntry,
                onQuickAdd = onQuickAdd,
            )
        }
        item {
            Text(
                text = "Heutige Einträge (${uiState.dailyLog.entries.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (uiState.dailyLog.entries.isEmpty()) {
            item {
                EmptyEntriesHint()
            }
        } else {
            items(uiState.dailyLog.entries, key = { it.id.value }) { entry ->
                ProteinEntryRow(
                    entry = entry,
                    onDelete = { onDeleteEntry(entry.id) },
                )
            }
        }
    }
}

@Composable
private fun ProteinHeader(
    dateText: String,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "GymLoop",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Protein-Tracking",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OutlinedButton(
                onClick = onPreviousDay,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text("<")
            }
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            OutlinedButton(
                onClick = onNextDay,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(">")
            }
        }
    }
}

@Composable
private fun FeedbackBanner(
    errorMessage: String?,
    statusMessage: String?,
    onDismiss: () -> Unit,
) {
    val message = errorMessage ?: statusMessage ?: return
    val isError = errorMessage != null
    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Spacer(modifier = Modifier.height(8.dp))
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text("OK")
            }
        }
    }
}

@Composable
private fun ProteinOverviewCard(
    dailyLog: DailyProteinLog,
    onEditGoal: () -> Unit,
) {
    val ringColor = when (dailyLog.status) {
        ProteinGoalStatus.GOAL_REACHED -> Color(0xFF2E7D32)
        ProteinGoalStatus.BELOW_GOAL -> MaterialTheme.colorScheme.primary
        ProteinGoalStatus.NO_GOAL_SET -> MaterialTheme.colorScheme.outline
    }
    val statusBadgeText = when (dailyLog.status) {
        ProteinGoalStatus.GOAL_REACHED -> "Ziel erreicht"
        ProteinGoalStatus.BELOW_GOAL -> "Noch ${formatGrams(dailyLog.remainingToGoal?.value ?: 0.0)} offen"
        ProteinGoalStatus.NO_GOAL_SET -> "Kein Proteinziel gesetzt"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                ProteinProgressRing(
                    progress = dailyLog.clampedProgress,
                    progressColor = ringColor,
                    centerPrimary = formatGrams(dailyLog.totalConsumed.value),
                    centerSecondary = dailyLog.progressPercent?.let { "$it %" } ?: "—",
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Tagesfortschritt",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val goalLabel = dailyLog.goal?.let {
                        "Ziel: ${formatGrams(it.dailyTarget.value)}"
                    } ?: "Ziel: noch nicht festgelegt"
                    Text(
                        text = goalLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        color = ringColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = statusBadgeText,
                            style = MaterialTheme.typography.labelLarge,
                            color = ringColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    val excess = dailyLog.excessOverGoal?.value ?: 0.0
                    if (excess > 0.0) {
                        Text(
                            text = "+${formatGrams(excess)} über dem Ziel",
                            style = MaterialTheme.typography.bodySmall,
                            color = ringColor,
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = onEditGoal,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (dailyLog.goal == null) "Proteinziel festlegen" else "Proteinziel anpassen",
                )
            }
        }
    }
}

@Composable
private fun ProteinProgressRing(
    progress: Float,
    progressColor: Color,
    centerPrimary: String,
    centerSecondary: String,
) {
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    Box(
        modifier = Modifier.size(112.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 11.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = centerSecondary,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalEditorCard(
    goalInput: String,
    onGoalInputChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Tägliches Proteinziel",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            OutlinedTextField(
                value = goalInput,
                onValueChange = onGoalInputChange,
                label = { Text("Tagesziel in Gramm") },
                placeholder = { Text("z. B. 150") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(120, 150, 180, 200).forEach { preset ->
                    AssistChip(
                        onClick = { onGoalInputChange(preset.toString()) },
                        label = { Text("$preset g") },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onCancel) {
                    Text("Abbrechen")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onSave) {
                    Text("Ziel speichern")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddProteinCard(
    amountInput: String,
    labelInput: String,
    onAmountChange: (String) -> Unit,
    onLabelChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onQuickAdd: (Double, String) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Protein eintragen",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AssistChip(
                    onClick = { onQuickAdd(15.0, "Snack") },
                    label = { Text("+15 g Snack") },
                )
                AssistChip(
                    onClick = { onQuickAdd(30.0, "Protein-Shake") },
                    label = { Text("+30 g Shake") },
                )
                AssistChip(
                    onClick = { onQuickAdd(45.0, "Mahlzeit") },
                    label = { Text("+45 g Mahlzeit") },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = onAmountChange,
                    label = { Text("Gramm") },
                    placeholder = { Text("30") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.42f),
                )
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = onLabelChange,
                    label = { Text("Mahlzeit / Quelle") },
                    placeholder = { Text("z. B. Skyr, Hähnchen") },
                    singleLine = true,
                    modifier = Modifier.weight(0.58f),
                )
            }

            Button(
                onClick = onSubmit,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Protein hinzufügen")
            }
        }
    }
}

@Composable
private fun ProteinEntriesCard(
    entries: List<ProteinEntry>,
    onDeleteEntry: (ProteinEntryId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Heutige Einträge (${entries.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            HorizontalDivider()
            if (entries.isEmpty()) {
                EmptyEntriesHint()
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                ) {
                    items(entries, key = { it.id.value }) { entry ->
                        ProteinEntryRow(
                            entry = entry,
                            onDelete = { onDeleteEntry(entry.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProteinEntryRow(
    entry: ProteinEntry,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.label.normalized,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatGrams(entry.amount.value),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            TextButton(onClick = onDelete) {
                Text("Entfernen")
            }
        }
    }
}

@Composable
private fun EmptyEntriesHint() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Noch keine Proteineinträge für diesen Tag. Nutze die Schnellauswahl oder trage deine erste Mahlzeit ein.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
