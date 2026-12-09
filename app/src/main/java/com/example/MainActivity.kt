package com.example
import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.MedicationRepository
import com.example.data.auth.REQUIRE_EMAIL_VERIFICATION
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOutWithCleanup
import com.example.data.health.HealthConnectStepsManager
import com.example.data.health.StepsConnectionState
import com.example.data.health.StepsDashboardSnapshot
import com.example.model.FamilyMember
import com.example.model.Medicine
import com.example.model.TimeSlot
import com.example.model.isScheduledOnRecurrence
import com.example.model.todayDateKey
import com.example.notifications.AlarmPlaybackService
import com.example.notifications.AlarmScheduleCache
import com.example.notifications.AlarmStateBus
import com.example.notifications.MedicationNotificationHelper
import com.example.notifications.MedicationReminderScheduler
import com.example.ui.components.medtymOutlinedFieldColors
import com.example.ui.screens.AlarmRingtonePickerDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DailySummaryScreen
import com.example.ui.screens.GoogleMedicineAlarmScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MedicineEditorSheet
import com.example.ui.screens.MedicinesScreen
import com.example.ui.screens.MedtymSplashScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.StepsHistoryScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.VerifyEmailScreen
import com.example.ui.theme.MedTimeTheme
import com.example.ui.viewmodel.MedTimeViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Calendar

