package com.forge.gym.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.forge.gym.data.local.MemberEntity

@Composable
fun AddMemberSheet(
    onDismiss: () -> Unit,
    onSave: (name: String, age: Int, phone: String, plan: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var plan by remember { mutableStateOf("Monthly") }
    val valid = name.isNotBlank() && (age.toIntOrNull() ?: 0) in 14..90 && phone.filter(Char::isDigit).length >= 10

    EntrySheet("Add new member", "Create a member profile in a few seconds.", onDismiss) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Full name") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(age, { age = it.filter(Char::isDigit).take(2) }, Modifier.weight(.35f), label = { Text("Age") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(16.dp))
            OutlinedTextField(phone, { phone = it.filter(Char::isDigit).take(10) }, Modifier.weight(.65f), label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(16.dp))
        }
        Text("Membership plan", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Monthly", "Quarterly", "Annual").forEach { value ->
                FilterChip(
                    selected = plan == value,
                    onClick = { plan = value },
                    label = { Text(value) },
                    leadingIcon = if (plan == value) ({ Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }) else null,
                )
            }
        }
        Button(
            onClick = { onSave(name, age.toInt(), phone, plan); onDismiss() },
            enabled = valid,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(17.dp),
        ) { Text("Add member") }
    }
}

@Composable
fun AddPaymentSheet(
    members: List<MemberEntity>,
    onDismiss: () -> Unit,
    onSave: (member: String, amount: Long, medium: String) -> Unit,
) {
    var member by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var medium by remember { mutableStateOf("UPI") }
    val selectedMember = remember(member, members) { members.firstOrNull { it.name.equals(member.trim(), true) } }
    val suggestions = remember(member, members) {
        if (member.length < 2) emptyList() else members.filter { it.name.contains(member, true) }.take(3)
    }
    val valid = selectedMember != null && (amount.toLongOrNull() ?: 0) > 0

    EntrySheet("Record payment", "Add a received payment to today's collection.", onDismiss) {
        OutlinedTextField(member, { member = it }, Modifier.fillMaxWidth(), label = { Text("Member name") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        suggestions.forEach { suggestion ->
            FilterChip(selected = member == suggestion.name, onClick = { member = suggestion.name }, label = { Text(suggestion.name) })
        }
        if (member.isNotBlank() && selectedMember == null) {
            Text("Select an existing member so the payment stays linked.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        OutlinedTextField(
            amount,
            { amount = it.filter(Char::isDigit).take(7) },
            Modifier.fillMaxWidth(),
            label = { Text("Amount (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
        )
        Text("Payment medium", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("UPI", "Cash", "Card", "Bank").forEach { value ->
                FilterChip(
                    selected = medium == value,
                    onClick = { medium = value },
                    label = { Text(value) },
                    leadingIcon = if (medium == value) ({ Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }) else null,
                )
            }
        }
        Button(
            onClick = { onSave(member, amount.toLong(), medium); onDismiss() },
            enabled = valid,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(17.dp),
        ) { Text("Save payment") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntrySheet(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .imePadding()
                .padding(PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp)),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            content()
        }
    }
}
