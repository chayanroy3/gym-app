package com.forge.gym.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.forge.gym.data.AttendancePoint
import com.forge.gym.data.MonthlyRevenue
import com.forge.gym.ui.theme.Cyan
import com.forge.gym.ui.theme.Mint
import com.forge.gym.ui.theme.Purple
import java.text.NumberFormat
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun AppBackdrop(content: @Composable () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.red < 0.1f
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = if (dark) {
                        listOf(Color(0xFF0C111D), Color(0xFF10192A), Color(0xFF0C111D))
                    } else {
                        listOf(Color(0xFFF8F8FD), Color(0xFFEEF2FA), Color(0xFFF7F9FC))
                    },
                    start = Offset.Zero,
                    end = Offset.Infinite,
                ),
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Purple.copy(alpha = if (dark) 0.11f else 0.07f), size.minDimension * .55f, Offset(size.width * .93f, size.height * .05f))
            drawCircle(Cyan.copy(alpha = if (dark) 0.08f else 0.06f), size.minDimension * .45f, Offset(size.width * .04f, size.height * .62f))
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    padding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val surface = MaterialTheme.colorScheme.surface
    val cardModifier = modifier
        .clip(shape)
        .background(surface.copy(alpha = .78f))
        .border(BorderStroke(1.dp, Color.White.copy(alpha = .46f)), shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(padding)
    Box(cardModifier) { content() }
}

@Composable
fun PageHeader(
    eyebrow: String,
    title: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(eyebrow.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.headlineLarge)
        }
        trailing?.invoke()
    }
}

@Composable
fun SearchAndTools(
    query: String,
    onQueryChange: (String) -> Unit,
    onSort: () -> Unit,
    onFilter: () -> Unit,
    showTools: Boolean = true,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = .82f))
                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = .06f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isBlank()) Text("Search by name", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        inner()
                    }
                }
            },
        )
        if (showTools) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolPill("Sort by", Icons.AutoMirrored.Rounded.Sort, onSort)
                ToolPill("Filter", Icons.Rounded.FilterList, onFilter)
            }
        }
    }
}

@Composable
fun ToolPill(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface.copy(alpha = .78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = .08f)),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(7.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun PrimaryAction(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        contentPadding = PaddingValues(horizontal = 14.dp),
    ) {
        Icon(icon, null, Modifier.size(19.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, maxLines = 1)
    }
}

@Composable
fun InitialAvatar(name: String, modifier: Modifier = Modifier) {
    val palette = listOf(Purple, Cyan, Mint, Color(0xFFFFB547))
    val color = palette[kotlin.math.abs(name.hashCode()) % palette.size]
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = .15f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(name.take(1).uppercase(), color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AttendanceChart(points: List<AttendancePoint>, modifier: Modifier = Modifier) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(points) { target = 1f }
    val progress by animateFloatAsState(target, tween(650), label = "attendance")
    val max = (points.maxOfOrNull { it.count } ?: 1).toFloat()
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .06f)

    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            if (points.isEmpty()) return@Canvas
            val slot = size.width / points.size
            val width = (slot * .53f).coerceAtLeast(3.dp.toPx())
            for (level in 1..3) {
                val y = size.height * level / 4
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            points.forEachIndexed { index, point ->
                val height = (point.count / max) * size.height * .88f * progress
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Cyan, Purple), startY = size.height - height, endY = size.height),
                    topLeft = Offset(slot * index + (slot - width) / 2, size.height - height),
                    size = Size(width, height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(width / 2, width / 2),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("7am", "10am", "1pm", "4pm", "7pm", "10pm").forEach {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun RevenueChart(points: List<MonthlyRevenue>, modifier: Modifier = Modifier) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(points) { target = 1f }
    val progress by animateFloatAsState(target, tween(700), label = "revenue")
    val max = (points.maxOfOrNull { it.amountPaise } ?: 1).toFloat()
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .07f)

    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(190.dp)) {
            if (points.isEmpty()) return@Canvas
            val slot = size.width / points.size
            val barWidth = slot * .56f
            repeat(4) { index ->
                val y = size.height * index / 4
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx(), StrokeCap.Round)
            }
            points.forEachIndexed { index, point ->
                val height = (point.amountPaise / max) * size.height * .88f * progress
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Purple, Purple.copy(alpha = .48f))),
                    topLeft = Offset(slot * index + (slot - barWidth) / 2, size.height - height),
                    size = Size(barWidth, height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2, barWidth / 2),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            points.filterIndexed { index, _ -> index % 2 == 0 }.forEach {
                Text(Month.of(it.month).getDisplayName(TextStyle.SHORT, Locale.getDefault()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

fun formatRupees(paise: Long, compact: Boolean = false): String {
    val rupees = paise / 100.0
    if (compact) {
        return when {
            rupees >= 100_000 -> "₹%.1fL".format(rupees / 100_000).replace(".0", "")
            rupees >= 1_000 -> "₹%.1fK".format(rupees / 1_000).replace(".0", "")
            else -> "₹%.0f".format(rupees)
        }
    }
    return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).format(rupees).replace(".00", "")
}

@Composable
fun NoRippleClick(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick)) { content() }
}
