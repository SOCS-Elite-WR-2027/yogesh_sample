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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.chittrack.app.data.local.GroupEntity
import com.chittrack.app.data.local.MemberEntity
import com.chittrack.app.data.local.PaymentEntity
import com.chittrack.app.data.model.FinanceCalculator
import com.chittrack.app.ui.components.ConfirmActionDialog
import com.chittrack.app.ui.components.EmptyStateView
import com.chittrack.app.ui.components.InfoLine
import com.chittrack.app.ui.components.PaidStatusBadge
import com.chittrack.app.ui.components.PendingStatusBadge
import com.chittrack.app.ui.components.SectionCard
import com.chittrack.app.ui.components.SimpleDropdownField
import com.chittrack.app.ui.components.StatusBadge
import com.chittrack.app.ui.state.ChitTrackUiState
import com.chittrack.app.ui.state.ChitTrackViewModel
import com.chittrack.app.ui.theme.BluePrimary
import com.chittrack.app.ui.theme.PendingRed
import com.chittrack.app.ui.theme.SurfaceWhite
import com.chittrack.app.ui.theme.TextSecondary
import com.chittrack.app.ui.theme.WarningAmber
import com.chittrack.app.ui.theme.WarningAmberBg
import com.chittrack.app.util.Formatters
import com.chittrack.app.util.Validators

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembersScreen(
    state: ChitTrackUiState,
    viewModel: ChitTrackViewModel,
    onMemberClick: (Long) -> Unit
) {
    var selectedGroupFilter by remember { mutableStateOf<Long?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<MemberEntity?>(null) }
    var deletingMember by remember { mutableStateOf<MemberEntity?>(null) }

    val groupMap = state.groups.associateBy { it.id }
    val filteredMembers = state.members.filter {
        selectedGroupFilter == null || it.groupId == selectedGroupFilter
    }
    val currentMonthPaidLookup = state.payments
        .filter {
            it.monthKey == state.currentMonthKey &&
                it.recordType == PaymentEntity.TYPE_PAYMENT &&
                !it.isReversed
        }
        .map { "${it.groupId}|${it.memberId}" }
        .toSet()
    val isOverdue = FinanceCalculator.isMonthOverdue(
        state.currentMonthKey,
        state.currentMonthKey,
        Formatters.currentDayOfMonth()
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Members", color = SurfaceWhite, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BluePrimary)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (state.groups.isEmpty()) {
                        viewModel.emitMessage("Create a chit group first before adding members.")
                    } else {
                        editingMember = null
                        showFormDialog = true
                    }
                },
                containerColor = BluePrimary,
                contentColor = SurfaceWhite
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add member")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.groups.isNotEmpty()) {
                val filterOptions: List<Long?> = listOf(null) + state.groups.map { it.id }
                SimpleDropdownField(
                    label = "Filter by Group",
                    options = filterOptions,
                    selectedOption = selectedGroupFilter,
                    optionLabel = { id -> if (id == null) "All Groups" else groupMap[id]?.name ?: "Group #$id" },
                    onOptionSelected = { selectedGroupFilter = it },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            if (filteredMembers.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.People,
                    title = "No members found",
                    subtitle = if (state.groups.isEmpty()) {
                        "Create a chit group first, then add members here."
                    } else {
                        "Tap + to add a member to a chit group."
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredMembers, key = { it.id }) { member ->
                        val group = groupMap[member.groupId]
                        val groupDisplay = group?.name ?: member.groupNameSnapshot
                        val isPaid = "${member.groupId}|${member.id}" in currentMonthPaidLookup
                        val totalPaidByMember = state.payments
                            .filter {
                                it.memberId == member.id &&
                                    it.recordType == PaymentEntity.TYPE_PAYMENT &&
                                    !it.isReversed
                            }
                            .sumOf { it.amount }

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
                                if (!member.isActive) {
                                    StatusBadge("Inactive", WarningAmber, WarningAmberBg)
                                } else if (isPaid) {
                                    PaidStatusBadge()
                                } else {
                                    PendingStatusBadge(isOverdue)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            InfoLine("Group", groupDisplay)
                            InfoLine("Joined", member.joiningDate)
                            InfoLine("Total Contributed", Formatters.formatCurrency(totalPaidByMember), BluePrimary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { onMemberClick(member.id) }) {
                                    Text("Profile")
                                }
                                IconButton(onClick = {
                                    editingMember = member
                                    showFormDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit member", tint = BluePrimary)
                                }
                                IconButton(onClick = { deletingMember = member }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete member", tint = PendingRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        MemberFormDialog(
            groups = state.groups,
            initialMember = editingMember,
            onDismiss = { showFormDialog = false },
            onSave = { groupId, name, mobile, address, joiningDate, isActive ->
                val target = editingMember
                if (target == null) {
                    viewModel.addMember(groupId, name, mobile, address, joiningDate)
                } else {
                    viewModel.updateMember(target.id, groupId, name, mobile, address, joiningDate, isActive)
                }
                showFormDialog = false
            }
        )
    }

    deletingMember?.let { member ->
        val hasHistory = state.payments.any { it.memberId == member.id } ||
            state.auctions.any { it.winningMemberId == member.id } ||
            state.payouts.any { it.memberId == member.id }
        ConfirmActionDialog(
            title = if (hasHistory) "Deactivate Member?" else "Delete Member?",
            message = if (hasHistory) {
                "${member.name} has recorded financial history. To preserve audit records, they will be marked Inactive instead of erased."
            } else {
                "Are you sure you want to delete ${member.name}?"
            },
            confirmLabel = if (hasHistory) "Deactivate" else "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteMemberSafely(member.id)
                deletingMember = null
            },
            onDismiss = { deletingMember = null }
        )
    }
}

@Composable
private fun MemberFormDialog(
    groups: List<GroupEntity>,
    initialMember: MemberEntity?,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String, String, Boolean) -> Unit
) {
    var selectedGroup by remember {
        mutableStateOf(
            groups.firstOrNull { it.id == initialMember?.groupId }
                ?: groups.firstOrNull { it.status == GroupEntity.GROUP_STATUS_ACTIVE }
                ?: groups.firstOrNull()
        )
    }
    var name by remember { mutableStateOf(initialMember?.name ?: "") }
    var mobile by remember { mutableStateOf(initialMember?.mobileNumber ?: "") }
    var address by remember { mutableStateOf(initialMember?.address ?: "") }
    var joiningDate by remember { mutableStateOf(initialMember?.joiningDate ?: Formatters.currentDateString()) }
    var isActive by remember { mutableStateOf(initialMember?.isActive ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialMember == null) "Add Member" else "Edit Member") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SimpleDropdownField(
                    label = "Chit Group *",
                    options = groups,
                    selectedOption = selectedGroup,
                    optionLabel = { "${it.name} (${it.status})" },
                    onOptionSelected = { selectedGroup = it }
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Member Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("Mobile Number *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = joiningDate,
                    onValueChange = { joiningDate = it },
                    label = { Text("Joining Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (initialMember != null) {
                    SimpleDropdownField(
                        label = "Status",
                        options = listOf(true, false),
                        selectedOption = isActive,
                        optionLabel = { if (it) "Active" else "Inactive" },
                        onOptionSelected = { isActive = it }
                    )
                }
                errorText?.let {
                    Text(it, color = PendingRed, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val grp = selectedGroup
                when {
                    grp == null -> errorText = "Select a chit group"
                    name.isBlank() -> errorText = "Enter member name"
                    !Validators.isValidMobile(mobile) -> errorText = "Enter a valid 10-digit mobile number"
                    !Validators.isValidDate(joiningDate) -> errorText = "Enter joining date as YYYY-MM-DD"
                    else -> onSave(grp.id, name.trim(), mobile.trim(), address.trim(), joiningDate.trim(), isActive)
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
