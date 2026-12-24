package com.chittrack.app.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.chittrack.app.data.local.AuctionEntity
import com.chittrack.app.data.local.ChitTrackDatabase
import com.chittrack.app.data.local.GroupEntity
import com.chittrack.app.data.local.MemberEntity
import com.chittrack.app.data.local.PaymentEntity
import com.chittrack.app.data.local.PayoutEntity
import com.chittrack.app.data.local.ReminderEntity
import kotlinx.coroutines.flow.Flow

sealed interface RepoResult<out T> {
    data class Success<T>(val data: T, val message: String = "") : RepoResult<T>
    data class Error(val message: String) : RepoResult<Nothing>
}

class ChitTrackRepository(private val database: ChitTrackDatabase) {

    private val groupDao = database.groupDao()
    private val memberDao = database.memberDao()
    private val paymentDao = database.paymentDao()
    private val auctionDao = database.auctionDao()
    private val payoutDao = database.payoutDao()
    private val reminderDao = database.reminderDao()

    val groups: Flow<List<GroupEntity>> = groupDao.observeAll()
    val members: Flow<List<MemberEntity>> = memberDao.observeAll()
    val payments: Flow<List<PaymentEntity>> = paymentDao.observeAll()
    val auctions: Flow<List<AuctionEntity>> = auctionDao.observeAll()
    val payouts: Flow<List<PayoutEntity>> = payoutDao.observeAll()
    val reminders: Flow<List<ReminderEntity>> = reminderDao.observeAll()

