package com.whatever.blocker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockerDao {
    @Query("SELECT * FROM groups ORDER BY id ASC")
    fun observeGroups(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM group_members")
    fun observeMembers(): Flow<List<GroupMemberEntity>>

    @Query("SELECT * FROM policies ORDER BY id ASC")
    fun observePolicies(): Flow<List<PolicyEntity>>

    @Query("SELECT * FROM mindfulness_configs")
    fun observeMindfulnessConfigs(): Flow<List<MindfulnessConfigEntity>>

    @Query("SELECT * FROM pause_grants WHERE expires_at_ms > :nowMs ORDER BY expires_at_ms DESC")
    fun observeActivePauses(nowMs: Long): Flow<List<PauseGrantEntity>>

    @Query("SELECT * FROM pause_grants ORDER BY started_at_ms DESC")
    fun observePauseHistory(): Flow<List<PauseGrantEntity>>

    @Query("SELECT * FROM usage_records")
    fun observeUsageRecords(): Flow<List<UsageRecordEntity>>

    @Query("SELECT * FROM daily_usage_aggregates ORDER BY epoch_day DESC")
    fun observeDailyUsageAggregates(): Flow<List<DailyUsageAggregateEntity>>

    @Query("SELECT * FROM pass_grants WHERE expires_at_ms > :nowMs ORDER BY expires_at_ms DESC")
    fun observeActivePasses(nowMs: Long): Flow<List<PassGrantEntity>>

    @Query("SELECT * FROM pass_grants ORDER BY granted_at_ms DESC")
    fun observePassHistory(): Flow<List<PassGrantEntity>>

    @Query("SELECT * FROM reason_entries ORDER BY timestamp_ms DESC")
    fun observeReasonEntries(): Flow<List<ReasonEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGroup(group: GroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMembers(members: List<GroupMemberEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPolicy(policy: PolicyEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMindfulnessConfig(config: MindfulnessConfigEntity): Long

    @Upsert
    suspend fun upsertUsageRecord(record: UsageRecordEntity)

    @Upsert
    suspend fun upsertDailyUsageAggregate(aggregate: DailyUsageAggregateEntity)

    @Insert
    suspend fun insertPassGrant(grant: PassGrantEntity): Long

    @Insert
    suspend fun insertPauseGrant(grant: PauseGrantEntity): Long

    @Insert
    suspend fun insertReasonEntry(entry: ReasonEntryEntity): Long

    @Query("UPDATE pause_grants SET expires_at_ms = :nowMs WHERE id = :pauseId")
    suspend fun endPauseNow(pauseId: Long, nowMs: Long)

    @Transaction
    suspend fun replaceGroupGraph(
        group: GroupEntity,
        members: List<GroupMemberEntity>,
        policies: List<PolicyEntity>
    ): Long {
        val groupId = if (group.id == 0L) {
            insertGroup(group)
        } else {
            insertGroup(group)
        }
        insertMembers(members.map { it.copy(groupId = groupId) })
        policies.forEach { policy ->
            insertPolicy(policy.copy(groupId = groupId))
        }
        return groupId
    }
}
