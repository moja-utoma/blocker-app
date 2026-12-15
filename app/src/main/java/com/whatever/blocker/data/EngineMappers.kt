package com.whatever.blocker.data

import com.whatever.blocker.engine.ActivePass
import com.whatever.blocker.engine.ActivePause
import com.whatever.blocker.engine.GroupMember
import com.whatever.blocker.engine.GroupUsage
import com.whatever.blocker.engine.MindfulnessConfig
import com.whatever.blocker.engine.PolicyRule
import com.whatever.blocker.engine.QuizOption
import com.whatever.blocker.engine.RuleGroup
import com.whatever.blocker.engine.UsageLimitConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.Instant

@Serializable
private data class QuizOptionDto(val id: String, val label: String, val acceptable: Boolean)

object EngineMappers {
    private val json = Json { ignoreUnknownKeys = true }
    private val stringList = ListSerializer(String.serializer())
    private val quizList = ListSerializer(QuizOptionDto.serializer())

    fun encodePrompts(prompts: List<String>): String = json.encodeToString(stringList, prompts)

    fun encodeQuizOptions(options: List<QuizOption>): String =
        json.encodeToString(quizList, options.map { QuizOptionDto(it.id, it.label, it.acceptable) })

    fun MindfulnessConfigEntity.toEngine() = MindfulnessConfig(
        id = id,
        mode = mode,
        prompts = json.decodeFromString(stringList, promptsJson),
        timerSeconds = timerSeconds,
        passMinutes = passMinutes,
        completionMode = completionMode,
        quizOptions = quizOptionsJson
            ?.let { json.decodeFromString(quizList, it) }
            .orEmpty()
            .map { QuizOption(it.id, it.label, it.acceptable) },
        wrongAnswerBehavior = wrongAnswerBehavior,
        minReasonLength = minReasonLength
    )

    fun PolicyEntity.toEngine(mindfulness: MindfulnessConfig?) = PolicyRule(
        id = id,
        groupId = groupId,
        daysBitmask = daysBitmask,
        startMinute = startMinute,
        endMinute = endMinute,
        hardBlock = hardBlock,
        hardBlockReason = hardBlockReason,
        usageLimit = if (usageThresholdMs != null && usageLockoutMs != null) {
            UsageLimitConfig(usageThresholdMs, usageLockoutMs)
        } else null,
        mindfulness = mindfulness
    )

    fun PauseGrantEntity.toEngine() = ActivePause(
        id = id,
        scope = scope,
        groupId = groupId,
        policyId = policyId,
        startedAt = Instant.ofEpochMilli(startedAtMs),
        expiresAt = Instant.ofEpochMilli(expiresAtMs),
        kind = kind
    )

    fun UsageRecordEntity.toEngine() = GroupUsage(
        groupId = groupId,
        accumulatedMillis = accumulatedMs,
        lockoutUntil = lockoutUntilMs?.let(Instant::ofEpochMilli)
    )

    fun buildGroups(
        groups: List<GroupEntity>,
        members: List<GroupMemberEntity>,
        policies: List<PolicyEntity>,
        configs: List<MindfulnessConfigEntity>
    ): List<RuleGroup> {
        val configById = configs.associate { it.id to it.toEngine() }
        val membersByGroup = members.groupBy { it.groupId }
        val policiesByGroup = policies.groupBy { it.groupId }
        return groups.map { g ->
            RuleGroup(
                id = g.id,
                name = g.name,
                enabled = g.enabled,
                mode = g.mode,
                members = membersByGroup[g.id].orEmpty().map { GroupMember(it.groupId, it.type, it.target) },
                policies = policiesByGroup[g.id].orEmpty()
                    .map { it.toEngine(it.mindfulnessConfigId?.let(configById::get)) }
            )
        }
    }

    fun buildPasses(grants: List<PassGrantEntity>): Map<Long, ActivePass> =
        grants.groupBy { it.groupId }.mapValues { [_, list] ->
            val best = list.maxBy { it.expiresAtMs }
            ActivePass(
                groupId = best.groupId,
                policyId = best.policyId,
                grantedAt = Instant.ofEpochMilli(best.grantedAtMs),
                expiresAt = Instant.ofEpochMilli(best.expiresAtMs)
            )
        }
}