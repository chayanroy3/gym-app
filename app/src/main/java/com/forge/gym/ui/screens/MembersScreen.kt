package com.forge.gym.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.forge.gym.data.local.MemberEntity
import com.forge.gym.ui.components.GlassCard
import com.forge.gym.ui.components.InitialAvatar
import com.forge.gym.ui.components.PageHeader
import com.forge.gym.ui.components.SearchAndTools
import com.forge.gym.ui.theme.Mint

private enum class MemberSort { Name, Newest, Age }
private enum class MemberFilter { All, Active, Paused }

@Composable
fun MembersScreen(members: List<MemberEntity>, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(MemberSort.Name) }
    var filter by remember { mutableStateOf(MemberFilter.All) }
    var showSort by remember { mutableStateOf(false) }
    var showFilter by remember { mutableStateOf(false) }

    val visible = remember(members, query, sort, filter) {
        members
            .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) || it.phone.contains(query) }
            .filter {
                when (filter) {
                    MemberFilter.All -> true
                    MemberFilter.Active -> it.active
                    MemberFilter.Paused -> !it.active
                }
            }
            .let { list ->
                when (sort) {
                    MemberSort.Name -> list.sortedBy { it.name.lowercase() }
                    MemberSort.Newest -> list.sortedByDescending { it.joinedAt }
                    MemberSort.Age -> list.sortedBy { it.age }
                }
            }
    }

    LazyColumn(
        modifier,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeader(
                eyebrow = "Directory",
                title = "Members",
                trailing = {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = .11f)) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Groups, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.size(6.dp))
                            Text(members.count { it.active }.toString(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                },
            )
        }
        item {
            Box {
                SearchAndTools(query, { query = it }, { showSort = true }, { showFilter = true })
                DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                    MemberSort.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text("Sort: ${option.name}") },
                            onClick = { sort = option; showSort = false },
                        )
                    }
                }
                DropdownMenu(expanded = showFilter, onDismissRequest = { showFilter = false }) {
                    MemberFilter.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text("Show: ${option.name}") },
                            onClick = { filter = option; showFilter = false },
                        )
                    }
                }
            }
        }
        if (visible.isEmpty()) {
            item { EmptyMembers() }
        } else {
            items(visible, key = { it.id }) { member -> MemberRow(member) }
        }
        item { Spacer(Modifier.size(80.dp)) }
    }
}

@Composable
private fun MemberRow(member: MemberEntity) {
    val context = LocalContext.current
    GlassCard(Modifier.fillMaxWidth(), cornerRadius = 21.dp, padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(member.name)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(member.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.size(7.dp))
                    Surface(shape = CircleShape, color = (if (member.active) Mint else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = .12f)) {
                        Text(
                            if (member.active) "Active" else "Paused",
                            Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (member.active) Mint else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.size(3.dp))
                Text("${member.age} yrs  •  ${member.planName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.size(8.dp))
            QuickIcon(Icons.Rounded.Call, "Call") {
                context.startActivity(Intent(Intent.ACTION_DIAL, "tel:${member.phone}".toUri()))
            }
            Spacer(Modifier.size(7.dp))
            QuickIcon(Icons.AutoMirrored.Rounded.Chat, "WhatsApp", isWhatsapp = true) {
                val number = member.whatsapp.filter(Char::isDigit)
                context.startActivity(Intent(Intent.ACTION_VIEW, "https://wa.me/91$number".toUri()))
            }
        }
    }
}

@Composable
private fun QuickIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, isWhatsapp: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(39.dp),
        shape = RoundedCornerShape(13.dp),
        color = if (isWhatsapp) Mint.copy(alpha = .10f) else MaterialTheme.colorScheme.primary.copy(alpha = .09f),
        border = BorderStroke(1.dp, (if (isWhatsapp) Mint else MaterialTheme.colorScheme.primary).copy(alpha = .12f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, label, Modifier.size(18.dp), tint = if (isWhatsapp) Mint else MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun EmptyMembers() {
    Column(Modifier.fillMaxWidth().padding(vertical = 52.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.Person, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.size(10.dp))
        Text("No members found", style = MaterialTheme.typography.titleMedium)
        Text("Try changing your search or filters", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
