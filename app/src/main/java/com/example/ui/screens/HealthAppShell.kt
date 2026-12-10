package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.firebase.AiAdvisorRepository
import com.example.data.firebase.HealthRepository
import com.example.data.firebase.signOut
import com.example.notifications.ReminderScheduler
import com.example.sensors.StepSensorManager
import com.example.ui.components.AddActivitySheet
import com.example.ui.components.AddBodyMetricSheet
import com.example.ui.components.AddCycleSheet
import com.example.ui.components.AddMealSheet
import com.example.ui.components.AddMedicationSheet
import com.example.ui.components.AddMoodSheet
import com.example.ui.components.AddSleepSheet
import com.example.ui.viewmodel.AiCoachViewModel
import com.example.ui.viewmodel.HealthViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.DateUtils
import com.google.firebase.firestore.FirebaseFirestore

private data class NavTabItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthAppShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val stepSensorManager = remember(context) { StepSensorManager(context) }

    val healthViewModel: HealthViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
                HealthViewModel(
                    repository = HealthRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName,
                    hardwareStepsFlow = stepSensorManager.observeTodayHardwareSteps()
                )
            }
        }
    )

    val aiViewModel: AiCoachViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer {
                AiCoachViewModel(
                    aiRepository = AiAdvisorRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val uiState by healthViewModel.uiState.collectAsStateWithLifecycle()
    val reportState by aiViewModel.reportState.collectAsStateWithLifecycle()
    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val streamingReply by aiViewModel.streamingReply.collectAsStateWithLifecycle()
    val isChatLoading by aiViewModel.isChatLoading.collectAsStateWithLifecycle()
    val chatError by aiViewModel.chatError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(healthViewModel) {
        healthViewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var activeSheet by remember { mutableStateOf<QuickSheetTarget?>(null) }
    var showProfileSheet by remember { mutableStateOf(false) }

    // Support BackHandler when on secondary tab or when modal is open
    BackHandler(enabled = selectedTab != 0 || activeSheet != null || showProfileSheet) {
        when {
            showProfileSheet -> showProfileSheet = false
            activeSheet != null -> activeSheet = null
            selectedTab != 0 -> selectedTab = 0
        }
    }

    val navTabs = listOf(
        NavTabItem("Сегодня", Icons.Filled.Home, Icons.Outlined.Home),
        NavTabItem("Дневник", Icons.Filled.Book, Icons.Outlined.Book),
        NavTabItem("Медкарта", Icons.Filled.MedicalServices, Icons.Outlined.MedicalServices),
        NavTabItem("Баланс", Icons.Filled.SelfImprovement, Icons.Outlined.SelfImprovement),
        NavTabItem("ИИ", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = navTabs[selectedTab].title,
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    actions = {
                        IconButton(
                            onClick = { showProfileSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = "Профиль и цели",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navTabs.forEachIndexed { idx, item ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == idx) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.title
                                    )
                                },
                                label = { Text(item.title, maxLines = 1) },
                                modifier = Modifier.testTag("bottom_nav_$idx")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navTabs.forEachIndexed { idx, item ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == idx) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.title
                                    )
                                },
                                label = { Text(item.title) },
                                modifier = Modifier.testTag("rail_nav_$idx")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (val state = uiState) {
                        is UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator()
                                    Text("Синхронизация профиля здоровья...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        is UiState.Error -> {
                            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                        is UiState.Success -> {
                            val data = state.data
                            Box(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
                                when (selectedTab) {
                                    0 -> DashboardScreen(
                                        data = data,
                                        onShiftDate = healthViewModel::shiftSelectedDate,
                                        onResetToday = { healthViewModel.selectDate(DateUtils.todayKey()) },
                                        onQuickAddWater = healthViewModel::quickAddWater,
                                        onToggleMedicationTaken = healthViewModel::toggleMedicationTaken,
                                        onOpenSheet = { activeSheet = it },
                                        onNavigateTab = { selectedTab = it }
                                    )
                                    1 -> DiaryScreen(
                                        data = data,
                                        onShiftDate = healthViewModel::shiftSelectedDate,
                                        onResetToday = { healthViewModel.selectDate(DateUtils.todayKey()) },
                                        onQuickAddWater = healthViewModel::quickAddWater,
                                        onOpenSheet = { activeSheet = it },
                                        onDeleteEntry = healthViewModel::deleteEntry
                                    )
                                    2 -> MedicalScreen(
                                        data = data,
                                        onOpenSheet = { activeSheet = it },
                                        onToggleMedicationTaken = healthViewModel::toggleMedicationTaken,
                                        onToggleMedicationReminder = { med, enabled ->
                                            healthViewModel.toggleMedicationReminder(med.id, enabled)
                                        },
                                        onDeleteEntry = healthViewModel::deleteEntry
                                    )
                                    3 -> BalanceScreen(
                                        data = data,
                                        onOpenMoodSheet = { activeSheet = QuickSheetTarget.MOOD },
                                        onSaveBreathingSession = { tech, mins ->
                                            healthViewModel.addMoodLog(
                                                moodScore = 4L,
                                                stressLevel = 2L,
                                                emotionTags = listOf("Спокойствие", "Дыхание"),
                                                breathingTechnique = tech,
                                                breathingMinutes = mins,
                                                note = "Завершена дыхательная практика"
                                            )
                                        },
                                        onDeleteEntry = healthViewModel::deleteEntry
                                    )
                                    4 -> AiCoachScreen(
                                        reportState = reportState,
                                        messages = aiMessages,
                                        streamingReply = streamingReply,
                                        isChatLoading = isChatLoading,
                                        chatError = chatError,
                                        healthSnapshot = healthViewModel.buildAiHealthSnapshot(),
                                        onGenerateReport = aiViewModel::generateReport,
                                        onSendQuestion = aiViewModel::sendQuestion,
                                        onClearChat = aiViewModel::clearChat
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Entry Modal Bottom Sheets
        when (activeSheet) {
            QuickSheetTarget.ACTIVITY -> AddActivitySheet(
                onDismiss = { activeSheet = null },
                onSave = healthViewModel::addActivity
            )
            QuickSheetTarget.SLEEP -> AddSleepSheet(
                onDismiss = { activeSheet = null },
                onSave = healthViewModel::addSleep
            )
            QuickSheetTarget.MEAL -> AddMealSheet(
                onDismiss = { activeSheet = null },
                onSave = healthViewModel::addMeal
            )
            QuickSheetTarget.MEDICATION -> AddMedicationSheet(
                onDismiss = { activeSheet = null },
                onSave = { name, dosage, slot, hour, min, reminder, note ->
                    healthViewModel.addMedication(name, dosage, slot, hour, min, reminder, note) { medId ->
                        if (reminder) {
                            ReminderScheduler.scheduleMedicationReminder(
                                context, medId, name, dosage, hour.toInt(), min.toInt()
                            )
                        }
                    }
                }
            )
            QuickSheetTarget.METRIC -> AddBodyMetricSheet(
                onDismiss = { activeSheet = null },
                onSave = healthViewModel::addBodyMetric
            )
            QuickSheetTarget.MOOD -> AddMoodSheet(
                onDismiss = { activeSheet = null },
                onSave = { mood, stress, tags, note ->
                    healthViewModel.addMoodLog(mood, stress, tags, null, null, note)
                }
            )
            QuickSheetTarget.CYCLE -> {
                val defaultPhase = (uiState as? UiState.Success)?.data?.cyclePrediction?.currentPhase
                    ?: com.example.data.model.CyclePhase.FOLLICULAR
                AddCycleSheet(
                    defaultPhase = defaultPhase,
                    onDismiss = { activeSheet = null },
                    onSave = healthViewModel::addCycleLog
                )
            }
            null -> Unit
        }

        if (showProfileSheet && uiState is UiState.Success) {
            val profile = (uiState as UiState.Success).data.profile
            ProfileSettingsSheet(
                profile = profile,
                userEmail = userEmail,
                isStepSensorAvailable = stepSensorManager.isHardwareSensorAvailable,
                onDismiss = { showProfileSheet = false },
                onSaveProfile = healthViewModel::updateProfile,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}
