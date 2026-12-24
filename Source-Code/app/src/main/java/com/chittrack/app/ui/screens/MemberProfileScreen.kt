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
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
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
import com.chittrack.app.data.local.AuctionEntity
import com.chittrack.app.data.local.PaymentEntity
import com.chittrack.app.data.model.FinanceCalculator
import com.chittrack.app.ui.components.InfoLine
import com.chittrack.app.ui.components.PaidStatusBadge
import com.chittrack.app.ui.components.PendingStatusBadge
import com.chittrack.app.ui.components.SectionCard
import com.chittrack.app.ui.components.StatusBadge
import com.chittrack.app.ui.state.ChitTrackUiState
import com.chittrack.app.ui.state.ChitTrackViewModel
import com.chittrack.app.ui.theme.BluePrimary
import com.chittrack.app.ui.theme.PaidGreen
import com.chittrack.app.ui.theme.PendingRed
import com.chittrack.app.ui.theme.SurfaceWhite
import com.chittrack.app.ui.theme.TextSecondary
import com.chittrack.app.ui.theme.WarningAmber
import com.chittrack.app.ui.theme.WarningAmberBg
import com.chittrack.app.util.Formatters
import com.chittrack.app.util.WhatsAppHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberProfileScreen(
    memberId: Long,
    state: ChitTrackUiState,
    viewModel: ChitTrackViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val member = state.members.firstOrNull { it.id == memberId }
    if (member == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Member Profile", color = SurfaceWhite) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SurfaceWhite)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = BluePrimary)
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Member not found.")
            }
        }
        return
    }

    val group = state.groups.firstOrNull { it.id == member.groupId }
    val memberPayments = state.payments.filter { it.memberId == member.id }
    val activePayments = memberPayments.filter {
        it.recordType == PaymentEntity.TYPE_PAYMENT && !it.isReversed
    }
    val totalContributed = activePayments.sumOf { it.amount }
    val paidCurrentMonth = activePayments.firstOrNull {
        it.monthKey == state.currentMonthKey && it.groupId == member.groupId
    }
    val memberAuctions = state.auctions.filter {
        it.winningMemberId == member.id &&
            it.recordType == AuctionEntity.TYPE_AUCTION &&
            !it.isReversed
    }
    val memberPayouts = state.payouts.filter { it.memberId == member.id }
    val isOverdue = FinanceCalculator.isMonthOverdue(
        state.currentMonthKey,
        state.currentMonthKey,
        Formatters.currentDayOfMonth()
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(member.name, color = SurfaceWhite, fontWeight = FontWeight.Bold) },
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
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Member Details", style = MaterialTheme.typography.titleMedium)
                        when {
                            !member.isActive -> StatusBadge("Inactive", WarningAmber, WarningAmberBg)
                            paidCurrentMonth != null -> PaidStatusBadge()
                            else -> PendingStatusBadge(isOverdue)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoLine("Mobile", member.mobileNumber)
                    InfoLine("Address", member.address.ifBlank { "Not provided" })
                    InfoLine("Group", group?.name ?: member.groupNameSnapshot)
                    InfoLine("Joining Date", member.joiningDate)
                    InfoLine("Total Contributed", Formatters.formatCurrency(totalContributed), PaidGreen)
                    InfoLine("Monthly Due", Formatters.formatCurrency(group?.monthlyContribution ?: 0.0), BluePrimary)
                    InfoLine("Auctions Won", memberAuctions.size.toString())

                    if (paidCurrentMonth == null && member.isActive && group != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val msg = FinanceCalculator.buildReminderMessage(
                                    memberName = member.name,
                                    amountDisplay = Formatters.formatAmountPlain(group.monthlyContribution),
                                    monthDisplay = Formatters.formatMonthDisplay(state.currentMonthKey)
                                )
                                when (val result = WhatsAppHelper.openWhatsAppReminder(context, member.mobileNumber, msg)) {
                                    is WhatsAppHelper.LaunchResult.OpenedWhatsApp -> {
                                        viewModel.logReminder(
                                            group, member, state.currentMonthKey,
                                            group.monthlyContribution, msg, "WhatsApp"
                                        )
                                    }
                                    is WhatsAppHelper.LaunchResult.OpenedShareChooser -> {
                                        viewModel.logReminder(
                                            group, member, state.currentMonthKey,
                                            group.monthlyContribution, msg, "Share"
                                        )
                                    }
                                    is WhatsAppHelper.LaunchResult.Failed -> {
                                        viewModel.emitMessage(result.reason)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send WhatsApp Reminder")
                        }
                    }
                }
            }

            item {
                Text("Contribution History (${memberPayments.size})", style = MaterialTheme.typography.titleMedium)
            }
            if (memberPayments.isEmpty()) {
                item {
                    SectionCard {
                        Text("No contributions recorded yet.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                items(memberPayments, key = { it.id }) { pay ->
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Formatters.formatMonthDisplay(pay.monthKey),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Formatters.formatCurrency(pay.amount),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (pay.recordType == PaymentEntity.TYPE_REVERSAL || pay.isReversed) {
                                    PendingRed
                                } else {
                                    PaidGreen
                                }
                            )
                        }
                        val statusLabel = when {
                            pay.recordType == PaymentEntity.TYPE_REVERSAL -> "Reversal Entry"
                            pay.isReversed -> "Reversed"
                            else -> "Paid"
                        }
                        Text(
                            text = "${pay.paymentDate} • ${pay.paymentMethod} • $statusLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (pay.note.isNotBlank()) {
                            Text(pay.note, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (memberPayouts.isNotEmpty()) {
                item {
                    Text("Payout Records (${memberPayouts.size})", style = MaterialTheme.typography.titleMedium)
                }
                items(memberPayouts, key = { "payout_${it.id}" }) { payout ->
                    SectionCard {
                        InfoLine("Turn #${payout.turnNumber}", Formatters.formatCurrency(payout.payoutAmount), BluePrimary)
                        InfoLine("Status", payout.status)
                        InfoLine("Date & Method", "${payout.payoutDate} • ${payout.paymentMethod}")
                    }
                }
            }
        }
    }
}
