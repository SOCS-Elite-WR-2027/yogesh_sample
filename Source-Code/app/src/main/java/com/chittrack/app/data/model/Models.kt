package com.chittrack.app.data.model

import com.chittrack.app.data.local.AuctionEntity
import com.chittrack.app.data.local.GroupEntity
import com.chittrack.app.data.local.MemberEntity
import com.chittrack.app.data.local.PaymentEntity
import com.chittrack.app.data.local.PayoutEntity
import com.chittrack.app.data.local.ReminderEntity

data class DashboardSummary(
    val totalGroups: Int = 0,
    val activeGroups: Int = 0,
    val totalMembers: Int = 0,
    val currentMonthKey: String = "",
    val monthlyCollected: Double = 0.0,
    val monthlyExpected: Double = 0.0,
    val paidMembersCount: Int = 0,
    val pendingPaymentsCount: Int = 0,
    val overduePaymentsCount: Int = 0,
    val overdueTotalAmount: Double = 0.0,
    val completedAuctionsCount: Int = 0
)

enum class PaymentStatus {
    PAID,
    PENDING,
    OVERDUE
}

data class MemberMonthPaymentItem(
    val group: GroupEntity,
    val member: MemberEntity,
    val monthKey: String,
    val expectedAmount: Double,
    val payment: PaymentEntity?,
    val status: PaymentStatus
)

data class OverdueReminderItem(
    val group: GroupEntity,
    val member: MemberEntity,
    val monthKey: String,
    val pendingAmount: Double,
    val isPastMonthOverdue: Boolean,
    val lastReminderAt: Long?
)

data class GroupPaymentTotals(
    val expectedAmount: Double,
    val collectedAmount: Double,
    val pendingAmount: Double,
    val paidCount: Int,
    val pendingCount: Int
)

/** Pure calculation helper functions kept framework-free for unit testing. */
object FinanceCalculator {

    fun calculatePoolAmount(monthlyContribution: Double, memberCount: Int): Double {
        if (monthlyContribution <= 0.0 || memberCount <= 0) return 0.0
        return monthlyContribution * memberCount
    }

    fun calculateSuggestedPayout(poolAmount: Double, auctionBidDiscount: Double): Double {
        return (poolAmount - auctionBidDiscount).coerceAtLeast(0.0)
    }

    fun calculateGroupMonthTotals(
        monthlyContribution: Double,
        activeMemberCount: Int,
        activePaymentsForGroupMonth: List<PaymentEntity>
    ): GroupPaymentTotals {
        val validPayments = activePaymentsForGroupMonth.filter {
            it.recordType == PaymentEntity.TYPE_PAYMENT && !it.isReversed
        }
        val expected = (monthlyContribution * activeMemberCount).coerceAtLeast(0.0)
        val collected = validPayments.sumOf { it.amount }.coerceAtLeast(0.0)
        val paidMemberIds = validPayments.map { it.memberId }.toSet()
        val pendingCount = (activeMemberCount - paidMemberIds.size).coerceAtLeast(0)
        val pending = (expected - collected).coerceAtLeast(0.0)
        return GroupPaymentTotals(
            expectedAmount = expected,
            collectedAmount = collected,
            pendingAmount = pending,
            paidCount = paidMemberIds.size.coerceAtMost(activeMemberCount),
            pendingCount = pendingCount
        )
    }

    fun calculateUpcomingTurnNumbers(
        totalDurationMonths: Int,
        activeAuctionsForGroup: List<AuctionEntity>
    ): List<Int> {
        if (totalDurationMonths <= 0) return emptyList()
        val completedTurns = activeAuctionsForGroup
            .filter { it.recordType == AuctionEntity.TYPE_AUCTION && !it.isReversed }
            .map { it.turnNumber }
            .toSet()
        return (1..totalDurationMonths).filterNot { it in completedTurns }
    }

    fun isMonthOverdue(
        monthKey: String,
        currentMonthKey: String,
        currentDayOfMonth: Int,
        dueDayOfMonth: Int = 10
    ): Boolean {
        return when {
            monthKey < currentMonthKey -> true
            monthKey == currentMonthKey -> currentDayOfMonth > dueDayOfMonth
            else -> false
        }
    }

    fun buildReminderMessage(memberName: String, amountDisplay: String, monthDisplay: String): String {
        return "Hello $memberName, your monthly chit contribution of ₹$amountDisplay for $monthDisplay is pending. Please make the payment. Thank you."
    }

    fun calculatePendingForHistory(
        groups: List<GroupEntity>,
        members: List<MemberEntity>,
        activePayments: List<PaymentEntity>,
        groupIdFilter: Long?,
        memberIdFilter: Long?,
        monthKeyFilter: String?,
        currentMonthKey: String
    ): Double {
        val monthToEvaluate = monthKeyFilter ?: currentMonthKey
        val filteredGroups = if (groupIdFilter != null) {
            groups.filter { it.id == groupIdFilter }
        } else {
            groups.filter { it.status == GroupEntity.GROUP_STATUS_ACTIVE }
        }
        val groupMap = filteredGroups.associateBy { it.id }
        val filteredMembers = members.filter { member ->
            member.isActive &&
                member.groupId in groupMap.keys &&
                (memberIdFilter == null || member.id == memberIdFilter)
        }
        val paidLookup = activePayments
            .filter {
                it.recordType == PaymentEntity.TYPE_PAYMENT &&
                    !it.isReversed &&
                    it.monthKey == monthToEvaluate
            }
            .associateBy { "${it.groupId}|${it.memberId}" }

        return filteredMembers.sumOf { member ->
            val group = groupMap[member.groupId] ?: return@sumOf 0.0
            val paid = paidLookup["${member.groupId}|${member.id}"]
            if (paid == null) {
                group.monthlyContribution
            } else {
                (group.monthlyContribution - paid.amount).coerceAtLeast(0.0)
            }
        }
    }
}

sealed interface HistoryEntry {
    val sortTimestamp: Long
    val key: String

    data class Payment(val item: PaymentEntity) : HistoryEntry {
        override val sortTimestamp: Long get() = item.createdAt
        override val key: String get() = "pay_${item.id}"
    }

    data class Auction(val item: AuctionEntity) : HistoryEntry {
        override val sortTimestamp: Long get() = item.createdAt
        override val key: String get() = "auc_${item.id}"
    }

    data class Payout(val item: PayoutEntity) : HistoryEntry {
        override val sortTimestamp: Long get() = item.createdAt
        override val key: String get() = "out_${item.id}"
    }

    data class Reminder(val item: ReminderEntity) : HistoryEntry {
        override val sortTimestamp: Long get() = item.sentAt
        override val key: String get() = "rem_${item.id}"
    }
}
