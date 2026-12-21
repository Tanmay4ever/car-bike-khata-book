package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.ChartBucket
import com.example.domain.model.ChartFilter
import com.example.domain.util.DateAndFormatUtils
import com.example.ui.theme.LocalCabSemanticColors
import kotlin.math.max

@Composable
fun IncomeVsExpenseChartCard(
    buckets: List<ChartBucket>,
    selectedFilter: ChartFilter,
    onFilterSelected: (ChartFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalCabSemanticColors.current
    val maxVal = max(
        buckets.maxOfOrNull { max(it.income, it.expense) } ?: 0.0,
        1.0
    )
    val hasAnyData = buckets.any { it.income > 0.0 || it.expense > 0.0 }

    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 450),
        label = "chartAnim"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Income vs Expense",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when (selectedFilter) {
                            ChartFilter.DAILY -> "Last 7 days"
                            ChartFilter.WEEKLY -> "Last 4 weeks"
                            ChartFilter.MONTHLY -> "Last 6 months"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendDot(color = semantic.income, label = "Income")
                    LegendDot(color = semantic.expense, label = "Expense")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChartFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = filter == selectedFilter,
                        onClick = { onFilterSelected(filter) },
                        label = {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (filter == selectedFilter) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!hasAnyData) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Record a ride or expense to see your ${selectedFilter.label.lowercase()} chart",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                val gridColor = MaterialTheme.colorScheme.outlineVariant
                val incomeColor = semantic.income
                val expenseColor = semantic.expense

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Peak: ${DateAndFormatUtils.formatInr(maxVal)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val totalIncome = buckets.sumOf { it.income }
                    val totalExpense = buckets.sumOf { it.expense }
                    Text(
                        text = "Net: ${DateAndFormatUtils.formatInr(totalIncome - totalExpense)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (totalIncome - totalExpense >= 0) semantic.income else semantic.expense
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp)
                ) {
                    val chartHeight = size.height - 8f
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    listOf(0.25f, 0.5f, 0.75f, 1f).forEach { ratio ->
                        val y = chartHeight * (1f - ratio)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.5f,
                            pathEffect = dashEffect
                        )
                    }
                    // Baseline
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, chartHeight),
                        end = Offset(size.width, chartHeight),
                        strokeWidth = 2f
                    )

                    val groupCount = buckets.size.coerceAtLeast(1)
                    val groupWidth = size.width / groupCount
                    val barWidth = (groupWidth * 0.28f).coerceAtMost(32f)
                    val gap = (barWidth * 0.25f).coerceAtLeast(4f)

                    buckets.forEachIndexed { idx, bucket ->
                        val centerX = groupWidth * idx + groupWidth / 2f
                        val incHeight = ((bucket.income / maxVal).toFloat() * (chartHeight - 8f) * animProgress)
                            .coerceAtLeast(if (bucket.income > 0) 4f else 0f)
                        val expHeight = ((bucket.expense / maxVal).toFloat() * (chartHeight - 8f) * animProgress)
                            .coerceAtLeast(if (bucket.expense > 0) 4f else 0f)

                        if (incHeight > 0f) {
                            drawRoundRect(
                                color = incomeColor,
                                topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - incHeight),
                                size = Size(barWidth, incHeight),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                        if (expHeight > 0f) {
                            drawRoundRect(
                                color = expenseColor,
                                topLeft = Offset(centerX + gap / 2f, chartHeight - expHeight),
                                size = Size(barWidth, expHeight),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    buckets.forEach { bucket ->
                        Text(
                            text = bucket.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
