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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chittrack.app.data.model.FinanceCalculator
import com.chittrack.app.ui.components.EmptyStateView
import com.chittrack.app.ui.components.InfoLine
import com.chittrack.app.ui.components.MonthSwitcherBar
import com.chittrack.app.ui.components.PendingStatusBadge
import com.chittrack.app.ui.components.SectionCard
import com.chittrack.app.ui.state.ChitTrackUiState
import com.chittrack.app.ui.state.ChitTrackViewModel
import com.chittrack.app.ui.theme.BluePrimary
import com.chittrack.app.ui.theme.PaidGreen
import com.chittrack.app.ui.theme.PendingRed
import com.chittrack.app.ui.theme.SurfaceWhite
import com.chittrack.app.ui.theme.TextSecondary
import com.chittrack.app.util.Formatters
import com.chittrack.app.util.WhatsAppHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    state: ChitTrackUiState,
    viewModel: ChitTrackViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Payment Reminders", color = SurfaceWhite, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SurfaceWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BluePrimary)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MonthSwitcherBar(
                    monthKey = state.selectedReminderMonthKey,
                    onPrevious = {
                        viewModel.selectReminderMonth(
                            Formatters.shiftMonthKey(state.selectedReminderMonthKey, -1)
                        )
                    },
                    onNext = {
                        viewModel.selectReminderMonth(
                            Formatters.shiftMonthKey(state.selectedReminderMonthKey, 1)
                        )
                    }
                )
            }
            item {
                SectionCard {
                    Text(
                        "Manual Confirmation Only",
                        style = MaterialTheme.typography.titleSmall,
                        color = BluePrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "Tapping Send Reminder opens WhatsApp with a pre-filled message. Messages are never sent automatically — review and press Send in WhatsApp.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (state.overdueReminders.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.CheckCircle,
                        title = "All caught up!",
                        subtitle = "No pending or overdue payments found for ${Formatters.formatMonthDisplay(state.selectedReminderMonthKey)}."
                    )
                }
            } else {
                items(
                    state.overdueReminders,
                    key = { "${it.group.id}_${it.member.id}_${it.monthKey}" }
                ) { item ->
                    val message = FinanceCalculator.buildReminderMessage(
                        memberName = item.member.name,
                        amountDisplay = Formatters.formatAmountPlain(item.pendingAmount),
                        monthDisplay = Formatters.formatMonthDisplay(item.monthKey)
                    )
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.member.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${item.group.name} • ${item.member.mobileNumber}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            PendingStatusBadge(isOverdue = item.isPastMonthOverdue)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        InfoLine("Pending Amount", Formatters.formatCurrency(item.pendingAmount), PendingRed)
                        InfoLine("Month", Formatters.formatMonthDisplay(item.monthKey))
                        item.lastReminderAt?.let { sentAt ->
                            InfoLine("Last Reminded", Formatters.formatDateTime(sentAt), PaidGreen)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "\"$message\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                when (
                                    val result = WhatsAppHelper.openWhatsAppReminder(
                                        context = context,
                                        mobileNumber = item.member.mobileNumber,
                                        message = message
                                    )
                                ) {
                                    is WhatsAppHelper.LaunchResult.OpenedWhatsApp -> {
                                        viewModel.logReminder(
                                            item.group, item.member, item.monthKey,
                                            item.pendingAmount, message, "WhatsApp"
                                        )
                                    }
                                    is WhatsAppHelper.LaunchResult.OpenedShareChooser -> {
                                        viewModel.logReminder(
                                            item.group, item.member, item.monthKey,
                                            item.pendingAmount, message, "Share"
                                        )
                                    }
                                    is WhatsAppHelper.LaunchResult.Failed -> {
                                        viewModel.emitMessage(result.reason)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = PaidGreen)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open WhatsApp Reminder")
                        }
                    }
                }
            }
        }
    }
}
