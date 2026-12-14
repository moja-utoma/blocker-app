package com.whatever.blocker.data

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(
    tableName = "daily_usage_aggregates",
    primaryKeys = ["group_id", "epoch_day"]
)
data class DailyUsageAggregateEntity(
    @ColumnInfo(name = "group_id") val groupId: Long,
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    @ColumnInfo(name = "usage_ms") val usageMs: Long = 0L,
    @ColumnInfo(name = "blocks_triggered") val blocksTriggered: Int = 0,
    @ColumnInfo(name = "passes_granted") val passesGranted: Int = 0
)
