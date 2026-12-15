package com.whatever.blocker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "policies",
    indices = [
        Index(value = ["group_id"]),
        Index(value = ["mindfulness_config_id"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["group_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MindfulnessConfigEntity::class,
            parentColumns = ["id"],
            childColumns = ["mindfulness_config_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class PolicyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "group_id") val groupId: Long,
    @ColumnInfo(name = "days_bitmask") val daysBitmask: Int? = null,
    @ColumnInfo(name = "start_minute") val startMinute: Int? = null,
    @ColumnInfo(name = "end_minute") val endMinute: Int? = null,
    @ColumnInfo(name = "hard_block") val hardBlock: Boolean = false,
    @ColumnInfo(name = "hard_block_reason") val hardBlockReason: String? = null,
    @ColumnInfo(name = "usage_threshold_ms") val usageThresholdMs: Long? = null,
    @ColumnInfo(name = "usage_lockout_ms") val usageLockoutMs: Long? = null,
    @ColumnInfo(name = "mindfulness_config_id") val mindfulnessConfigId: Long? = null
)
