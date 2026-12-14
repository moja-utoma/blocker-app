package com.whatever.blocker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.whatever.blocker.engine.TargetType

@Entity(
    tableName = "group_members",
    indices = [
        Index(value = ["type", "target"], unique = true),
        Index(value = ["group_id"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["group_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class GroupMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "group_id") val groupId: Long,
    val type: TargetType,
    val target: String
)
