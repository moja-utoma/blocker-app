package com.whatever.blocker.data

import com.whatever.blocker.engine.GroupMember
import com.whatever.blocker.engine.GroupMode
import com.whatever.blocker.engine.MindfulnessMode
import com.whatever.blocker.engine.PolicyRule
import com.whatever.blocker.engine.RuleGroup
import com.whatever.blocker.engine.TargetType
import com.whatever.blocker.util.ScheduleWindowMatcher
import com.whatever.blocker.util.TargetNormalizer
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

    fun validateNonOverlappingSchedules(policies: List<PolicyRule>, zoneId: ZoneId): Result<Unit> {
        val scheduled = policies.filter {
            it.daysBitmask != null && it.startMinute != null && it.endMinute != null
        }
        val baseDate = LocalDate.of(2026, 3, 1)
        for (day in 0 until 7) {
            val date = baseDate.plusDays(day.toLong())
            for (minute in 0 until 1440) {
                val instant = date.atStartOfDay(zoneId).plusMinutes(minute.toLong()).toInstant()
                val activeCount = scheduled.count {
                    ScheduleWindowMatcher.matches(it.daysBitmask, it.startMinute, it.endMinute, instant, zoneId)
                }
                if (activeCount > 1) {
                    return Result.failure(
                        IllegalArgumentException("Schedule windows overlap on ${date.dayOfWeek} at minute $minute")
                    )
                }
            }
        }
        return Result.success(Unit)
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
