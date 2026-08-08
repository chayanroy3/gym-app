package com.forge.gym.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.forge.gym.ui.GymUiState
import com.forge.gym.ui.components.GlassCard
import com.forge.gym.ui.components.PageHeader
import com.forge.gym.ui.components.RevenueChart
import com.forge.gym.ui.components.formatRupees
import com.forge.gym.ui.theme.Coral
import com.forge.gym.ui.theme.Mint
import com.forge.gym.ui.theme.Purple
import java.time.LocalDate

@Composable
fun RevenueScreen(state: GymUiState, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { PageHeader("Performance", "Revenue") }
        item {
            GlassCard(
                Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                padding = PaddingValues(20.dp),
            ) {
                Box(Modifier.fillMaxWidth()) {
                    Column {
                        Text("This month", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(5.dp))
                        Text(formatRupees(state.metrics.monthRevenuePaise), style = MaterialTheme.typography.headlineLarge)
                        Spacer(Modifier.height(12.dp))
                        TrendPill(true, "12.4%", "from last month")
                    }
                    Box(
                        Modifier.align(Alignment.TopEnd).size(54.dp).background(
                            Brush.linearGradient(listOf(Purple, Color(0xFF9D88FF))),
                            RoundedCornerShape(18.dp),
                        ),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.AutoGraph, null, tint = Color.White, modifier = Modifier.size(25.dp)) }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallRevenueCard("Today", state.metrics.todayRevenuePaise, Icons.Rounded.Today, true, "+8.2%", Modifier.weight(1f))
                SmallRevenueCard("This year", state.metrics.yearRevenuePaise, Icons.Rounded.CalendarMonth, false, "-2.1%", Modifier.weight(1f))
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Monthly revenue", style = MaterialTheme.typography.titleLarge)
                            Text("Collection trend for this year", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = .1f),
                        ) { Text(LocalDate.now().year.toString(), Modifier.padding(horizontal = 11.dp, vertical = 7.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge) }
                    }
                    Spacer(Modifier.height(20.dp))
                    RevenueChart(state.monthlyRevenue, Modifier.fillMaxWidth())
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SmallRevenueCard(
    label: String,
    amount: Long,
    icon: ImageVector,
    positive: Boolean,
    trend: String,
    modifier: Modifier,
) {
    GlassCard(modifier, padding = PaddingValues(15.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .11f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.primary) }
                Spacer(Modifier.size(9.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(13.dp))
            Text(formatRupees(amount, compact = true), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(7.dp))
            TrendPill(positive, trend, null)
        }
    }
}

@Composable
private fun TrendPill(positive: Boolean, value: String, suffix: String?) {
    val color = if (positive) Mint else Coral
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = color.copy(alpha = .11f)) {
            Row(Modifier.padding(horizontal = 7.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (positive) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward, null, Modifier.size(13.dp), tint = color)
                Text(value, color = color, style = MaterialTheme.typography.labelMedium)
            }
        }
        if (suffix != null) {
            Spacer(Modifier.size(7.dp))
            Text(suffix, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
