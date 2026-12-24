package com.example.ui.components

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AccountingEngine
import com.example.ui.theme.LocalHisabColors

data class ChartSlice(
    val label: String,
    val value: Double,
    val color: Color,
)

data class MonthlyBarPoint(
    val label: String,
    val income: Double,
    val expense: Double,
)

@Composable
fun ExpenseDonutChart(
    title: String,
    slices: List<ChartSlice>,
    currencySymbol: String,
    emptyText: String,
    modifier: Modifier = Modifier,
) {
    val total = slices.sumOf { it.value }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            if (total <= 0.0 || slices.isEmpty()) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(124.dp),
                    ) {
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(modifier = Modifier.size(120.dp)) {
                            val stroke = Stroke(width = 22f, cap = StrokeCap.Butt)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke,
                            )
                            var start = -90f
                            for (slice in slices) {
                                val sweep = (slice.value / total * 360.0).toFloat()
                                if (sweep > 0.5f) {
                                    drawArc(
                                        color = slice.color,
                                        startAngle = start,
                                        sweepAngle = sweep - 1.5f.coerceAtMost(sweep * 0.2f),
                                        useCenter = false,
                                        style = stroke,
                                    )
                                }
                                start += sweep
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = AccountingEngine.formatMoney(total, currencySymbol),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        slices.take(5).forEach { slice ->
                            val pct = ((slice.value / total) * 100).toInt()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(slice.color, CircleShape)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = slice.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlyComparisonBarChart(
    title: String,
    points: List<MonthlyBarPoint>,
    incomeLabel: String,
    expenseLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHisabColors.current
    val maxVal = (points.maxOfOrNull { maxOf(it.income, it.expense) } ?: 0.0).coerceAtLeast(1.0)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendDot(incomeLabel, colors.income)
                    LegendDot(expenseLabel, colors.expense)
                }
            }
            Spacer(Modifier.height(14.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val n = points.size.coerceAtLeast(1)
                val slotW = size.width / n
                val barW = (slotW * 0.28f).coerceAtMost(28f)
                val h = size.height - 6f

                drawLine(gridColor, Offset(0f, h), Offset(size.width, h), strokeWidth = 2f)
                drawLine(gridColor.copy(alpha = 0.5f), Offset(0f, h * 0.5f), Offset(size.width, h * 0.5f), strokeWidth = 1f)

                points.forEachIndexed { i, pt ->
                    val cx = i * slotW + slotW / 2f
                    val incH = ((pt.income / maxVal) * h).toFloat().coerceAtLeast(if (pt.income > 0) 6f else 0f)
                    val expH = ((pt.expense / maxVal) * h).toFloat().coerceAtLeast(if (pt.expense > 0) 6f else 0f)

                    if (incH > 0f) {
                        drawRoundRect(
                            color = colors.income,
                            topLeft = Offset(cx - barW - 3f, h - incH),
                            size = Size(barW, incH),
                            cornerRadius = CornerRadius(6f, 6f),
                        )
                    }
                    if (expH > 0f) {
                        drawRoundRect(
                            color = colors.expense,
                            topLeft = Offset(cx + 3f, h - expH),
                            size = Size(barW, expH),
                            cornerRadius = CornerRadius(6f, 6f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
