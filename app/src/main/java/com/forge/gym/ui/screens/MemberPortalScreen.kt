package com.forge.gym.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.forge.gym.data.local.AttendanceEntity
import com.forge.gym.data.local.MemberEntity
import com.forge.gym.ui.components.AppBackdrop
import com.forge.gym.ui.components.GlassCard
import com.forge.gym.ui.components.InitialAvatar
import com.forge.gym.ui.theme.Cyan
import com.forge.gym.ui.theme.Mint
import com.forge.gym.ui.theme.Purple
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun MemberPortalScreen(
    member: MemberEntity,
    sessions: List<AttendanceEntity>,
    onCheckIn: () -> Unit,
    onCheckOut: (Long) -> Unit,
    onLogout: () -> Unit,
) {
    val own = sessions.filter { it.memberId == member.id || it.memberName == member.name }
    val open = own.firstOrNull { it.checkOutAt == null }
    AppBackdrop {
        LazyColumn(
            Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InitialAvatar(member.name)
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Hello, ${member.name.substringBefore(' ')}", style = MaterialTheme.typography.headlineMedium)
                        Text(member.planName + " member", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onLogout) { Icon(Icons.AutoMirrored.Rounded.ExitToApp, "Log out") }
                }
            }
            item {
                GlassCard(Modifier.fillMaxWidth(), cornerRadius = 28.dp, padding = PaddingValues(22.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            Modifier.size(82.dp).background(
                                Brush.linearGradient(if (open == null) listOf(Purple, Cyan) else listOf(Mint, Cyan)),
                                CircleShape,
                            ),
                            contentAlignment = Alignment.Center,
                        ) { Icon(if (open == null) Icons.Rounded.Fingerprint else Icons.Rounded.CheckCircle, null, Modifier.size(40.dp), tint = Color.White) }
                        Spacer(Modifier.height(16.dp))
                        Text(if (open == null) "Ready to train?" else "You’re checked in", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            if (open == null) "Tap below when you enter the gym" else "Since ${open.timeLabel(open.checkInAt)} • remember to check out",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = { if (open == null) onCheckIn() else onCheckOut(open.id) },
                            Modifier.fillMaxWidth().height(58.dp),
                            shape = RoundedCornerShape(19.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (open == null) Purple else Mint),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, null)
                            Spacer(Modifier.size(8.dp))
                            Text(if (open == null) "Check in now" else "Check out", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            item { Text("Recent attendance", style = MaterialTheme.typography.titleLarge) }
            items(own.filter { it.checkOutAt != null }.take(5), key = { it.id }) { row ->
                GlassCard(Modifier.fillMaxWidth(), cornerRadius = 19.dp, padding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(13.dp), color = Mint.copy(alpha = .11f), modifier = Modifier.size(42.dp)) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.CheckCircle, null, tint = Mint) }
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(row.dateLabel(), style = MaterialTheme.typography.titleMedium)
                            Text("${row.timeLabel(row.checkInAt)} – ${row.checkOutAt?.let(row::timeLabel)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(row.duration(), color = Mint, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private fun AttendanceEntity.timeLabel(epoch: Long): String = Instant.ofEpochMilli(epoch).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("h:mm a"))
private fun AttendanceEntity.dateLabel(): String {
    val date = Instant.ofEpochMilli(checkInAt).atZone(ZoneId.systemDefault()).toLocalDate()
    return if (date == LocalDate.now()) "Today" else date.format(DateTimeFormatter.ofPattern("EEE, dd MMM"))
}
private fun AttendanceEntity.duration(): String {
    val minutes = Duration.ofMillis((checkOutAt ?: checkInAt) - checkInAt).toMinutes()
    return "${minutes / 60}h ${minutes % 60}m"
}
