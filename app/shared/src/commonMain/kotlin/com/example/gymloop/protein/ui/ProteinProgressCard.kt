package com.example.gymloop.protein.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gymloop.protein.domain.DailyProteinLog
import com.example.gymloop.protein.domain.ProteinGoalStatus
import com.example.gymloop.protein.presentation.formatGrams
import com.example.gymloop.ui.theme.GlassCard
import com.example.gymloop.ui.theme.GlassSecondaryButton
import com.example.gymloop.ui.theme.LocalLiquidGlassPalette
import com.example.gymloop.ui.theme.isLiquidGlass

@Composable
internal fun ProteinOverviewCard(
    dailyLog: DailyProteinLog,
    onEditGoal: () -> Unit,
) {
    val liquidGlass = isLiquidGlass()
    val palette = LocalLiquidGlassPalette.current
    val ringColor = when (dailyLog.status) {
        ProteinGoalStatus.GOAL_REACHED -> if (liquidGlass) palette.trendBetter else Color(0xFF2E7D32)
        ProteinGoalStatus.BELOW_GOAL -> MaterialTheme.colorScheme.primary
        ProteinGoalStatus.NO_GOAL_SET -> MaterialTheme.colorScheme.outline
    }
    val statusBadgeText = when (dailyLog.status) {
        ProteinGoalStatus.GOAL_REACHED -> "Ziel erreicht"
        ProteinGoalStatus.BELOW_GOAL -> "Noch ${formatGrams(dailyLog.remainingToGoal?.value ?: 0.0)} offen"
        ProteinGoalStatus.NO_GOAL_SET -> "Kein Proteinziel gesetzt"
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        elevated = true,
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
                        color = ringColor.copy(alpha = if (liquidGlass) 0.16f else 0.14f),
                        shape = if (liquidGlass) CircleShape else RoundedCornerShape(8.dp),
                        border = if (liquidGlass) BorderStroke(1.dp, ringColor.copy(alpha = 0.28f)) else null,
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

            if (liquidGlass) {
                GlassSecondaryButton(
                    onClick = onEditGoal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (dailyLog.goal == null) "Proteinziel festlegen" else "Proteinziel anpassen",
                    )
                }
            } else {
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
