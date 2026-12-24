package com.chittrack.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "groups",
    indices = [Index(value = ["name"])]
)
data class GroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val totalMembers: Int,
    val monthlyContribution: Double,
    val totalDurationMonths: Int,
    val startDate: String, // YYYY-MM-DD
    val status: String = GROUP_STATUS_ACTIVE,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val GROUP_STATUS_ACTIVE = "Active"
        const val GROUP_STATUS_COMPLETED = "Completed"
        const val GROUP_STATUS_ARCHIVED = "Archived"
    }
}

@Entity(
    tableName = "members",
    foreignKeys = [
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["mobileNumber"])
    ]
)
data class MemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val groupNameSnapshot: String,
    val name: String,
    val mobileNumber: String,
    val address: String,
    val joiningDate: String, // YYYY-MM-DD
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payments",
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["memberId"]),
        Index(value = ["monthKey"]),
        Index(value = ["activeSlotKey"], unique = true)
    ]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val groupNameSnapshot: String,
    val memberId: Long,
    val memberNameSnapshot: String,
    val monthKey: String, // YYYY-MM
    val amount: Double,
    val paymentDate: String, // YYYY-MM-DD
    val paymentMethod: String, // Cash, UPI, Bank Transfer, Cheque
    val recordType: String = TYPE_PAYMENT,
    val isReversed: Boolean = false,
    val reversesPaymentId: Long? = null,
    /**
     * Set to "$groupId|$memberId|$monthKey" only for active (non-reversed) PAYMENT rows.
     * SQLite allows multiple NULLs in a UNIQUE index, preventing duplicate payments while
     * keeping reversal/correction audit entries permanently.
     */
    val activeSlotKey: String? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_PAYMENT = "PAYMENT"
        const val TYPE_REVERSAL = "REVERSAL"
        val PAYMENT_METHODS = listOf("Cash", "UPI", "Bank Transfer", "Cheque")

        fun slotKey(groupId: Long, memberId: Long, monthKey: String): String =
            "$groupId|$memberId|$monthKey"
    }
}

@Entity(
    tableName = "auctions",
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["winningMemberId"]),
        Index(value = ["activeTurnKey"], unique = true)
    ]
)
data class AuctionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val groupNameSnapshot: String,
    val turnNumber: Int,
    val auctionDate: String, // YYYY-MM-DD
    val winningMemberId: Long,
    val winningMemberNameSnapshot: String,
    val auctionAmount: Double, // bid / discount amount
    val payoutAmount: Double,
    val recordType: String = TYPE_AUCTION,
    val isReversed: Boolean = false,
    val reversesAuctionId: Long? = null,
    /** Set to "$groupId|$turnNumber" only for active (non-reversed) AUCTION rows. */
    val activeTurnKey: String? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_AUCTION = "AUCTION"
        const val TYPE_REVERSAL = "REVERSAL"

        fun turnKey(groupId: Long, turnNumber: Int): String = "$groupId|$turnNumber"
    }
}

@Entity(
    tableName = "payouts",
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["memberId"]),
        Index(value = ["auctionId"])
    ]
)
data class PayoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val auctionId: Long,
    val groupId: Long,
    val groupNameSnapshot: String,
    val memberId: Long,
    val memberNameSnapshot: String,
    val turnNumber: Int,
    val payoutAmount: Double,
    val payoutDate: String, // YYYY-MM-DD
    val paymentMethod: String,
    val status: String = STATUS_PAID,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val STATUS_SCHEDULED = "Scheduled"
        const val STATUS_PAID = "Paid"
        const val STATUS_REVERSED = "Reversed"
    }
}

@Entity(
    tableName = "reminders",
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["memberId"]),
        Index(value = ["monthKey"])
    ]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val groupNameSnapshot: String,
    val memberId: Long,
    val memberNameSnapshot: String,
    val mobileNumber: String,
    val monthKey: String,
    val pendingAmount: Double,
    val message: String,
    val channel: String = "WhatsApp",
    val sentAt: Long = System.currentTimeMillis()
)
