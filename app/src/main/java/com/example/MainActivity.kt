package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.ItemKind
import com.example.data.local.MedTaskWithDetails
import com.example.ui.components.GoldCapsuleBadge
import com.example.ui.components.HealthLogSheet
import com.example.ui.components.MedDetailSheet
import com.example.ui.components.MedTaskFormSheet
import com.example.ui.screens.DoctorSummaryScreen
import com.example.ui.screens.HealthDiaryScreen
import com.example.ui.screens.MedsTasksScreen
import com.example.ui.screens.SettingsBackupScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.MutedAshText
import com.example.ui.theme.MutedGoldTint
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PilltombasTheme
import com.example.ui.theme.PureBlack
import com.example.ui.viewmodel.MainViewModel
import com.example.util.DateTimeUtils
import java.util.Locale

const val ROUTE_TODAY = "today"
const val ROUTE_MEDS_TASKS = "meds_tasks"
const val ROUTE_HEALTH_DIARY = "health_diary"
const val ROUTE_DOCTOR_SUMMARY = "doctor_summary"
const val ROUTE_SETTINGS = "settings"

private data class NavTab(
    val route: String,
    val shortLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val APP_TABS = listOf(
    NavTab(ROUTE_TODAY, "Hoje", Icons.Filled.Today, Icons.Outlined.Today, "nav_today"),
    NavTab(ROUTE_MEDS_TASKS, "Remédios e Tarefas", Icons.Filled.Medication, Icons.Outlined.Medication, "nav_meds"),
    NavTab(ROUTE_HEALTH_DIARY, "Diário de Saúde", Icons.Filled.MonitorHeart, Icons.Outlined.MonitorHeart, "nav_diary"),
    NavTab(ROUTE_DOCTOR_SUMMARY, "Resumo Médico", Icons.Filled.Description, Icons.Outlined.Description, "nav_doctor"),
    NavTab(ROUTE_SETTINGS, "Configurações e Backup", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val ptBr = Locale("pt", "BR")
        Locale.setDefault(ptBr)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(ptBr)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Locale.setDefault(Locale("pt", "BR"))
        enableEdgeToEdge()
        setContent {
            PilltombasTheme {
                PilltombasApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PilltombasApp(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_TODAY

    val selectedDay by viewModel.selectedDateEpochDay.collectAsStateWithLifecycle()
    val timeline by viewModel.timelineInstances.collectAsStateWithLifecycle()
    val adherencePair by viewModel.selectedDayAdherence.collectAsStateWithLifecycle()
    val allItems by viewModel.allItemsWithDetails.collectAsStateWithLifecycle()
    val alertItems by viewModel.alertItems.collectAsStateWithLifecycle()
    val dosageChanges by viewModel.allDosageChanges.collectAsStateWithLifecycle()
    val healthEntries by viewModel.allHealthEntries.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val doctorReportState by viewModel.doctorReportState.collectAsStateWithLifecycle()
    val backupMessage by viewModel.backupMessage.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestorePayload.collectAsStateWithLifecycle()

    var showFormSheet by remember { mutableStateOf(false) }
    var formInitialKind by remember { mutableStateOf(ItemKind.MEDICATION) }
    var formInitialStartDay by remember { mutableLongStateOf(DateTimeUtils.todayEpochDay()) }
    var editingItem by remember { mutableStateOf<MedTaskWithDetails?>(null) }
    var inspectingItemId by remember { mutableStateOf<Long?>(null) }
    var inspectingContextDay by remember { mutableLongStateOf(DateTimeUtils.todayEpochDay()) }
    var showHealthLogSheet by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = PureBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Column(modifier = Modifier.background(PureBlack)) {
                    TopAppBar(
                        modifier = Modifier.testTag("main_top_app_bar"),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GoldCapsuleBadge(size = 24.dp)
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = DisplaySerifFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 19.sp
                                    ),
                                    color = ChampagneGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = PureBlack,
                            titleContentColor = ChampagneGold
                        )
                    )
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = ImperialGold.copy(alpha = 0.28f)
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp
                    ) {
                        APP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.shortLabel
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp
                                        ),
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        softWrap = true,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ChampagneGold,
                                    selectedTextColor = ChampagneGold,
                                    indicatorColor = MutedGoldTint,
                                    unselectedIconColor = MutedAshText,
                                    unselectedTextColor = MutedAshText
                                )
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
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = ObsidianSurface,
                        header = {
                            Box(modifier = Modifier.padding(vertical = 12.dp)) {
                                GoldCapsuleBadge(size = 34.dp)
                            }
                        }
                    ) {
                        APP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.shortLabel
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp
                                        ),
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ChampagneGold,
                                    selectedTextColor = ChampagneGold,
                                    indicatorColor = MutedGoldTint,
                                    unselectedIconColor = MutedAshText,
                                    unselectedTextColor = MutedAshText
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_TODAY
                    ) {
                        composable(ROUTE_TODAY) {
                            TodayScreen(
                                selectedEpochDay = selectedDay,
                                timeline = timeline,
                                adherencePercent = adherencePair.first,
                                takenCount = adherencePair.second.first,
                                totalCount = adherencePair.second.second,
                                alertItems = alertItems,
                                onSelectDay = { viewModel.selectDay(it) },
                                onMarkStatus = { instance, status -> viewModel.markDoseStatus(instance, status) },
                                onUndo = { viewModel.undoDose(it) },
                                onOpenNewForm = {
                                    editingItem = null
                                    formInitialKind = ItemKind.MEDICATION
                                    formInitialStartDay = selectedDay
                                    showFormSheet = true
                                },
                                onOpenDetails = { itemId ->
                                    inspectingContextDay = selectedDay
                                    inspectingItemId = itemId
                                },
                                onRemoveOccurrence = { itemId, epochDay ->
                                    viewModel.removeOccurrenceFromDate(itemId, epochDay)
                                },
                                onDeleteSeries = { itemId ->
                                    viewModel.deleteItem(itemId)
                                },
                                onOpenAlertsTab = { navigateToTab(ROUTE_MEDS_TASKS) }
                            )
                        }

                        composable(ROUTE_MEDS_TASKS) {
                            MedsTasksScreen(
                                items = allItems,
                                dosageChanges = dosageChanges,
                                isLowStock = { viewModel.isLowStock(it) },
                                isExpiringSoon = { viewModel.isExpiringOrEndingSoon(it) },
                                effectiveEndDay = { viewModel.effectiveEndDay(it) },
                                onAddNew = { kind ->
                                    editingItem = null
                                    formInitialKind = kind
                                    formInitialStartDay = DateTimeUtils.todayEpochDay()
                                    showFormSheet = true
                                },
                                onOpenDetails = {
                                    inspectingContextDay = DateTimeUtils.todayEpochDay()
                                    inspectingItemId = it.item.id
                                },
                                onQuickRestock = { id, amt -> viewModel.restockMedication(id, amt) }
                            )
                        }

                        composable(ROUTE_HEALTH_DIARY) {
                            HealthDiaryScreen(
                                entries = healthEntries,
                                usePounds = preferences.usePounds,
                                useMmolL = preferences.useMmolL,
                                onOpenNewEntry = { showHealthLogSheet = true },
                                onDeleteEntry = { viewModel.deleteHealthEntry(it) }
                            )
                        }

                        composable(ROUTE_DOCTOR_SUMMARY) {
                            DoctorSummaryScreen(
                                reportState = doctorReportState,
                                onGenerateReport = { days -> viewModel.generateDoctorReport(days) }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsBackupScreen(
                                preferences = preferences,
                                backupMessage = backupMessage,
                                pendingRestore = pendingRestore,
                                onClearBackupMessage = { viewModel.clearBackupMessage() },
                                onExportBackup = { viewModel.exportBackup(it) },
                                onSelectImportUri = { viewModel.inspectBackupForRestore(it) },
                                onConfirmRestore = { viewModel.confirmRestoreBackup() },
                                onDismissRestore = { viewModel.dismissPendingRestore() },
                                onSetPersistentLockScreen = { viewModel.setPersistentLockScreen(it) },
                                onSetRepeatInterval = { viewModel.setRepeatIntervalMinutes(it) },
                                onSetSound = { viewModel.setSoundEnabled(it) },
                                onSetVibration = { viewModel.setVibrationEnabled(it) },
                                onSetFullScreenAlarm = { viewModel.setFullScreenAlarmEnabled(it) },
                                onSetUsePounds = { viewModel.setUsePounds(it) },
                                onSetUseMmolL = { viewModel.setUseMmolL(it) },
                                onTestAlert = { viewModel.triggerTestLockScreenAlert() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFormSheet) {
        MedTaskFormSheet(
            editingItem = editingItem,
            initialKind = formInitialKind,
            initialStartDateEpochDay = formInitialStartDay,
            onDismiss = {
                showFormSheet = false
                editingItem = null
            },
            onSave = { existingId, name, kind, unit, defaultAmt, instr, notes, schedType, mask, interval, durType, durDays, startDay, endDay, trackStock, stock, threshold, expiry, slots, reason ->
                viewModel.saveMedTask(
                    existingId = existingId,
                    name = name,
                    kind = kind,
                    unit = unit,
                    defaultDosageAmount = defaultAmt,
                    intakeInstructions = instr,
                    notes = notes,
                    scheduleType = schedType,
                    daysOfWeekMask = mask,
                    intervalValue = interval,
                    durationType = durType,
                    durationDays = durDays,
                    startDateEpochDay = startDay,
                    endDateEpochDay = endDay,
                    trackStock = trackStock,
                    stockCount = stock,
                    refillThreshold = threshold,
                    expiryDateEpochDay = expiry,
                    slots = slots,
                    dosageChangeReason = reason
                )
                showFormSheet = false
                editingItem = null
            }
        )
    }

    val inspectedDetails = inspectingItemId?.let { id -> allItems.firstOrNull { it.item.id == id } }
    if (inspectedDetails != null) {
        MedDetailSheet(
            details = inspectedDetails,
            contextEpochDay = inspectingContextDay,
            isLowStock = viewModel.isLowStock(inspectedDetails.item),
            isExpiringSoon = viewModel.isExpiringOrEndingSoon(inspectedDetails.item),
            effectiveEndDay = viewModel.effectiveEndDay(inspectedDetails.item),
            onDismiss = { inspectingItemId = null },
            onEdit = {
                editingItem = inspectedDetails
                formInitialKind = inspectedDetails.item.kind
                formInitialStartDay = inspectedDetails.item.startDateEpochDay
                inspectingItemId = null
                showFormSheet = true
            },
            onRestock = { amt -> viewModel.restockMedication(inspectedDetails.item.id, amt) },
            onToggleActive = { active ->
                viewModel.toggleItemActive(inspectedDetails.item.id, active)
                inspectingItemId = null
            },
            onRemoveOccurrenceOnContextDay = {
                viewModel.removeOccurrenceFromDate(inspectedDetails.item.id, inspectingContextDay)
                inspectingItemId = null
            },
            onDelete = {
                viewModel.deleteItem(inspectedDetails.item.id)
                inspectingItemId = null
            }
        )
    }

    if (showHealthLogSheet) {
        HealthLogSheet(
            usePounds = preferences.usePounds,
            useMmolL = preferences.useMmolL,
            onDismiss = { showHealthLogSheet = false },
            onSave = { entry ->
                viewModel.saveHealthEntry(entry)
                showHealthLogSheet = false
            }
        )
    }
}
