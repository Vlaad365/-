package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CyclePhase
import com.example.data.model.FlowLevel
import com.example.data.model.MealType
import com.example.data.model.ScheduleSlot
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddActivitySheet(
    onDismiss: () -> Unit,
    onSave: (steps: Long, workoutType: String, duration: Long, calories: Long, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var stepsText by remember { mutableStateOf("3500") }
    var workoutType by remember { mutableStateOf("Ходьба") }
    var durationText by remember { mutableStateOf("35") }
    var caloriesText by remember { mutableStateOf("180") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val presets = listOf("Ходьба", "Бег", "Силовая", "Йога", "Велосипед", "Плавание")

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Добавить активность", style = MaterialTheme.typography.headlineSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = workoutType == preset,
                        onClick = { workoutType = preset },
                        label = { Text(preset) }
                    )
                }
            }
            OutlinedTextField(
                value = workoutType,
                onValueChange = { workoutType = it },
                label = { Text("Тип тренировки") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it.filter { c -> c.isDigit() } },
                    label = { Text("Шаги") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                    label = { Text("Минуты") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = caloriesText,
                onValueChange = { caloriesText = it.filter { c -> c.isDigit() } },
                label = { Text("Сожжено ккал") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Заметка (необязательно)") },
                modifier = Modifier.fillMaxWidth()
            )
            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val steps = stepsText.toLongOrNull() ?: 0L
                    val dur = durationText.toLongOrNull() ?: 0L
                    val kcal = caloriesText.toLongOrNull() ?: 0L
                    if (workoutType.isBlank()) {
                        errorMsg = "Укажите тип активности"
                    } else if (steps > 200000L || dur > 600L || kcal > 10000L) {
                        errorMsg = "Проверьте допустимые границы значений"
                    } else {
                        onSave(steps, workoutType, dur, kcal, note.ifBlank { null })
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_activity_button")
            ) {
                Text("Сохранить активность")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSleepSheet(
    onDismiss: () -> Unit,
    onSave: (bedTime: String, wakeTime: String, quality: Long, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var bedTime by remember { mutableStateOf("23:15") }
    var wakeTime by remember { mutableStateOf("07:15") }
    var quality by remember { mutableFloatStateOf(4f) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Запись сна", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = bedTime,
                    onValueChange = { bedTime = it.take(5) },
                    label = { Text("Отбой (ЧЧ:ММ)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = wakeTime,
                    onValueChange = { wakeTime = it.take(5) },
                    label = { Text("Подъём (ЧЧ:ММ)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                "Качество сна: ${quality.roundToInt()} из 5",
                style = MaterialTheme.typography.titleSmall
            )
            Slider(
                value = quality,
                onValueChange = { quality = it },
                valueRange = 1f..5f,
                steps = 3
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Как спалось? (необязательно)") },
                modifier = Modifier.fillMaxWidth()
            )
            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val timeRegex = Regex("^\\d{2}:\\d{2}$")
                    if (!timeRegex.matches(bedTime.trim()) || !timeRegex.matches(wakeTime.trim())) {
                        errorMsg = "Введите время в формате ЧЧ:ММ (например, 23:15)"
                    } else {
                        onSave(bedTime.trim(), wakeTime.trim(), quality.roundToInt().toLong(), note.ifBlank { null })
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_sleep_button")
            ) {
                Text("Сохранить сон")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMealSheet(
    onDismiss: () -> Unit,
    onSave: (type: MealType, title: String, kcal: Long, p: Long, f: Long, c: Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mealType by remember { mutableStateOf(MealType.BREAKFAST) }
    var title by remember { mutableStateOf("") }
    var kcalText by remember { mutableStateOf("420") }
    var pText by remember { mutableStateOf("20") }
    var fText by remember { mutableStateOf("14") }
    var cText by remember { mutableStateOf("48") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Добавить приём пищи", style = MaterialTheme.typography.headlineSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MealType.entries.forEach { type ->
                    FilterChip(
                        selected = mealType == type,
                        onClick = { mealType = type },
                        label = { Text(type.labelRu) }
                    )
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Блюдо или продукты") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("meal_title_input")
            )
            OutlinedTextField(
                value = kcalText,
                onValueChange = { kcalText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Калории (ккал)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pText,
                    onValueChange = { pText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Белки (г)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fText,
                    onValueChange = { fText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Жиры (г)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cText,
                    onValueChange = { cText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Углев. (г)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val kcal = kcalText.toLongOrNull() ?: 0L
                    val p = pText.toLongOrNull() ?: 0L
                    val f = fText.toLongOrNull() ?: 0L
                    val c = cText.toLongOrNull() ?: 0L
                    if (title.isBlank()) {
                        errorMsg = "Введите название блюда"
                    } else if (kcal > 6000L) {
                        errorMsg = "Максимум 6000 ккал за один приём"
                    } else {
                        onSave(mealType, title, kcal, p, f, c)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_meal_button")
            ) {
                Text("Сохранить приём пищи")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMedicationSheet(
    onDismiss: () -> Unit,
    onSave: (name: String, dosage: String, slot: ScheduleSlot, hour: Long, minute: Long, reminder: Boolean, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("1 таблетка") }
    var slot by remember { mutableStateOf(ScheduleSlot.MORNING) }
    var hourText by remember { mutableStateOf("09") }
    var minuteText by remember { mutableStateOf("00") }
    var reminderEnabled by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Добавить препарат или витамин", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Название (напр. Витамин D3, Магний)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("med_name_input")
            )
            OutlinedTextField(
                value = dosage,
                onValueChange = { dosage = it },
                label = { Text("Дозировка (напр. 2000 МЕ)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScheduleSlot.entries.forEach { s ->
                    FilterChip(
                        selected = slot == s,
                        onClick = {
                            slot = s
                            hourText = s.defaultHour.toString().padStart(2, '0')
                        },
                        label = { Text(s.labelRu) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = hourText,
                    onValueChange = { hourText = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Час (0–23)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = { minuteText = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Минуты (0–59)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Ежедневное напоминание", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Комментарий (напр. после еды)") },
                modifier = Modifier.fillMaxWidth()
            )
            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val h = hourText.toLongOrNull() ?: -1L
                    val m = minuteText.toLongOrNull() ?: -1L
                    if (name.isBlank() || dosage.isBlank()) {
                        errorMsg = "Заполните название и дозировку"
                    } else if (h !in 0L..23L || m !in 0L..59L) {
                        errorMsg = "Введите корректное время напоминания"
                    } else {
                        onSave(name, dosage, slot, h, m, reminderEnabled, note.ifBlank { null })
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_medication_button")
            ) {
                Text("Сохранить в расписание")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBodyMetricSheet(
    onDismiss: () -> Unit,
    onSave: (hr: Long?, sys: Long?, dia: Long?, weight: Double?, waist: Double?, hips: Double?, chest: Double?, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var heartRateText by remember { mutableStateOf("") }
    var sysText by remember { mutableStateOf("") }
    var diaText by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("") }
    var waistText by remember { mutableStateOf("") }
    var hipsText by remember { mutableStateOf("") }
    var chestText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Замеры тела и показатели", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Заполните те показатели, которые измерили сейчас",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = heartRateText,
                    onValueChange = { heartRateText = it.filter { c -> c.isDigit() } },
                    label = { Text("Пульс (уд/мин)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.replace(',', '.') },
                    label = { Text("Вес (кг)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = sysText,
                    onValueChange = { sysText = it.filter { c -> c.isDigit() } },
                    label = { Text("Верхнее АД") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = diaText,
                    onValueChange = { diaText = it.filter { c -> c.isDigit() } },
                    label = { Text("Нижнее АД") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = chestText,
                    onValueChange = { chestText = it.replace(',', '.') },
                    label = { Text("Грудь (см)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = waistText,
                    onValueChange = { waistText = it.replace(',', '.') },
                    label = { Text("Талия (см)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = hipsText,
                    onValueChange = { hipsText = it.replace(',', '.') },
                    label = { Text("Бёдра (см)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Заметка (например, утром натощак)") },
                modifier = Modifier.fillMaxWidth()
            )
            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val hr = heartRateText.toLongOrNull()
                    val sys = sysText.toLongOrNull()
                    val dia = diaText.toLongOrNull()
                    val w = weightText.toDoubleOrNull()
                    val waist = waistText.toDoubleOrNull()
                    val hips = hipsText.toDoubleOrNull()
                    val chest = chestText.toDoubleOrNull()

                    when {
                        hr == null && sys == null && w == null && waist == null && hips == null && chest == null ->
                            errorMsg = "Заполните хотя бы один показатель"
                        hr != null && hr !in 30L..240L -> errorMsg = "Пульс должен быть от 30 до 240"
                        sys != null && sys !in 60L..260L -> errorMsg = "Верхнее давление от 60 до 260"
                        dia != null && dia !in 40L..160L -> errorMsg = "Нижнее давление от 40 до 160"
                        w != null && w !in 20.0..350.0 -> errorMsg = "Вес должен быть от 20 до 350 кг"
                        else -> {
                            onSave(hr, sys, dia, w, waist, hips, chest, note.ifBlank { null })
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_metric_button")
            ) {
                Text("Сохранить показатели")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMoodSheet(
    onDismiss: () -> Unit,
    onSave: (mood: Long, stress: Long, tags: List<String>, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mood by remember { mutableFloatStateOf(4f) }
    var stress by remember { mutableFloatStateOf(2f) }
    var selectedTags by remember { mutableStateOf(setOf("Спокойствие")) }
    var note by remember { mutableStateOf("") }

    val availableTags = listOf(
        "Спокойствие", "Энергия", "Фокус", "Радость",
        "Усталость", "Тревога", "Вдохновение", "Раздражение"
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Дневник настроения и стресса", style = MaterialTheme.typography.headlineSmall)
            Text("Настроение: ${mood.roundToInt()} из 5", style = MaterialTheme.typography.titleSmall)
            Slider(value = mood, onValueChange = { mood = it }, valueRange = 1f..5f, steps = 3)
            Text("Уровень стресса: ${stress.roundToInt()} из 5", style = MaterialTheme.typography.titleSmall)
            Slider(value = stress, onValueChange = { stress = it }, valueRange = 1f..5f, steps = 3)
            Text("Эмоции и состояния", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                availableTags.forEach { tag ->
                    val chosen = tag in selectedTags
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            selectedTags = if (chosen) selectedTags - tag else selectedTags + tag
                        },
                        label = { Text(tag) }
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Мысли или заметка дня") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSave(
                        mood.roundToInt().toLong(),
                        stress.roundToInt().toLong(),
                        selectedTags.toList(),
                        note.ifBlank { null }
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().testTag("save_mood_button")
            ) {
                Text("Сохранить состояние")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddCycleSheet(
    defaultPhase: CyclePhase,
    onDismiss: () -> Unit,
    onSave: (flow: FlowLevel, phase: CyclePhase, symptoms: List<String>, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var flow by remember { mutableStateOf(FlowLevel.MEDIUM) }
    var phase by remember { mutableStateOf(defaultPhase) }
    var symptoms by remember { mutableStateOf(emptySet<String>()) }
    var note by remember { mutableStateOf("") }

    val symptomOptions = listOf(
        "Спазмы", "Усталость", "Головная боль", "Чувствительность",
        "Отёчность", "Перепады настроения", "Активность", "Чистая кожа"
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Отметка женского цикла", style = MaterialTheme.typography.headlineSmall)
            Text("Выделения", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowLevel.entries.forEach { f ->
                    FilterChip(
                        selected = flow == f,
                        onClick = {
                            flow = f
                            if (f != FlowLevel.NONE) phase = CyclePhase.MENSTRUAL
                        },
                        label = { Text(f.labelRu) }
                    )
                }
            }
            Text("Фаза цикла", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CyclePhase.entries.forEach { p ->
                    FilterChip(
                        selected = phase == p,
                        onClick = { phase = p },
                        label = { Text(p.labelRu) }
                    )
                }
            }
            Text("Симптомы", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                symptomOptions.forEach { s ->
                    val chosen = s in symptoms
                    FilterChip(
                        selected = chosen,
                        onClick = { symptoms = if (chosen) symptoms - s else symptoms + s },
                        label = { Text(s) }
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Заметка") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    onSave(flow, phase, symptoms.toList(), note.ifBlank { null })
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().testTag("save_cycle_button")
            ) {
                Text("Сохранить отметку")
            }
        }
    }
}
