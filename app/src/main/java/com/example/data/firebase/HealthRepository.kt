package com.example.data.firebase

import android.content.Context
import com.example.R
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class HealthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Требуется вход через Google для доступа к облачному хранилищу.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeSubcollection(
        userId: String,
        collectionName: String,
        orderByField: String = "createdAt"
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Пользователь изменился; отказ в доступе к чужой коллекции." }
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .orderBy(orderByField, Query.Direction.DESCENDING)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Пользователь изменился" }
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeActivityLogs(userId: String): Flow<List<ActivityLog>> =
        observeSubcollection(userId, "activityLogs")

    fun observeSleepLogs(userId: String): Flow<List<SleepLog>> =
        observeSubcollection(userId, "sleepLogs")

    fun observeWaterLogs(userId: String): Flow<List<WaterLog>> =
        observeSubcollection(userId, "waterLogs")

    fun observeMealLogs(userId: String): Flow<List<MealLog>> =
        observeSubcollection(userId, "mealLogs")

    fun observeMedications(userId: String): Flow<List<Medication>> =
        observeSubcollection(userId, "medications")

    fun observeMedicationIntakes(userId: String): Flow<List<MedicationIntake>> =
        observeSubcollection(userId, "medicationIntakes")

    fun observeBodyMetrics(userId: String): Flow<List<BodyMetric>> =
        observeSubcollection(userId, "bodyMetrics")

    fun observeMoodLogs(userId: String): Flow<List<MoodLog>> =
        observeSubcollection(userId, "moodLogs")

    fun observeCycleLogs(userId: String): Flow<List<CycleLog>> =
        observeSubcollection(userId, "cycleLogs")

    suspend fun ensureProfileInitialized(displayNameFallback: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayNameFallback.trim().take(80).ifEmpty { "Пользователь" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "stepGoal" to 10000L,
                    "waterGoalMl" to 2200L,
                    "calorieGoal" to 2000L,
                    "sleepGoalMinutes" to 480L,
                    "targetWeightKg" to 68.0,
                    "cycleLengthDays" to 28L,
                    "periodLengthDays" to 5L,
                    "cycleTrackingEnabled" to true,
                    "stepSensorEnabled" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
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
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Имя не может быть пустым" }
            require(stepGoal in 1000L..50000L) { "Цель шагов должна быть от 1000 до 50000" }
            require(waterGoalMl in 500L..6000L) { "Цель воды должна быть от 500 до 6000 мл" }
            require(calorieGoal in 800L..6000L) { "Цель калорий должна быть от 800 до 6000" }
            require(sleepGoalMinutes in 240L..720L) { "Цель сна должна быть от 4 до 12 часов" }
            require(targetWeightKg in 25.0..300.0) { "Целевой вес должен быть от 25 до 300 кг" }
            require(cycleLengthDays in 20L..45L) { "Длина цикла от 20 до 45 дней" }
            require(periodLengthDays in 2L..10L) { "Длительность менструации от 2 до 10 дней" }

            val ref = userDoc(uid)
            path = ref.path
            val updates = mapOf(
                "displayName" to cleanName,
                "stepGoal" to stepGoal,
                "waterGoalMl" to waterGoalMl,
                "calorieGoal" to calorieGoal,
                "sleepGoalMinutes" to sleepGoalMinutes,
                "targetWeightKg" to targetWeightKg,
                "cycleLengthDays" to cycleLengthDays,
                "periodLengthDays" to periodLengthDays,
                "cycleTrackingEnabled" to cycleTrackingEnabled,
                "stepSensorEnabled" to stepSensorEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addActivityLog(
        dateKey: String,
        steps: Long,
        workoutType: String,
        durationMinutes: Long,
        caloriesBurned: Long,
        note: String?
    ): Result<Unit> {
        var path = "users/unknown/activityLogs"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректный формат даты" }
            require(steps in 0L..200000L) { "Шаги должны быть от 0 до 200000" }
            val cleanWorkout = workoutType.trim().take(60)
            require(cleanWorkout.isNotEmpty()) { "Укажите тип активности" }
            require(durationMinutes in 0L..600L) { "Длительность от 0 до 600 минут" }
            require(caloriesBurned in 0L..10000L) { "Калории от 0 до 10000" }

            val ref = userDoc(uid).collection("activityLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "steps" to steps,
                "workoutType" to cleanWorkout,
                "durationMinutes" to durationMinutes,
                "caloriesBurned" to caloriesBurned,
                "note" to note?.trim()?.take(200)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addSleepLog(
        dateKey: String,
        bedTime: String,
        wakeTime: String,
        durationMinutes: Long,
        quality: Long,
        note: String?
    ): Result<Unit> {
        var path = "users/unknown/sleepLogs"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректная дата" }
            require(bedTime.length in 4..10 && wakeTime.length in 4..10) { "Укажите время сна" }
            require(durationMinutes in 15L..1440L) { "Длительность сна от 15 мин до 24 часов" }
            require(quality in 1L..5L) { "Оценка сна от 1 до 5" }

            val ref = userDoc(uid).collection("sleepLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "bedTime" to bedTime.trim().take(10),
                "wakeTime" to wakeTime.trim().take(10),
                "durationMinutes" to durationMinutes,
                "quality" to quality,
                "note" to note?.trim()?.take(200)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addWaterLog(
        dateKey: String,
        amountMl: Long,
        timeLabel: String
    ): Result<Unit> {
        var path = "users/unknown/waterLogs"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректная дата" }
            require(amountMl in 20L..3000L) { "Объём воды от 20 до 3000 мл" }
            require(timeLabel.length in 4..10) { "Некорректное время" }

            val ref = userDoc(uid).collection("waterLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "amountMl" to amountMl,
                "timeLabel" to timeLabel.trim().take(10),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMealLog(
        dateKey: String,
        mealType: MealType,
        title: String,
        calories: Long,
        proteinGrams: Long,
        fatGrams: Long,
        carbsGrams: Long
    ): Result<Unit> {
        var path = "users/unknown/mealLogs"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректная дата" }
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Введите название блюда" }
            require(calories in 0L..6000L) { "Калории от 0 до 6000" }
            require(proteinGrams in 0L..500L) { "Белки от 0 до 500 г" }
            require(fatGrams in 0L..500L) { "Жиры от 0 до 500 г" }
            require(carbsGrams in 0L..800L) { "Углеводы от 0 до 800 г" }

            val ref = userDoc(uid).collection("mealLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "mealType" to mealType.name,
                "title" to cleanTitle,
                "calories" to calories,
                "proteinGrams" to proteinGrams,
                "fatGrams" to fatGrams,
                "carbsGrams" to carbsGrams,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMedication(
        name: String,
        dosage: String,
        scheduleSlot: ScheduleSlot,
        reminderHour: Long,
        reminderMinute: Long,
        reminderEnabled: Boolean,
        note: String?
    ): Result<String> {
        var path = "users/unknown/medications"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            val cleanDosage = dosage.trim().take(60)
            require(cleanName.isNotEmpty()) { "Введите название препарата" }
            require(cleanDosage.isNotEmpty()) { "Укажите дозировку" }
            require(reminderHour in 0L..23L && reminderMinute in 0L..59L) { "Некорректное время" }

            val ref = userDoc(uid).collection("medications").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "dosage" to cleanDosage,
                "scheduleSlot" to scheduleSlot.name,
                "reminderHour" to reminderHour,
                "reminderMinute" to reminderMinute,
                "reminderEnabled" to reminderEnabled,
                "active" to true,
                "note" to note?.trim()?.take(200)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMedicationReminder(medicationId: String, enabled: Boolean): Result<Unit> {
        var path = "users/unknown/medications/$medicationId"
        return try {
            val uid = requireUserId()
            require(medicationId.isNotBlank())
            val ref = userDoc(uid).collection("medications").document(medicationId)
            path = ref.path
            ref.update(
                mapOf(
                    "reminderEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMedicationIntake(
        medication: Medication,
        dateKey: String,
        taken: Boolean,
        timeLabel: String
    ): Result<Unit> {
        val docId = "${medication.id}_$dateKey"
        var path = "users/unknown/medicationIntakes/$docId"
        return try {
            val uid = requireUserId()
            require(medication.id.isNotBlank())
            require(dateKey.length == 10)
            val ref = userDoc(uid).collection("medicationIntakes").document(docId)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "medicationId" to medication.id,
                    "medicationName" to medication.name.take(100),
                    "dateKey" to dateKey,
                    "taken" to taken,
                    "takenTimeLabel" to if (taken) timeLabel.take(10) else "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "medicationName" to medication.name.take(100),
                        "taken" to taken,
                        "takenTimeLabel" to if (taken) timeLabel.take(10) else "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addBodyMetric(
        dateKey: String,
        heartRateBpm: Long?,
        systolicMmHg: Long?,
        diastolicMmHg: Long?,
        weightKg: Double?,
        waistCm: Double?,
        hipsCm: Double?,
        chestCm: Double?,
        note: String?
    ): Result<Unit> {
        var path = "users/unknown/bodyMetrics"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректная дата" }
            if (heartRateBpm != null) require(heartRateBpm in 30L..240L) { "Пульс 30–240 уд/мин" }
            if (systolicMmHg != null) require(systolicMmHg in 60L..260L) { "Верхнее давление 60–260" }
            if (diastolicMmHg != null) require(diastolicMmHg in 40L..160L) { "Нижнее давление 40–160" }
            if (weightKg != null) require(weightKg in 20.0..350.0) { "Вес 20–350 кг" }
            if (waistCm != null) require(waistCm in 35.0..220.0) { "Талия 35–220 см" }
            if (hipsCm != null) require(hipsCm in 45.0..240.0) { "Бёдра 45–240 см" }
            if (chestCm != null) require(chestCm in 45.0..220.0) { "Грудь 45–220 см" }
            require(
                heartRateBpm != null || systolicMmHg != null || weightKg != null ||
                    waistCm != null || hipsCm != null || chestCm != null
            ) { "Заполните хотя бы один показатель" }

            val ref = userDoc(uid).collection("bodyMetrics").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "heartRateBpm" to heartRateBpm,
                "systolicMmHg" to systolicMmHg,
                "diastolicMmHg" to diastolicMmHg,
                "weightKg" to weightKg,
                "waistCm" to waistCm,
                "hipsCm" to hipsCm,
                "chestCm" to chestCm,
                "note" to note?.trim()?.take(200)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMoodLog(
        dateKey: String,
        moodScore: Long,
        stressLevel: Long,
        emotionTags: List<String>,
        breathingTechnique: String?,
        breathingMinutes: Long?,
        note: String?
    ): Result<Unit> {
        var path = "users/unknown/moodLogs"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректная дата" }
            require(moodScore in 1L..5L) { "Оценка настроения от 1 до 5" }
            require(stressLevel in 1L..5L) { "Уровень стресса от 1 до 5" }
            val cleanTags = emotionTags.map { it.trim().take(30) }.filter { it.isNotEmpty() }.take(10)
            if (breathingMinutes != null) require(breathingMinutes in 0L..120L) { "Длительность дыхания 0–120 мин" }

            val ref = userDoc(uid).collection("moodLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "moodScore" to moodScore,
                "stressLevel" to stressLevel,
                "emotionTags" to cleanTags,
                "breathingTechnique" to breathingTechnique?.trim()?.take(80)?.ifEmpty { null },
                "breathingMinutes" to breathingMinutes,
                "note" to note?.trim()?.take(300)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCycleLog(
        dateKey: String,
        flowLevel: FlowLevel,
        phase: CyclePhase,
        symptoms: List<String>,
        note: String?
    ): Result<Unit> {
        var path = "users/unknown/cycleLogs"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректная дата" }
            val cleanSymptoms = symptoms.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(12)

            val ref = userDoc(uid).collection("cycleLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "flowLevel" to flowLevel.name,
                "phase" to phase.name,
                "symptoms" to cleanSymptoms,
                "note" to note?.trim()?.take(200)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(collectionName: String, documentId: String): Result<Unit> {
        var path = "users/unknown/$collectionName/$documentId"
        return try {
            val uid = requireUserId()
            require(documentId.isNotBlank())
            val ref = userDoc(uid).collection(collectionName).document(documentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
