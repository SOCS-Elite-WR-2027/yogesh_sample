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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import com.chittrack.app.data.local.AuctionEntity
import com.chittrack.app.data.local.GroupEntity
import com.chittrack.app.data.local.MemberEntity
import com.chittrack.app.data.local.PaymentEntity
import com.chittrack.app.data.local.PayoutEntity
import com.chittrack.app.data.model.FinanceCalculator
import com.chittrack.app.ui.components.EmptyStateView
import com.chittrack.app.ui.components.InfoLine
import com.chittrack.app.ui.components.PaidStatusBadge
import com.chittrack.app.ui.components.SectionCard
import com.chittrack.app.ui.components.SimpleDropdownField
import com.chittrack.app.ui.components.StatusBadge
import com.chittrack.app.ui.state.ChitTrackUiState
import com.chittrack.app.ui.state.ChitTrackViewModel
import com.chittrack.app.ui.theme.BlueContainer
import com.chittrack.app.ui.theme.BluePrimary
import com.chittrack.app.ui.theme.PaidGreen
import com.chittrack.app.ui.theme.PendingRed
import com.chittrack.app.ui.theme.PendingRedBg
import com.chittrack.app.ui.theme.SurfaceWhite
import com.chittrack.app.ui.theme.TextSecondary
import com.chittrack.app.ui.theme.WarningAmber
import com.chittrack.app.ui.theme.WarningAmberBg
import com.chittrack.app.util.Formatters
import com.chittrack.app.util.Validators

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuctionsScreen(
    state: ChitTrackUiState,
    viewModel: ChitTrackViewModel,
    onBack: () -> Unit
) {
    val selectedGroup = state.groups.firstOrNull { it.id == state.selectedAuctionGroupId }
    val groupMembers = selectedGroup?.let { grp ->
        state.members.filter { it.groupId == grp.id && it.isActive }
    } ?: emptyList()
    val groupAuctions = selectedGroup?.let { grp ->
        state.auctions.filter { it.groupId == grp.id }
    } ?: emptyList()
    val activeAuctions = groupAuctions
        .filter { it.recordType == AuctionEntity.TYPE_AUCTION && !it.isReversed }
        .sortedByDescending { it.turnNumber }
    val upcomingTurns = selectedGroup?.let {
        FinanceCalculator.calculateUpcomingTurnNumbers(it.totalDurationMonths, activeAuctions)
    } ?: emptyList()
    val payoutByAuction = state.payouts.associateBy { it.auctionId }

    var showRecordDialog by remember { mutableStateOf(false) }
    var reversingAuction by remember { mutableStateOf<AuctionEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Auctions & Payouts", color = SurfaceWhite, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SurfaceWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BluePrimary)
            )
        },
        floatingActionButton = {
            if (selectedGroup != null && upcomingTurns.isNotEmpty() && groupMembers.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showRecordDialog = true },
                    containerColor = BluePrimary,
                    contentColor = SurfaceWhite
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Record auction")
                }
            }
        }
    ) { padding ->
        if (state.groups.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.Gavel,
                title = "No chit groups yet",
                subtitle = "Create a group and add members to record auction turns.",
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
                        onOptionSelected = { viewModel.selectAuctionGroup(it.id) }
                    )
                }
                if (selectedGroup != null) {
                    item {
                        SectionCard {
                            Text("Turn Overview", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            InfoLine(
                                "Monthly Pool",
                                Formatters.formatCurrency(
                                    FinanceCalculator.calculatePoolAmount(
                                        selectedGroup.monthlyContribution,
                                        selectedGroup.totalMembers
                                    )
                                ),
                                BluePrimary
                            )
                            InfoLine("Completed Turns", "${activeAuctions.size} / ${selectedGroup.totalDurationMonths}")
                            InfoLine(
                                "Upcoming Payout Turns",
                                if (upcomingTurns.isEmpty()) "All completed"
                                else upcomingTurns.joinToString(", ") { "#$it" }
                            )
                            if (groupMembers.isEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Add active members to this group before recording an auction.",
                                    color = PendingRed,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            } else if (upcomingTurns.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { showRecordDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Record Auction Turn #${upcomingTurns.first()}")
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Completed Auctions (${activeAuctions.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (activeAuctions.isEmpty()) {
                        item {
                            SectionCard {
                                Text(
                                    "No completed auctions recorded for ${selectedGroup.name} yet.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    } else {
                        items(activeAuctions, key = { it.id }) { auction ->
                            val payout = payoutByAuction[auction.id]
                            SectionCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Turn #${auction.turnNumber} • ${auction.winningMemberNameSnapshot}",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    when (payout?.status) {
                                        PayoutEntity.STATUS_PAID -> PaidStatusBadge()
                                        PayoutEntity.STATUS_REVERSED -> StatusBadge("Reversed", PendingRed, PendingRedBg)
                                        else -> StatusBadge("Scheduled", WarningAmber, WarningAmberBg)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                InfoLine("Auction Date", auction.auctionDate)
                                InfoLine("Auction Bid / Discount", Formatters.formatCurrency(auction.auctionAmount))
                                InfoLine("Payout Amount", Formatters.formatCurrency(auction.payoutAmount), BluePrimary)
                                if (payout != null) {
                                    InfoLine("Payout Date & Method", "${payout.payoutDate} • ${payout.paymentMethod}")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (payout != null && payout.status == PayoutEntity.STATUS_SCHEDULED) {
                                        Button(
                                            onClick = {
                                                viewModel.markPayoutPaid(
                                                    payout = payout,
                                                    payoutDate = Formatters.currentDateString(),
                                                    method = payout.paymentMethod
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Mark Payout Paid")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { reversingAuction = auction },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Reverse", color = PendingRed)
                                    }
                                }
                            }
                        }
                    }

                    val reversals = groupAuctions.filter {
                        it.recordType == AuctionEntity.TYPE_REVERSAL || it.isReversed
                    }
                    if (reversals.isNotEmpty()) {
                        item {
                            Text("Auction Audit Log", style = MaterialTheme.typography.titleMedium)
                        }
                        items(reversals, key = { "rev_${it.id}" }) { entry ->
                            SectionCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Turn #${entry.turnNumber} • ${entry.winningMemberNameSnapshot}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    StatusBadge(
                                        if (entry.recordType == AuctionEntity.TYPE_REVERSAL) "Reversal" else "Reversed",
                                        PendingRed,
                                        PendingRedBg
                                    )
                                }
                                Text(
                                    "${entry.auctionDate} • Payout: ${Formatters.formatCurrency(entry.payoutAmount)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                if (entry.note.isNotBlank()) {
                                    Text(entry.note, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecordDialog && selectedGroup != null) {
        RecordAuctionDialog(
            group = selectedGroup,
            members = groupMembers,
            upcomingTurns = upcomingTurns,
            onDismiss = { showRecordDialog = false },
            onSave = { turn, date, winnerId, bidAmt, payoutAmt, payoutDate, method, payoutStatus, note ->
                viewModel.recordAuctionAndPayout(
                    groupId = selectedGroup.id,
                    turnNumber = turn,
                    auctionDate = date,
                    winningMemberId = winnerId,
                    auctionAmount = bidAmt,
                    payoutAmount = payoutAmt,
                    payoutDate = payoutDate,
                    payoutMethod = method,
                    payoutStatus = payoutStatus,
                    note = note
                )
                showRecordDialog = false
            }
        )
    }

    reversingAuction?.let { auction ->
        ReverseReasonDialog(
            title = "Reverse Auction Turn #${auction.turnNumber}?",
            description = "The original auction and linked payout for ${auction.winningMemberNameSnapshot} will be preserved in audit history and marked Reversed.",
            onDismiss = { reversingAuction = null },
            onConfirm = { reason ->
                viewModel.reverseAuction(auction.id, reason)
                reversingAuction = null
            }
        )
    }
}

@Composable
private fun RecordAuctionDialog(
    group: GroupEntity,
    members: List<MemberEntity>,
    upcomingTurns: List<Int>,
    onDismiss: () -> Unit,
    onSave: (Int, String, Long, Double, Double, String, String, String, String) -> Unit
) {
    val poolAmount = FinanceCalculator.calculatePoolAmount(group.monthlyContribution, group.totalMembers)
    var selectedTurn by remember { mutableStateOf(upcomingTurns.firstOrNull() ?: 1) }
    var auctionDate by remember { mutableStateOf(Formatters.currentDateString()) }
    var selectedMember by remember { mutableStateOf(members.firstOrNull()) }
    var auctionBidText by remember { mutableStateOf("0") }
    var payoutText by remember {
        mutableStateOf(
            if (poolAmount % 1.0 == 0.0) poolAmount.toLong().toString() else poolAmount.toString()
        )
    }
    var payoutDate by remember { mutableStateOf(Formatters.currentDateString()) }
    var payoutMethod by remember { mutableStateOf(PaymentEntity.PAYMENT_METHODS.first()) }
    var payoutStatus by remember { mutableStateOf(PayoutEntity.STATUS_PAID) }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Auction & Payout") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusBadge(
                    text = "Pool: ${Formatters.formatCurrency(poolAmount)}",
                    textColor = BluePrimary,
                    backgroundColor = BlueContainer
                )
                SimpleDropdownField(
                    label = "Turn Number *",
                    options = upcomingTurns,
                    selectedOption = selectedTurn,
                    optionLabel = { "Turn #$it" },
                    onOptionSelected = { selectedTurn = it }
                )
                SimpleDropdownField(
                    label = "Winning Member *",
                    options = members,
                    selectedOption = selectedMember,
                    optionLabel = { it.name },
                    onOptionSelected = { selectedMember = it }
                )
                OutlinedTextField(
                    value = auctionDate,
                    onValueChange = { auctionDate = it },
                    label = { Text("Auction Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = auctionBidText,
                    onValueChange = { raw ->
                        auctionBidText = raw
                        val bid = Validators.parseNonNegativeDouble(raw)
                        if (bid != null) {
                            val suggested = FinanceCalculator.calculateSuggestedPayout(poolAmount, bid)
                            payoutText = if (suggested % 1.0 == 0.0) suggested.toLong().toString() else suggested.toString()
                        }
                    },
                    label = { Text("Auction / Bid Discount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = payoutText,
                    onValueChange = { payoutText = it },
                    label = { Text("Payout Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = payoutDate,
                    onValueChange = { payoutDate = it },
                    label = { Text("Payout Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SimpleDropdownField(
                    label = "Payout Method",
                    options = PaymentEntity.PAYMENT_METHODS,
                    selectedOption = payoutMethod,
                    optionLabel = { it },
                    onOptionSelected = { payoutMethod = it }
                )
                SimpleDropdownField(
                    label = "Payout Status",
                    options = listOf(PayoutEntity.STATUS_PAID, PayoutEntity.STATUS_SCHEDULED),
                    selectedOption = payoutStatus,
                    optionLabel = { it },
                    onOptionSelected = { payoutStatus = it }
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
                val winner = selectedMember
                val bid = Validators.parseNonNegativeDouble(auctionBidText)
                val payout = Validators.parsePositiveDouble(payoutText)
                when {
                    winner == null -> errorText = "Select a winning member"
                    !Validators.isValidDate(auctionDate) -> errorText = "Enter auction date as YYYY-MM-DD"
                    bid == null -> errorText = "Enter a valid non-negative bid amount"
                    payout == null -> errorText = "Enter a valid payout amount"
                    !Validators.isValidDate(payoutDate) -> errorText = "Enter payout date as YYYY-MM-DD"
                    else -> onSave(
                        selectedTurn,
                        auctionDate.trim(),
                        winner.id,
                        bid,
                        payout,
                        payoutDate.trim(),
                        payoutMethod,
                        payoutStatus,
                        note.trim()
                    )
                }
            }) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
