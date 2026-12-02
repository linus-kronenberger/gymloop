package com.example.gymloop.protein.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gymloop.ui.theme.GlassCard
import com.example.gymloop.ui.theme.GlassPrimaryButton
import com.example.gymloop.ui.theme.GlassSecondaryButton
import com.example.gymloop.ui.theme.LocalLiquidGlassPalette
import com.example.gymloop.ui.theme.isLiquidGlass

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoalEditorCard(
    goalInput: String,
    onGoalInputChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    val liquidGlass = isLiquidGlass()
    val inputShape = RoundedCornerShape(LocalLiquidGlassPalette.current.inputCornerRadius)

    GlassCard(modifier = Modifier.fillMaxWidth(), elevated = liquidGlass) {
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
                shape = if (liquidGlass) inputShape else MaterialTheme.shapes.extraSmall,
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
                if (liquidGlass) {
                    GlassSecondaryButton(onClick = onCancel) {
                        Text("Abbrechen")
                    }
                } else {
                    TextButton(onClick = onCancel) {
                        Text("Abbrechen")
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                GlassPrimaryButton(onClick = onSave) {
                    Text("Ziel speichern")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddProteinCard(
    amountInput: String,
    labelInput: String,
    onAmountChange: (String) -> Unit,
    onLabelChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onQuickAdd: (Double, String) -> Unit,
) {
    val liquidGlass = isLiquidGlass()
    val inputShape = RoundedCornerShape(LocalLiquidGlassPalette.current.inputCornerRadius)

    GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                    shape = if (liquidGlass) inputShape else MaterialTheme.shapes.extraSmall,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.42f),
                )
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = onLabelChange,
                    label = { Text("Mahlzeit / Quelle") },
                    placeholder = { Text("z. B. Skyr, Hähnchen") },
                    singleLine = true,
                    shape = if (liquidGlass) inputShape else MaterialTheme.shapes.extraSmall,
                    modifier = Modifier.weight(0.58f),
                )
            }

            GlassPrimaryButton(
                onClick = onSubmit,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Protein hinzufügen")
            }
        }
    }
}
