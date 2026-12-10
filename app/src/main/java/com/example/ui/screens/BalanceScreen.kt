package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.BreathingCircleCanvas
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.viewmodel.HealthDashboardData
import com.example.util.DateUtils
import kotlinx.coroutines.delay

private enum class BreathingPreset(
    val title: String,
    val inhaleSec: Int,
    val holdSec: Int,
    val exhaleSec: Int,
    val holdAfterSec: Int
) {
    CALM_4_7_8("4-7-8 (Сон)", 4, 7, 8, 0),
    BOX_4_4_4_4("Квадрат 4-4-4-4", 4, 4, 4, 4),
    RELAX_4_6("Антистресс 4-6", 4, 0, 6, 0)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BalanceScreen(
    data: HealthDashboardData,
    onOpenMoodSheet: () -> Unit,
    onSaveBreathingSession: (technique: String, minutes: Long) -> Unit,
    onDeleteEntry: (collection: String, docId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var preset by remember { mutableStateOf(BreathingPreset.CALM_4_7_8) }
    var isRunning by remember { mutableStateOf(false) }
    var phaseLabel by remember { mutableStateOf("Готовы?") }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var scaleFraction by remember { mutableFloatStateOf(0.55f) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(isRunning, preset) {
        if (!isRunning) {
            phaseLabel = "Готовы?"
            secondsLeft = 0
            scaleFraction = 0.55f
            return@LaunchedEffect
        }
        elapsedSeconds = 0
        while (isRunning) {
            // Inhale
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            phaseLabel = "Вдох"
            for (s in preset.inhaleSec downTo 1) {
                if (!isRunning) break
                secondsLeft = s
                val progress = 1f - (s - 1).toFloat() / preset.inhaleSec.coerceAtLeast(1)
                scaleFraction = 0.45f + 0.55f * progress
                delay(1000L)
                elapsedSeconds++
            }
            // Hold
            if (preset.holdSec > 0 && isRunning) {
                phaseLabel = "Задержка"
                for (s in preset.holdSec downTo 1) {
                    if (!isRunning) break
                    secondsLeft = s
                    scaleFraction = 1f
                    delay(1000L)
                    elapsedSeconds++
                }
            }
            // Exhale
            if (isRunning) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                phaseLabel = "Выдох"
                for (s in preset.exhaleSec downTo 1) {
                    if (!isRunning) break
                    secondsLeft = s
                    val progress = (s - 1).toFloat() / preset.exhaleSec.coerceAtLeast(1)
                    scaleFraction = 0.45f + 0.55f * progress
                    delay(1000L)
                    elapsedSeconds++
                }
            }
            // Hold after exhale
            if (preset.holdAfterSec > 0 && isRunning) {
                phaseLabel = "Пауза"
                for (s in preset.holdAfterSec downTo 1) {
                    if (!isRunning) break
                    secondsLeft = s
                    scaleFraction = 0.45f
                    delay(1000L)
                    elapsedSeconds++
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Breathing Trainer Card
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.SelfImprovement, contentDescription = null, tint = LavenderTertiary)
                        Spacer(Modifier.width(8.dp))
                        Text("Дыхательный тренажёр", style = MaterialTheme.typography.titleLarge)
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BreathingPreset.entries.forEach { p ->
                            FilterChip(
                                selected = preset == p,
                                enabled = !isRunning,
                                onClick = { preset = p },
                                label = { Text(p.title) }
                            )
                        }
                    }

                    BreathingCircleCanvas(
                        scaleFraction = scaleFraction,
                        phaseLabel = phaseLabel,
                        secondsLeft = secondsLeft
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                if (isRunning) {
                                    isRunning = false
                                    val mins = (elapsedSeconds / 60L).coerceAtLeast(1L)
                                    if (elapsedSeconds >= 10) {
                                        onSaveBreathingSession(preset.title, mins)
                                    }
                                } else {
                                    isRunning = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRunning) MaterialTheme.colorScheme.error else LavenderTertiary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("breathing_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (isRunning) "Завершить и сохранить" else "Начать практику")
                        }
                    }
                }
            }
        }

        // Mood & Stress Log Section
        item {
            SectionHeader(
                title = "Дневник настроения",
                subtitle = "Отслеживайте эмоции и уровень стресса",
                actionLabel = "+ Отметить",
                onActionClick = onOpenMoodSheet
            )
        }

        if (data.allMoodLogs.isEmpty()) {
            item {
                EmptyModuleCard(
                    icon = Icons.Filled.Mood,
                    title = "Записей настроения ещё нет",
                    description = "Отмечайте эмоциональное состояние и стресс, чтобы ИИ находил связи со сном и активностью.",
                    accentColor = LavenderTertiary
                )
            }
        } else {
            items(data.allMoodLogs.take(25), key = { it.id }) { m ->
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${DateUtils.formatDisplayDate(m.dateKey)} • Настроение ${m.moodScore}/5 • Стресс ${m.stressLevel}/5",
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (m.breathingTechnique != null) {
                                Text(
                                    "Дыхание: ${m.breathingTechnique} (${m.breathingMinutes ?: 1} мин)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintPrimary
                                )
                            }
                            if (m.emotionTags.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    m.emotionTags.forEach { tag ->
                                        Surface(shape = RoundedCornerShape(10.dp), color = LavenderContainer) {
                                            Text(
                                                tag,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            m.note?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(
                            onClick = { onDeleteEntry("moodLogs", m.id) },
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
