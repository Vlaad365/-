package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.Medication
import com.example.notifications.ReminderScheduler
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.MiniSparkline
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageNutrition
import com.example.ui.viewmodel.HealthDashboardData
import com.example.util.DateUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicalScreen(
    data: HealthDashboardData,
    onOpenSheet: (QuickSheetTarget) -> Unit,
    onToggleMedicationTaken: (Medication, Boolean) -> Unit,
    onToggleMedicationReminder: (Medication, Boolean) -> Unit,
    onDeleteEntry: (collection: String, docId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    val subTabs = if (data.profile.cycleTrackingEnabled) {
        listOf("Показатели", "Лекарства", "Цикл")
    } else {
        listOf("Показатели", "Лекарства")
    }
    if (selectedSubTab >= subTabs.size) selectedSubTab = 0

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { _ -> }
    )

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            subTabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedSubTab == idx,
                    onClick = { selectedSubTab = idx },
                    text = { Text(title) },
                    modifier = Modifier.testTag("medical_tab_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedSubTab) {
                0 -> {
                    // Показатели тела
                    item {
                        SectionHeader(
                            title = "Пульс, давление и вес",
                            subtitle = "Медицинские показатели и замеры тела",
                            actionLabel = "+ Замер",
                            onActionClick = { onOpenSheet(QuickSheetTarget.METRIC) }
                        )
                    }

                    item {
                        val latestHr = data.allBodyMetrics.firstOrNull { it.heartRateBpm != null }?.heartRateBpm
                        val latestBp = data.allBodyMetrics.firstOrNull { it.systolicMmHg != null && it.diastolicMmHg != null }
                        val latestWeight = data.allBodyMetrics.firstOrNull { it.weightKg != null }?.weightKg
                        val latestBody = data.allBodyMetrics.firstOrNull { it.waistCm != null || it.chestCm != null || it.hipsCm != null }

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Favorite, contentDescription = null, tint = CoralSecondary, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Пульс и АД", style = MaterialTheme.typography.labelMedium)
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = latestBp?.let { "${it.systolicMmHg}/${it.diastolicMmHg}" } ?: "—",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = latestHr?.let { "Пульс: $it уд/мин" } ?: "Пульс не измерен",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.MonitorWeight, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Вес и цель", style = MaterialTheme.typography.labelMedium)
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = latestWeight?.let { "${String.format("%.1f", it)} кг" } ?: "—",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "Цель: ${String.format("%.1f", data.profile.targetWeightKg)} кг",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            val weights = data.allBodyMetrics.mapNotNull { it.weightKg?.toFloat() }.reversed()
                            if (weights.size >= 2) {
                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("Динамика веса", style = MaterialTheme.typography.titleSmall)
                                        Spacer(Modifier.height(8.dp))
                                        MiniSparkline(values = weights.takeLast(10), lineColor = MintPrimary)
                                    }
                                }
                            }

                            if (latestBody != null) {
                                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceAround
                                    ) {
                                        BodyCircumferenceItem("Грудь", latestBody.chestCm)
                                        BodyCircumferenceItem("Талия", latestBody.waistCm)
                                        BodyCircumferenceItem("Бёдра", latestBody.hipsCm)
                                    }
                                }
                            }
                        }
                    }

                    item { SectionHeader(title = "Журнал измерений") }
                    if (data.allBodyMetrics.isEmpty()) {
                        item {
                            EmptyModuleCard(
                                icon = Icons.Filled.Favorite,
                                title = "Измерений пока нет",
                                description = "Записывайте пульс, давление, вес и обхваты для отслеживания прогресса.",
                                accentColor = CoralSecondary
                            )
                        }
                    } else {
                        items(data.allBodyMetrics.take(25), key = { it.id }) { m ->
                            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(38.dp).clip(CircleShape).background(CoralContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = CoralSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        val parts = buildList {
                                            m.systolicMmHg?.let { s -> m.diastolicMmHg?.let { d -> add("АД $s/$d") } }
                                            m.heartRateBpm?.let { add("Пульс $it") }
                                            m.weightKg?.let { add("${String.format("%.1f", it)} кг") }
                                            m.waistCm?.let { add("Талия $it см") }
                                        }
                                        Text(parts.joinToString(" • "), style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            DateUtils.formatDisplayDate(m.dateKey) + (m.note?.let { " • $it" } ?: ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteEntry("bodyMetrics", m.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить")
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Лекарства и витамины
                    item {
                        SectionHeader(
                            title = "Расписание лекарств",
                            subtitle = "Нажмите на карточку, чтобы отметить приём",
                            actionLabel = "+ Препарат",
                            onActionClick = { onOpenSheet(QuickSheetTarget.MEDICATION) }
                        )
                    }

                    if (data.activeMedications.isEmpty()) {
                        item {
                            EmptyModuleCard(
                                icon = Icons.Filled.Medication,
                                title = "Список препаратов пуст",
                                description = "Добавьте витамины, БАДы или лекарства с удобным временем напоминания.",
                                accentColor = AmberMedication
                            )
                        }
                    } else {
                        items(data.activeMedications, key = { it.id }) { med ->
                            val isTaken = med.id in data.takenMedicationIdsToday
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onToggleMedicationTaken(med, isTaken) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(42.dp).clip(CircleShape).background(if (isTaken) SageContainer else AmberContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Medication,
                                            contentDescription = null,
                                            tint = if (isTaken) SageNutrition else AmberMedication
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(med.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${med.dosage} • ${med.resolvedSlot().labelRu} в ${med.reminderHour.toString().padStart(2, '0')}:${med.reminderMinute.toString().padStart(2, '0')}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        med.note?.let {
                                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            val nextState = !med.reminderEnabled
                                            if (nextState && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                            ) {
                                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                            if (nextState) {
                                                ReminderScheduler.scheduleMedicationReminder(
                                                    context, med.id, med.name, med.dosage,
                                                    med.reminderHour.toInt(), med.reminderMinute.toInt()
                                                )
                                            } else {
                                                ReminderScheduler.cancelMedicationReminder(context, med.id)
                                            }
                                            onToggleMedicationReminder(med, nextState)
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (med.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                                            contentDescription = "Напоминание",
                                            tint = if (med.reminderEnabled) MintPrimary else MaterialTheme.colorScheme.outline
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleMedicationTaken(med, isTaken) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (isTaken) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                            contentDescription = if (isTaken) "Принято" else "Отметить",
                                            tint = if (isTaken) SageNutrition else MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Женский цикл и симптомы
                    item {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = CoralContainer.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (data.cyclePrediction.hasHistory) {
                                                "${data.cyclePrediction.currentDay}-й день цикла"
                                            } else {
                                                "Трекер цикла"
                                            },
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = CoralSecondary
                                        )
                                        Text(
                                            text = data.cyclePrediction.currentPhase.labelRu,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Button(
                                        onClick = { onOpenSheet(QuickSheetTarget.CYCLE) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CoralSecondary),
                                        modifier = Modifier.testTag("add_cycle_log_button")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Отметка")
                                    }
                                }
                                Text(
                                    text = data.cyclePrediction.currentPhase.descriptionRu,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (data.cyclePrediction.hasHistory) {
                                    Text(
                                        text = "Прогноз следующего цикла: ${data.cyclePrediction.nextPeriodDateLabel} (через ${data.cyclePrediction.daysUntilNextPeriod} дн.) • длина ${data.profile.cycleLengthDays} дн.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CoralSecondary
                                    )
                                }
                            }
                        }
                    }

                    item { SectionHeader(title = "История отметок и симптомов") }
                    if (data.allCycleLogs.isEmpty()) {
                        item {
                            EmptyModuleCard(
                                icon = Icons.Filled.CalendarMonth,
                                title = "Нет записей цикла",
                                description = "Отмечайте интенсивность, фазу и симптомы для точного прогноза.",
                                accentColor = CoralSecondary
                            )
                        }
                    } else {
                        items(data.allCycleLogs.take(25), key = { it.id }) { log ->
                            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "${DateUtils.formatDisplayDate(log.dateKey)} • ${log.resolvedPhase().labelRu}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            "Выделения: ${log.resolvedFlow().labelRu}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (log.symptoms.isNotEmpty()) {
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                log.symptoms.forEach { s ->
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = CoralContainer
                                                    ) {
                                                        Text(
                                                            s,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeleteEntry("cycleLogs", log.id) },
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

@Composable
private fun BodyCircumferenceItem(label: String, value: Double?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value?.let { "${String.format("%.1f", it)} см" } ?: "—",
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
        )
    }
}
