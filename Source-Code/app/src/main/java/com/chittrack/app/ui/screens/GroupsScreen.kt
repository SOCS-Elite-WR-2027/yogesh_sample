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
import androidx.compose.material.icons.filled.Groups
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
import com.chittrack.app.data.model.FinanceCalculator
import com.chittrack.app.ui.components.ConfirmActionDialog
import com.chittrack.app.ui.components.EmptyStateView
import com.chittrack.app.ui.components.GroupStatusBadge
import com.chittrack.app.ui.components.InfoLine
import com.chittrack.app.ui.components.SectionCard
import com.chittrack.app.ui.components.SimpleDropdownField
import com.chittrack.app.ui.state.ChitTrackUiState
import com.chittrack.app.ui.state.ChitTrackViewModel
import com.chittrack.app.ui.theme.BluePrimary
import com.chittrack.app.ui.theme.PendingRed
import com.chittrack.app.ui.theme.SurfaceWhite
import com.chittrack.app.util.Formatters
import com.chittrack.app.util.Validators

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsScreen(
    state: ChitTrackUiState,
    viewModel: ChitTrackViewModel,
    onGroupClick: (Long) -> Unit
) {
    var showFormDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<GroupEntity?>(null) }
    var deletingGroup by remember { mutableStateOf<GroupEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chit Groups", color = SurfaceWhite, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BluePrimary)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingGroup = null
                    showFormDialog = true
                },
                containerColor = BluePrimary,
                contentColor = SurfaceWhite
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add group")
            }
        }
    ) { padding ->
        if (state.groups.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.Groups,
                title = "No chit groups yet",
                subtitle = "Tap + to create your first chit fund or savings group.",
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
                items(state.groups, key = { it.id }) { group ->
                    val activeMembersCount = state.members.count { it.groupId == group.id && it.isActive }
                    val poolAmount = FinanceCalculator.calculatePoolAmount(
                        group.monthlyContribution,
                        group.totalMembers
                    )
                    SectionCard(
                        modifier = Modifier.clickable { onGroupClick(group.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = group.name,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            GroupStatusBadge(group.status)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        InfoLine("Members", "$activeMembersCount / ${group.totalMembers}")
                        InfoLine("Monthly Contribution", Formatters.formatCurrency(group.monthlyContribution))
                        InfoLine("Target Pool Value", Formatters.formatCurrency(poolAmount), BluePrimary)
                        InfoLine("Duration", "${group.totalDurationMonths} months")
                        InfoLine("Start Date", group.startDate)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onGroupClick(group.id) }) {
                                Text("Details")
                            }
                            IconButton(onClick = {
                                editingGroup = group
                                showFormDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit group", tint = BluePrimary)
                            }
                            IconButton(onClick = { deletingGroup = group }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete group", tint = PendingRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        GroupFormDialog(
            initialGroup = editingGroup,
            onDismiss = { showFormDialog = false },
            onSave = { name, totalMembers, contribution, duration, startDate, status ->
                val target = editingGroup
                if (target == null) {
                    viewModel.addGroup(name, totalMembers, contribution, duration, startDate, status)
                } else {
                    viewModel.updateGroup(target.id, name, totalMembers, contribution, duration, startDate, status)
                }
                showFormDialog = false
            }
        )
    }

    deletingGroup?.let { group ->
        val hasLinked = state.members.any { it.groupId == group.id } ||
            state.payments.any { it.groupId == group.id } ||
            state.auctions.any { it.groupId == group.id }
        ConfirmActionDialog(
            title = if (hasLinked) "Archive Group?" else "Delete Group?",
            message = if (hasLinked) {
                "\"${group.name}\" has members or financial history. To avoid losing audit records, it will be safely marked as Archived."
            } else {
                "Are you sure you want to permanently delete \"${group.name}\"?"
            },
            confirmLabel = if (hasLinked) "Archive" else "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteGroupSafely(group.id)
                deletingGroup = null
            },
            onDismiss = { deletingGroup = null }
        )
    }
}

@Composable
private fun GroupFormDialog(
    initialGroup: GroupEntity?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Double, Int, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialGroup?.name ?: "") }
    var totalMembersText by remember { mutableStateOf(initialGroup?.totalMembers?.toString() ?: "") }
    var contributionText by remember {
        mutableStateOf(
            initialGroup?.monthlyContribution?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var durationText by remember { mutableStateOf(initialGroup?.totalDurationMonths?.toString() ?: "") }
    var startDate by remember { mutableStateOf(initialGroup?.startDate ?: Formatters.currentDateString()) }
    var status by remember { mutableStateOf(initialGroup?.status ?: GroupEntity.GROUP_STATUS_ACTIVE) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val statusOptions = listOf(
        GroupEntity.GROUP_STATUS_ACTIVE,
        GroupEntity.GROUP_STATUS_COMPLETED,
        GroupEntity.GROUP_STATUS_ARCHIVED
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialGroup == null) "Add Chit Group" else "Edit Chit Group")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = totalMembersText,
                    onValueChange = { totalMembersText = it },
                    label = { Text("Total Members *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contributionText,
                    onValueChange = { contributionText = it },
                    label = { Text("Monthly Contribution (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it },
                    label = { Text("Total Duration (Months) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("Start Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SimpleDropdownField(
                    label = "Group Status",
                    options = statusOptions,
                    selectedOption = status,
                    optionLabel = { it },
                    onOptionSelected = { status = it }
                )
                errorText?.let {
                    Text(it, color = PendingRed, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsedMembers = Validators.parsePositiveInt(totalMembersText)
                val parsedContribution = Validators.parsePositiveDouble(contributionText)
                val parsedDuration = Validators.parsePositiveInt(durationText)
                when {
                    name.isBlank() -> errorText = "Enter a group name"
                    parsedMembers == null -> errorText = "Enter a valid number of members"
                    parsedContribution == null -> errorText = "Enter a valid contribution amount"
                    parsedDuration == null -> errorText = "Enter a valid duration in months"
                    !Validators.isValidDate(startDate) -> errorText = "Enter start date as YYYY-MM-DD"
                    else -> onSave(name.trim(), parsedMembers, parsedContribution, parsedDuration, startDate.trim(), status)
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
