package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Medication
import com.example.ui.components.DateSelectorStrip
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.MetricHighlightCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.WellnessScoreRing
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageNutrition
import com.example.ui.viewmodel.HealthDashboardData
import com.example.util.DateUtils

enum class QuickSheetTarget {
    ACTIVITY, SLEEP, MEAL, MEDICATION, METRIC, MOOD, CYCLE
}

@Composable
fun DashboardScreen(
    data: HealthDashboardData,
    onShiftDate: (Int) -> Unit,
    onResetToday: () -> Unit,
    onQuickAddWater: (Long) -> Unit,
    onToggleMedicationTaken: (Medication, Boolean) -> Unit,
    onOpenSheet: (QuickSheetTarget) -> Unit,
    onNavigateTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DateSelectorStrip(
                selectedDateKey = data.selectedDateKey,
                onPreviousDay = { onShiftDate(-1) },
                onNextDay = { onShiftDate(1) },
                onResetToday = onResetToday
            )
        }

        // Hero Wellness Score Card
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MintContainer.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.surface,
                                    CoralContainer.copy(alpha = 0.35f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WellnessScoreRing(score = data.wellnessScore)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Привет, ${data.profile.displayName}!",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when {
                                    data.wellnessScore >= 80 -> "Отличный ритм дня! Все ключевые показатели в балансе."
                                    data.wellnessScore >= 50 -> "Хорошее начало. Добавьте воды или короткую прогулку."
                                    else -> "Фиксируйте привычки в течение дня для точной аналитики."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { onNavigateTab(4) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MintPrimary,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("dashboard_ai_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ИИ-разбор дня", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Quick Log Actions Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Быстрая запись",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionChip(
                        label = "+250 мл воды",
                        icon = Icons.Filled.WaterDrop,
                        tint = MintPrimary,
                        onClick = { onQuickAddWater(250L) },
                        testTag = "quick_water_250"
                    )
                    QuickActionChip(
                        label = "Активность",
                        icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                        tint = MintPrimary,
                        onClick = { onOpenSheet(QuickSheetTarget.ACTIVITY) },
                        testTag = "quick_add_activity"
                    )
                    QuickActionChip(
                        label = "Приём пищи",
                        icon = Icons.Filled.Restaurant,
                        tint = SageNutrition,
                        onClick = { onOpenSheet(QuickSheetTarget.MEAL) },
                        testTag = "quick_add_meal"
                    )
                    QuickActionChip(
                        label = "Сон",
                        icon = Icons.Filled.Bedtime,
                        tint = LavenderTertiary,
                        onClick = { onOpenSheet(QuickSheetTarget.SLEEP) },
                        testTag = "quick_add_sleep"
                    )
                    QuickActionChip(
                        label = "Пульс / Вес",
                        icon = Icons.Filled.Favorite,
                        tint = CoralSecondary,
                        onClick = { onOpenSheet(QuickSheetTarget.METRIC) },
                        testTag = "quick_add_metric"
                    )
                    QuickActionChip(
                        label = "Настроение",
                        icon = Icons.Filled.Mood,
                        tint = LavenderTertiary,
                        onClick = { onOpenSheet(QuickSheetTarget.MOOD) },
                        testTag = "quick_add_mood"
                    )
                }
            }
        }

        // Core Metrics Grid (2 columns)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricHighlightCard(
                        title = "Шаги",
                        value = "${data.totalStepsToday}",
                        subtitle = "Цель: ${data.profile.stepGoal}" + if (data.hardwareStepsToday > 0) " (датчик)" else "",
                        icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                        accentColor = MintPrimary,
                        containerColor = MintContainer,
                        progress = data.totalStepsToday.toFloat() / data.profile.stepGoal.coerceAtLeast(1L),
                        onClick = { onNavigateTab(1) },
                        modifier = Modifier.weight(1f),
                        testTag = "card_steps"
                    )
                    MetricHighlightCard(
                        title = "Вода",
                        value = "${data.totalWaterTodayMl} мл",
                        subtitle = "Цель: ${data.profile.waterGoalMl} мл",
                        icon = Icons.Filled.WaterDrop,
                        accentColor = MintPrimary,
                        containerColor = MintContainer,
                        progress = data.totalWaterTodayMl.toFloat() / data.profile.waterGoalMl.coerceAtLeast(1L),
                        onClick = { onNavigateTab(1) },
                        modifier = Modifier.weight(1f),
                        testTag = "card_water"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricHighlightCard(
                        title = "Сон",
                        value = if (data.sleepMinutesToday > 0) DateUtils.formatMinutesAsHours(data.sleepMinutesToday) else "—",
                        subtitle = if (data.sleepQualityToday > 0) "Качество: ${data.sleepQualityToday}/5" else "Нажмите для записи",
                        icon = Icons.Filled.Bedtime,
                        accentColor = LavenderTertiary,
                        containerColor = LavenderContainer,
                        progress = data.sleepMinutesToday.toFloat() / data.profile.sleepGoalMinutes.coerceAtLeast(1L),
                        onClick = { onOpenSheet(QuickSheetTarget.SLEEP) },
                        modifier = Modifier.weight(1f),
                        testTag = "card_sleep"
                    )
                    MetricHighlightCard(
                        title = "Питание",
                        value = "${data.caloriesInToday} ккал",
                        subtitle = "Б ${data.proteinToday} • Ж ${data.fatToday} • У ${data.carbsToday}",
                        icon = Icons.Filled.Restaurant,
                        accentColor = SageNutrition,
                        containerColor = SageContainer,
                        progress = data.caloriesInToday.toFloat() / data.profile.calorieGoal.coerceAtLeast(1L),
                        onClick = { onNavigateTab(1) },
                        modifier = Modifier.weight(1f),
                        testTag = "card_nutrition"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val m = data.latestBodyMetric
                    val vitalsText = when {
                        m?.systolicMmHg != null && m.diastolicMmHg != null -> "${m.systolicMmHg}/${m.diastolicMmHg}"
                        m?.heartRateBpm != null -> "${m.heartRateBpm} уд/м"
                        m?.weightKg != null -> "${String.format("%.1f", m.weightKg)} кг"
                        else -> "—"
                    }
                    val vitalsSub = buildString {
                        if (m?.heartRateBpm != null) append("Пульс ${m.heartRateBpm} ")
                        if (m?.weightKg != null) append("• ${String.format("%.1f", m.weightKg)} кг")
                        if (isEmpty()) append("Добавить замеры")
                    }
                    MetricHighlightCard(
                        title = "Показатели",
                        value = vitalsText,
                        subtitle = vitalsSub,
                        icon = Icons.Filled.Favorite,
                        accentColor = CoralSecondary,
                        containerColor = CoralContainer,
                        onClick = { onNavigateTab(2) },
                        modifier = Modifier.weight(1f),
                        testTag = "card_vitals"
                    )

                    val moodVal = data.latestMoodToday?.let { "${it.moodScore}/5" } ?: "—"
                    val moodSub = data.latestMoodToday?.let {
                        "Стресс: ${it.stressLevel}/5"
                    } ?: "Оценить состояние"
                    MetricHighlightCard(
                        title = "Баланс",
                        value = moodVal,
                        subtitle = moodSub,
                        icon = Icons.Filled.Mood,
                        accentColor = LavenderTertiary,
                        containerColor = LavenderContainer,
                        onClick = { onNavigateTab(3) },
                        modifier = Modifier.weight(1f),
                        testTag = "card_mood"
                    )
                }
            }
        }

        // Medications Checklist on Today
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Лекарства и витамины",
                    subtitle = "${data.takenMedicationIdsToday.size} из ${data.activeMedications.size} принято",
                    actionLabel = "+ Добавить",
                    onActionClick = { onOpenSheet(QuickSheetTarget.MEDICATION) }
                )

                if (data.activeMedications.isEmpty()) {
                    EmptyModuleCard(
                        icon = Icons.Filled.Medication,
                        title = "Расписание приёма пусто",
                        description = "Добавьте витамины или препараты, чтобы получать напоминания и отмечать приём в один тап.",
                        accentColor = AmberMedication
                    )
                } else {
                    data.activeMedications.forEach { med ->
                        val isTaken = med.id in data.takenMedicationIdsToday
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onToggleMedicationTaken(med, isTaken) }
                                .testTag("med_check_${med.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (isTaken) SageContainer else AmberContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Medication,
                                        contentDescription = null,
                                        tint = if (isTaken) SageNutrition else AmberMedication,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = med.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${med.dosage} • ${med.resolvedSlot().labelRu} (${med.reminderHour.toString().padStart(2, '0')}:${med.reminderMinute.toString().padStart(2, '0')})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (isTaken) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = if (isTaken) "Принято" else "Отметить приём",
                                    tint = if (isTaken) SageNutrition else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cycle Quick Card (if enabled)
        if (data.profile.cycleTrackingEnabled) {
            item {
                Card(
                    onClick = { onNavigateTab(2) },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = CoralContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(CoralSecondary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = "Женский цикл",
                                tint = CoralSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (data.cyclePrediction.hasHistory) {
                                    "Цикл: ${data.cyclePrediction.currentDay} день • ${data.cyclePrediction.currentPhase.labelRu}"
                                } else {
                                    "Женский цикл и симптомы"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (data.cyclePrediction.hasHistory) {
                                    "Прогноз следующего: ${data.cyclePrediction.nextPeriodDateLabel} (через ${data.cyclePrediction.daysUntilNextPeriod} дн.)"
                                } else {
                                    "Отметьте день цикла для прогноза фаз и рекомендаций"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Перейти к циклу",
                            tint = CoralSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