const val ROUTE_TODAY = "today"
const val ROUTE_TIMETABLE = "timetable"
const val ROUTE_RECORDS = "records"
const val ROUTE_HISTORY = "history"
const val ROUTE_HISTORY_DAILY_BASE = "history_daily"
const val ROUTE_HISTORY_DAILY = "$ROUTE_HISTORY_DAILY_BASE/{dateKey}"
const val ROUTE_STEPS_HISTORY = "steps_history"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopDestinations = listOf(
    NavDestinationItem(
        route = ROUTE_TODAY,
        labelRes = R.string.nav_today,
        selectedIcon = Icons.Filled.Today,
        unselectedIcon = Icons.Outlined.Today,
        testTag = "nav_tab_today"
    ),
    NavDestinationItem(
        route = ROUTE_TIMETABLE,
        labelRes = R.string.nav_medicines,
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_tab_timetable"
    ),
    NavDestinationItem(
        route = ROUTE_RECORDS,
        labelRes = R.string.nav_records,
        selectedIcon = Icons.Filled.MonitorHeart,
        unselectedIcon = Icons.Outlined.MonitorHeart,
        testTag = "nav_tab_records"
    ),
    NavDestinationItem(
        route = ROUTE_HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_history"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        enableEdgeToEdge()

        val firebaseInitError = try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                if (FirebaseApp.initializeApp(this) == null) {
                    "FirebaseApp.initializeApp returned null (google_app_id resource missing for ${BuildConfig.APPLICATION_ID})."
                } else {
                    null
                }
            } else {
                null
            }
        } catch (e: Exception) {
            e.localizedMessage ?: e::class.java.simpleName
        }

        try {
            MedicationNotificationHelper.ensureChannel(this)
            AlarmPlaybackService.ensureAlarmChannel(this)
        } catch (_: Exception) {
        }

        setContent {
            MedTimeTheme {
                if (firebaseInitError != null) {
                    FirebaseConfigErrorScreen(details = firebaseInitError)
                } else {
                    var showStartupSplash by rememberSaveable { mutableStateOf(true) }
                    var isContentReady by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppNavigation(
                            onContentReadyChanged = { ready ->
                                isContentReady = ready
                            }
                        )
                        AnimatedVisibility(
                            visible = showStartupSplash,
                            exit = fadeOut(
                                animationSpec = tween(
                                    durationMillis = 480,
                                    easing = FastOutSlowInEasing
                                )
                            )
                        ) {
                            MedtymSplashScreen(
                                isContentReady = isContentReady,
                                onFinished = { showStartupSplash = false }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FirebaseConfigErrorScreen(details: String? = null) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Firebase Configuration Missing",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "app/google-services.json missing ya invalid hai (${BuildConfig.APPLICATION_ID}). Firebase Console se package name '${BuildConfig.APPLICATION_ID}' ke liye google-services.json add karke dobara APK build karein.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!details.isNullOrBlank()) {
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun AppNavigation(
    onContentReadyChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initResult = remember(context) {
        runCatching {
            val authInstance = Firebase.auth
            val rawDbId = runCatching { context.getString(R.string.firestore_database_id) }
                .getOrDefault("(default)")
                .trim()
            val dbInstance = if (rawDbId.isEmpty() || rawDbId == "(default)") {
                FirebaseFirestore.getInstance()
            } else {
                FirebaseFirestore.getInstance(rawDbId)
            }
            Pair(authInstance, dbInstance)
        }
    }

    val pair = initResult.getOrNull()
    if (pair == null) {
        val initError = initResult.exceptionOrNull()?.let {
            it.localizedMessage ?: it::class.java.simpleName
        }
        LaunchedEffect(Unit) { onContentReadyChanged(true) }
        FirebaseConfigErrorScreen(details = initError)
        return
    }

    val (auth, db) = pair
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    var isEmailVerified by remember(user?.uid) {
        mutableStateOf(!REQUIRE_EMAIL_VERIFICATION || user?.isEmailVerified == true)
    }

    LaunchedEffect(user?.uid) {
        if (user != null) {
            if (!REQUIRE_EMAIL_VERIFICATION) {
                isEmailVerified = true
            } else {
                runCatching { user.reload().await() }
                isEmailVerified = auth.currentUser?.isEmailVerified == true
            }
        } else {
            isEmailVerified = false
        }
    }

    val navStage = when {
        user == null -> 0
        REQUIRE_EMAIL_VERIFICATION && !isEmailVerified -> 1
        else -> 2
    }

    LaunchedEffect(navStage) {
        if (navStage != 2) {
            onContentReadyChanged(true)
        } else {
            onContentReadyChanged(false)
        }
    }

    Crossfade(
        targetState = navStage,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "app_auth_stage_crossfade"
    ) { stage ->
        when (stage) {
            0 -> {
                AuthScreen(
                    db = db,
                    auth = auth,
                    onEmailVerifiedLogin = {
                        isEmailVerified = !REQUIRE_EMAIL_VERIFICATION || auth.currentUser?.isEmailVerified == true
                    }
                )
            }

            1 -> {
                VerifyEmailScreen(
                    email = user?.email.orEmpty(),
                    auth = auth,
                    onEmailVerified = {
                        isEmailVerified = auth.currentUser?.isEmailVerified == true
                    },
                    onSignOut = {
                        signOutWithCleanup(
                            appContext = context.applicationContext,
                            auth = auth,
                            scope = scope
                        )
                    }
                )
            }

            else -> {
                val activeUser = user ?: return@Crossfade
                key(activeUser.uid) {
                    MedTimeMainApp(
                        currentUser = activeUser,
                        db = db,
                        onDashboardReadyChanged = onContentReadyChanged,
                        onSignOut = {
                            signOutWithCleanup(
                                appContext = context.applicationContext,
                                auth = auth,
                                scope = scope
                            )
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedTimeMainApp(
    currentUser: FirebaseUser,
    db: FirebaseFirestore,
    onDashboardReadyChanged: (Boolean) -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: MedTimeViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                MedTimeViewModel(
                    repository = MedicationRepository(db),
                    currentUserId = currentUser.uid,
                    currentUserEmail = currentUser.email.orEmpty(),
                    currentUserDisplayName = currentUser.displayName.orEmpty(),
                    onAlarmsSync = { meds, memberNames ->
                        MedicationReminderScheduler.syncAllAlarms(app, meds, memberNames)
                    }
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val activeAlarm by AlarmStateBus.activeAlarm.collectAsStateWithLifecycle()

    LaunchedEffect(dashboardState) {
        onDashboardReadyChanged(dashboardState !is UiState.Loading)
    }

    val latestDashboardData by rememberUpdatedState((dashboardState as? UiState.Success)?.data)
    val hasDashboardSuccess = latestDashboardData != null

    // Foreground in-app exact minute watcher so Google-style alarm rings immediately inside the app
    LaunchedEffect(hasDashboardSuccess) {
        if (!hasDashboardSuccess) return@LaunchedEffect
        while (true) {
            val data = latestDashboardData
            if (data != null) {
                val nowCal = Calendar.getInstance()
                val nowHour = nowCal.get(Calendar.HOUR_OF_DAY)
                val nowMinute = nowCal.get(Calendar.MINUTE)
                val todayKey = todayDateKey(nowCal)
                val loggedKeys = data.doseLogs
                    .filter { it.dateKey == todayKey }
                    .mapTo(HashSet()) { "${it.slot}_${it.medicineId}" }

                // Check active member's todayDoses first, then all cached family medicines
                val matchingDose = data.todayDoses.firstOrNull { dose ->
                    !dose.isTaken &&
                        !dose.isSkipped &&
                        dose.hour == nowHour &&
                        dose.minute == nowMinute &&
                        "${dose.slot.name}_${dose.medicine.id}" !in loggedKeys
                }
                if (matchingDose != null) {
                    AlarmPlaybackService.startAlarm(
                        context = context,
                        medicineId = matchingDose.medicine.id,
                        memberName = matchingDose.memberName,
                        medicineName = matchingDose.medicine.name,
                        power = matchingDose.medicine.power,
                        dosage = matchingDose.medicine.dosage,
                        formLabel = matchingDose.medicine.formDisplayName(),
                        mealRelation = matchingDose.medicine.mealRelationFor(matchingDose.slot),
                        slot = matchingDose.slot,
                        hour = matchingDose.hour,
                        minute = matchingDose.minute
                    )
                } else {
                    val cachedMatch = withContext(Dispatchers.IO) {
                        runCatching {
                            AlarmScheduleCache.getEntries(context).firstOrNull { entry ->
                                entry.hour == nowHour &&
                                    entry.minute == nowMinute &&
                                    isScheduledOnRecurrence(todayKey, entry.recurrenceRule()) &&
                                    "${entry.slot.name}_${entry.medicineId}" !in loggedKeys
                            }
                        }.getOrNull()
                    }
                    if (cachedMatch != null) {
                        AlarmPlaybackService.startAlarm(
                            context = context,
                            medicineId = cachedMatch.medicineId,
                            memberName = cachedMatch.memberName,
                            medicineName = cachedMatch.medicineName,
                            power = cachedMatch.power,
                            dosage = cachedMatch.dosage,
                            formLabel = cachedMatch.formLabel,
                            mealRelation = cachedMatch.mealRelation,
                            slot = cachedMatch.slot,
                            hour = cachedMatch.hour,
                            minute = cachedMatch.minute
                        )
                    }
                }
            }
            delay(3_000L)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var hasNotificationPermission by remember {
        mutableStateOf(MedicationNotificationHelper.hasNotificationPermission(context))
    }
    var canScheduleExactAlarms by remember {
        mutableStateOf(MedicationReminderScheduler.canScheduleExactAlarms(context))
    }
    var stepsSnapshot by remember { mutableStateOf(StepsDashboardSnapshot()) }
    var stepsRefreshNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(stepsRefreshNonce) {
        stepsSnapshot = HealthConnectStepsManager.loadDashboardSnapshot(context)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = MedicationNotificationHelper.hasNotificationPermission(context)
                canScheduleExactAlarms = MedicationReminderScheduler.canScheduleExactAlarms(context)
                stepsRefreshNonce += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val installHealthConnect: () -> Unit = {
        if (!HealthConnectStepsManager.openHealthConnectPlayStore(context)) {
            scope.launch {
                snackbarHostState.showSnackbar("Open Google Play Store to install or update Health Connect.")
            }
        }
    }

    val healthConnectPermissionLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectStepsManager.createPermissionContract()
    ) { granted ->
        stepsRefreshNonce += 1
        scope.launch {
            if (granted.containsAll(HealthConnectStepsManager.READ_STEPS_PERMISSIONS)) {
                snackbarHostState.showSnackbar("Connected to Google Health Connect!")
            } else {
                snackbarHostState.showSnackbar("Grant Health Connect permissions to sync activity.")
            }
        }
    }

    val requestHealthConnectPermission: () -> Unit = {
        when (HealthConnectStepsManager.checkSdkState(context)) {
            StepsConnectionState.PROVIDER_UPDATE_REQUIRED -> installHealthConnect()
            StepsConnectionState.SDK_UNAVAILABLE -> {
                scope.launch {
                    snackbarHostState.showSnackbar("Health Connect is unavailable on this Android version/device.")
                }
            }
            else -> {
                try {
                    healthConnectPermissionLauncher.launch(HealthConnectStepsManager.READ_FITNESS_PERMISSIONS)
                } catch (e: Exception) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Could not open Health Connect permission prompt.")
                    }
                }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Medicine alert notifications enabled!"
                else "Notifications are off. Enable them in Settings to receive dose alerts."
            )
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            hasNotificationPermission = true
        }
    }

    var promptedNotifOnce by rememberSaveable(currentUser.uid) { mutableStateOf(false) }
    LaunchedEffect(hasDashboardSuccess, hasNotificationPermission) {
        if (
            hasDashboardSuccess &&
            !hasNotificationPermission &&
            !promptedNotifOnce &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            promptedNotifOnce = true
            requestNotificationPermission()
        }
    }

    val requestExactAlarmPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("Open device settings to allow exact alarms.")
                }
            }
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_TODAY

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingMedicine by remember { mutableStateOf<Medicine?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showRingtoneDialog by remember { mutableStateOf(false) }
    var profileMenuExpanded by remember { mutableStateOf(false) }
    var memberDropdownExpanded by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<FamilyMember?>(null) }
    var deletingMember by remember { mutableStateOf<FamilyMember?>(null) }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                ),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_medtime_foreground),
                                    contentDescription = "Medtym app logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        val successData = (dashboardState as? UiState.Success)?.data
                        val fullName = remember(successData?.userProfile, currentUser) {
                            val profile = successData?.userProfile
                            val combined = listOfNotNull(
                                profile?.firstName?.trim()?.takeIf { it.isNotEmpty() },
                                profile?.lastName?.trim()?.takeIf { it.isNotEmpty() }
                            ).joinToString(" ")
                            when {
                                combined.isNotEmpty() -> combined
                                !profile?.displayName.isNullOrBlank() &&
                                    !profile?.displayName.equals("Patient", ignoreCase = true) ->
                                    profile!!.displayName.trim()
                                !currentUser.displayName.isNullOrBlank() -> currentUser.displayName!!.trim()
                                !profile?.username.isNullOrBlank() -> profile!!.username.trim()
                                else -> currentUser.email?.substringBefore("@").orEmpty().ifBlank { "User" }
                            }
                        }
                        val initials = remember(fullName) {
                            computeUserInitials(fullName)
                        }
                        val accountHandle = remember(successData?.userProfile, currentUser) {
                            val username = successData?.userProfile?.username.orEmpty().trim()
                            val email = successData?.userProfile?.email.orEmpty().ifBlank {
                                currentUser.email.orEmpty()
                            }.trim()
                            when {
                                username.isNotEmpty() && email.isNotEmpty() -> "@$username • $email"
                                username.isNotEmpty() -> "@$username"
                                email.isNotEmpty() -> email
                                else -> "Signed in"
                            }
                        }
                        val activeLabel = if (successData == null) {
                            "Self"
                        } else if (successData.selectedMemberId == FamilyMember.ALL_ID) {
                            "All Family"
                        } else {
                            successData.selectedMember?.name ?: "Self"
                        }

                        Box(modifier = Modifier.padding(end = 8.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        memberDropdownExpanded = false
                                        profileMenuExpanded = true
                                    }
                                    .testTag("user_avatar_menu_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    border = BorderStroke(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = initials,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }

                            DropdownMenu(
                                expanded = profileMenuExpanded,
                                onDismissRequest = {
                                    profileMenuExpanded = false
                                    memberDropdownExpanded = false
                                },
                                modifier = Modifier.widthIn(min = 264.dp, max = 312.dp)
                            ) {
                                // 1. Basic User Info Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = initials,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = accountHandle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (successData != null) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                    )

                                    // 2. Expandable User Drop Down (Self, Mom, Dad, All Family, Add)
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = "User",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = activeLabel,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (successData.selectedMemberId == FamilyMember.ALL_ID) {
                                                    Icons.Filled.Groups
                                                } else {
                                                    Icons.Filled.Person
                                                },
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = if (memberDropdownExpanded) {
                                                    Icons.Filled.KeyboardArrowUp
                                                } else {
                                                    Icons.Filled.KeyboardArrowDown
                                                },
                                                contentDescription = if (memberDropdownExpanded) {
                                                    "Collapse family members"
                                                } else {
                                                    "Expand family members"
                                                },
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        onClick = { memberDropdownExpanded = !memberDropdownExpanded },
                                        modifier = Modifier.testTag("profile_switcher_dropdown")
                                    )

                                    AnimatedVisibility(visible = memberDropdownExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                                )
                                                .padding(start = 12.dp)
                                        ) {
                                            successData.familyMembers.forEach { member ->
                                                val isSelected = successData.selectedMemberId == member.id
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = member.name,
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Filled.Person,
                                                            contentDescription = null,
                                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    },
                                                    trailingIcon = {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            if (isSelected) {
                                                                Icon(
                                                                    imageVector = Icons.Filled.Check,
                                                                    contentDescription = "Selected",
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                            }
                                                            IconButton(
                                                                onClick = {
                                                                    profileMenuExpanded = false
                                                                    memberDropdownExpanded = false
                                                                    editingMember = member
                                                                },
                                                                modifier = Modifier
                                                                    .size(32.dp)
                                                                    .testTag("edit_member_${member.id}")
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Filled.Edit,
                                                                    contentDescription = "Edit ${member.name}",
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                            if (successData.familyMembers.size > 1) {
                                                                IconButton(
                                                                    onClick = {
                                                                        profileMenuExpanded = false
                                                                        memberDropdownExpanded = false
                                                                        deletingMember = member
                                                                    },
                                                                    modifier = Modifier
                                                                        .size(32.dp)
                                                                        .testTag("delete_member_${member.id}")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Filled.DeleteOutline,
                                                                        contentDescription = "Remove ${member.name}",
                                                                        tint = MaterialTheme.colorScheme.error,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onClick = {
                                                        viewModel.selectMember(member.id)
                                                        profileMenuExpanded = false
                                                        memberDropdownExpanded = false
                                                    },
                                                    modifier = Modifier.testTag("profile_option_${member.id}")
                                                )
                                            }
                                            val isAllSelected = successData.selectedMemberId == FamilyMember.ALL_ID
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "All Family",
                                                        fontWeight = if (isAllSelected) FontWeight.SemiBold else FontWeight.Normal
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Filled.Groups,
                                                        contentDescription = null,
                                                        tint = if (isAllSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                trailingIcon = if (isAllSelected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = "Selected",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else null,
                                                onClick = {
                                                    viewModel.selectMember(FamilyMember.ALL_ID)
                                                    profileMenuExpanded = false
                                                    memberDropdownExpanded = false
                                                },
                                                modifier = Modifier.testTag("profile_option_all_family")
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Add Family Member",
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Filled.PersonAdd,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                onClick = {
                                                    profileMenuExpanded = false
                                                    memberDropdownExpanded = false
                                                    showAddMemberDialog = true
                                                },
                                                modifier = Modifier.testTag("profile_option_add_member")
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                )

                                // 3. Profile (opens full locked Profile form with per-field edit + frozen Save)
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = "Profile",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "View & edit personal details",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.AccountCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    onClick = {
                                        profileMenuExpanded = false
                                        memberDropdownExpanded = false
                                        showSettingsDialog = true
                                    },
                                    modifier = Modifier.testTag("open_settings_button")
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                )

                                // 4. Logout button at bottom of Profile menu
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Logout",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    onClick = {
                                        profileMenuExpanded = false
                                        memberDropdownExpanded = false
                                        onSignOut()
                                    },
                                    modifier = Modifier.testTag("menu_logout_button")
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                val isHistorySection = currentRoute == ROUTE_HISTORY ||
                    currentRoute.startsWith(ROUTE_HISTORY_DAILY_BASE)
                if (!useNavigationRail) {
                    NavigationBar(
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = if (dest.route == ROUTE_HISTORY) {
                                isHistorySection
                            } else {
                                currentRoute == dest.route
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                val showMedicineFab = currentRoute == ROUTE_TODAY || currentRoute == ROUTE_TIMETABLE
                if (showMedicineFab) {
                    FloatingActionButton(
                        onClick = {
                            editingMedicine = null
                            showEditorSheet = true
                        },
                        shape = CircleShape,
                        containerColor = Color(0xFFE53935),
                        contentColor = Color.White,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                        modifier = Modifier.testTag("fab_add_medicine")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add Medicine",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    val isHistorySection = currentRoute == ROUTE_HISTORY ||
                        currentRoute.startsWith(ROUTE_HISTORY_DAILY_BASE)
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(modifier = Modifier.size(12.dp))
                        TopDestinations.forEach { dest ->
                            val selected = if (dest.route == ROUTE_HISTORY) {
                                isHistorySection
                            } else {
                                currentRoute == dest.route
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                        val stateKind = when (dashboardState) {
                            is UiState.Loading -> 0
                            is UiState.Error -> 1
                            is UiState.Success -> 2
                        }
                        Crossfade(
                            targetState = stateKind,
                            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                            label = "dashboard_state_crossfade"
                        ) { kind ->
                            when (kind) {
                                0 -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.size(12.dp))
                                            Text(
                                                text = "Loading your medicine timetable...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                1 -> {
                                    val errorMessage = (dashboardState as? UiState.Error)?.message
                                        ?: "Something went wrong."
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = "Unable to load timetable",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            Text(
                                                text = errorMessage,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                else -> {
                                    val data = (dashboardState as? UiState.Success)?.data
                                    if (data != null) {
                                        NavHost(
                                            navController = navController,
                                            startDestination = ROUTE_TODAY,
                                            enterTransition = {
                                                fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing))
                                            },
                                            exitTransition = {
                                                fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
                                            },
                                            popEnterTransition = {
                                                fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing))
                                            },
                                            popExitTransition = {
                                                fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                    composable(ROUTE_TODAY) {
                                        TodayScreen(
                                            state = data,
                                            stepsState = stepsSnapshot,
                                            hasNotificationPermission = hasNotificationPermission,
                                            canScheduleExactAlarms = canScheduleExactAlarms,
                                            onRequestNotificationPermission = requestNotificationPermission,
                                            onRequestExactAlarmPermission = requestExactAlarmPermission,
                                            onConnectHealthConnect = requestHealthConnectPermission,
                                            onInstallHealthConnect = installHealthConnect,
                                            onRefreshSteps = { stepsRefreshNonce += 1 },
                                            onOpenStepsHistory = {
                                                navController.navigate(ROUTE_STEPS_HISTORY) {
                                                    launchSingleTop = true
                                                }
                                            },
                                            onSelectFilter = viewModel::setDoseFilter,
                                            onToggleTillNowOnly = viewModel::setShowTillNowOnly,
                                            onToggleDoseTaken = viewModel::toggleDoseTaken,
                                            onMarkDoseSkipped = viewModel::markDoseSkipped,
                                            onEditMedicine = { med ->
                                                editingMedicine = med
                                                showEditorSheet = true
                                            },
                                            onOpenHistory = { navigateToTab(ROUTE_HISTORY) }
                                        )
                                    }
                                    composable(ROUTE_STEPS_HISTORY) {
                                        StepsHistoryScreen(
                                            stepsState = stepsSnapshot,
                                            refreshNonce = stepsRefreshNonce,
                                            onBack = { navController.popBackStack() },
                                            onConnectHealthConnect = requestHealthConnectPermission,
                                            onInstallHealthConnect = installHealthConnect,
                                            onOpenHealthConnectSettings = {
                                                if (!HealthConnectStepsManager.openHealthConnectSettings(context)) {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar("Open Android Settings -> Health Connect to manage access.")
                                                    }
                                                }
                                            },
                                            onUpdateDailyGoal = { newGoal ->
                                                HealthConnectStepsManager.saveDailyGoal(context, newGoal)
                                                stepsRefreshNonce += 1
                                            },
                                            onRefreshDashboard = { stepsRefreshNonce += 1 }
                                        )
                                    }
                                    composable(ROUTE_TIMETABLE) {
                                        val isAllMembers = data.selectedMemberId == FamilyMember.ALL_ID
                                        MedicinesScreen(
                                            medicines = data.medicines,
                                            memberNamesById = data.memberNamesById,
                                            showMemberBadge = isAllMembers,
                                            activeMemberLabel = if (isAllMembers) "All Family" else (data.selectedMember?.name ?: "Self"),
                                            isSaving = isSaving,
                                            onAddMedicine = {
                                                editingMedicine = null
                                                showEditorSheet = true
                                            },
                                            onEditMedicine = { med ->
                                                editingMedicine = med
                                                showEditorSheet = true
                                            },
                                            onToggleActive = viewModel::toggleMedicineActive,
                                            onDeleteMedicine = viewModel::deleteMedicine,
                                            onUpdateRecurrence = { med, rule ->
                                                viewModel.updateMedicineRecurrence(med.id, rule)
                                            },
                                            onTestNotification = { med ->
                                                val previewSlot = med.enabledSlots().firstOrNull() ?: TimeSlot.MORNING
                                                val memberName = data.memberNamesById[med.memberId] ?: "Self"
                                                AlarmPlaybackService.startAlarm(
                                                    context = context,
                                                    medicineId = med.id,
                                                    memberName = memberName,
                                                    medicineName = med.name,
                                                    power = med.power,
                                                    dosage = med.dosage,
                                                    formLabel = med.formDisplayName(),
                                                    mealRelation = med.mealRelationFor(previewSlot),
                                                    slot = previewSlot,
                                                    hour = med.hourFor(previewSlot),
                                                    minute = med.minuteFor(previewSlot),
                                                    isTestPreview = true
                                                )
                                            },
                                            onOpenRingtoneSettings = {
                                                showRingtoneDialog = true
                                            }
                                        )
                                    }
                                    composable(ROUTE_RECORDS) {
                                        val isAllMembers = data.selectedMemberId == FamilyMember.ALL_ID
                                        val defaultRecordMemberId = if (isAllMembers) {
                                            FamilyMember.SELF_ID
                                        } else {
                                            data.selectedMemberId
                                        }
                                        RecordsScreen(
                                            records = data.healthRecords,
                                            familyMembers = data.familyMembers,
                                            memberNamesById = data.memberNamesById,
                                            defaultMemberId = defaultRecordMemberId,
                                            showMemberBadge = isAllMembers,
                                            activeMemberLabel = if (isAllMembers) "All Family" else (data.selectedMember?.name ?: "Self"),
                                            isSaving = isSaving,
                                            onSaveRecord = viewModel::saveHealthRecord,
                                            onDeleteRecord = viewModel::deleteHealthRecord
                                        )
                                    }
                                    composable(ROUTE_HISTORY) {
                                        HistoryScreen(
                                            medicines = data.medicines,
                                            doseLogs = data.doseLogs,
                                            memberNamesById = data.memberNamesById,
                                            onOpenDailySummary = { dateKey ->
                                                navController.navigate("$ROUTE_HISTORY_DAILY_BASE/$dateKey")
                                            }
                                        )
                                    }
                                    composable(
                                        route = ROUTE_HISTORY_DAILY,
                                        arguments = listOf(navArgument("dateKey") { type = NavType.StringType })
                                    ) { entry ->
                                        val dateKey = entry.arguments?.getString("dateKey")
                                            .orEmpty()
                                            .ifBlank { todayDateKey() }
                                        DailySummaryScreen(
                                            dateKey = dateKey,
                                            medicines = data.medicines,
                                            doseLogs = data.doseLogs,
                                            memberNamesById = data.memberNamesById,
                                            showMemberBadge = data.selectedMemberId == FamilyMember.ALL_ID,
                                            onBack = { navController.popBackStack() },
                                            onSelectDate = { nextDateKey ->
                                                navController.navigate("$ROUTE_HISTORY_DAILY_BASE/$nextDateKey") {
                                                    popUpTo("$ROUTE_HISTORY_DAILY_BASE/$dateKey") {
                                                        inclusive = true
                                                    }
                                                    launchSingleTop = true
                                                }
                                            }
                                        )
                                    }
                                }

                                if (showEditorSheet) {
                                    val defaultEditorMemberId = if (data.selectedMemberId == FamilyMember.ALL_ID) {
                                        FamilyMember.SELF_ID
                                    } else {
                                        data.selectedMemberId
                                    }
                                    MedicineEditorSheet(
                                        existingMedicine = editingMedicine,
                                        userProfile = data.userProfile,
                                        familyMembers = data.familyMembers,
                                        defaultMemberId = defaultEditorMemberId,
                                        isSaving = isSaving,
                                        onDismiss = {
                                            showEditorSheet = false
                                            editingMedicine = null
                                        },
                                        onSave = { id, input ->
                                            viewModel.saveMedicine(id, input) {
                                                showEditorSheet = false
                                                editingMedicine = null
                                                if (!hasNotificationPermission) {
                                                    requestNotificationPermission()
                                                }
                                            }
                                        }
                                    )
                                }

                                if (showAddMemberDialog) {
                                    AddFamilyMemberDialog(
                                        isSaving = isSaving,
                                        onDismiss = { showAddMemberDialog = false },
                                        onAdd = { memberName, relation ->
                                            viewModel.addFamilyMember(memberName, relation) {
                                                showAddMemberDialog = false
                                            }
                                        }
                                    )
                                }

                                editingMember?.let { memberToEdit ->
                                    EditFamilyMemberDialog(
                                        member = memberToEdit,
                                        isSaving = isSaving,
                                        onDismiss = { editingMember = null },
                                        onSave = { updatedName ->
                                            viewModel.renameFamilyMember(memberToEdit.id, updatedName) {
                                                editingMember = null
                                            }
                                        }
                                    )
                                }

                                deletingMember?.let { memberToDelete ->
                                    AlertDialog(
                                        onDismissRequest = { deletingMember = null },
                                        title = { Text("Remove ${memberToDelete.name}?") },
                                        text = {
                                            Text(
                                                "All medicines, alert times, and dose history saved under ${memberToDelete.name} will also be permanently deleted."
                                            )
                                        },
                                        confirmButton = {
                                            TextButton(
                                                onClick = {
                                                    viewModel.deleteFamilyMember(memberToDelete.id) {
                                                        deletingMember = null
                                                    }
                                                },
                                                modifier = Modifier.testTag("confirm_delete_member_button")
                                            ) {
                                                Text("Remove", color = MaterialTheme.colorScheme.error)
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { deletingMember = null }) {
                                                Text("Cancel")
                                            }
                                        }
                                    )
                                }

                                if (showSettingsDialog) {
                                    SettingsDialog(
                                        userProfile = data.userProfile,
                                        accountUsername = data.userProfile.username,
                                        accountEmail = data.userProfile.email,
                                        hasNotificationPermission = hasNotificationPermission,
                                        canScheduleExactAlarms = canScheduleExactAlarms,
                                        isSaving = isSaving,
                                        onDismiss = { showSettingsDialog = false },
                                        onSaveSettings = { name, first, last, gen, birthDate, st, cty, ph, mH, mM, aH, aM, eH, eM, nH, nM ->
                                            viewModel.updateProfileAndDefaults(
                                                displayName = name,
                                                firstName = first,
                                                lastName = last,
                                                gender = gen,
                                                dob = birthDate,
                                                state = st,
                                                city = cty,
                                                phone = ph,
                                                morningHour = mH,
                                                morningMinute = mM,
                                                afternoonHour = aH,
                                                afternoonMinute = aM,
                                                eveningHour = eH,
                                                eveningMinute = eM,
                                                nightHour = nH,
                                                nightMinute = nM
                                            ) {
                                                showSettingsDialog = false
                                            }
                                        },
                                        onRequestNotificationPermission = requestNotificationPermission,
                                        onRequestExactAlarmPermission = requestExactAlarmPermission
                                    )
                                }

                                if (showRingtoneDialog) {
                                    AlarmRingtonePickerDialog(
                                        onDismiss = { showRingtoneDialog = false },
                                        onRingtoneSelected = { chosen ->
                                            showRingtoneDialog = false
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "Alarm ringtone set to ${chosen.title}"
                                                )
                                            }
                                        }
                                    )
                                }
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        // Full-screen in-app Google Alarm overlay whenever a scheduled or test alarm rings
        AnimatedVisibility(
            visible = activeAlarm != null,
            enter = fadeIn(animationSpec = tween(220)),
            exit = fadeOut(animationSpec = tween(220))
        ) {
            val ringingAlarm = activeAlarm
            if (ringingAlarm != null) {
                GoogleMedicineAlarmScreen(
                    alarm = ringingAlarm,
                    onMarkTaken = {
                        AlarmPlaybackService.stopMarkTaken(context, ringingAlarm)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (ringingAlarm.isTestPreview) "Test alarm stopped"
                                else "Marked ${ringingAlarm.medicineName} as taken"
                            )
                        }
                    },
                    onSnooze = {
                        AlarmPlaybackService.stopSnooze(context, ringingAlarm, 10)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Snoozed ${ringingAlarm.medicineName} for 10 minutes"
                            )
                        }
                    },
                    onDismiss = {
                        AlarmPlaybackService.stopDismiss(context, ringingAlarm)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddFamilyMemberDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onAdd: (name: String, relation: String) -> Unit
) {
    var memberName by remember { mutableStateOf("") }
    var selectedRelation by remember { mutableStateOf("Family") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val quickPresets = listOf("Child", "Spouse", "Grandma", "Grandpa", "Brother", "Sister")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Family Member") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Track and schedule medicines separately for another family member.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = memberName,
                    onValueChange = {
                        if (it.length <= 24) memberName = it
                        errorMessage = null
                    },
                    label = { Text("Member Name") },
                    placeholder = { Text("e.g., Aarav, Grandma, Papa") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = medtymOutlinedFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_member_name_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPresets.forEach { preset ->
                        FilterChip(
                            selected = memberName.equals(preset, ignoreCase = true),
                            onClick = {
                                memberName = preset
                                selectedRelation = preset
                                errorMessage = null
                            },
                            label = { Text(preset) }
                        )
                    }
                }
                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = memberName.trim()
                    if (trimmed.isEmpty()) {
                        errorMessage = "Please enter a name."
                    } else {
                        onAdd(trimmed, selectedRelation)
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("confirm_add_member_button")
            ) {
                Text(if (isSaving) "Adding..." else "Add Member")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun EditFamilyMemberDialog(
    member: FamilyMember,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val initialInput = if (member.id == FamilyMember.SELF_ID && member.name.equals("Self", ignoreCase = true)) {
        ""
    } else {
        member.name
    }
    var memberName by remember(member) { mutableStateOf(initialInput) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (member.id == FamilyMember.SELF_ID) "Edit Your Name"
                else "Edit ${member.name}"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (member.id == FamilyMember.SELF_ID) {
                        "Set your name so your daily greeting feels personal (e.g., Good Evening, Khushi)."
                    } else {
                        "Update this family member's display name across schedules, alerts, and history."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = memberName,
                    onValueChange = {
                        if (it.length <= 24) memberName = it
                        errorMessage = null
                    },
                    label = { Text("Display Name") },
                    placeholder = {
                        Text(
                            if (member.id == FamilyMember.SELF_ID) "e.g., Ashish, Khushi"
                            else "e.g., Mummy, Papa, Aarav"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = medtymOutlinedFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_member_name_input")
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = memberName.trim()
                    if (trimmed.isEmpty()) {
                        errorMessage = "Please enter a name."
                    } else {
                        onSave(trimmed)
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("confirm_edit_member_button")
            ) {
                Text(if (isSaving) "Saving..." else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun computeUserInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "U"
        parts.size == 1 -> parts.first().take(1).uppercase()
        else -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
    }
}
