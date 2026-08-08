package com.forge.gym.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.forge.gym.data.GymSettings
import com.forge.gym.data.local.MemberEntity
import com.forge.gym.data.local.PaymentEntity
import com.forge.gym.ui.components.GlassCard
import com.forge.gym.ui.components.PageHeader
import com.forge.gym.ui.theme.Coral
import com.forge.gym.ui.theme.Cyan
import com.forge.gym.ui.theme.Mint
import com.forge.gym.ui.theme.Purple
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class MoreDialog { Reminder, Plans, Settings, Logout }

@Composable
fun MoreScreen(
    settings: GymSettings,
    members: List<MemberEntity>,
    payments: List<PaymentEntity>,
    modifier: Modifier = Modifier,
    onSaveReminder: (String) -> Unit,
    onSavePlans: (String, String) -> Unit,
    onDarkMode: (Boolean) -> Unit,
    onAttendance: () -> Unit,
    onLogout: () -> Unit,
) {
    var dialog by remember { mutableStateOf<MoreDialog?>(null) }
    val context = LocalContext.current

    LazyColumn(
        modifier,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { PageHeader("Manage", "More") }
        item {
            GlassCard(Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(16.dp), color = Mint.copy(alpha = .12f), modifier = Modifier.size(48.dp)) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CloudDone, null, tint = Mint)
                        }
                    }
                    Spacer(Modifier.size(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Local data is protected", style = MaterialTheme.typography.titleMedium)
                        Text("Critical records ready for Supabase sync", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(shape = CircleShape, color = Mint.copy(alpha = .11f)) {
                        Text("Ready", Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = Mint, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MoreRow(Icons.Rounded.NotificationsActive, "Payment reminder", "Set your default WhatsApp message", Purple) { dialog = MoreDialog.Reminder }
                MoreRow(Icons.Rounded.CurrencyRupee, "Default plan prices", "Monthly and quarterly membership", Cyan) { dialog = MoreDialog.Plans }
                MoreRow(Icons.Rounded.Download, "Export data", "Share members and payments as CSV", Mint) {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_SUBJECT, "Forge Gym export")
                        putExtra(Intent.EXTRA_TEXT, createCsv(members, payments))
                    }
                    context.startActivity(Intent.createChooser(intent, "Export gym data"))
                }
                MoreRow(Icons.AutoMirrored.Rounded.FactCheck, "Attendance management", "View, correct, and audit check-ins", Purple, onAttendance)
                MoreRow(Icons.Rounded.Settings, "Settings", "Appearance and app preferences", Color(0xFFFFB547)) { dialog = MoreDialog.Settings }
            }
        }
        item {
            Surface(
                onClick = { dialog = MoreDialog.Logout },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Coral.copy(alpha = .07f),
                border = BorderStroke(1.dp, Coral.copy(alpha = .15f)),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.ExitToApp, null, tint = Coral)
                    Spacer(Modifier.size(12.dp))
                    Text("Log out", color = Coral, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        item { Spacer(Modifier.height(22.dp)) }
    }

    when (dialog) {
        MoreDialog.Reminder -> ReminderDialog(settings.reminder, { dialog = null }) { onSaveReminder(it); dialog = null }
        MoreDialog.Plans -> PlansDialog(settings, { dialog = null }) { monthly, quarterly -> onSavePlans(monthly, quarterly); dialog = null }
        MoreDialog.Settings -> SettingsDialog(settings.darkMode, { dialog = null }, onDarkMode)
        MoreDialog.Logout -> ConfirmLogout({ dialog = null }) { dialog = null; onLogout() }
        null -> Unit
    }
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, subtitle: String, tint: Color, onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), cornerRadius = 20.dp, padding = PaddingValues(14.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(14.dp), color = tint.copy(alpha = .11f), modifier = Modifier.size(42.dp)) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), tint = tint) }
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReminderDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Payment reminder") },
        text = {
            Column {
                Text("Use {name} and {date} as placeholders.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), minLines = 4, shape = RoundedCornerShape(15.dp))
            }
        },
        confirmButton = { TextButton(onClick = { if (text.isNotBlank()) onSave(text) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        shape = RoundedCornerShape(26.dp),
    )
}

@Composable
private fun PlansDialog(settings: GymSettings, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var monthly by remember(settings) { mutableStateOf(settings.monthlyPlan) }
    var quarterly by remember(settings) { mutableStateOf(settings.quarterlyPlan) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Default plan prices") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(monthly, { monthly = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Monthly (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(quarterly, { quarterly = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Quarterly (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(monthly, quarterly) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        shape = RoundedCornerShape(26.dp),
    )
}

@Composable
private fun SettingsDialog(darkMode: Boolean, onDismiss: () -> Unit, onDarkMode: (Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Dark appearance", style = MaterialTheme.typography.titleMedium)
                    Text("Reduce glare in low light", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = darkMode, onCheckedChange = onDarkMode)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        shape = RoundedCornerShape(26.dp),
    )
}

@Composable
private fun ConfirmLogout(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log out?") },
        text = { Text("Your local gym data will stay safely on this device.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Log out", color = Coral) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        shape = RoundedCornerShape(26.dp),
    )
}

private fun createCsv(members: List<MemberEntity>, payments: List<PaymentEntity>): String = buildString {
    appendLine("MEMBERS")
    appendLine("name,age,phone,plan,status")
    members.forEach { appendLine("\"${it.name}\",${it.age},${it.phone},${it.planName},${if (it.active) "active" else "paused"}") }
    appendLine()
    appendLine("PAYMENTS")
    appendLine("member,amount_rupees,medium,paid_at")
    val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
    payments.forEach {
        val date = Instant.ofEpochMilli(it.paidAt).atZone(ZoneId.systemDefault()).toLocalDateTime().format(formatter)
        appendLine("\"${it.memberName}\",${it.amountPaise / 100.0},${it.medium},$date")
    }
}
