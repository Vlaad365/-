package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.UserProfile
import com.example.notifications.ReminderScheduler

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsSheet(
    profile: UserProfile,
    userEmail: String?,
    isStepSensorAvailable: Boolean,
    onDismiss: () -> Unit,
    onSaveProfile: (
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
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var displayName by remember(profile) { mutableStateOf(profile.displayName) }
    var stepGoalText by remember(profile) { mutableStateOf(profile.stepGoal.toString()) }
    var waterGoalText by remember(profile) { mutableStateOf(profile.waterGoalMl.toString()) }
    var calorieGoalText by remember(profile) { mutableStateOf(profile.calorieGoal.toString()) }
    var sleepHoursText by remember(profile) { mutableStateOf((profile.sleepGoalMinutes / 60L).toString()) }
    var targetWeightText by remember(profile) { mutableStateOf(profile.targetWeightKg.toString()) }
    var cycleLenText by remember(profile) { mutableStateOf(profile.cycleLengthDays.toString()) }
    var periodLenText by remember(profile) { mutableStateOf(profile.periodLengthDays.toString()) }
    var cycleEnabled by remember(profile) { mutableStateOf(profile.cycleTrackingEnabled) }
    var stepSensorEnabled by remember(profile) { mutableStateOf(profile.stepSensorEnabled) }
    var hydrationReminders by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        stepSensorEnabled = granted
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hydrationReminders = granted
        ReminderScheduler.scheduleHydrationCheckIn(context, granted)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Профиль и цели здоровья", style = MaterialTheme.typography.headlineSmall)
            if (!userEmail.isNullOrBlank()) {
                Text(
                    "Google-аккаунт: $userEmail",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Ваше имя") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = stepGoalText,
                    onValueChange = { stepGoalText = it.filter { c -> c.isDigit() } },
                    label = { Text("Цель шагов") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = waterGoalText,
                    onValueChange = { waterGoalText = it.filter { c -> c.isDigit() } },
                    label = { Text("Цель воды (мл)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = calorieGoalText,
                    onValueChange = { calorieGoalText = it.filter { c -> c.isDigit() } },
                    label = { Text("Калории (ккал)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sleepHoursText,
                    onValueChange = { sleepHoursText = it.filter { c -> c.isDigit() } },
                    label = { Text("Сон (часов)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = targetWeightText,
                onValueChange = { targetWeightText = it.replace(',', '.') },
                label = { Text("Целевой вес (кг)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Отслеживание женского цикла", style = MaterialTheme.typography.bodyLarge)
                    Text("Вкладка и прогнозы фаз", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = cycleEnabled, onCheckedChange = { cycleEnabled = it })
            }

            if (cycleEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = cycleLenText,
                        onValueChange = { cycleLenText = it.filter { c -> c.isDigit() } },
                        label = { Text("Длина цикла (дн)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = periodLenText,
                        onValueChange = { periodLenText = it.filter { c -> c.isDigit() } },
                        label = { Text("Дни менструации") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (isStepSensorAvailable) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Аппаратный шагомер", style = MaterialTheme.typography.bodyLarge)
                        Text("Подсчёт шагов датчиком устройства", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = stepSensorEnabled,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED
                            ) {
                                activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                            } else {
                                stepSensorEnabled = wantEnable
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Напоминания о воде", style = MaterialTheme.typography.bodyLarge)
                    Text("Регулярные мягкие уведомления", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = hydrationReminders,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            hydrationReminders = enable
                            ReminderScheduler.scheduleHydrationCheckIn(context, enable)
                        }
                    }
                )
            }

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val steps = stepGoalText.toLongOrNull() ?: 10000L
                    val water = waterGoalText.toLongOrNull() ?: 2200L
                    val kcal = calorieGoalText.toLongOrNull() ?: 2000L
                    val sleepMins = (sleepHoursText.toLongOrNull() ?: 8L) * 60L
                    val weight = targetWeightText.toDoubleOrNull() ?: 68.0
                    val cycleLen = cycleLenText.toLongOrNull() ?: 28L
                    val periodLen = periodLenText.toLongOrNull() ?: 5L

                    when {
                        displayName.isBlank() -> errorMsg = "Введите имя"
                        steps !in 1000L..50000L -> errorMsg = "Цель шагов от 1000 до 50000"
                        water !in 500L..6000L -> errorMsg = "Цель воды от 500 до 6000 мл"
                        kcal !in 800L..6000L -> errorMsg = "Калории от 800 до 6000"
                        sleepMins !in 240L..720L -> errorMsg = "Сон от 4 до 12 часов"
                        weight !in 25.0..300.0 -> errorMsg = "Вес от 25 до 300 кг"
                        cycleLen !in 20L..45L || periodLen !in 2L..10L -> errorMsg = "Проверьте параметры цикла"
                        else -> {
                            onSaveProfile(
                                displayName, steps, water, kcal, sleepMins, weight,
                                cycleLen, periodLen, cycleEnabled, stepSensorEnabled
                            )
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
            ) {
                Text("Сохранить цели")
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
            ) {
                Text("Выйти из Google-аккаунта", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
