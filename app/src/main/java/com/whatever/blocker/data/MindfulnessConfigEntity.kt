package com.whatever.blocker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.whatever.blocker.engine.CompletionMode
import com.whatever.blocker.engine.MindfulnessMode
import com.whatever.blocker.engine.WrongAnswerBehavior

@Entity(tableName = "mindfulness_configs")
data class MindfulnessConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mode: MindfulnessMode,
    @ColumnInfo(name = "prompts_json") val promptsJson: String,
    @ColumnInfo(name = "timer_seconds") val timerSeconds: Int,
    @ColumnInfo(name = "pass_minutes") val passMinutes: Int,
    @ColumnInfo(name = "completion_mode") val completionMode: CompletionMode,
    @ColumnInfo(name = "quiz_options_json") val quizOptionsJson: String? = null,
    @ColumnInfo(name = "wrong_answer_behavior") val wrongAnswerBehavior: WrongAnswerBehavior = WrongAnswerBehavior.RETRY,
    @ColumnInfo(name = "min_reason_length") val minReasonLength: Int = 0
)
