package com.forge.gym.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.forge.gym.ui.GymUiState
import com.forge.gym.ui.components.AttendanceChart
import com.forge.gym.ui.components.GlassCard
import com.forge.gym.ui.components.PageHeader
import com.forge.gym.ui.components.PrimaryAction
import com.forge.gym.ui.components.formatRupees
import com.forge.gym.ui.theme.Cyan
import com.forge.gym.ui.theme.Mint
import com.forge.gym.ui.theme.Purple
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    state: GymUiState,
    modifier: Modifier = Modifier,
    onAddMember: () -> Unit,
    onAddPayment: () -> Unit,
) {
    var revenuePeriod by remember { mutableStateOf(RevenuePeriod.Today) }
    LazyColumn(
        modifier = modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PageHeader(
                eyebrow = "Good morning",
                title = "Your gym at a glance",
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = .72f),
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CalendarToday, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.size(7.dp))
                            Text(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM")), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                },
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    modifier = Modifier.weight(1f),
                    title = "Revenue",
                    value = if (revenuePeriod == RevenuePeriod.Today) state.metrics.todayRevenuePaise else state.metrics.monthRevenuePaise,
                    icon = Icons.Rounded.CurrencyRupee,
                    accent = Purple,
                    trend = "+12.4%",
                    toggle = {
                        TinyToggle(revenuePeriod) { revenuePeriod = it }
                    },
                )
                MemberMetricCard(
                    modifier = Modifier.weight(1f),
                    count = state.metrics.totalActiveMembers,
                    added = state.metrics.membersAddedThisMonth,
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryAction("New member", Icons.Rounded.PersonAdd, Modifier.weight(1f), onAddMember)
                PrimaryAction("Add payment", Icons.Rounded.Add, Modifier.weight(1f), onAddPayment)
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Gym traffic", style = MaterialTheme.typography.titleLarge)
                            Text("Members present • every 30 min", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(shape = CircleShape, color = Mint.copy(alpha = .12f)) {
                            Row(Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.foundation.layout.Box(Modifier.size(7.dp).background(Mint, CircleShape))
                                Spacer(Modifier.size(6.dp))
                                Text("Live", color = Mint, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    AttendanceChart(state.attendance, Modifier.fillMaxWidth())
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

private enum class RevenuePeriod { Today, Month }

@Composable
private fun MetricCard(
    title: String,
    value: Long,
    icon: ImageVector,
    accent: Color,
    trend: String,
    modifier: Modifier = Modifier,
    toggle: @Composable () -> Unit,
) {
    GlassCard(modifier, padding = androidx.compose.foundation.layout.PaddingValues(15.dp)) {
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(34.dp).background(accent.copy(alpha = .13f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, null, Modifier.size(18.dp), tint = accent) }
                Spacer(Modifier.weight(1f))
                toggle()
            }
            Spacer(Modifier.height(16.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            AnimatedContent(
                targetState = value,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) using SizeTransform(clip = false) },
                label = "revenue-value",
            ) { amount ->
                Text(formatRupees(amount, compact = true), style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ArrowUpward, null, Modifier.size(13.dp), tint = Mint)
                Text(trend, color = Mint, style = MaterialTheme.typography.labelMedium)
                Text(" vs last", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun MemberMetricCard(modifier: Modifier, count: Int, added: Int) {
    GlassCard(modifier, padding = androidx.compose.foundation.layout.PaddingValues(15.dp)) {
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(34.dp).background(Cyan.copy(alpha = .13f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Groups, null, Modifier.size(18.dp), tint = Cyan) }
                Spacer(Modifier.weight(1f))
                Text("Active", style = MaterialTheme.typography.labelMedium, color = Cyan)
            }
            Spacer(Modifier.height(16.dp))
            Text("Total members", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            Text(count.toString(), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ArrowUpward, null, Modifier.size(13.dp), tint = Mint)
                Text("+$added", color = Mint, style = MaterialTheme.typography.labelMedium)
                Text(" this month", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun TinyToggle(selected: RevenuePeriod, onSelect: (RevenuePeriod) -> Unit) {
    Row(Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .7f), CircleShape).padding(2.dp)) {
        listOf(RevenuePeriod.Today to "D", RevenuePeriod.Month to "M").forEach { (period, label) ->
            Surface(
                onClick = { onSelect(period) },
                color = if (selected == period) MaterialTheme.colorScheme.primary else Color.Transparent,
                contentColor = if (selected == period) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                shape = CircleShape,
            ) { Text(label, Modifier.padding(horizontal = 7.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium) }
        }
    }
}

