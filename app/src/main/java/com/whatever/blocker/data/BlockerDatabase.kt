package com.whatever.blocker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        GroupEntity::class,
        GroupMemberEntity::class,
        MindfulnessConfigEntity::class,
        PolicyEntity::class,
        ReasonEntryEntity::class,
        PauseGrantEntity::class,
        UsageRecordEntity::class,
        DailyUsageAggregateEntity::class,
        PassGrantEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(BlockerTypeConverters::class)
abstract class BlockerDatabase : RoomDatabase() {
    abstract fun blockerDao(): BlockerDao

    companion object {
        fun create(context: Context): BlockerDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                BlockerDatabase::class.java,
                "blocker.db"
            ).build()
    }
}