    // --- Groups ---
    suspend fun addGroup(
        name: String,
        totalMembers: Int,
        monthlyContribution: Double,
        totalDurationMonths: Int,
        startDate: String,
        status: String
    ): RepoResult<Long> {
        return try {
            val id = groupDao.insert(
                GroupEntity(
                    name = name.trim(),
                    totalMembers = totalMembers,
                    monthlyContribution = monthlyContribution,
                    totalDurationMonths = totalDurationMonths,
                    startDate = startDate.trim(),
                    status = status
                )
            )
            RepoResult.Success(id, "Group \"$name\" created")
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "Could not create group")
        }
    }

    suspend fun updateGroup(
        groupId: Long,
        name: String,
        totalMembers: Int,
        monthlyContribution: Double,
        totalDurationMonths: Int,
        startDate: String,
        status: String
    ): RepoResult<Unit> {
        return try {
            val existing = groupDao.getById(groupId)
                ?: return RepoResult.Error("Group not found")
            val activeMembers = memberDao.countActiveInGroup(groupId)
            if (totalMembers < activeMembers) {
                return RepoResult.Error("Total members cannot be less than current active members ($activeMembers)")
            }
            groupDao.update(
                existing.copy(
                    name = name.trim(),
                    totalMembers = totalMembers,
                    monthlyContribution = monthlyContribution,
                    totalDurationMonths = totalDurationMonths,
                    startDate = startDate.trim(),
                    status = status
                )
            )
            // Keep historical snapshot fields untouched on past payments/auctions/payouts;
            // only update the group's display name on the member directory if desired.
            RepoResult.Success(Unit, "Group updated")
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "Could not update group")
        }
    }

    suspend fun deleteGroupSafely(groupId: Long): RepoResult<Unit> {
        return try {
            val group = groupDao.getById(groupId) ?: return RepoResult.Error("Group not found")
            val memberCount = memberDao.countAllInGroup(groupId)
            val paymentCount = paymentDao.countForGroup(groupId)
            val auctionCount = auctionDao.countForGroup(groupId)
            val payoutCount = payoutDao.countForGroup(groupId)

            if (memberCount > 0 || paymentCount > 0 || auctionCount > 0 || payoutCount > 0) {
                groupDao.update(group.copy(status = GroupEntity.GROUP_STATUS_ARCHIVED))
                RepoResult.Success(
                    Unit,
                    "Group has existing members or financial records, so it was archived safely to preserve history."
                )
            } else {
                groupDao.delete(group)
                RepoResult.Success(Unit, "Group \"${group.name}\" deleted")
            }
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "Could not delete group")
        }
    }

    // --- Members ---
    suspend fun addMember(
        groupId: Long,
        name: String,
        mobileNumber: String,
        address: String,
        joiningDate: String
    ): RepoResult<Long> {
        return try {
            val group = groupDao.getById(groupId) ?: return RepoResult.Error("Select a valid group")
            val activeCount = memberDao.countActiveInGroup(groupId)
            if (activeCount >= group.totalMembers) {
                return RepoResult.Error("Group \"${group.name}\" is already full (${group.totalMembers} members)")
            }
            val id = memberDao.insert(
                MemberEntity(
                    groupId = groupId,
                    groupNameSnapshot = group.name,
                    name = name.trim(),
                    mobileNumber = mobileNumber.trim(),
                    address = address.trim(),
                    joiningDate = joiningDate.trim(),
                    isActive = true
                )
            )
            RepoResult.Success(id, "Member \"$name\" added to ${group.name}")
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "Could not add member")
        }
    }

    suspend fun updateMember(
        memberId: Long,
        groupId: Long,
        name: String,
        mobileNumber: String,
        address: String,
        joiningDate: String,
        isActive: Boolean
    ): RepoResult<Unit> {
        return try {
            val existing = memberDao.getById(memberId) ?: return RepoResult.Error("Member not found")
            val group = groupDao.getById(groupId) ?: return RepoResult.Error("Select a valid group")
            if (groupId != existing.groupId && isActive) {
                val activeCount = memberDao.countActiveInGroup(groupId)
                if (activeCount >= group.totalMembers) {
                    return RepoResult.Error("Target group \"${group.name}\" is already full")
                }
            }
            memberDao.update(
                existing.copy(
                    groupId = groupId,
                    groupNameSnapshot = group.name,
                    name = name.trim(),
                    mobileNumber = mobileNumber.trim(),
                    address = address.trim(),
                    joiningDate = joiningDate.trim(),
                    isActive = isActive
                )
            )
            // Financial history snapshots remain untouched for audit accuracy.
            RepoResult.Success(Unit, "Member updated")
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "Could not update member")
        }
    }

    suspend fun deleteMemberSafely(memberId: Long): RepoResult<Unit> {
        return try {
            val member = memberDao.getById(memberId) ?: return RepoResult.Error("Member not found")
            val paymentCount = paymentDao.countForMember(memberId)
            val auctionCount = auctionDao.countForMember(memberId)
            val payoutCount = payoutDao.countForMember(memberId)

            if (paymentCount > 0 || auctionCount > 0 || payoutCount > 0) {
                memberDao.update(member.copy(isActive = false))
                RepoResult.Success(
                    Unit,
                    "${member.name} has financial history, so they were deactivated instead of deleted."
                )
            } else {
                memberDao.delete(member)
                RepoResult.Success(Unit, "Member \"${member.name}\" deleted")
            }
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "Could not delete member")
        }
    }

    // --- Payments ---
    suspend fun recordPayment(
        groupId: Long,
        memberId: Long,
        monthKey: String,
        amount: Double,
        paymentDate: String,
        paymentMethod: String,
        note: String
    ): RepoResult<Long> {
        return try {
            val group = groupDao.getById(groupId) ?: return RepoResult.Error("Group not found")
            val member = memberDao.getById(memberId) ?: return RepoResult.Error("Member not found")
            val slotKey = PaymentEntity.slotKey(groupId, memberId, monthKey)
            val existing = paymentDao.getActiveBySlot(slotKey)
            if (existing != null) {
                return RepoResult.Error("Duplicate blocked: ${member.name} already has a recorded payment for $monthKey")
            }
            val id = paymentDao.insert(
                PaymentEntity(
                    groupId = groupId,
                    groupNameSnapshot = group.name,
                    memberId = memberId,
                    memberNameSnapshot = member.name,
                    monthKey = monthKey,
                    amount = amount,
                    paymentDate = paymentDate,
                    paymentMethod = paymentMethod,
                    recordType = PaymentEntity.TYPE_PAYMENT,
                    isReversed = false,
                    reversesPaymentId = null,
                    activeSlotKey = slotKey,
                    note = note.trim()
                )
            )
            RepoResult.Success(id, "Payment recorded for ${member.name}")
        } catch (_: SQLiteConstraintException) {
            RepoResult.Error("Duplicate payment blocked for this member and month")
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "Could not record payment")
        }
    }

    suspend fun reversePayment(
        paymentId: Long,
        reversalDate: String,
        reason: String
    ): RepoResult<Unit> {
        return try {
            database.withTransaction {
                val original = paymentDao.getById(paymentId)
                    ?: throw IllegalStateException("Payment not found")
                if (original.recordType != PaymentEntity.TYPE_PAYMENT || original.isReversed) {
                    throw IllegalStateException("This payment is already reversed")
                }
                paymentDao.update(
                    original.copy(
                        isReversed = true,
                        activeSlotKey = null
                    )
                )
                paymentDao.insert(
                    PaymentEntity(
                        groupId = original.groupId,
                        groupNameSnapshot = original.groupNameSnapshot,
                        memberId = original.memberId,
                        memberNameSnapshot = original.memberNameSnapshot,
                        monthKey = original.monthKey,
                        amount = -original.amount,
                        paymentDate = reversalDate,
                        paymentMethod = original.paymentMethod,
                        recordType = PaymentEntity.TYPE_REVERSAL,
                        isReversed = false,
                        reversesPaymentId = original.id,
                        activeSlotKey = null,
                        note = reason.trim().ifEmpty { "Payment reversal for correction" }
                    )
                )
            }
            RepoResult.Success(Unit, "Payment reversed safely. Original record preserved in history.")
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "Could not reverse payment")
        }
    }

    // --- Auctions & Payouts ---
    suspend fun recordAuctionAndPayout(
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
    ): RepoResult<Long> {
        return try {
            val group = groupDao.getById(groupId) ?: return RepoResult.Error("Group not found")
            val member = memberDao.getById(winningMemberId) ?: return RepoResult.Error("Winning member not found")
            if (turnNumber !in 1..group.totalDurationMonths) {
                return RepoResult.Error("Turn number must be between 1 and ${group.totalDurationMonths}")
            }
            val turnKey = AuctionEntity.turnKey(groupId, turnNumber)
            val existingTurn = auctionDao.getActiveByTurn(turnKey)
            if (existingTurn != null) {
                return RepoResult.Error("Turn #$turnNumber is already recorded for ${group.name}")
            }

            val auctionId = database.withTransaction {
                val createdAuctionId = auctionDao.insert(
                    AuctionEntity(
                        groupId = groupId,
                        groupNameSnapshot = group.name,
                        turnNumber = turnNumber,
                        auctionDate = auctionDate,
                        winningMemberId = winningMemberId,
                        winningMemberNameSnapshot = member.name,
                        auctionAmount = auctionAmount,
                        payoutAmount = payoutAmount,
                        recordType = AuctionEntity.TYPE_AUCTION,
                        isReversed = false,
                        activeTurnKey = turnKey,
                        note = note.trim()
                    )
                )
                payoutDao.insert(
                    PayoutEntity(
                        auctionId = createdAuctionId,
                        groupId = groupId,
                        groupNameSnapshot = group.name,
                        memberId = winningMemberId,
                        memberNameSnapshot = member.name,
                        turnNumber = turnNumber,
                        payoutAmount = payoutAmount,
                        payoutDate = payoutDate,
                        paymentMethod = payoutMethod,
                        status = payoutStatus,
                        note = note.trim()
                    )
                )
                createdAuctionId
            }
            RepoResult.Success(auctionId, "Auction Turn #$turnNumber recorded for ${member.name}")
        } catch (_: SQLiteConstraintException) {
            RepoResult.Error("Turn #$turnNumber is already recorded for this group")
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "Could not record auction")
        }
    }

    suspend fun markPayoutPaid(
        payout: PayoutEntity,
        payoutDate: String,
        method: String
    ): RepoResult<Unit> {
        return try {
            payoutDao.update(
                payout.copy(
                    status = PayoutEntity.STATUS_PAID,
                    payoutDate = payoutDate,
                    paymentMethod = method
                )
            )
            RepoResult.Success(Unit, "Payout marked as Paid")
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "Could not update payout")
        }
    }

    suspend fun reverseAuction(
        auctionId: Long,
        reversalDate: String,
        reason: String
    ): RepoResult<Unit> {
        return try {
            database.withTransaction {
                val original = auctionDao.getById(auctionId)
                    ?: throw IllegalStateException("Auction not found")
                if (original.recordType != AuctionEntity.TYPE_AUCTION || original.isReversed) {
                    throw IllegalStateException("Auction already reversed")
                }
                auctionDao.update(original.copy(isReversed = true, activeTurnKey = null))
                auctionDao.insert(
                    AuctionEntity(
                        groupId = original.groupId,
                        groupNameSnapshot = original.groupNameSnapshot,
                        turnNumber = original.turnNumber,
                        auctionDate = reversalDate,
                        winningMemberId = original.winningMemberId,
                        winningMemberNameSnapshot = original.winningMemberNameSnapshot,
                        auctionAmount = -original.auctionAmount,
                        payoutAmount = -original.payoutAmount,
                        recordType = AuctionEntity.TYPE_REVERSAL,
                        isReversed = false,
                        reversesAuctionId = original.id,
                        activeTurnKey = null,
                        note = reason.trim().ifEmpty { "Auction reversal for correction" }
                    )
                )
                payoutDao.getByAuctionId(original.id).forEach { payout ->
                    if (payout.status != PayoutEntity.STATUS_REVERSED) {
                        payoutDao.update(
                            payout.copy(
                                status = PayoutEntity.STATUS_REVERSED,
                                note = (payout.note + " | Reversed: " + reason.trim()).trim(' ', '|')
                            )
                        )
                    }
                }
            }
            RepoResult.Success(Unit, "Auction & payout reversed safely")
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "Could not reverse auction")
        }
    }

    // --- Reminders ---
    suspend fun logReminder(
        group: GroupEntity,
        member: MemberEntity,
        monthKey: String,
        pendingAmount: Double,
        message: String,
        channel: String = "WhatsApp"
    ): RepoResult<Long> {
        return try {
            val id = reminderDao.insert(
                ReminderEntity(
                    groupId = group.id,
                    groupNameSnapshot = group.name,
                    memberId = member.id,
                    memberNameSnapshot = member.name,
                    mobileNumber = member.mobileNumber,
                    monthKey = monthKey,
                    pendingAmount = pendingAmount,
                    message = message,
                    channel = channel
                )
            )
            RepoResult.Success(id, "Reminder logged for ${member.name}")
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "Could not log reminder")
        }
    }
}
