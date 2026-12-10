package com.example.ui.viewmodel

import com.example.data.firebase.HealthAiReport
import com.example.data.model.ActivityLog
import com.example.data.model.BodyMetric
import com.example.data.model.CycleLog
import com.example.data.model.CyclePhase
import com.example.data.model.MealLog
import com.example.data.model.Medication
import com.example.data.model.MedicationIntake
import com.example.data.model.MoodLog
import com.example.data.model.SleepLog
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DailyTrendPoint(
    val dateKey: String,
    val label: String,
    val value: Float
)

data class CyclePrediction(
    val currentDay: Int,
    val currentPhase: CyclePhase,
    val daysUntilNextPeriod: Int,
    val nextPeriodDateLabel: String,
    val hasHistory: Boolean
)

data class HealthDashboardData(
    val profile: UserProfile,
    val selectedDateKey: String,
    val totalStepsToday: Long,
    val hardwareStepsToday: Long,
    val caloriesBurnedToday: Long,
    val workoutMinutesToday: Long,
    val totalWaterTodayMl: Long,
    val sleepMinutesToday: Long,
    val sleepQualityToday: Int,
    val caloriesInToday: Long,
    val proteinToday: Long,
    val fatToday: Long,
    val carbsToday: Long,
    val activeMedications: List<Medication>,
    val takenMedicationIdsToday: Set<String>,
    val latestBodyMetric: BodyMetric?,
    val latestMoodToday: MoodLog?,
    val todayCycleLog: CycleLog?,
    val cyclePrediction: CyclePrediction,
    val activityLogsToday: List<ActivityLog>,
    val sleepLogsToday: List<SleepLog>,
    val waterLogsToday: List<WaterLog>,
    val mealLogsToday: List<MealLog>,
    val allBodyMetrics: List<BodyMetric>,
    val allMoodLogs: List<MoodLog>,
    val allCycleLogs: List<CycleLog>,
    val steps7Days: List<DailyTrendPoint>,
    val water7Days: List<DailyTrendPoint>,
    val sleep7Days: List<DailyTrendPoint>,
    val calories7Days: List<DailyTrendPoint>,
    val wellnessScore: Int
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

sealed interface AiReportState {
    data object Idle : AiReportState
    data object Loading : AiReportState
    data class Success(val report: HealthAiReport, val topic: String) : AiReportState
    data class Error(val message: String) : AiReportState
}
