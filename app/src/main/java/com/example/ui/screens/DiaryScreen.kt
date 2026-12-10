package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.DateSelectorStrip
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.MacroProgressPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageNutrition
import com.example.ui.viewmodel.HealthDashboardData
import com.example.util.DateUtils

@Composable
fun DiaryScreen(
    data: HealthDashboardData,
    onShiftDate: (Int) -> Unit,
    onResetToday: () -> Unit,
    onQuickAddWater: (Long) -> Unit,
    onOpenSheet: (QuickSheetTarget) -> Unit,
    onDeleteEntry: (collection: String, docId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    val subTabs = listOf("Питание", "Вода", "Сон", "Активность")

    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = MaterialTheme.colorScheme.background,
            edgePadding = 16.dp
        ) {
            subTabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedSubTab == idx,
                    onClick = { selectedSubTab = idx },
                    text = { Text(title) },
                    modifier = Modifier.testTag("diary_tab_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DateSelectorStrip(
                    selectedDateKey = data.selectedDateKey,
                    onPreviousDay = { onShiftDate(-1) },
                    onNextDay = { onShiftDate(1) },
                    onResetToday = onResetToday
                )
            }

            when (selectedSubTab) {
                0 -> {
                    // Питание
                    item {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Калории за день", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "${data.caloriesInToday} / ${data.profile.calorieGoal} ккал",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    Button(
                                        onClick = { onOpenSheet(QuickSheetTarget.MEAL) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SageNutrition),
                                        modifier = Modifier.testTag("diary_add_meal_btn")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Блюдо")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    MacroProgressPill("Белки", data.proteinToday, MintPrimary, Modifier.weight(1f))
                                    MacroProgressPill("Жиры", data.fatToday, CoralSecondary, Modifier.weight(1f))
                                    MacroProgressPill("Углеводы", data.carbsToday, LavenderTertiary, Modifier.weight(1f))
                                }
                                WeeklyBarChart(
                                    points = data.calories7Days,
                                    goalValue = data.profile.calorieGoal.toFloat(),
                                    barColor = SageNutrition
                                )
                            }
                        }
                    }

                    item { SectionHeader(title = "Приёмы пищи") }
                    if (data.mealLogsToday.isEmpty()) {
                        item {
                            EmptyModuleCard(
                                icon = Icons.Filled.Restaurant,
                                title = "Нет записей о питании",
                                description = "Добавьте завтрак, обед, ужин или перекус для контроля БЖУ и калорий.",
                                accentColor = SageNutrition
                            )
                        }
                    } else {
                        items(data.mealLogsToday, key = { it.id }) { meal ->
                            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(SageContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Restaurant, contentDescription = null, tint = SageNutrition, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(meal.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${meal.resolvedMealType().labelRu} • ${meal.calories} ккал (Б ${meal.proteinGrams} / Ж ${meal.fatGrams} / У ${meal.carbsGrams})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteEntry("mealLogs", meal.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Вода
                    item {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Водный баланс", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${data.totalWaterTodayMl} / ${data.profile.waterGoalMl} мл",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = MintPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(200L, 250L, 350L, 500L).forEach { ml ->
                                        OutlinedButton(
                                            onClick = { onQuickAddWater(ml) },
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(1f).testTag("water_preset_$ml")
                                        ) {
                                            Text("+${ml}", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                                WeeklyBarChart(
                                    points = data.water7Days,
                                    goalValue = data.profile.waterGoalMl.toFloat(),
                                    barColor = MintPrimary
                                )
                            }
                        }
                    }

                    item { SectionHeader(title = "История за день") }
                    if (data.waterLogsToday.isEmpty()) {
                        item {
                            EmptyModuleCard(
                                icon = Icons.Filled.WaterDrop,
                                title = "Вода ещё не записана",
                                description = "Используйте быстрые кнопки +200/+250/+350/+500 мл выше.",
                                accentColor = MintPrimary
                            )
                        }
                    } else {
                        items(data.waterLogsToday, key = { it.id }) { w ->
                            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(38.dp).clip(CircleShape).background(MintContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${w.amountMl} мл", style = MaterialTheme.typography.titleSmall)
                                        Text("Время: ${w.timeLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(
                                        onClick = { onDeleteEntry("waterLogs", w.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Сон
                    item {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Сон за сутки", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = if (data.sleepMinutesToday > 0) DateUtils.formatMinutesAsHours(data.sleepMinutesToday) else "Нет записи",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                            color = LavenderTertiary
                                        )
                                    }
                                    Button(
                                        onClick = { onOpenSheet(QuickSheetTarget.SLEEP) },
                                        colors = ButtonDefaults.buttonColors(containerColor = LavenderTertiary),
                                        modifier = Modifier.testTag("diary_add_sleep_btn")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Записать")
                                    }
                                }
                                WeeklyBarChart(
                                    points = data.sleep7Days,
                                    goalValue = data.profile.sleepGoalMinutes / 60f,
                                    barColor = LavenderTertiary
                                )
                            }
                        }
                    }

                    if (data.sleepLogsToday.isEmpty()) {
                        item {
                            EmptyModuleCard(
                                icon = Icons.Filled.Bedtime,
                                title = "Нет данных о сне за выбранный день",
                                description = "Зафиксируйте время отбоя и пробуждения, чтобы отслеживать восстановление.",
                                accentColor = LavenderTertiary
                            )
                        }
                    } else {
                        items(data.sleepLogsToday, key = { it.id }) { s ->
                            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(LavenderContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Bedtime, contentDescription = null, tint = LavenderTertiary, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${DateUtils.formatMinutesAsHours(s.durationMinutes)} (${s.bedTime} – ${s.wakeTime})", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Качество: ${s.quality}/5" + (s.note?.let { " • $it" } ?: ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteEntry("sleepLogs", s.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить")
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // Активность
                    item {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Шаги и тренировки", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "${data.totalStepsToday} шагов",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                            color = MintPrimary
                                        )
                                        Text(
                                            text = "Тренировки: ${data.workoutMinutesToday} мин • ${data.caloriesBurnedToday} ккал",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = { onOpenSheet(QuickSheetTarget.ACTIVITY) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MintPrimary),
                                        modifier = Modifier.testTag("diary_add_activity_btn")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Добавить")
                                    }
                                }
                                WeeklyBarChart(
                                    points = data.steps7Days,
                                    goalValue = data.profile.stepGoal.toFloat(),
                                    barColor = MintPrimary
                                )
                            }
                        }
                    }

                    if (data.activityLogsToday.isEmpty()) {
                        item {
                            EmptyModuleCard(
                                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                                title = "Тренировки не записаны",
                                description = "Добавьте пробежку, ходьбу или тренировку в зале, чтобы видеть нагрузку за неделю.",
                                accentColor = MintPrimary
                            )
                        }
                    } else {
                        items(data.activityLogsToday, key = { it.id }) { act ->
                            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(MintContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(act.workoutType, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${act.steps} шагов • ${act.durationMinutes} мин • ${act.caloriesBurned} ккал",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteEntry("activityLogs", act.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
