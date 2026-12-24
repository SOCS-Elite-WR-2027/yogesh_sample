package com.chittrack.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.chittrack.app.data.local.PaymentEntity
import com.chittrack.app.data.model.FinanceCalculator
import com.chittrack.app.data.model.MemberMonthPaymentItem
import com.chittrack.app.data.model.PaymentStatus
import com.chittrack.app.ui.components.EmptyStateView
import com.chittrack.app.ui.components.InfoLine
import com.chittrack.app.ui.components.MonthSwitcherBar
import com.chittrack.app.ui.components.PaidStatusBadge
import com.chittrack.app.ui.components.PendingStatusBadge
import com.chittrack.app.ui.components.SectionCard
import com.chittrack.app.ui.components.SimpleDropdownField
import com.chittrack.app.ui.state.ChitTrackUiState
import com.chittrack.app.ui.state.ChitTrackViewModel
import com.chittrack.app.ui.theme.BluePrimary
import com.chittrack.app.ui.theme.PaidGreen
import com.chittrack.app.ui.theme.PendingRed
import com.chittrack.app.ui.theme.SurfaceWhite
import com.chittrack.app.ui.theme.TextSecondary
import com.chittrack.app.util.Formatters
import com.chittrack.app.util.Validators

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentsScreen(
    state: ChitTrackUiState,
    viewModel: ChitTrackViewModel,
    onOpenReminders: () -> Unit
) {
    val selectedGroup = state.groups.firstOrNull { it.id == state.selectedPaymentGroupId }
    val paymentItems = if (selectedGroup != null) {
        viewModel.paymentItemsFor(state, selectedGroup.id, state.selectedPaymentMonthKey)
    } else {
        emptyList()
    }
    val activePayments = paymentItems.mapNotNull { it.payment }
    val totals = if (selectedGroup != null) {
        FinanceCalculator.calculateGroupMonthTotals(
            monthlyContribution = selectedGroup.monthlyContribution,
            activeMemberCount = paymentItems.size,
            activePaymentsForGroupMonth = activePayments
        )
    } else null

    var recordingItem by remember { mutableStateOf<MemberMonthPaymentItem?>(null) }
    var reversingPayment by remember { mutableStateOf<PaymentEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Monthly Payments", color = SurfaceWhite, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onOpenReminders) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = "Reminders", tint = SurfaceWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BluePrimary)
            )
        }
    ) { padding ->
        if (state.groups.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.Payments,
                title = "No chit groups yet",
                subtitle = "Create a group and add members to start tracking monthly payments.",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SimpleDropdownField(
                        label = "Select Chit Group",
                        options = state.groups,
                        selectedOption = selectedGroup,
                        optionLabel = { "${it.name} (${it.status})" },
                        onOptionSelected = { viewModel.selectPaymentGroup(it.id) }
                    )
                }
                item {
                    MonthSwitcherBar(
                        monthKey = state.selectedPaymentMonthKey,
                        onPrevious = {
                            viewModel.selectPaymentMonth(
                                Formatters.shiftMonthKey(state.selectedPaymentMonthKey, -1)
                            )
                        },
                        onNext = {
                            viewModel.selectPaymentMonth(
                                Formatters.shiftMonthKey(state.selectedPaymentMonthKey, 1)
                            )
                        }
                    )
                }
                if (totals != null && selectedGroup != null) {
                    item {
                        SectionCard {
                            Text("Collection Summary", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            InfoLine("Total Expected", Formatters.formatCurrency(totals.expectedAmount))
                            InfoLine("Total Collected", Formatters.formatCurrency(totals.collectedAmount), PaidGreen)
                            InfoLine("Pending Amount", Formatters.formatCurrency(totals.pendingAmount), PendingRed)
                            InfoLine("Paid / Pending Members", "${totals.paidCount} paid • ${totals.pendingCount} pending")
                        }
                    }
                }

                if (paymentItems.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Default.Payments,
                            title = "No active members in this group",
                            subtitle = "Add members to this group from the Members tab."
                        )
                    }
                } else {
                    items(paymentItems, key = { "${it.group.id}_${it.member.id}_${it.monthKey}" }) { item ->
                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.member.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = item.member.mobileNumber,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                when (item.status) {
                                    PaymentStatus.PAID -> PaidStatusBadge()
                                    PaymentStatus.OVERDUE -> PendingStatusBadge(isOverdue = true)
                                    PaymentStatus.PENDING -> PendingStatusBadge(isOverdue = false)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (item.payment != null) {
                                InfoLine("Amount Paid", Formatters.formatCurrency(item.payment.amount), PaidGreen)
                                InfoLine("Date & Method", "${item.payment.paymentDate} • ${item.payment.paymentMethod}")
                                if (item.payment.note.isNotBlank()) {
                                    Text(
                                        text = "Note: ${item.payment.note}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = { reversingPayment = item.payment },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PendingRed)
                                ) {
                                    Text("Reverse / Correct Payment")
                                }
                            } else {
                                InfoLine("Due Amount", Formatters.formatCurrency(item.expectedAmount), PendingRed)
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { recordingItem = item },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = PaidGreen)
                                ) {
                                    Text("Mark Paid")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    recordingItem?.let { item ->
        RecordPaymentDialog(
            item = item,
            onDismiss = { recordingItem = null },
            onSave = { amount, date, method, note ->
                viewModel.recordPayment(
                    groupId = item.group.id,
                    memberId = item.member.id,
                    monthKey = item.monthKey,
                    amount = amount,
                    paymentDate = date,
                    paymentMethod = method,
                    note = note
                )
                recordingItem = null
            }
        )
    }

    reversingPayment?.let { payment ->
        ReverseReasonDialog(
            title = "Reverse Payment?",
            description = "This will keep the original ${Formatters.formatCurrency(payment.amount)} payment for ${payment.memberNameSnapshot} in audit history and add a reversal entry so you can record a corrected payment.",
            onDismiss = { reversingPayment = null },
            onConfirm = { reason ->
                viewModel.reversePayment(payment.id, reason)
                reversingPayment = null
            }
        )
    }
}

@Composable
private fun RecordPaymentDialog(
    item: MemberMonthPaymentItem,
    onDismiss: () -> Unit,
    onSave: (Double, String, String, String) -> Unit
) {
    var amountText by remember {
        mutableStateOf(
            if (item.expectedAmount % 1.0 == 0.0) item.expectedAmount.toLong().toString()
            else item.expectedAmount.toString()
        )
    }
    var paymentDate by remember { mutableStateOf(Formatters.currentDateString()) }
    var method by remember { mutableStateOf(PaymentEntity.PAYMENT_METHODS.first()) }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${item.member.name} • ${Formatters.formatMonthDisplay(item.monthKey)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = BluePrimary
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Payment Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = paymentDate,
                    onValueChange = { paymentDate = it },
                    label = { Text("Payment Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SimpleDropdownField(
                    label = "Payment Method",
                    options = PaymentEntity.PAYMENT_METHODS,
                    selectedOption = method,
                    optionLabel = { it },
                    onOptionSelected = { method = it }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let {
                    Text(it, color = PendingRed, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsedAmount = Validators.parsePositiveDouble(amountText)
                when {
                    parsedAmount == null -> errorText = "Enter a valid positive amount"
                    !Validators.isValidDate(paymentDate) -> errorText = "Enter payment date as YYYY-MM-DD"
                    else -> onSave(parsedAmount, paymentDate.trim(), method, note.trim())
                }
            }) {
                Text("Save Payment", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ReverseReasonDialog(
    title: String,
    description: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(description, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for reversal") },
                    placeholder = { Text("e.g., Entered wrong amount") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(reason.trim()) }) {
                Text("Reverse", color = PendingRed, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
