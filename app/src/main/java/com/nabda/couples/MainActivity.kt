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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
import com.nabda.couples.ui.theme.TextPrimary
import com.nabda.couples.ui.theme.TextSecondary
import com.nabda.couples.util.AppUpdateInfo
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

    // Check & re-request ANY missing runtime permissions EVERY time the app opens/resumes!
    val lifecycleOwner = LocalLifecycleOwner.current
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

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshMyStatus()
                requestMissingPermissions()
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

    // Automatic In-App Update Check (GitHub Releases — downloads & installs directly inside app)
    val updateScope = rememberCoroutineScope()
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableFloatStateOf(0f) }
    var updateError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val info = InAppUpdater.checkForUpdate()
        if (info != null) {
            availableUpdate = info
        }
    }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection
    ) {
        availableUpdate?.let { update ->
            AlertDialog(
                onDismissRequest = { if (!isDownloadingUpdate) availableUpdate = null },
                containerColor = PlumSurface,
                title = {
                    Text(
                        text = when (currentLang) {
                            AppLanguage.EN -> "Update Available (v${update.versionName})"
                            AppLanguage.ID -> "Update Baru (v${update.versionName})"
                            else -> "يتوفر تحديث جديد (v${update.versionName})"
                        }
                    )
                },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = update.releaseNotes.ifBlank {
                                when (currentLang) {
                                    AppLanguage.EN -> "A newer version is ready to download and install right inside the app."
                                    AppLanguage.ID -> "Versi terbaru siap diunduh dan dipasang langsung dari aplikasi."
                                    else -> "نسخة أحدث جاهزة للتحميل والتثبيت مباشرة من داخل التطبيق."
                                }
                            },
                            color = TextSecondary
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
                                color = RosePrimary
                            )
                        }
                        if (updateError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = updateError!!, color = RosePrimary)
                        }
                    }
                },
                confirmButton = {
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
                                        updateError = when (currentLang) {
                                            AppLanguage.EN -> "Allow app installs, then tap Update again."
                                            AppLanguage.ID -> "Izinkan instalasi lalu tap Update lagi."
                                            else -> "اسمح بالتثبيت من هذا التطبيق ثم اضغط تحديث مجدداً."
                                        }
                                    }
                                } else {
                                    updateError = when (currentLang) {
                                        AppLanguage.EN -> "Download failed. Check your connection."
                                        AppLanguage.ID -> "Gagal mengunduh. Cek koneksi kamu."
                                        else -> "تعذر التحميل. تأكد من اتصال الإنترنت."
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                    ) {
                        Text(
                            text = if (isDownloadingUpdate) {
                                when (currentLang) {
                                    AppLanguage.EN -> "Downloading..."
                                    AppLanguage.ID -> "Mengunduh..."
                                    else -> "جاري التحميل..."
                                }
                            } else {
                                when (currentLang) {
                                    AppLanguage.EN -> "Update Now"
                                    AppLanguage.ID -> "Update Sekarang"
                                    else -> "تحديث الآن"
                                }
                            }
                        )
                    }
                },
                dismissButton = {
                    if (!isDownloadingUpdate) {
                        TextButton(onClick = { availableUpdate = null }) {
                            Text(strings.cancelBtn)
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
                            onRefreshStatus = vm::refreshMyStatus,
                            onSelectMood = vm::setMyMood,
                            onSendPing = { vm.sendPing(it) },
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
                                    val info = InAppUpdater.checkForUpdate()
                                    if (info != null) {
                                        availableUpdate = info
                                    } else {
                                        vm.showToast(
                                            when (currentLang) {
                                                AppLanguage.EN -> "You're on the latest version!"
                                                AppLanguage.ID -> "Sudah versi terbaru!"
                                                else -> "أنت على أحدث إصدار!"
                                            }
                                        )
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
