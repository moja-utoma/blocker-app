package com.whatever.blocker.engine

import com.whatever.blocker.util.TargetNormalizer
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class RuleEvaluationEngine(
    private val zoneId: ZoneId,
    private val groupResolver: GroupResolver = GroupResolver(),
    private val policyResolver: PolicyResolver = PolicyResolver(zoneId),
    private val pauseManager: PauseManager = PauseManager()
) {
    fun evaluate(target: EvaluationTarget, now: Instant, state: EngineState): Decision {
        // 1. System / Self-Protection
        val pkg = when (target) {
            is EvaluationTarget.App -> TargetNormalizer.normalizePackage(target.packageName)
            is EvaluationTarget.Website -> TargetNormalizer.normalizePackage(target.browserPackage)
        }
        val protectedSet = state.selfProtectedPackages.mapTo(hashSetOf()) {
            TargetNormalizer.normalizePackage(it)
        }
        if (pkg in protectedSet) {
            return Decision.Allow
        }

        // 2. Active Pause (checked against resolved group/policy if present, plus ALL/EMERGENCY pauses)
        val group = groupResolver.resolve(target, state.groups)
        val activePolicy = group?.let { policyResolver.resolveActivePolicy(it, now) }
        val activePause = pauseManager.matchingPause(
            pauses = state.pauses,
            groupId = group?.id,
            policyId = activePolicy?.id,
            now = now
        )
        if (activePause != null) {
            return Decision.Paused(until = activePause.expiresAt)
        }

        // 3. Resolve group and active policy (none = Allow)
        if (group == null || activePolicy == null) {
            return Decision.Allow
        }

        pauseManager.matchingPause(
            pauses = state.pauses,
            groupId = group.id,
            policyId = activePolicy.id,
            now = now
        )?.let { return Decision.Paused(until = it.expiresAt) }

        // 4. Hard Block
        if (activePolicy.hardBlock) {
            return Decision.HardBlock(
                groupId = group.id,
                policyId = activePolicy.id,
                reason = activePolicy.hardBlockReason
            )
        }

        // 5. Usage Limit Lockout
        val usage = state.usageByGroup[group.id]
        if (usage?.lockoutUntil != null && now.isBefore(usage.lockoutUntil)) {
            return Decision.UsageLockout(
                groupId = group.id,
                until = usage.lockoutUntil
            )
        }

        // 6. Active Temporary Pass (skips mindfulness gate only; never overrides hard block or lockout)
        val pass = state.passesByGroup[group.id]
        if (pass != null && pass.policyId == activePolicy.id && now.isBefore(pass.expiresAt)) {            return Decision.AllowWithPass(
                groupId = group.id,
                expiresAt = pass.expiresAt
            )
        }

        // 7. Mindfulness Gate
        if (activePolicy.mindfulness != null) {
            return Decision.Mindfulness(
                groupId = group.id,
                policyId = activePolicy.id,
                config = activePolicy.mindfulness
            )
        }

        // 8. Allow
        return Decision.Allow
    }
}
