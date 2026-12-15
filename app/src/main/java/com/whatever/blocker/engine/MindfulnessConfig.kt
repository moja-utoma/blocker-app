package com.whatever.blocker.engine

data class MindfulnessConfig(
    val id: Long,
    val mode: MindfulnessMode,
    val prompts: List<String>,
    val timerSeconds: Int = 15,
    val passMinutes: Int = 0,
    val completionMode: CompletionMode = CompletionMode.BUTTON_AFTER_TIMER,
    val quizOptions: List<QuizOption> = emptyList(),
    val wrongAnswerBehavior: WrongAnswerBehavior = WrongAnswerBehavior.RETRY,
    val minReasonLength: Int = 0
)
