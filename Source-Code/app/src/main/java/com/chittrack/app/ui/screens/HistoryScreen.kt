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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.chittrack.app.data.local.AuctionEntity
import com.chittrack.app.data.local.PaymentEntity
import com.chittrack.app.data.local.PayoutEntity
import com.chittrack.app.data.model.FinanceCalculator
import com.chittrack.app.data.model.HistoryEntry
import com.chittrack.app.ui.components.EmptyStateView
import com.chittrack.app.ui.components.InfoLine
import com.chittrack.app.ui.components.SectionCard
import com.chittrack.app.ui.components.SimpleDropdownField
import com.chittrack.app.ui.components.StatusBadge
import com.chittrack.app.ui.state.ChitTrackUiState
import com.chittrack.app.ui.state.ChitTrackViewModel
import com.chittrack.app.ui.theme.BlueContainer
import com.chittrack.app.ui.theme.BluePrimary
import com.chittrack.app.ui.theme.PaidGreen
import com.chittrack.app.ui.theme.PaidGreenBg
import com.chittrack.app.ui.theme.PendingRed
import com.chittrack.app.ui.theme.PendingRedBg
import com.chittrack.app.ui.theme.SurfaceWhite
import com.chittrack.app.ui.theme.TextSecondary
import com.chittrack.app.ui.theme.WarningAmber
import com.chittrack.app.ui.theme.WarningAmberBg
import com.chittrack.app.util.Formatters

