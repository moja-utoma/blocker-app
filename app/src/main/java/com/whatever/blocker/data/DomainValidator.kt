package com.whatever.blocker.data

import com.whatever.blocker.engine.GroupMember
import com.whatever.blocker.engine.GroupMode
import com.whatever.blocker.engine.MindfulnessMode
import com.whatever.blocker.engine.PolicyRule
import com.whatever.blocker.engine.RuleGroup
import com.whatever.blocker.engine.TargetType
import com.whatever.blocker.util.ScheduleDays
import com.whatever.blocker.util.ScheduleWindowMatcher
import com.whatever.blocker.util.TargetNormalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

object DomainValidator {
    fun validatePolicyShape(mode: GroupMode, policy: PolicyRule): Result<Unit> {
        val hasHardBlock = policy.hardBlock
        val hasUsageLimit = policy.usageLimit != null
        val hasMindfulness = policy.mindfulness != null

        if (hasHardBlock && (hasUsageLimit || hasMindfulness)) {
            return Result.failure(
                IllegalArgumentException("hardBlock cannot be combined with usageLimit or mindfulness")
            )
        }
        if (policy.usageLimit != null) {
            if (policy.usageLimit.thresholdMillis <= 0L || policy.usageLimit.lockoutDurationMillis <= 0L) {
                return Result.failure(
                    IllegalArgumentException("usageLimit threshold and lockout duration must be positive")
                )
            }
        }
        if (policy.mindfulness != null) {
            val m = policy.mindfulness
            if (m.timerSeconds < 0 || m.passMinutes < 0 || m.minReasonLength < 0) {
                return Result.failure(
                    IllegalArgumentException("Mindfulness durations and lengths cannot be negative")
                )
            }
            if (m.prompts.isEmpty() || m.prompts.any { it.isBlank() }) {
                return Result.failure(
                    IllegalArgumentException("Mindfulness requires at least one non-blank prompt")
                )
            }
            if (m.mode == MindfulnessMode.QUIZ && m.quizOptions.none { it.acceptable }) {
                return Result.failure(
                    IllegalArgumentException("QUIZ mindfulness requires at least one acceptable answer")
                )
            }
        }
        return when (mode) {
            GroupMode.SINGLE -> {
                if (policy.daysBitmask != null || policy.startMinute != null || policy.endMinute != null) {
                    Result.failure(
                        IllegalArgumentException("SINGLE mode policies must not set schedule fields")
                    )
                } else {
                    Result.success(Unit)
                }
            }
            GroupMode.SCHEDULED -> {
                val mask = policy.daysBitmask ?: return Result.failure(
                    IllegalArgumentException("SCHEDULED policy requires daysBitmask")
                )
                val start = policy.startMinute ?: return Result.failure(
                    IllegalArgumentException("SCHEDULED policy requires startMinute")
                )
                val end = policy.endMinute ?: return Result.failure(
                    IllegalArgumentException("SCHEDULED policy requires endMinute")
                )
                if (mask == 0 || start !in 0..1439 || end !in 0..1439 || start == end) {
                    Result.failure(
                        IllegalArgumentException("Invalid schedule window: mask=$mask, start=$start, end=$end")
                    )
                } else {
                    Result.success(Unit)
                }
            }
        }
    }

    fun validateNonOverlappingSchedules(policies: List<PolicyRule>): Result<Unit> {
        val weekMinutes = 7 * 1440
        val owner = IntArray(weekMinutes) { -1 }
        policies.forEachIndexed { index, p ->
            val mask = p.daysBitmask ?: return@forEachIndexed
            val start = p.startMinute ?: return@forEachIndexed
            val end = p.endMinute ?: return@forEachIndexed
            val length = if (start < end) end - start else 1440 - start + end
            for (dayIdx in 0..6) {
                if (!ScheduleDays.contains(mask, DayOfWeek.of(dayIdx + 1))) continue
                val begin = dayIdx * 1440 + start
                for (offset in 0 until length) {
                    val slot = (begin + offset) % weekMinutes
                    if (owner[slot] != -1) {
                        return Result.failure(
                            IllegalArgumentException(
                                "Schedule windows overlap on ${DayOfWeek.of(slot / 1440 + 1)} at minute ${slot % 1440}"
                            )
                        )
                    }
                    owner[slot] = index
                }
            }
        }
        return Result.success(Unit)
    }

    fun validateGroupShape(group: RuleGroup): Result<Unit> {
        if (group.name.isBlank()) {
            return Result.failure(IllegalArgumentException("Group name must not be blank"))
        }
        if (group.members.any { it.target.isBlank() }) {
            return Result.failure(IllegalArgumentException("Group has a blank target"))
        }
        when (group.mode) {
            GroupMode.SINGLE -> if (group.policies.size != 1) {
                return Result.failure(IllegalArgumentException("SINGLE group needs exactly one policy"))
            }
            GroupMode.SCHEDULED -> if (group.policies.isEmpty()) {
                return Result.failure(IllegalArgumentException("SCHEDULED group needs at least one policy"))
            }
        }
        for (policy in group.policies) {
            validatePolicyShape(group.mode, policy).onFailure { return Result.failure(it) }
        }
        return validateNonOverlappingSchedules(group.policies)
    }

    fun validateUniqueTargetsAcrossGroups(
        candidateGroupId: Long,
        candidateMembers: List<GroupMember>,
        existingGroups: List<RuleGroup>
    ): Result<Unit> {
        val seenInCandidate = HashSet<Pair<TargetType, String>>()
        for (member in candidateMembers) {
            val key = member.type to normalizeTarget(member.type, member.target)
            if (!seenInCandidate.add(key)) {
                return Result.failure(
                    IllegalArgumentException("Duplicate target ${key.second} within group")
                )
            }
        }

        val takenByOtherGroups = existingGroups
            .filter { it.id != candidateGroupId }
            .flatMap { group ->
                group.members.map { (it.type to normalizeTarget(it.type, it.target)) to group.name }
            }
            .toMap()

        for (key in seenInCandidate) {
            val ownerName = takenByOtherGroups[key]
            if (ownerName != null) {
                return Result.failure(
                    IllegalArgumentException("Target ${key.second} already belongs to group '$ownerName'")
                )
            }
        }
        return Result.success(Unit)
    }

    private fun normalizeTarget(type: TargetType, raw: String): String = when (type) {
        TargetType.APP -> TargetNormalizer.normalizePackage(raw)
        TargetType.DOMAIN -> TargetNormalizer.normalizeDomain(raw)
    }
}
