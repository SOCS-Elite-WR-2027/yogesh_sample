package com.chittrack.app.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chittrack.app.ChitTrackApp
import com.chittrack.app.data.local.AuctionEntity
import com.chittrack.app.data.local.GroupEntity
import com.chittrack.app.data.local.MemberEntity
import com.chittrack.app.data.local.PaymentEntity
import com.chittrack.app.data.local.PayoutEntity
import com.chittrack.app.data.local.ReminderEntity
import com.chittrack.app.data.model.DashboardSummary
import com.chittrack.app.data.model.FinanceCalculator
import com.chittrack.app.data.model.HistoryEntry
import com.chittrack.app.data.model.MemberMonthPaymentItem
import com.chittrack.app.data.model.OverdueReminderItem
import com.chittrack.app.data.model.PaymentStatus
import com.chittrack.app.data.repository.RepoResult
import com.chittrack.app.util.Formatters
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChitTrackUiState(
    val groups: List<GroupEntity> = emptyList(),
    val members: List<MemberEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val auctions: List<AuctionEntity> = emptyList(),
    val payouts: List<PayoutEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val currentMonthKey: String = Formatters.currentMonthKey(),
    val selectedPaymentGroupId: Long? = null,
    val selectedPaymentMonthKey: String = Formatters.currentMonthKey(),
    val selectedAuctionGroupId: Long? = null,
    val selectedReminderMonthKey: String = Formatters.currentMonthKey(),
    val dashboard: DashboardSummary = DashboardSummary(currentMonthKey = Formatters.currentMonthKey()),
    val overdueReminders: List<OverdueReminderItem> = emptyList()
)

class ChitTrackViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as ChitTrackApp).repository

    private val selectedPaymentGroupId = MutableStateFlow<Long?>(null)
    private val selectedPaymentMonthKey = MutableStateFlow(Formatters.currentMonthKey())
    private val selectedAuctionGroupId = MutableStateFlow<Long?>(null)
    private val selectedReminderMonthKey = MutableStateFlow(Formatters.currentMonthKey())

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private data class CoreDbSnapshot(
        val groups: List<GroupEntity>,
        val members: List<MemberEntity>,
        val payments: List<PaymentEntity>,
        val auctions: List<AuctionEntity>,
        val payouts: List<PayoutEntity>,
        val reminders: List<ReminderEntity>
    )

    private val dbSnapshot = combine(
        repository.groups,
        repository.members,
        repository.payments,
        repository.auctions,
        repository.payouts
    ) { groups, members, payments, auctions, payouts ->
        CoreDbSnapshot(groups, members, payments, auctions, payouts, emptyList())
    }.combine(repository.reminders) { snap, reminders ->
        snap.copy(reminders = reminders)
    }

    private data class SelectionSnapshot(
        val payGroupId: Long?,
        val payMonthKey: String,
        val aucGroupId: Long?,
        val remMonthKey: String
    )

    private val selectionSnapshot = combine(
        selectedPaymentGroupId,
        selectedPaymentMonthKey,
        selectedAuctionGroupId,
        selectedReminderMonthKey
    ) { payGroupId, payMonthKey, aucGroupId, remMonthKey ->
        SelectionSnapshot(payGroupId, payMonthKey, aucGroupId, remMonthKey)
    }

    val uiState: StateFlow<ChitTrackUiState> = combine(dbSnapshot, selectionSnapshot) { db, sel ->
        val currentMonth = Formatters.currentMonthKey()
        val currentDay = Formatters.currentDayOfMonth()
        val activeGroups = db.groups.filter { it.status == GroupEntity.GROUP_STATUS_ACTIVE }
        val activeGroupIds = activeGroups.map { it.id }.toSet()
        val activeMembers = db.members.filter { it.isActive && it.groupId in activeGroupIds }
        val activePayments = db.payments.filter {
            it.recordType == PaymentEntity.TYPE_PAYMENT && !it.isReversed
        }
        val activeAuctions = db.auctions.filter {
            it.recordType == AuctionEntity.TYPE_AUCTION && !it.isReversed
        }

        val currentMonthPaymentLookup = activePayments
            .filter { it.monthKey == currentMonth }
            .associateBy { "${it.groupId}|${it.memberId}" }

        var monthlyExpected = 0.0
        var monthlyCollected = 0.0
        var paidCount = 0
        var pendingCount = 0
        var overdueCount = 0
        var overdueAmount = 0.0

        val groupMap = activeGroups.associateBy { it.id }
        val latestReminderMap = db.reminders.groupBy { "${it.groupId}|${it.memberId}|${it.monthKey}" }
            .mapValues { entry -> entry.value.maxOfOrNull { it.sentAt } }

        activeMembers.forEach { member ->
            val group = groupMap[member.groupId] ?: return@forEach
            monthlyExpected += group.monthlyContribution
            val payment = currentMonthPaymentLookup["${group.id}|${member.id}"]
            if (payment != null) {
                monthlyCollected += payment.amount
                paidCount++
            } else {
                pendingCount++
                if (FinanceCalculator.isMonthOverdue(currentMonth, currentMonth, currentDay)) {
                    overdueCount++
                    overdueAmount += group.monthlyContribution
                }
            }
        }

        // Build overdue reminders list for the selected reminder month (shows all unpaid members
        // in active groups for that month, highlighting past-month or post-due-date overdue status)
        val reminderMonth = sel.remMonthKey
        val reminderLookup = activePayments
            .filter { it.monthKey == reminderMonth }
            .associateBy { "${it.groupId}|${it.memberId}" }

        val overdueList = activeMembers.mapNotNull { member ->
            val group = groupMap[member.groupId] ?: return@mapNotNull null
            val existing = reminderLookup["${group.id}|${member.id}"]
            if (existing != null && existing.amount >= group.monthlyContribution) {
                return@mapNotNull null
            }
            val pendingAmt = if (existing == null) {
                group.monthlyContribution
            } else {
                (group.monthlyContribution - existing.amount).coerceAtLeast(0.0)
            }
            if (pendingAmt <= 0.0) return@mapNotNull null
            OverdueReminderItem(
                group = group,
                member = member,
                monthKey = reminderMonth,
                pendingAmount = pendingAmt,
                isPastMonthOverdue = FinanceCalculator.isMonthOverdue(
                    reminderMonth,
                    currentMonth,
                    currentDay
                ),
                lastReminderAt = latestReminderMap["${group.id}|${member.id}|$reminderMonth"]
            )
        }.sortedWith(compareBy({ it.group.name.lowercase() }, { it.member.name.lowercase() }))

        val defaultPayGroupId = sel.payGroupId?.takeIf { id -> db.groups.any { it.id == id } }
            ?: activeGroups.firstOrNull()?.id
            ?: db.groups.firstOrNull()?.id

        val defaultAucGroupId = sel.aucGroupId?.takeIf { id -> db.groups.any { it.id == id } }
            ?: activeGroups.firstOrNull()?.id
            ?: db.groups.firstOrNull()?.id

        ChitTrackUiState(
            groups = db.groups,
            members = db.members,
            payments = db.payments,
            auctions = db.auctions,
            payouts = db.payouts,
            reminders = db.reminders,
            currentMonthKey = currentMonth,
            selectedPaymentGroupId = defaultPayGroupId,
            selectedPaymentMonthKey = sel.payMonthKey,
            selectedAuctionGroupId = defaultAucGroupId,
            selectedReminderMonthKey = sel.remMonthKey,
            dashboard = DashboardSummary(
                totalGroups = db.groups.size,
                activeGroups = activeGroups.size,
                totalMembers = db.members.count { it.isActive },
                currentMonthKey = currentMonth,
                monthlyCollected = monthlyCollected,
                monthlyExpected = monthlyExpected,
                paidMembersCount = paidCount,
                pendingPaymentsCount = pendingCount,
                overduePaymentsCount = overdueCount,
                overdueTotalAmount = overdueAmount,
                completedAuctionsCount = activeAuctions.size
            ),
            overdueReminders = overdueList
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChitTrackUiState()
    )

    // Selection controls
    fun selectPaymentGroup(groupId: Long) {
        selectedPaymentGroupId.value = groupId
    }

    fun selectPaymentMonth(monthKey: String) {
        selectedPaymentMonthKey.value = monthKey
    }

    fun selectAuctionGroup(groupId: Long) {
        selectedAuctionGroupId.value = groupId
    }

    fun selectReminderMonth(monthKey: String) {
        selectedReminderMonthKey.value = monthKey
    }

    // Derived helpers
    fun paymentItemsFor(
        state: ChitTrackUiState,
        groupId: Long,
        monthKey: String
    ): List<MemberMonthPaymentItem> {
        val group = state.groups.firstOrNull { it.id == groupId } ?: return emptyList()
        val groupMembers = state.members.filter { it.groupId == groupId && it.isActive }
        val activePaymentMap = state.payments
            .filter {
                it.groupId == groupId &&
                    it.monthKey == monthKey &&
                    it.recordType == PaymentEntity.TYPE_PAYMENT &&
                    !it.isReversed
            }
            .associateBy { it.memberId }
        val currentDay = Formatters.currentDayOfMonth()
        val isOverdue = FinanceCalculator.isMonthOverdue(monthKey, state.currentMonthKey, currentDay)

        return groupMembers.map { member ->
            val payment = activePaymentMap[member.id]
            val status = when {
                payment != null -> PaymentStatus.PAID
                isOverdue -> PaymentStatus.OVERDUE
                else -> PaymentStatus.PENDING
            }
            MemberMonthPaymentItem(
                group = group,
                member = member,
                monthKey = monthKey,
                expectedAmount = group.monthlyContribution,
                payment = payment,
                status = status
            )
        }
    }

    fun buildHistoryEntries(
        state: ChitTrackUiState,
        groupIdFilter: Long?,
        memberIdFilter: Long?,
        monthKeyFilter: String?
    ): List<HistoryEntry> {
        val list = mutableListOf<HistoryEntry>()
        state.payments.filter {
            (groupIdFilter == null || it.groupId == groupIdFilter) &&
                (memberIdFilter == null || it.memberId == memberIdFilter) &&
                (monthKeyFilter == null || it.monthKey == monthKeyFilter)
        }.forEach { list += HistoryEntry.Payment(it) }

        state.auctions.filter {
            (groupIdFilter == null || it.groupId == groupIdFilter) &&
                (memberIdFilter == null || it.winningMemberId == memberIdFilter) &&
                (monthKeyFilter == null || Formatters.monthKeyFromDate(it.auctionDate) == monthKeyFilter)
        }.forEach { list += HistoryEntry.Auction(it) }

        state.payouts.filter {
            (groupIdFilter == null || it.groupId == groupIdFilter) &&
                (memberIdFilter == null || it.memberId == memberIdFilter) &&
                (monthKeyFilter == null || Formatters.monthKeyFromDate(it.payoutDate) == monthKeyFilter)
        }.forEach { list += HistoryEntry.Payout(it) }

        state.reminders.filter {
            (groupIdFilter == null || it.groupId == groupIdFilter) &&
                (memberIdFilter == null || it.memberId == memberIdFilter) &&
                (monthKeyFilter == null || it.monthKey == monthKeyFilter)
        }.forEach { list += HistoryEntry.Reminder(it) }

        return list.sortedByDescending { it.sortTimestamp }
    }

    // Group CRUD
    fun addGroup(
        name: String,
        totalMembers: Int,
        monthlyContribution: Double,
        totalDurationMonths: Int,
        startDate: String,
        status: String
    ) = launchResult {
        repository.addGroup(name, totalMembers, monthlyContribution, totalDurationMonths, startDate, status)
    }

    fun updateGroup(
        groupId: Long,
        name: String,
        totalMembers: Int,
        monthlyContribution: Double,
        totalDurationMonths: Int,
        startDate: String,
        status: String
    ) = launchResult {
        repository.updateGroup(groupId, name, totalMembers, monthlyContribution, totalDurationMonths, startDate, status)
    }

    fun deleteGroupSafely(groupId: Long) = launchResult {
        repository.deleteGroupSafely(groupId)
    }

    // Member CRUD
    fun addMember(
        groupId: Long,
        name: String,
        mobileNumber: String,
        address: String,
        joiningDate: String
    ) = launchResult {
        repository.addMember(groupId, name, mobileNumber, address, joiningDate)
    }

    fun updateMember(
        memberId: Long,
        groupId: Long,
        name: String,
        mobileNumber: String,
        address: String,
        joiningDate: String,
        isActive: Boolean
    ) = launchResult {
        repository.updateMember(memberId, groupId, name, mobileNumber, address, joiningDate, isActive)
    }

    fun deleteMemberSafely(memberId: Long) = launchResult {
        repository.deleteMemberSafely(memberId)
    }

    // Payments
    fun recordPayment(
        groupId: Long,
        memberId: Long,
        monthKey: String,
        amount: Double,
        paymentDate: String,
        paymentMethod: String,
        note: String
    ) = launchResult {
        repository.recordPayment(groupId, memberId, monthKey, amount, paymentDate, paymentMethod, note)
    }

    fun reversePayment(
        paymentId: Long,
        reason: String
    ) = launchResult {
        repository.reversePayment(paymentId, Formatters.currentDateString(), reason)
    }

    // Auctions & Payouts
    fun recordAuctionAndPayout(
        groupId: Long,
        turnNumber: Int,
        auctionDate: String,
        winningMemberId: Long,
        auctionAmount: Double,
        payoutAmount: Double,
        payoutDate: String,
        payoutMethod: String,
        payoutStatus: String,
        note: String
    ) = launchResult {
        repository.recordAuctionAndPayout(
            groupId = groupId,
            turnNumber = turnNumber,
            auctionDate = auctionDate,
            winningMemberId = winningMemberId,
            auctionAmount = auctionAmount,
            payoutAmount = payoutAmount,
            payoutDate = payoutDate,
            payoutMethod = payoutMethod,
            payoutStatus = payoutStatus,
            note = note
        )
    }

    fun markPayoutPaid(
        payout: PayoutEntity,
        payoutDate: String,
        method: String
    ) = launchResult {
        repository.markPayoutPaid(payout, payoutDate, method)
    }

    fun reverseAuction(
        auctionId: Long,
        reason: String
    ) = launchResult {
        repository.reverseAuction(auctionId, Formatters.currentDateString(), reason)
    }

    // Reminders
    fun logReminder(
        group: GroupEntity,
        member: MemberEntity,
        monthKey: String,
        pendingAmount: Double,
        message: String,
        channel: String
    ) {
        viewModelScope.launch {
            val result = repository.logReminder(group, member, monthKey, pendingAmount, message, channel)
            if (result is RepoResult.Error) {
                _events.emit(result.message)
            }
        }
    }

    fun emitMessage(message: String) {
        viewModelScope.launch { _events.emit(message) }
    }

    private fun <T> launchResult(block: suspend () -> RepoResult<T>) {
        viewModelScope.launch {
            when (val res = block()) {
                is RepoResult.Success -> if (res.message.isNotBlank()) _events.emit(res.message)
                is RepoResult.Error -> _events.emit(res.message)
            }
        }
    }
}
