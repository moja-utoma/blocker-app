package com.whatever.blocker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pass_grants",
    indices = [Index(value = ["group_id"])]
)
data class PassGrantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "group_id") val groupId: Long,
    @ColumnInfo(name = "policy_id") val policyId: Long,
    @ColumnInfo(name = "granted_at_ms") val grantedAtMs: Long,
    @ColumnInfo(name = "expires_at_ms") val expiresAtMs: Long
)
