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
    @Query("SELECT * FROM rule_groups ORDER BY id ASC")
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

    @Upsert
    suspend fun upsertGroup(group: GroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMembers(members: List<GroupMemberEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPolicy(policy: PolicyEntity): Long

    @Upsert
    suspend fun upsertMindfulnessConfig(config: MindfulnessConfigEntity): Long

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

    @Query("DELETE FROM group_members WHERE group_id = :groupId")
    suspend fun deleteMembersOf(groupId: Long)


    @Query("DELETE FROM policies WHERE group_id = :groupId")
    suspend fun deletePoliciesOf(groupId: Long)

    @Query(
        """DELETE FROM mindfulness_configs WHERE id NOT IN
       (SELECT mindfulness_config_id FROM policies WHERE mindfulness_config_id IS NOT NULL)"""
    )
    suspend fun deleteOrphanMindfulnessConfigs()

    @Query("UPDATE pause_grants SET expires_at_ms = :nowMs WHERE id = :pauseId")
    suspend fun endPauseNow(pauseId: Long, nowMs: Long)

    @Query("DELETE FROM rule_groups")
    suspend fun deleteAllGroups()

    @Query("DELETE FROM rule_groups WHERE id = :groupId")
    suspend fun deleteGroup(groupId: Long)

    @Query("UPDATE rule_groups SET enabled = :enabled WHERE id = :groupId")
    suspend fun setGroupEnabled(groupId: Long, enabled: Boolean)

    @Transaction
    suspend fun replaceGroupGraph(
        group: GroupEntity,
        members: List<GroupMemberEntity>,
        policies: List<PolicyEntity>
    ): Long {
        val groupId = if (group.id == 0L) {
            insertGroup(group)
        } else {
            upsertGroup(group) // UPDATE path: does not delete the row, so no FK cascade
            group.id
        }
        deleteMembersOf(groupId)
        deletePoliciesOf(groupId)
        insertMembers(members.map { it.copy(groupId = groupId) })
        // Policies keep their ids, so POLICY-scoped pauses stay valid after an edit
        policies.forEach { insertPolicy(it.copy(groupId = groupId)) }
        deleteOrphanMindfulnessConfigs()
        return groupId
    }
}
