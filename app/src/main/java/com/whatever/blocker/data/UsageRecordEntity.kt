package com.whatever.blocker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usage_records")
data class UsageRecordEntity(
    @PrimaryKey @ColumnInfo(name = "group_id") val groupId: Long,
    @ColumnInfo(name = "accumulated_ms") val accumulatedMs: Long = 0L,
    @ColumnInfo(name = "lockout_until_ms") val lockoutUntilMs: Long? = null
)
