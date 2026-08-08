package com.forge.gym.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.forge.gym.data.local.PaymentEntity
import com.forge.gym.ui.components.GlassCard
import com.forge.gym.ui.components.InitialAvatar
import com.forge.gym.ui.components.PageHeader
import com.forge.gym.ui.components.SearchAndTools
import com.forge.gym.ui.components.formatRupees
import com.forge.gym.ui.theme.Mint
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class PaymentSort { Newest, Oldest, AmountHigh, AmountLow }
private enum class PaymentFilter { All, UPI, Cash, Card, Bank }

@Composable
fun PaymentsScreen(payments: List<PaymentEntity>, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(PaymentSort.Newest) }
    var filter by remember { mutableStateOf(PaymentFilter.All) }
    var showSort by remember { mutableStateOf(false) }
    var showFilter by remember { mutableStateOf(false) }

    val visible = remember(payments, query, sort, filter) {
        payments.filter {
            (query.isBlank() || it.memberName.contains(query, true) || it.medium.contains(query, true)) &&
                (filter == PaymentFilter.All || it.medium.equals(filter.name, true))
        }.let { list ->
            when (sort) {
                PaymentSort.Newest -> list.sortedByDescending { it.paidAt }
                PaymentSort.Oldest -> list.sortedBy { it.paidAt }
                PaymentSort.AmountHigh -> list.sortedByDescending { it.amountPaise }
                PaymentSort.AmountLow -> list.sortedBy { it.amountPaise }
            }
        }
    }
    val grouped = visible.groupBy { it.localDate() }

    LazyColumn(
        modifier,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { PageHeader("Transactions", "Payments") }
        item {
            Box {
                SearchAndTools(query, { query = it }, { showSort = true }, { showFilter = true })
                DropdownMenu(showSort, { showSort = false }) {
                    PaymentSort.entries.forEach { option ->
                        DropdownMenuItem({ Text(option.name.replace("Amount", "Amount ")) }, { sort = option; showSort = false })
                    }
                }
                DropdownMenu(showFilter, { showFilter = false }) {
                    PaymentFilter.entries.forEach { option ->
                        DropdownMenuItem({ Text("Medium: ${option.name}") }, { filter = option; showFilter = false })
                    }
                }
            }
        }
        grouped.forEach { (date, rows) ->
            item(key = "date-$date") { DateHeader(date, rows.sumOf { it.amountPaise }) }
            items(rows, key = { "payment-${it.id}" }) { payment -> PaymentRow(payment) }
        }
        if (visible.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 52.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Payments, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.size(10.dp))
                    Text("No payments found", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        item { Spacer(Modifier.size(30.dp)) }
    }
}

@Composable
private fun DateHeader(date: LocalDate, total: Long) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, start = 3.dp, end = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(date.smartLabel(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Text(formatRupees(total), style = MaterialTheme.typography.labelMedium, color = Mint)
    }
}

@Composable
private fun PaymentRow(payment: PaymentEntity) {
    GlassCard(Modifier.fillMaxWidth(), cornerRadius = 20.dp, padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(payment.memberName, Modifier.size(45.dp))
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(payment.memberName, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Spacer(Modifier.size(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(payment.mediumIcon(), null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.size(5.dp))
                    Text(
                        "${payment.medium}  •  ${payment.timeLabel()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("+${formatRupees(payment.amountPaise)}", style = MaterialTheme.typography.titleMedium, color = Mint)
                Text("Received", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun PaymentEntity.localDate(): LocalDate = Instant.ofEpochMilli(paidAt).atZone(ZoneId.systemDefault()).toLocalDate()

private fun PaymentEntity.timeLabel(): String = Instant.ofEpochMilli(paidAt)
    .atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("h:mm a"))

private fun LocalDate.smartLabel(): String = when (this) {
    LocalDate.now() -> "Today"
    LocalDate.now().minusDays(1) -> "Yesterday"
    else -> format(DateTimeFormatter.ofPattern("EEE, dd MMM"))
}

private fun PaymentEntity.mediumIcon(): ImageVector = when (medium.lowercase()) {
    "upi" -> Icons.Rounded.QrCode2
    "card" -> Icons.Rounded.CreditCard
    "bank" -> Icons.Rounded.AccountBalance
    else -> Icons.Rounded.CurrencyRupee
}

