package com.chittrack.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chittrack.app.data.local.AuctionEntity
import com.chittrack.app.data.local.PaymentEntity
import com.chittrack.app.data.model.FinanceCalculator
import com.chittrack.app.ui.components.GroupStatusBadge
import com.chittrack.app.ui.components.InfoLine
import com.chittrack.app.ui.components.PaidStatusBadge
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    groupId: Long,
    state: ChitTrackUiState,
    viewModel: ChitTrackViewModel,
    onBack: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenAuctions: () -> Unit,
    onMemberClick: (Long) -> Unit
) {
    val group = state.groups.firstOrNull { it.id == groupId }
    if (group == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Group Details", color = SurfaceWhite) },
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
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Group not found.")
            }
        }
        return
    }

    val groupMembers = state.members.filter { it.groupId == group.id && it.isActive }
    val monthPayments = state.payments.filter {
        it.groupId == group.id &&
            it.monthKey == state.currentMonthKey &&
            it.recordType == PaymentEntity.TYPE_PAYMENT &&
            !it.isReversed
    }
    val totals = FinanceCalculator.calculateGroupMonthTotals(
        monthlyContribution = group.monthlyContribution,
        activeMemberCount = groupMembers.size,
        activePaymentsForGroupMonth = monthPayments
    )
    val activeAuctions = state.auctions.filter {
        it.groupId == group.id &&
            it.recordType == AuctionEntity.TYPE_AUCTION &&
            !it.isReversed
    }.sortedByDescending { it.turnNumber }
    val upcomingTurns = FinanceCalculator.calculateUpcomingTurnNumbers(
        totalDurationMonths = group.totalDurationMonths,
        activeAuctionsForGroup = activeAuctions
    )
    val isOverdue = FinanceCalculator.isMonthOverdue(
        state.currentMonthKey,
        state.currentMonthKey,
        Formatters.currentDayOfMonth()
    )
    val paidMemberIds = monthPayments.map { it.memberId }.toSet()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(group.name, color = SurfaceWhite, fontWeight = FontWeight.Bold) },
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
                        Text("Group Summary", style = MaterialTheme.typography.titleMedium)
                        GroupStatusBadge(group.status)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoLine("Total Capacity", "${groupMembers.size} / ${group.totalMembers} members")
                    InfoLine("Monthly Contribution", Formatters.formatCurrency(group.monthlyContribution))
                    InfoLine(
                        "Monthly Pool",
                        Formatters.formatCurrency(
                            FinanceCalculator.calculatePoolAmount(group.monthlyContribution, group.totalMembers)
                        ),
                        BluePrimary
                    )
                    InfoLine("Duration", "${group.totalDurationMonths} months")
                    InfoLine("Start Date", group.startDate)
                    InfoLine("Completed Turns", "${activeAuctions.size} / ${group.totalDurationMonths}")
                    InfoLine("Upcoming Turns", upcomingTurns.take(5).joinToString(", ").ifEmpty { "All completed" })
                }
            }

            item {
                SectionCard {
                    Text(
                        "Current Month (${Formatters.formatMonthDisplay(state.currentMonthKey)})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoLine("Collected", Formatters.formatCurrency(totals.collectedAmount), PaidGreen)
                    InfoLine("Pending", Formatters.formatCurrency(totals.pendingAmount), PendingRed)
                    InfoLine("Paid Members", "${totals.paidCount} / ${groupMembers.size}")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(onClick = onOpenPayments, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Payments, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Payments")
                        }
                        OutlinedButton(onClick = onOpenAuctions, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Gavel, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Auctions")
                        }
                    }
                }
            }

            item {
                Text("Members (${groupMembers.size})", style = MaterialTheme.typography.titleMedium)
            }

            if (groupMembers.isEmpty()) {
                item {
                    SectionCard {
                        Text(
                            "No active members added to this group yet.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(groupMembers, key = { it.id }) { member ->
                    val paid = member.id in paidMemberIds
                    SectionCard(modifier = Modifier.clickable { onMemberClick(member.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.name, style = MaterialTheme.typography.titleMedium)
                                Text(member.mobileNumber, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            if (paid) PaidStatusBadge() else PendingStatusBadge(isOverdue)
                        }
                    }
                }
            }
        }
    }
}
