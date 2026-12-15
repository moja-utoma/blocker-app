package com.whatever.blocker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reason_entries",
    indices = [Index(value = ["group_id"])]
)
data class ReasonEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "group_id") val groupId: Long? = null,
    @ColumnInfo(name = "timestamp_ms") val timestampMs: Long,
    @ColumnInfo(name = "prompt_shown") val promptShown: String,
    @ColumnInfo(name = "typed_text") val typedText: String,
    val outcome: String
)
