package com.whatever.blocker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.whatever.blocker.engine.PauseKind
import com.whatever.blocker.engine.PauseScope

@Entity(
    tableName = "pause_grants",
    indices = [Index(value = ["group_id"]), Index(value = ["policy_id"])]
)
data class PauseGrantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val scope: PauseScope,
    @ColumnInfo(name = "group_id") val groupId: Long? = null,
    @ColumnInfo(name = "policy_id") val policyId: Long? = null,
    @ColumnInfo(name = "started_at_ms") val startedAtMs: Long,
    @ColumnInfo(name = "expires_at_ms") val expiresAtMs: Long,
    @ColumnInfo(name = "reason_text") val reasonText: String,
    val kind: PauseKind
)
