package com.whatever.blocker.data

import com.whatever.blocker.engine.GroupMember
import com.whatever.blocker.engine.PolicyRule
import com.whatever.blocker.engine.RuleGroup
import com.whatever.blocker.engine.TargetType
import com.whatever.blocker.util.TargetNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

class GroupRepository(private val dao: BlockerDao) {

    fun observeGroups(): Flow<List<RuleGroup>> = combine(
        dao.observeGroups(),
        dao.observeMembers(),
        dao.observePolicies(),
        dao.observeMindfulnessConfigs()
    ) { groups, members, policies, configs ->
        EngineMappers.buildGroups(groups, members, policies, configs)
    }

    suspend fun getGroup(id: Long): RuleGroup? =
        observeGroups().first().firstOrNull { it.id == id }

    /** Normalizes targets, validates, and stores. Returns the group id, or the validation error. */
    suspend fun save(group: RuleGroup): Result<Long> {
        val normalized = group.copy(
            name = group.name.trim(),
            members = group.members.map { it.copy(target = normalize(it)) }
        )
        DomainValidator.validateGroupShape(normalized).onFailure { return Result.failure(it) }
        val existing = observeGroups().first()
        DomainValidator
            .validateUniqueTargetsAcrossGroups(normalized.id, normalized.members, existing)
            .onFailure { return Result.failure(it) }

        val id = dao.replaceGroupGraph(
            group = GroupEntity(
                id = normalized.id,
                name = normalized.name,
                enabled = normalized.enabled,
                mode = normalized.mode
            ),
            members = normalized.members.map {
                GroupMemberEntity(groupId = normalized.id, type = it.type, target = it.target)
            },
            policies = normalized.policies.map { it.toEntity(normalized.id) }
        )
        return Result.success(id)
    }

    suspend fun delete(groupId: Long) {
        dao.deleteGroup(groupId)
        dao.deleteOrphanMindfulnessConfigs()
    }

    suspend fun setEnabled(groupId: Long, enabled: Boolean) = dao.setGroupEnabled(groupId, enabled)

    private fun normalize(member: GroupMember): String = when (member.type) {
        TargetType.APP -> TargetNormalizer.normalizePackage(member.target)
        TargetType.DOMAIN -> TargetNormalizer.normalizeDomain(member.target)
    }

    private fun PolicyRule.toEntity(groupId: Long) = PolicyEntity(
        id = id,
        groupId = groupId,
        daysBitmask = daysBitmask,
        startMinute = startMinute,
        endMinute = endMinute,
        hardBlock = hardBlock,
        hardBlockReason = hardBlockReason?.takeIf { it.isNotBlank() },
        usageThresholdMs = usageLimit?.thresholdMillis,
        usageLockoutMs = usageLimit?.lockoutDurationMillis,
        // Phase 4 stores the config first and passes its id here; Phase 3 never sets one
        mindfulnessConfigId = mindfulness?.id
    )
}