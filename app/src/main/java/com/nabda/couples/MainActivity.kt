package com.nabda.couples

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nabda.couples.data.i18n.LocalAppStrings
import com.nabda.couples.data.i18n.StringsCatalog
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.data.model.PingType
import com.nabda.couples.service.BackgroundSyncService
import com.nabda.couples.ui.NabdaViewModel
import com.nabda.couples.ui.screens.HomeScreen
import com.nabda.couples.ui.screens.MapScreen
import com.nabda.couples.ui.screens.MomentsScreen
import com.nabda.couples.ui.screens.OnboardingScreen
import com.nabda.couples.ui.screens.RemindersScreen
import com.nabda.couples.ui.screens.SettingsScreen
import com.nabda.couples.ui.theme.NabdaTheme
import com.nabda.couples.ui.theme.PlumBackground
import com.nabda.couples.ui.theme.PlumCardElevated
import com.nabda.couples.ui.theme.PlumSurface
import com.nabda.couples.ui.theme.RosePrimary
import com.nabda.couples.ui.theme.RosePrimaryDark
import com.nabda.couples.ui.theme.TextPrimary
import com.nabda.couples.ui.theme.TextSecondary
import com.nabda.couples.util.AppUpdateInfo
import com.nabda.couples.util.BackgroundPowerHelper
import com.nabda.couples.util.InAppUpdater
import kotlinx.coroutines.launch

sealed class NabdaTab(val route: String, val icon: ImageVector) {
    data object Home : NabdaTab("home", Icons.Rounded.Home)
    data object Map : NabdaTab("map", Icons.Rounded.Map)
    data object Reminders : NabdaTab("reminders", Icons.Rounded.Alarm)
    data object Moments : NabdaTab("moments", Icons.Rounded.Favorite)
    data object Settings : NabdaTab("settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )
        setContent {
            NabdaTheme {
                NabdaApp()
            }
        }
    }
}