private enum class HistoryCategory(val label: String) {
    ALL("All"),
    PAYMENTS("Payments"),
    AUCTIONS("Auctions"),
    PAYOUTS("Payouts"),
    REMINDERS("Reminders")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: ChitTrackUiState,
    viewModel: ChitTrackViewModel
) {
    var selectedGroupId by remember { mutableStateOf<Long?>(null) }
    var selectedMemberId by remember { mutableStateOf<Long?>(null) }
    var selectedMonthKey by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf(HistoryCategory.ALL) }

    val groupMap = state.groups.associateBy { it.id }
    val memberOptions = state.members.filter {
        selectedGroupId == null || it.groupId == selectedGroupId
    }
    val memberMap = state.members.associateBy { it.id }

    val availableMonths = remember(state.payments, state.auctions, state.payouts, state.reminders, state.currentMonthKey) {
        val set = mutableSetOf(state.currentMonthKey)
        state.payments.forEach { set += it.monthKey }
        state.auctions.forEach { set += Formatters.monthKeyFromDate(it.auctionDate) }
        state.payouts.forEach { set += Formatters.monthKeyFromDate(it.payoutDate) }
        state.reminders.forEach { set += it.monthKey }
        set.sortedDescending()
    }

    val allEntries = viewModel.buildHistoryEntries(
        state = state,
        groupIdFilter = selectedGroupId,
        memberIdFilter = selectedMemberId,
        monthKeyFilter = selectedMonthKey
    )
    val filteredEntries = allEntries.filter { entry ->
        when (selectedCategory) {
            HistoryCategory.ALL -> true
            HistoryCategory.PAYMENTS -> entry is HistoryEntry.Payment
            HistoryCategory.AUCTIONS -> entry is HistoryEntry.Auction
            HistoryCategory.PAYOUTS -> entry is HistoryEntry.Payout
            HistoryCategory.REMINDERS -> entry is HistoryEntry.Reminder
        }
    }

    val totalContributions = state.payments
        .filter {
            it.recordType == PaymentEntity.TYPE_PAYMENT &&
                !it.isReversed &&
                (selectedGroupId == null || it.groupId == selectedGroupId) &&
                (selectedMemberId == null || it.memberId == selectedMemberId) &&
                (selectedMonthKey == null || it.monthKey == selectedMonthKey)
        }
        .sumOf { it.amount }

    val pendingTotal = FinanceCalculator.calculatePendingForHistory(
        groups = state.groups,
        members = state.members,
        activePayments = state.payments,
        groupIdFilter = selectedGroupId,
        memberIdFilter = selectedMemberId,
        monthKeyFilter = selectedMonthKey,
        currentMonthKey = state.currentMonthKey
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("History & Audit Trail", color = SurfaceWhite, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BluePrimary)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionCard {
                    Text("Filters", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    SimpleDropdownField(
                        label = "Group",
                        options = listOf<Long?>(null) + state.groups.map { it.id },
                        selectedOption = selectedGroupId,
                        optionLabel = { id -> if (id == null) "All Groups" else groupMap[id]?.name ?: "Group #$id" },
                        onOptionSelected = {
                            selectedGroupId = it
                            if (selectedMemberId != null && state.members.firstOrNull { m -> m.id == selectedMemberId }?.groupId != it && it != null) {
                                selectedMemberId = null
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SimpleDropdownField(
                            label = "Member",
                            options = listOf<Long?>(null) + memberOptions.map { it.id },
                            selectedOption = selectedMemberId,
                            optionLabel = { id -> if (id == null) "All Members" else memberMap[id]?.name ?: "Member #$id" },
                            onOptionSelected = { selectedMemberId = it },
                            modifier = Modifier.weight(1f)
                        )
                        SimpleDropdownField(
                            label = "Month",
                            options = listOf<String?>(null) + availableMonths,
                            selectedOption = selectedMonthKey,
                            optionLabel = { m -> if (m == null) "All Months" else Formatters.formatMonthDisplay(m) },
                            onOptionSelected = { selectedMonthKey = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    InfoLine("Total Contributions", Formatters.formatCurrency(totalContributions), PaidGreen)
                    InfoLine(
                        "Pending (${Formatters.formatMonthDisplay(selectedMonthKey ?: state.currentMonthKey)})",
                        Formatters.formatCurrency(pendingTotal),
                        PendingRed
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HistoryCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.History,
                        title = "No matching history records",
                        subtitle = "Try adjusting the filters above or record new payments/auctions."
                    )
                }
            } else {
                items(filteredEntries, key = { it.key }) { entry ->
                    when (entry) {
                        is HistoryEntry.Payment -> PaymentHistoryCard(entry.item)
                        is HistoryEntry.Auction -> AuctionHistoryCard(entry.item)
                        is HistoryEntry.Payout -> PayoutHistoryCard(entry.item)
                        is HistoryEntry.Reminder -> ReminderHistoryCard(entry.item)
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentHistoryCard(payment: PaymentEntity) {
    val isReversal = payment.recordType == PaymentEntity.TYPE_REVERSAL
    val badgeText = when {
        isReversal -> "Reversal"
        payment.isReversed -> "Reversed"
        else -> "Payment"
    }
    val badgeTextColor = if (isReversal || payment.isReversed) PendingRed else PaidGreen
    val badgeBg = if (isReversal || payment.isReversed) PendingRedBg else PaidGreenBg

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(payment.memberNameSnapshot, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            StatusBadge(badgeText, badgeTextColor, badgeBg)
        }
        Spacer(modifier = Modifier.height(6.dp))
        InfoLine("Group", payment.groupNameSnapshot)
        InfoLine("Month", Formatters.formatMonthDisplay(payment.monthKey))
        InfoLine("Amount", Formatters.formatCurrency(payment.amount), badgeTextColor)
        InfoLine("Date & Method", "${payment.paymentDate} • ${payment.paymentMethod}")
        if (payment.note.isNotBlank()) {
            Text(payment.note, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun AuctionHistoryCard(auction: AuctionEntity) {
    val isReversal = auction.recordType == AuctionEntity.TYPE_REVERSAL
    val badgeText = when {
        isReversal -> "Auction Reversal"
        auction.isReversed -> "Auction (Reversed)"
        else -> "Auction"
    }
    val color = if (isReversal || auction.isReversed) PendingRed else BluePrimary
    val bg = if (isReversal || auction.isReversed) PendingRedBg else BlueContainer

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Turn #${auction.turnNumber} • ${auction.winningMemberNameSnapshot}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            StatusBadge(badgeText, color, bg)
        }
        Spacer(modifier = Modifier.height(6.dp))
        InfoLine("Group", auction.groupNameSnapshot)
        InfoLine("Auction Date", auction.auctionDate)
        InfoLine("Bid / Discount", Formatters.formatCurrency(auction.auctionAmount))
        InfoLine("Payout Amount", Formatters.formatCurrency(auction.payoutAmount), color)
        if (auction.note.isNotBlank()) {
            Text(auction.note, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun PayoutHistoryCard(payout: PayoutEntity) {
    val (color, bg) = when (payout.status) {
        PayoutEntity.STATUS_PAID -> PaidGreen to PaidGreenBg
        PayoutEntity.STATUS_REVERSED -> PendingRed to PendingRedBg
        else -> WarningAmber to WarningAmberBg
    }
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Payout • ${payout.memberNameSnapshot}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            StatusBadge("Payout: ${payout.status}", color, bg)
        }
        Spacer(modifier = Modifier.height(6.dp))
        InfoLine("Group", "${payout.groupNameSnapshot} (Turn #${payout.turnNumber})")
        InfoLine("Amount", Formatters.formatCurrency(payout.payoutAmount), color)
        InfoLine("Date & Method", "${payout.payoutDate} • ${payout.paymentMethod}")
    }
}

@Composable
private fun ReminderHistoryCard(reminder: com.chittrack.app.data.local.ReminderEntity) {
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(reminder.memberNameSnapshot, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            StatusBadge("Reminder (${reminder.channel})", BluePrimary, BlueContainer)
        }
        Spacer(modifier = Modifier.height(6.dp))
        InfoLine("Group", reminder.groupNameSnapshot)
        InfoLine("Month & Pending", "${Formatters.formatMonthDisplay(reminder.monthKey)} • ${Formatters.formatCurrency(reminder.pendingAmount)}")
        InfoLine("Sent At", Formatters.formatDateTime(reminder.sentAt))
    }
}
