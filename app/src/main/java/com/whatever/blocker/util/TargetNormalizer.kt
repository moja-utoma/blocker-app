package com.whatever.blocker.util

object TargetNormalizer {
    fun normalizePackage(rawPackageName: String): String =
        rawPackageName.trim().lowercase()

    fun normalizeDomain(rawDomain: String): String =
        rawDomain.trim()
            .lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore("#")
            .substringBefore(":")
            .trimEnd('.')
}
