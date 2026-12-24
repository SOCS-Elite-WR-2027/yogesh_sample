package com.chittrack.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GroupDao {
    @Query("SELECT * FROM groups ORDER BY CASE status WHEN 'Active' THEN 0 WHEN 'Completed' THEN 1 ELSE 2 END, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): GroupEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(group: GroupEntity): Long

    @Update
    suspend fun update(group: GroupEntity)

    @Delete
    suspend fun delete(group: GroupEntity)
}

@Dao
interface MemberDao {
    @Query("SELECT * FROM members ORDER BY isActive DESC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE groupId = :groupId ORDER BY isActive DESC, name COLLATE NOCASE ASC")
    fun observeByGroup(groupId: Long): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MemberEntity?

    @Query("SELECT COUNT(*) FROM members WHERE groupId = :groupId")
    suspend fun countAllInGroup(groupId: Long): Int

    @Query("SELECT COUNT(*) FROM members WHERE groupId = :groupId AND isActive = 1")
    suspend fun countActiveInGroup(groupId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(member: MemberEntity): Long

    @Update
    suspend fun update(member: MemberEntity)

    @Delete
    suspend fun delete(member: MemberEntity)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY paymentDate DESC, createdAt DESC, id DESC")
    fun observeAll(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PaymentEntity?

    @Query("SELECT * FROM payments WHERE activeSlotKey = :slotKey LIMIT 1")
    suspend fun getActiveBySlot(slotKey: String): PaymentEntity?

    @Query("SELECT COUNT(*) FROM payments WHERE groupId = :groupId")
    suspend fun countForGroup(groupId: Long): Int

    @Query("SELECT COUNT(*) FROM payments WHERE memberId = :memberId")
    suspend fun countForMember(memberId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(payment: PaymentEntity): Long

    @Update
    suspend fun update(payment: PaymentEntity)
}

@Dao
interface AuctionDao {
    @Query("SELECT * FROM auctions ORDER BY groupId ASC, turnNumber DESC, createdAt DESC")
    fun observeAll(): Flow<List<AuctionEntity>>

    @Query("SELECT * FROM auctions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AuctionEntity?

    @Query("SELECT * FROM auctions WHERE activeTurnKey = :turnKey LIMIT 1")
    suspend fun getActiveByTurn(turnKey: String): AuctionEntity?

    @Query("SELECT COUNT(*) FROM auctions WHERE groupId = :groupId")
    suspend fun countForGroup(groupId: Long): Int

    @Query("SELECT COUNT(*) FROM auctions WHERE winningMemberId = :memberId")
    suspend fun countForMember(memberId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(auction: AuctionEntity): Long

    @Update
    suspend fun update(auction: AuctionEntity)
}

@Dao
interface PayoutDao {
    @Query("SELECT * FROM payouts ORDER BY payoutDate DESC, createdAt DESC, id DESC")
    fun observeAll(): Flow<List<PayoutEntity>>

    @Query("SELECT * FROM payouts WHERE auctionId = :auctionId ORDER BY id DESC")
    suspend fun getByAuctionId(auctionId: Long): List<PayoutEntity>

    @Query("SELECT COUNT(*) FROM payouts WHERE groupId = :groupId")
    suspend fun countForGroup(groupId: Long): Int

    @Query("SELECT COUNT(*) FROM payouts WHERE memberId = :memberId")
    suspend fun countForMember(memberId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(payout: PayoutEntity): Long

    @Update
    suspend fun update(payout: PayoutEntity)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY sentAt DESC, id DESC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(reminder: ReminderEntity): Long
}
