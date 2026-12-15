package com.whatever.blocker.engine

sealed interface EvaluationTarget {
    data class App(val packageName: String) : EvaluationTarget
    data class Website(val browserPackage: String, val domain: String) : EvaluationTarget
}
