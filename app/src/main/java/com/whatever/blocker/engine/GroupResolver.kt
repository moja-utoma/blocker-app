package com.whatever.blocker.engine

import com.whatever.blocker.util.TargetNormalizer

class GroupResolver {
    fun resolve(target: EvaluationTarget, groups: List<RuleGroup>): RuleGroup? {
        val enabledGroups = groups.filter { it.enabled }
        return when (target) {
            is EvaluationTarget.App -> {
                val pkg = TargetNormalizer.normalizePackage(target.packageName)
                enabledGroups.firstOrNull { group ->
                    group.members.any {
                        it.type == TargetType.APP && TargetNormalizer.normalizePackage(it.target) == pkg
                    }
                }
            }
            is EvaluationTarget.Website -> {
                val domain = TargetNormalizer.normalizeDomain(target.domain)
                var bestMatch: RuleGroup? = null
                var bestLength = -1

                for (group in enabledGroups) {
                    for (member in group.members) {
                        if (member.type != TargetType.DOMAIN) continue
                        val candidate = TargetNormalizer.normalizeDomain(member.target)
                        if (domain == candidate || domain.endsWith(".$candidate")) {
                            if (candidate.length > bestLength) {
                                bestLength = candidate.length
                                bestMatch = group
                            }
                        }
                    }
                }
                bestMatch
            }
        }
    }
}