@Composable
fun NabdaApp(vm: NabdaViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val toastMessage by vm.toastMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val currentLang = AppLanguage.fromCode(state.profile.languageCode)
    val strings = remember(currentLang) { StringsCatalog.forLanguage(currentLang) }
    val layoutDirection = if (currentLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    // Check & re-request ANY missing runtime permissions + check unrestricted battery on resume!
    val lifecycleOwner = LocalLifecycleOwner.current
    var showBatteryDialog by remember { mutableStateOf(false) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    fun requestMissingPermissions() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (needed.isNotEmpty()) {
            permissionsLauncher.launch(needed.toTypedArray())
        }
    }

    DisposableEffect(lifecycleOwner, state.profile.isOnboarded) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshMyStatus()
                requestMissingPermissions()
                if (state.profile.isPairedWithCloud) {
                    BackgroundSyncService.start(context)
                }
                if (state.profile.isOnboarded &&
                    !BackgroundPowerHelper.isIgnoringBatteryOptimizations(context)
                ) {
                    showBatteryDialog = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearToast()
        }
    }

    // Automatic In-App Update Check (fetches dynamic release notes from GitHub Releases, including beta pre-releases!)
    val updateScope = rememberCoroutineScope()
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableFloatStateOf(0f) }
    var updateError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val info = InAppUpdater.checkForUpdate(includePrereleases = true)
        if (info != null) {
            availableUpdate = info
        }
    }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection
    ) {
        // 1. Dynamic Update Dialog (supports BOTH In-App Update AND Download from GitHub!)
        availableUpdate?.let { update ->
            val dynamicMessage = update.localizedNotes(currentLang, strings.updateDefaultMessage)
            AlertDialog(
                onDismissRequest = { if (!isDownloadingUpdate) availableUpdate = null },
                containerColor = PlumSurface,
                title = {
                    Text(
                        text = strings.updateDialogTitle(update.versionName),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = dynamicMessage,
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        if (isDownloadingUpdate) {
                            Spacer(modifier = Modifier.height(14.dp))
                            LinearProgressIndicator(
                                progress = { updateProgress },
                                modifier = Modifier.fillMaxWidth(),
                                color = RosePrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${(updateProgress * 100).toInt()}%",
                                color = RosePrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (updateError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = updateError!!, color = RosePrimary)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Option A: Direct In-App Download & Install
                        Button(
                            enabled = !isDownloadingUpdate,
                            onClick = {
                                isDownloadingUpdate = true
                                updateError = null
                                updateProgress = 0f
                                updateScope.launch {
                                    val file = InAppUpdater.downloadApk(context, update) { p ->
                                        updateProgress = p
                                    }
                                    isDownloadingUpdate = false
                                    if (file != null) {
                                        val started = InAppUpdater.installApk(context, file)
                                        if (started) {
                                            availableUpdate = null
                                        } else {
                                            updateError = strings.updateAllowInstallError
                                        }
                                    } else {
                                        updateError = strings.updateDownloadFailedError
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isDownloadingUpdate) strings.updateDownloadingLabel else strings.updateInAppBtn,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Option B: Download directly from GitHub
                        OutlinedButton(
                            enabled = !isDownloadingUpdate,
                            onClick = { InAppUpdater.openGitHubDownload(context, update) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RosePrimary),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = RosePrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.updateDownloadGithubBtn,
                                color = RosePrimaryDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    if (!isDownloadingUpdate) {
                        TextButton(onClick = { availableUpdate = null }) {
                            Text(strings.cancelBtn, color = TextSecondary)
                        }
                    }
                }
            )
        }

        // 2. Background & Unrestricted Battery Dialog (All phones + Huawei Nova 3i App Launch)
        if (showBatteryDialog && availableUpdate == null && state.profile.isOnboarded) {
            AlertDialog(
                onDismissRequest = { showBatteryDialog = false },
                containerColor = PlumSurface,
                title = {
                    Text(
                        text = strings.bgPermissionDialogTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.bgPermissionDialogBody,
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = strings.bgHuaweiGuideText,
                            color = RosePrimaryDark,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp)
                        )
                    }
                },
                confirmButton = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                showBatteryDialog = false
                                BackgroundPowerHelper.requestUnrestrictedBattery(context)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.bgAllowUnrestrictedBtn, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OutlinedButton(
                                onClick = {
                                    showBatteryDialog = false
                                    BackgroundPowerHelper.openOemBackgroundSettings(context)
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, RosePrimary)
                            ) {
                                Text(strings.bgOpenHuaweiAutoStartBtn, color = RosePrimaryDark, fontSize = 12.sp)
                            }
                            TextButton(onClick = { showBatteryDialog = false }) {
                                Text(strings.bgLaterBtn, color = TextSecondary)
                            }
                        }
                    }
                }
            )
        }

        if (!state.profile.isOnboarded) {
            OnboardingScreen(
                selectedLanguage = currentLang,
                pairCode = state.profile.pairCode,
                onSelectLanguage = vm::setLanguage,
                onSaveIdentity = vm::saveOnboardingIdentity,
                onPairAndFinish = vm::pairAndFinishOnboarding,
                onCopiedToast = { code -> vm.showToast(strings.toastNewCode(code)) }
            )
            return@CompositionLocalProvider
        }

        val navController = rememberNavController()
        val tabs = listOf(
            NabdaTab.Home to strings.tabHome,
            NabdaTab.Map to strings.tabMap,
            NabdaTab.Reminders to strings.tabReminders,
            NabdaTab.Moments to strings.tabMoments,
            NabdaTab.Settings to strings.tabSettings
        )
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: NabdaTab.Home.route

        Scaffold(
            containerColor = PlumBackground,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = PlumCardElevated,
                        contentColor = TextPrimary,
                        actionColor = RosePrimary,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            },
            bottomBar = {
                NavigationBar(containerColor = PlumSurface) {
                    tabs.forEach { (tab, label) ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(NabdaTab.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = RosePrimary,
                                selectedTextColor = RosePrimary,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = RosePrimary.copy(alpha = 0.16f)
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = NabdaTab.Home.route
                ) {
                    composable(NabdaTab.Home.route) {
                        HomeScreen(
                            state = state,
                            onRefreshStatus = vm::refreshMyStatusWithToast,
                            onSelectMood = vm::setMyMood,
                            onSendPing = { vm.sendPing(it) },
                            onSendCustomPing = vm::sendCustomPing,
                            onAddCustomPing = vm::addCustomQuickPing,
                            onDeleteCustomPing = vm::deleteCustomQuickPing,
                            onOpenMap = { navController.navigate(NabdaTab.Map.route) },
                            onOpenReminders = { navController.navigate(NabdaTab.Reminders.route) },
                            onOpenSettings = { navController.navigate(NabdaTab.Settings.route) }
                        )
                    }
                    composable(NabdaTab.Map.route) {
                        MapScreen(
                            state = state,
                            onToggleSharing = vm::setLocationSharing,
                            onUpdateMyLocation = vm::updateMyLocation,
                            onSendArrivedPing = { vm.sendPing(PingType.ARRIVED) },
                            onMessage = vm::showToast
                        )
                    }
                    composable(NabdaTab.Reminders.route) {
                        RemindersScreen(
                            state = state,
                            onAddReminder = vm::addReminder,
                            onToggleReminder = vm::toggleReminder,
                            onDeleteReminder = vm::deleteReminder,
                            onTestNotification = vm::testReminderNotification
                        )
                    }
                    composable(NabdaTab.Moments.route) {
                        MomentsScreen(
                            state = state,
                            onAddNote = vm::addNote,
                            onTogglePin = vm::togglePinNote,
                            onDeleteNote = vm::deleteNote
                        )
                    }
                    composable(NabdaTab.Settings.route) {
                        SettingsScreen(
                            state = state,
                            onSelectLanguage = vm::setLanguage,
                            onUpdateProfile = vm::updateProfile,
                            onUpdateStartDate = vm::updateRelationshipStartDate,
                            onUpdateSettings = vm::updateSettings,
                            onToggleLocationSharing = vm::setLocationSharing,
                            onRegeneratePairCode = vm::regeneratePairCode,
                            onPairWithCloud = vm::pairWithCloud,
                            onCheckForUpdates = {
                                updateScope.launch {
                                    val info = InAppUpdater.checkForUpdate(includePrereleases = true)
                                    if (info != null) {
                                        availableUpdate = info
                                    } else {
                                        vm.showToast(strings.upToDateToast)
                                    }
                                }
                            },
                            onTestNotification = vm::testReminderNotification,
                            onResetAllData = vm::resetAllData
                        )
                    }
                }
            }
        }
    }
}
