package com.whatever.blocker.data

import com.whatever.blocker.engine.GroupMode
import com.whatever.blocker.engine.TargetType
import com.whatever.blocker.util.TargetNormalizer

/** Debug helper: always-on hard block for one package. Replaced by the group editor in 3b. */
object DebugSeeder {
    suspend fun seedAlwaysBlock(dao: BlockerDao, packageName: String) {
        dao.deleteAllGroups() // the unique target index would reject a second seed
        dao.replaceGroupGraph(
            group = GroupEntity(name = "Debug block", mode = GroupMode.SINGLE),
            members = listOf(
                GroupMemberEntity(
                    groupId = 0L,
                    type = TargetType.APP,
                    target = TargetNormalizer.normalizePackage(packageName)
                )
            ),
            policies = listOf(
                PolicyEntity(groupId = 0L, hardBlock = true, hardBlockReason = "Debug test block")
            )
        )
    }

    suspend fun clearAll(dao: BlockerDao) = dao.deleteAllGroups()
}