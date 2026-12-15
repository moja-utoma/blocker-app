package com.whatever.blocker.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.whatever.blocker.engine.GroupMode

@Entity(tableName = "rule_groups")
data class GroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val enabled: Boolean = true,
    val mode: GroupMode = GroupMode.SINGLE
)
