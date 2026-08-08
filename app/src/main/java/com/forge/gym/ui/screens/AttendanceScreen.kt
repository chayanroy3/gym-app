package com.forge.gym.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.forge.gym.data.local.AttendanceEntity
import com.forge.gym.ui.components.GlassCard
import com.forge.gym.ui.components.InitialAvatar
import com.forge.gym.ui.components.SearchAndTools
import com.forge.gym.ui.theme.Cyan
import com.forge.gym.ui.theme.Mint
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AttendanceScreen(
    sessions: List<AttendanceEntity>,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onUpdate: (id: Long, checkIn: Long, checkOut: Long?, note: String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var todayOnly by remember { mutableStateOf(true) }
    var edit by remember { mutableStateOf<AttendanceEntity?>(null) }
    val visible = remember(sessions, query, todayOnly) {
        sessions.filter {
            it.memberName.contains(query, true) && (!todayOnly || it.localDate() == LocalDate.now())
        }
    }

    LazyColumn(
        modifier,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = .78f)) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                }
                Spacer(Modifier.size(12.dp))
                Column {
                    Text("ATTENDANCE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Manage sessions", style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
        item {
            SearchAndTools(query, { query = it }, {}, {}, showTools = false)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(todayOnly, { todayOnly = true }, { Text("Today") })
                FilterChip(!todayOnly, { todayOnly = false }, { Text("All history") })
                Spacer(Modifier.weight(1f))
                Surface(shape = CircleShape, color = Cyan.copy(alpha = .11f)) {
                    Text("${visible.size} sessions", Modifier.padding(horizontal = 10.dp, vertical = 7.dp), color = Cyan, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        items(visible, key = { it.id }) { row -> AttendanceRow(row) { edit = row } }
        if (visible.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.AutoMirrored.Rounded.FactCheck, null, Modifier.size(42.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.size(10.dp))
                    Text("No attendance sessions", style = MaterialTheme.typography.titleMedium)
                    Text("Check-ins will appear here", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    edit?.let { row ->
        EditAttendanceDialog(row, { edit = null }) { checkIn, checkOut, note ->
            onUpdate(row.id, checkIn, checkOut, note)
            edit = null
        }
    }
}

@Composable
private fun AttendanceRow(row: AttendanceEntity, onEdit: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), cornerRadius = 20.dp, padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(row.memberName)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(row.memberName, style = MaterialTheme.typography.titleMedium)
                    if (row.modifiedByOwner) {
                        Spacer(Modifier.size(7.dp))
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = .1f)) {
                            Text("Edited", Modifier.padding(horizontal = 7.dp, vertical = 3.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Spacer(Modifier.size(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccessTime, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.size(5.dp))
                    Text(
                        "${row.time(row.checkInAt)}  →  ${row.checkOutAt?.let(row::time) ?: "Inside"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                row.durationLabel()?.let { Text(it, color = Mint, style = MaterialTheme.typography.labelMedium) }
            }
            Surface(
                onClick = onEdit,
                shape = RoundedCornerShape(13.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = .09f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .12f)),
            ) { Icon(Icons.Rounded.Edit, "Edit", Modifier.padding(10.dp).size(18.dp), tint = MaterialTheme.colorScheme.primary) }
        }
    }
}

@Composable
private fun EditAttendanceDialog(row: AttendanceEntity, onDismiss: () -> Unit, onSave: (Long, Long?, String) -> Unit) {
    var checkIn by remember(row) { mutableStateOf(row.time(row.checkInAt)) }
    var checkOut by remember(row) { mutableStateOf(row.checkOutAt?.let(row::time).orEmpty()) }
    var note by remember(row) { mutableStateOf(row.note) }
    val date = row.localDate()
    fun toEpoch(value: String): Long? = runCatching {
        date.atTime(LocalTime.parse(value, DateTimeFormatter.ofPattern("HH:mm"))).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }.getOrNull()
    val start = toEpoch(checkIn)
    val end = checkOut.takeIf(String::isNotBlank)?.let(::toEpoch)
    val timesChanged = start != row.checkInAt || end != row.checkOutAt
    val valid = start != null && (checkOut.isBlank() || (end != null && end >= start)) && (!timesChanged || note.isNotBlank())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit attendance") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Text(row.memberName, style = MaterialTheme.typography.titleMedium)
                Text("Use 24-hour time (HH:mm). Leave exit empty if still inside.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    OutlinedTextField(checkIn, { checkIn = it.take(5) }, Modifier.weight(1f), label = { Text("Check in") }, singleLine = true)
                    OutlinedTextField(checkOut, { checkOut = it.take(5) }, Modifier.weight(1f), label = { Text("Check out") }, singleLine = true)
                }
                OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Reason / note") }, minLines = 2)
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = { onSave(start!!, end, note) }) { Text("Save change") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        shape = RoundedCornerShape(26.dp),
    )
}

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private fun AttendanceEntity.localDate(): LocalDate = Instant.ofEpochMilli(checkInAt).atZone(ZoneId.systemDefault()).toLocalDate()
private fun AttendanceEntity.time(epoch: Long): String = Instant.ofEpochMilli(epoch).atZone(ZoneId.systemDefault()).format(timeFormatter)
private fun AttendanceEntity.durationLabel(): String? = checkOutAt?.let {
    val minutes = Duration.ofMillis(it - checkInAt).toMinutes().coerceAtLeast(0)
    "${minutes / 60}h ${minutes % 60}m"
}
