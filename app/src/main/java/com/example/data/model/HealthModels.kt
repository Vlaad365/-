package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MealType(val labelRu: String) {
    BREAKFAST("Завтрак"),
    LUNCH("Обед"),
    DINNER("Ужин"),
    SNACK("Перекус");

    companion object {
        fun fromRaw(raw: String): MealType =
            entries.firstOrNull { it.name == raw } ?: SNACK
    }
}

enum class ScheduleSlot(val labelRu: String, val defaultHour: Int) {
    MORNING("Утро", 8),
    AFTERNOON("День", 13),
    EVENING("Вечер", 19),
    BEDTIME("Перед сном", 22);

    companion object {
        fun fromRaw(raw: String): ScheduleSlot =
            entries.firstOrNull { it.name == raw } ?: MORNING
    }
}

enum class FlowLevel(val labelRu: String) {
    NONE("Нет"),
    LIGHT("Скудные"),
    MEDIUM("Умеренные"),
    HEAVY("Обильные");

    companion object {
        fun fromRaw(raw: String): FlowLevel =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class CyclePhase(val labelRu: String, val descriptionRu: String) {
    MENSTRUAL("Менструация", "Период отдыха и мягкого восстановления"),
    FOLLICULAR("Фолликулярная", "Рост энергии, ясность и готовность к нагрузкам"),
    OVULATION("Овуляция", "Пик активности и коммуникации"),
    LUTEAL("Лютеиновая", "Спокойный ритм, фокус на сон и питание");

    companion object {
        fun fromRaw(raw: String): CyclePhase =
            entries.firstOrNull { it.name == raw } ?: FOLLICULAR
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Пользователь",
    val stepGoal: Long = 10000L,
    val waterGoalMl: Long = 2200L,
    val calorieGoal: Long = 2000L,
    val sleepGoalMinutes: Long = 480L,
    val targetWeightKg: Double = 68.0,
    val cycleLengthDays: Long = 28L,
    val periodLengthDays: Long = 5L,
    val cycleTrackingEnabled: Boolean = true,
    val stepSensorEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val steps: Long = 0L,
    val workoutType: String = "Ходьба",
    val durationMinutes: Long = 0L,
    val caloriesBurned: Long = 0L,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SleepLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val bedTime: String = "23:00",
    val wakeTime: String = "07:00",
    val durationMinutes: Long = 480L,
    val quality: Long = 4L,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WaterLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val amountMl: Long = 250L,
    val timeLabel: String = "09:00",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MealLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val mealType: String = MealType.BREAKFAST.name,
    val title: String = "",
    val calories: Long = 0L,
    val proteinGrams: Long = 0L,
    val fatGrams: Long = 0L,
    val carbsGrams: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMealType(): MealType = MealType.fromRaw(mealType)
}

@Keep
@IgnoreExtraProperties
data class Medication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val dosage: String = "",
    val scheduleSlot: String = ScheduleSlot.MORNING.name,
    val reminderHour: Long = 9L,
    val reminderMinute: Long = 0L,
    val reminderEnabled: Boolean = true,
    val active: Boolean = true,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedSlot(): ScheduleSlot = ScheduleSlot.fromRaw(scheduleSlot)
}

@Keep
@IgnoreExtraProperties
data class MedicationIntake(
    @DocumentId val id: String = "",
    val userId: String = "",
    val medicationId: String = "",
    val medicationName: String = "",
    val dateKey: String = "",
    val taken: Boolean = false,
    val takenTimeLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BodyMetric(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val heartRateBpm: Long? = null,
    val systolicMmHg: Long? = null,
    val diastolicMmHg: Long? = null,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val hipsCm: Double? = null,
    val chestCm: Double? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MoodLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val moodScore: Long = 4L,
    val stressLevel: Long = 2L,
    val emotionTags: List<String> = emptyList(),
    val breathingTechnique: String? = null,
    val breathingMinutes: Long? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CycleLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val flowLevel: String = FlowLevel.NONE.name,
    val phase: String = CyclePhase.FOLLICULAR.name,
    val symptoms: List<String> = emptyList(),
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedFlow(): FlowLevel = FlowLevel.fromRaw(flowLevel)
    fun resolvedPhase(): CyclePhase = CyclePhase.fromRaw(phase)
}
