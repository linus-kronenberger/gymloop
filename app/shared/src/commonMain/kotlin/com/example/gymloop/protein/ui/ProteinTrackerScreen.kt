package com.example.gymloop.protein.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gymloop.protein.domain.ProteinEntryId
import com.example.gymloop.protein.presentation.ProteinTrackerStateHolder
import com.example.gymloop.protein.presentation.ProteinUiState
import com.example.gymloop.ui.theme.isLiquidGlass
import kotlinx.coroutines.launch

@Composable
fun ProteinTrackerScreen(
    stateHolder: ProteinTrackerStateHolder,
    modifier: Modifier = Modifier,
) {
    val uiState by stateHolder.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val liquidGlass = isLiquidGlass()

    LaunchedEffect(stateHolder) {
        stateHolder.refresh()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = if (liquidGlass) Color.Transparent else MaterialTheme.colorScheme.background,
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
                    ExpandedProteinLayout(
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
private fun ExpandedProteinLayout(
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
            item { ProteinOverviewCard(dailyLog = uiState.dailyLog, onEditGoal = onEditGoal) }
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
        }

        ProteinEntriesCard(
            entries = uiState.dailyLog.entries,
            onDeleteEntry = onDeleteEntry,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
        )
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
        item { ProteinOverviewCard(dailyLog = uiState.dailyLog, onEditGoal = onEditGoal) }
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
            item { EmptyEntriesHint() }
        } else {
            items(uiState.dailyLog.entries, key = { it.id.value }) { entry ->
                ProteinEntryRow(entry = entry, onDelete = { onDeleteEntry(entry.id) })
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
