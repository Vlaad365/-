package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.HealthRepository
import com.example.data.model.ActivityLog
import com.example.data.model.BodyMetric
import com.example.data.model.CycleLog
import com.example.data.model.CyclePhase
import com.example.data.model.FlowLevel
import com.example.data.model.MealLog
import com.example.data.model.MealType
import com.example.data.model.Medication
import com.example.data.model.MedicationIntake
import com.example.data.model.MoodLog
import com.example.data.model.ScheduleSlot
import com.example.data.model.SleepLog
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.util.DateUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val TAG = "HealthVM"
private const val STOP_TIMEOUT_MS = 5000L

private data class CoreStreams(
    val profile: UserProfile?,
    val activities: List<ActivityLog>,
    val sleeps: List<SleepLog>,
    val waters: List<WaterLog>,
    val meals: List<MealLog>
)

private data class SecondaryStreams(
    val medications: List<Medication>,
    val intakes: List<MedicationIntake>,
    val metrics: List<BodyMetric>,
    val moods: List<MoodLog>,
    val cycles: List<CycleLog>
)

class HealthViewModel(
    private val repository: HealthRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
    hardwareStepsFlow: Flow<Long>
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(DateUtils.todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _hardwareSteps = MutableStateFlow(0L)

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(initialDisplayName).onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Не удалось инициализировать профиль")
            }
        }
        viewModelScope.launch {
            hardwareStepsFlow
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.w(TAG, "Hardware step stream error", e)
                }
                .collect { steps ->
                    _hardwareSteps.value = steps
                }
        }
    }

    private fun <T> safeStream(flow: Flow<T>, default: T): Flow<Result<T>> =
        flow
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Firestore stream error", rootError)
                throw rootError
            }
            .let { wrapped ->
                kotlinx.coroutines.flow.flow {
                    try {
                        wrapped.collect { emit(Result.success(it)) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        emit(Result.failure(e))
                    }
                }
            }

    private val coreStreamsFlow: Flow<Result<CoreStreams>> = combine(
        safeStream(repository.observeProfile(currentUserId), null),
        safeStream(repository.observeActivityLogs(currentUserId), emptyList()),
        safeStream(repository.observeSleepLogs(currentUserId), emptyList()),
        safeStream(repository.observeWaterLogs(currentUserId), emptyList()),
        safeStream(repository.observeMealLogs(currentUserId), emptyList())
    ) { prof, act, slp, wat, meal ->
        val firstError = listOf(prof, act, slp, wat, meal).firstOrNull { it.isFailure }?.exceptionOrNull()
        if (firstError != null) {
            Result.failure(firstError)
        } else {
            Result.success(
                CoreStreams(
                    profile = prof.getOrNull(),
                    activities = act.getOrNull().orEmpty(),
                    sleeps = slp.getOrNull().orEmpty(),
                    waters = wat.getOrNull().orEmpty(),
                    meals = meal.getOrNull().orEmpty()
                )
            )
        }
    }

    private val secondaryStreamsFlow: Flow<Result<SecondaryStreams>> = combine(
        safeStream(repository.observeMedications(currentUserId), emptyList()),
        safeStream(repository.observeMedicationIntakes(currentUserId), emptyList()),
        safeStream(repository.observeBodyMetrics(currentUserId), emptyList()),
        safeStream(repository.observeMoodLogs(currentUserId), emptyList()),
        safeStream(repository.observeCycleLogs(currentUserId), emptyList())
    ) { meds, intakes, metrics, moods, cycles ->
        val firstError = listOf(meds, intakes, metrics, moods, cycles).firstOrNull { it.isFailure }?.exceptionOrNull()
        if (firstError != null) {
            Result.failure(firstError)
        } else {
            Result.success(
                SecondaryStreams(
                    medications = meds.getOrNull().orEmpty(),
                    intakes = intakes.getOrNull().orEmpty(),
                    metrics = metrics.getOrNull().orEmpty(),
                    moods = moods.getOrNull().orEmpty(),
                    cycles = cycles.getOrNull().orEmpty()
                )
            )
        }
    }

    val uiState: StateFlow<UiState<HealthDashboardData>> = combine(
        coreStreamsFlow,
        secondaryStreamsFlow,
        _selectedDateKey,
        _hardwareSteps
    ) { coreRes, secRes, dateKey, hwSteps ->
        val error = coreRes.exceptionOrNull() ?: secRes.exceptionOrNull()
        if (error != null) {
            UiState.Error(error.localizedMessage ?: "Ошибка загрузки данных из облака")
        } else {
            val core = coreRes.getOrThrow()
            val sec = secRes.getOrThrow()
            UiState.Success(buildDashboardData(core, sec, dateKey, hwSteps))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = UiState.Loading
    )

    private fun buildDashboardData(
        core: CoreStreams,
        sec: SecondaryStreams,
        dateKey: String,
        hwSteps: Long
    ): HealthDashboardData {
        val profile = core.profile ?: UserProfile(
            userId = currentUserId,
            displayName = initialDisplayName
        )
        val isToday = dateKey == DateUtils.todayKey()
        val effectiveHwSteps = if (isToday && profile.stepSensorEnabled) hwSteps else 0L

        val activitiesToday = core.activities.filter { it.dateKey == dateKey }
        val sleepsToday = core.sleeps.filter { it.dateKey == dateKey }
        val watersToday = core.waters.filter { it.dateKey == dateKey }
        val mealsToday = core.meals.filter { it.dateKey == dateKey }

        val loggedSteps = activitiesToday.sumOf { it.steps }
        val totalStepsToday = loggedSteps + effectiveHwSteps
        val caloriesBurnedToday = activitiesToday.sumOf { it.caloriesBurned }
        val workoutMinutesToday = activitiesToday.sumOf { it.durationMinutes }
        val totalWaterTodayMl = watersToday.sumOf { it.amountMl }

        val sleepMinutesToday = sleepsToday.sumOf { it.durationMinutes }
        val sleepQualityToday = sleepsToday.firstOrNull()?.quality?.toInt() ?: 0

        val caloriesInToday = mealsToday.sumOf { it.calories }
        val proteinToday = mealsToday.sumOf { it.proteinGrams }
        val fatToday = mealsToday.sumOf { it.fatGrams }
        val carbsToday = mealsToday.sumOf { it.carbsGrams }

        val activeMeds = sec.medications.filter { it.active }
        val takenIdsToday = sec.intakes
            .filter { it.dateKey == dateKey && it.taken }
            .map { it.medicationId }
            .toSet()

        val latestMetric = sec.metrics.firstOrNull()
        val latestMoodToday = sec.moods.firstOrNull { it.dateKey == dateKey }
        val todayCycleLog = sec.cycles.firstOrNull { it.dateKey == dateKey }

        val last7Keys = DateUtils.lastNDaysKeys(7, dateKey)
        val steps7Days = last7Keys.map { k ->
            val daySteps = core.activities.filter { it.dateKey == k }.sumOf { it.steps } +
                if (k == DateUtils.todayKey() && profile.stepSensorEnabled) hwSteps else 0L
            DailyTrendPoint(k, DateUtils.shortDayLabel(k), daySteps.toFloat())
        }
        val water7Days = last7Keys.map { k ->
            val ml = core.waters.filter { it.dateKey == k }.sumOf { it.amountMl }
            DailyTrendPoint(k, DateUtils.shortDayLabel(k), ml.toFloat())
        }
        val sleep7Days = last7Keys.map { k ->
            val hrs = core.sleeps.filter { it.dateKey == k }.sumOf { it.durationMinutes } / 60f
            DailyTrendPoint(k, DateUtils.shortDayLabel(k), hrs)
        }
        val calories7Days = last7Keys.map { k ->
            val kcal = core.meals.filter { it.dateKey == k }.sumOf { it.calories }
            DailyTrendPoint(k, DateUtils.shortDayLabel(k), kcal.toFloat())
        }

        val cyclePrediction = computeCyclePrediction(
            cycles = sec.cycles,
            cycleLength = profile.cycleLengthDays.toInt().coerceIn(20, 45),
            periodLength = profile.periodLengthDays.toInt().coerceIn(2, 10),
            todayKey = dateKey
        )

        val stepRatio = (totalStepsToday.toFloat() / profile.stepGoal.coerceAtLeast(1L)).coerceIn(0f, 1f)
        val waterRatio = (totalWaterTodayMl.toFloat() / profile.waterGoalMl.coerceAtLeast(1L)).coerceIn(0f, 1f)
        val sleepRatio = if (sleepMinutesToday > 0) {
            (sleepMinutesToday.toFloat() / profile.sleepGoalMinutes.coerceAtLeast(1L)).coerceIn(0f, 1f)
        } else 0.5f
        val medRatio = if (activeMeds.isEmpty()) 1f else {
            (takenIdsToday.size.toFloat() / activeMeds.size).coerceIn(0f, 1f)
        }
        val moodRatio = ((latestMoodToday?.moodScore ?: 4L).toFloat() / 5f).coerceIn(0f, 1f)
        val wellnessScore = ((stepRatio * 28f + waterRatio * 24f + sleepRatio * 24f + medRatio * 12f + moodRatio * 12f))
            .roundToInt()
            .coerceIn(0, 100)

        return HealthDashboardData(
            profile = profile,
            selectedDateKey = dateKey,
            totalStepsToday = totalStepsToday,
            hardwareStepsToday = effectiveHwSteps,
            caloriesBurnedToday = caloriesBurnedToday,
            workoutMinutesToday = workoutMinutesToday,
            totalWaterTodayMl = totalWaterTodayMl,
            sleepMinutesToday = sleepMinutesToday,
            sleepQualityToday = sleepQualityToday,
            caloriesInToday = caloriesInToday,
            proteinToday = proteinToday,
            fatToday = fatToday,
            carbsToday = carbsToday,
            activeMedications = activeMeds,
            takenMedicationIdsToday = takenIdsToday,
            latestBodyMetric = latestMetric,
            latestMoodToday = latestMoodToday,
            todayCycleLog = todayCycleLog,
            cyclePrediction = cyclePrediction,
            activityLogsToday = activitiesToday,
            sleepLogsToday = sleepsToday,
            waterLogsToday = watersToday,
            mealLogsToday = mealsToday,
            allBodyMetrics = sec.metrics,
            allMoodLogs = sec.moods,
            allCycleLogs = sec.cycles,
            steps7Days = steps7Days,
            water7Days = water7Days,
            sleep7Days = sleep7Days,
            calories7Days = calories7Days,
            wellnessScore = wellnessScore
        )
    }

    private fun computeCyclePrediction(
        cycles: List<CycleLog>,
        cycleLength: Int,
        periodLength: Int,
        todayKey: String
    ): CyclePrediction {
        val periodStart = cycles
            .filter { it.resolvedFlow() != FlowLevel.NONE }
            .sortedByDescending { it.dateKey }
            .firstOrNull()

        if (periodStart == null) {
            return CyclePrediction(
                currentDay = 1,
                currentPhase = CyclePhase.FOLLICULAR,
                daysUntilNextPeriod = cycleLength,
                nextPeriodDateLabel = "Добавьте отметку начала цикла",
                hasHistory = false
            )
        }

        val elapsed = DateUtils.daysBetween(periodStart.dateKey, todayKey).coerceAtLeast(0)
        val dayInCycle = (elapsed % cycleLength) + 1
        val ovulationDay = (cycleLength - 14).coerceAtLeast(periodLength + 2)
        val phase = when {
            dayInCycle <= periodLength -> CyclePhase.MENSTRUAL
            dayInCycle < ovulationDay - 1 -> CyclePhase.FOLLICULAR
            dayInCycle in (ovulationDay - 1)..(ovulationDay + 1) -> CyclePhase.OVULATION
            else -> CyclePhase.LUTEAL
        }
        val daysLeft = (cycleLength - dayInCycle + 1).coerceAtLeast(1)
        val nextKey = DateUtils.shiftDateKey(todayKey, daysLeft)

        return CyclePrediction(
            currentDay = dayInCycle,
            currentPhase = phase,
            daysUntilNextPeriod = daysLeft,
            nextPeriodDateLabel = DateUtils.shortDateLabel(nextKey),
            hasHistory = true
        )
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun shiftSelectedDate(delta: Int) {
        _selectedDateKey.value = DateUtils.shiftDateKey(_selectedDateKey.value, delta)
    }

    fun quickAddWater(amountMl: Long) {
        val dateKey = _selectedDateKey.value
        val time = DateUtils.nowTimeLabel()
        viewModelScope.launch {
            repository.addWaterLog(dateKey, amountMl, time)
                .onSuccess { _events.tryEmit("+$amountMl мл воды добавлено") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения воды") }
        }
    }

    fun addActivity(
        steps: Long,
        workoutType: String,
        durationMinutes: Long,
        caloriesBurned: Long,
        note: String?
    ) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            repository.addActivityLog(dateKey, steps, workoutType, durationMinutes, caloriesBurned, note)
                .onSuccess { _events.tryEmit("Активность сохранена") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения активности") }
        }
    }

    fun addSleep(bedTime: String, wakeTime: String, quality: Long, note: String?) {
        val dateKey = _selectedDateKey.value
        val duration = DateUtils.computeSleepDurationMinutes(bedTime, wakeTime)
        viewModelScope.launch {
            repository.addSleepLog(dateKey, bedTime, wakeTime, duration, quality, note)
                .onSuccess { _events.tryEmit("Сон (${DateUtils.formatMinutesAsHours(duration)}) сохранён") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения сна") }
        }
    }

    fun addMeal(
        mealType: MealType,
        title: String,
        calories: Long,
        protein: Long,
        fat: Long,
        carbs: Long
    ) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            repository.addMealLog(dateKey, mealType, title, calories, protein, fat, carbs)
                .onSuccess { _events.tryEmit("Приём пищи добавлен") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения питания") }
        }
    }

    fun addMedication(
        name: String,
        dosage: String,
        slot: ScheduleSlot,
        hour: Long,
        minute: Long,
        reminderEnabled: Boolean,
        note: String?,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.addMedication(name, dosage, slot, hour, minute, reminderEnabled, note)
                .onSuccess { id ->
                    onCreated(id)
                    _events.tryEmit("Препарат «$name» добавлен")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка добавления препарата") }
        }
    }

    fun toggleMedicationReminder(medicationId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleMedicationReminder(medicationId, enabled)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Не удалось обновить напоминание") }
        }
    }

    fun toggleMedicationTaken(medication: Medication, currentlyTaken: Boolean) {
        val dateKey = _selectedDateKey.value
        val timeLabel = DateUtils.nowTimeLabel()
        viewModelScope.launch {
            repository.toggleMedicationIntake(medication, dateKey, !currentlyTaken, timeLabel)
                .onSuccess {
                    val msg = if (!currentlyTaken) "Отмечено: ${medication.name}" else "Отметка снята"
                    _events.tryEmit(msg)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка отметки приёма") }
        }
    }

    fun addBodyMetric(
        heartRate: Long?,
        systolic: Long?,
        diastolic: Long?,
        weightKg: Double?,
        waistCm: Double?,
        hipsCm: Double?,
        chestCm: Double?,
        note: String?
    ) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            repository.addBodyMetric(
                dateKey, heartRate, systolic, diastolic, weightKg, waistCm, hipsCm, chestCm, note
            )
                .onSuccess { _events.tryEmit("Показатели тела сохранены") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения замеров") }
        }
    }

    fun addMoodLog(
        moodScore: Long,
        stressLevel: Long,
        emotionTags: List<String>,
        breathingTechnique: String?,
        breathingMinutes: Long?,
        note: String?
    ) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            repository.addMoodLog(
                dateKey, moodScore, stressLevel, emotionTags, breathingTechnique, breathingMinutes, note
            )
                .onSuccess { _events.tryEmit("Состояние сохранено") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения настроения") }
        }
    }

    fun addCycleLog(
        flowLevel: FlowLevel,
        phase: CyclePhase,
        symptoms: List<String>,
        note: String?
    ) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            repository.addCycleLog(dateKey, flowLevel, phase, symptoms, note)
                .onSuccess { _events.tryEmit("Запись цикла сохранена") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения цикла") }
        }
    }

    fun deleteEntry(collectionName: String, docId: String) {
        viewModelScope.launch {
            repository.deleteDocument(collectionName, docId)
                .onSuccess { _events.tryEmit("Запись удалена") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка удаления") }
        }
    }

    fun updateProfile(
        displayName: String,
        stepGoal: Long,
        waterGoalMl: Long,
        calorieGoal: Long,
        sleepGoalMinutes: Long,
        targetWeightKg: Double,
        cycleLengthDays: Long,
        periodLengthDays: Long,
        cycleTrackingEnabled: Boolean,
        stepSensorEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateProfile(
                displayName = displayName,
                stepGoal = stepGoal,
                waterGoalMl = waterGoalMl,
                calorieGoal = calorieGoal,
                sleepGoalMinutes = sleepGoalMinutes,
                targetWeightKg = targetWeightKg,
                cycleLengthDays = cycleLengthDays,
                periodLengthDays = periodLengthDays,
                cycleTrackingEnabled = cycleTrackingEnabled,
                stepSensorEnabled = stepSensorEnabled
            )
                .onSuccess { _events.tryEmit("Цели и настройки профиля обновлены") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка обновления профиля") }
        }
    }

    fun buildAiHealthSnapshot(): String {
        val state = uiState.value
        if (state !is UiState.Success) {
            return "Пользователь только начал вести дневник. Актуальные метрики пока отсутствуют."
        }
        val d = state.data
        val avgSteps = d.steps7Days.map { it.value }.average().takeIf { !it.isNaN() }?.roundToInt() ?: 0
        val avgWater = d.water7Days.map { it.value }.average().takeIf { !it.isNaN() }?.roundToInt() ?: 0
        val avgSleepHrs = d.sleep7Days.filter { it.value > 0f }.map { it.value }.average().takeIf { !it.isNaN() } ?: 0.0
        val metric = d.latestBodyMetric
        val bpText = if (metric?.systolicMmHg != null && metric.diastolicMmHg != null) {
            "${metric.systolicMmHg}/${metric.diastolicMmHg} мм рт. ст."
        } else "нет данных"
        val pulseText = metric?.heartRateBpm?.let { "$it уд/мин" } ?: "нет данных"
        val weightText = metric?.weightKg?.let { "${String.format("%.1f", it)} кг (цель ${d.profile.targetWeightKg} кг)" } ?: "нет данных"
        val moodText = d.latestMoodToday?.let {
            "настроение ${it.moodScore}/5, стресс ${it.stressLevel}/5, теги: ${it.emotionTags.joinToString()}"
        } ?: "сегодня не отмечено"
        val cycleText = if (d.profile.cycleTrackingEnabled && d.cyclePrediction.hasHistory) {
            "день ${d.cyclePrediction.currentDay}, фаза: ${d.cyclePrediction.currentPhase.labelRu}"
        } else "не отслеживается или нет записей"

        return buildString {
            appendLine("Имя: ${d.profile.displayName}, дата: ${d.selectedDateKey}, индекс баланса: ${d.wellnessScore}/100")
            appendLine("Шаги сегодня: ${d.totalStepsToday} из цели ${d.profile.stepGoal} (среднее за 7 дней: $avgSteps), тренировки: ${d.workoutMinutesToday} мин, сожжено ${d.caloriesBurnedToday} ккал")
            appendLine("Вода сегодня: ${d.totalWaterTodayMl} из цели ${d.profile.waterGoalMl} мл (среднее за 7 дней: $avgWater мл)")
            appendLine("Сон за день: ${DateUtils.formatMinutesAsHours(d.sleepMinutesToday)} из цели ${DateUtils.formatMinutesAsHours(d.profile.sleepGoalMinutes)}, оценка качества ${d.sleepQualityToday}/5 (среднее за 7 дней: ${String.format("%.1f", avgSleepHrs)} ч)")
            appendLine("Питание сегодня: ${d.caloriesInToday} из цели ${d.profile.calorieGoal} ккал (Б: ${d.proteinToday}г, Ж: ${d.fatToday}г, У: ${d.carbsToday}г)")
            appendLine("Лекарства: принято ${d.takenMedicationIdsToday.size} из ${d.activeMedications.size} активных")
            appendLine("Медпоказатели: пульс $pulseText, давление $bpText, вес $weightText")
            appendLine("Ментальное состояние: $moodText")
            appendLine("Женский цикл: $cycleText")
        }
    }
}
