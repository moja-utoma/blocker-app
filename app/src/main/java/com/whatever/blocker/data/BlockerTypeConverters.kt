package com.whatever.blocker.data

import androidx.room.TypeConverter
import com.whatever.blocker.engine.CompletionMode
import com.whatever.blocker.engine.GroupMode
import com.whatever.blocker.engine.MindfulnessMode
import com.whatever.blocker.engine.PauseKind
import com.whatever.blocker.engine.PauseScope
import com.whatever.blocker.engine.TargetType
import com.whatever.blocker.engine.WrongAnswerBehavior

class BlockerTypeConverters {
    @TypeConverter fun fromGroupMode(value: GroupMode): String = value.name
    @TypeConverter fun toGroupMode(value: String): GroupMode = GroupMode.valueOf(value)

    @TypeConverter fun fromTargetType(value: TargetType): String = value.name
    @TypeConverter fun toTargetType(value: String): TargetType = TargetType.valueOf(value)

    @TypeConverter fun fromMindfulnessMode(value: MindfulnessMode): String = value.name
    @TypeConverter fun toMindfulnessMode(value: String): MindfulnessMode = MindfulnessMode.valueOf(value)

    @TypeConverter fun fromCompletionMode(value: CompletionMode): String = value.name
    @TypeConverter fun toCompletionMode(value: String): CompletionMode = CompletionMode.valueOf(value)

    @TypeConverter fun fromWrongAnswerBehavior(value: WrongAnswerBehavior): String = value.name
    @TypeConverter fun toWrongAnswerBehavior(value: String): WrongAnswerBehavior = WrongAnswerBehavior.valueOf(value)

    @TypeConverter fun fromPauseScope(value: PauseScope): String = value.name
    @TypeConverter fun toPauseScope(value: String): PauseScope = PauseScope.valueOf(value)

    @TypeConverter fun fromPauseKind(value: PauseKind): String = value.name
    @TypeConverter fun toPauseKind(value: String): PauseKind = PauseKind.valueOf(value)
}
