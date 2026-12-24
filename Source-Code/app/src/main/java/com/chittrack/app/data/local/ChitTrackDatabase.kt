package com.chittrack.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GroupEntity::class,
        MemberEntity::class,
        PaymentEntity::class,
        AuctionEntity::class,
        PayoutEntity::class,
        ReminderEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class ChitTrackDatabase : RoomDatabase() {
    abstract fun groupDao(): GroupDao
    abstract fun memberDao(): MemberDao
    abstract fun paymentDao(): PaymentDao
    abstract fun auctionDao(): AuctionDao
    abstract fun payoutDao(): PayoutDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        @Volatile
        private var INSTANCE: ChitTrackDatabase? = null

        fun getInstance(context: Context): ChitTrackDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChitTrackDatabase::class.java,
                    "chittrack.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
