package com.example.tok9771

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.lifecycleScope
import com.example.tok9771.ui.ActivityScreen
import com.example.tok9771.ui.BrandBar
import com.example.tok9771.ui.FuturisticBackground
import com.example.tok9771.ui.HomeScreen
import com.example.tok9771.ui.NavTab
import com.example.tok9771.ui.NeonBottomBar
import com.example.tok9771.ui.OnboardingScreen
import com.example.tok9771.ui.SettingsScreen
import com.example.tok9771.ui.TokTheme
import com.example.tok9771.ui.UpdateBanner
import com.example.tok9771.ui.UpdateScreen
import com.example.tok9771.ui.hasPermission
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Leaving the splash theme before the window is created reveals the app UI.
        setTheme(R.style.TokTheme)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            )
        )
        Notifier.ensureChannels(this)
        setContent {
            TokTheme {
                FuturisticBackground {
                    TokApp()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Rebuild alarms whenever the app comes to the foreground (settings may have changed).
        Scheduler.reschedule(this)

        UpdateHub.restore(this)
        UpdateHub.syncWithInstalled(this)
        // Finish an install automatically after the user grants "install unknown apps".
        UpdateInstaller.onReturnToApp(this)

        if (Prefs.isOnboardingDone(this) && UpdateHub.shouldAutoCheck(this)) {
            lifecycleScope.launch {
                runCatching { UpdateHub.check(this@MainActivity, announce = false) }
            }
        }
    }
}

@Composable
private fun TokApp() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var onboardingDone by remember { mutableStateOf(Prefs.isOnboardingDone(context)) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Restore the persisted update state; onResume performs the throttled channel check.
    remember { UpdateHub.restore(context) }
    // Keep checking while the app stays open, so a release published during the day shows up.
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(15L * 60L * 1000L)
            if (Prefs.isOnboardingDone(context) && UpdateHub.shouldAutoCheck(context)) {
                runCatching { UpdateHub.check(context, announce = false) }
            }
        }
    }

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.RECEIVE_SMS)
            add(Manifest.permission.READ_SMS)
            add(Manifest.permission.SEND_SMS)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray()
    }

    // Holds the next permission request; null when there is nothing to ask for.
    var pendingPermissions by remember { mutableStateOf<Array<String>?>(null) }

    fun requestMissingPermissions() {
        val missing = requiredPermissions.filter { !hasPermission(context, it) }
        if (missing.isNotEmpty()) {
            pendingPermissions = missing.toTypedArray()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        Prefs.addLog(
            context,
            "Permission result: " + result.entries.joinToString {
                it.key.substringAfterLast('.') + "=" + it.value
            }
        )
        Scheduler.reschedule(context)
        tick++
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        Scheduler.reschedule(context)
        tick++
    }

    LaunchedEffect(pendingPermissions) {
        pendingPermissions?.let { permissions ->
            pendingPermissions = null
            if (permissions.isNotEmpty()) permissionLauncher.launch(permissions)
        }
    }

    LaunchedEffect(Unit) {
        if (Prefs.isOnboardingDone(context)) requestMissingPermissions()
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= 31) {
            settingsLauncher.launch(
                Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:${context.packageName}")
                )
            )
        }
    }

    if (!onboardingDone) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            OnboardingScreen(
                onRequestPermissions = {
                    requestMissingPermissions()
                    if (pendingPermissions == null) {
                        Prefs.addLog(context, "All permissions already granted")
                    }
                },
                onFinish = {
                    Prefs.setOnboardingDone(context)
                    onboardingDone = true
                    Scheduler.reschedule(context)
                    requestMissingPermissions()
                }
            )
        }
        return
    }

    val armed = remember(tick) {
        Prefs.getNextTokenDate(context) != null && Prefs.isAutoSendEnabled(context)
    }
    val versionName = remember { Updater.currentVersionName(context) }
    val navTabs = remember {
        listOf(
            NavTab("Home", Icons.Filled.Home),
            NavTab("Updates", Icons.Filled.Refresh),
            NavTab("Settings", Icons.Filled.Settings),
            NavTab("Activity", Icons.AutoMirrored.Filled.List)
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NeonBottomBar(
                tabs = navTabs,
                selected = tab,
                onSelect = { tab = it },
                badgeTabs = if (UpdateHub.bannerVisible) setOf(1) else emptySet()
            )
        }
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            BrandBar(armed = armed, version = versionName)
            val pendingUpdate = UpdateHub.pending
            AnimatedVisibility(
                visible = pendingUpdate != null &&
                    pendingUpdate.versionCode > UpdateHub.dismissedCode,
                enter = fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                    expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(200, easing = FastOutSlowInEasing))
            ) {
                pendingUpdate?.let { info ->
                    UpdateBanner(
                        info = info,
                        onOpen = { tab = 1 },
                        onInstall = {
                            if (!UpdateInstaller.downloading) {
                                scope.launch {
                                    UpdateInstaller.downloadAndInstall(context, info)
                                    UpdateInstaller.error?.let { snackbar.showSnackbar(it) }
                                }
                            }
                        },
                        onDismiss = { UpdateHub.dismiss(context) }
                    )
                }
            }
            Box(Modifier.fillMaxSize().weight(1f)) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val forward = targetState > initialState
                        val slideIn = slideInHorizontally(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { full -> if (forward) full / 10 else -full / 10 }
                        val slideOut = slideOutHorizontally(
                            animationSpec = tween(220, easing = FastOutSlowInEasing)
                        ) { full -> if (forward) -full / 10 else full / 10 }
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) + scaleIn(
                            initialScale = 0.985f,
                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                        ) + slideIn) togetherWith
                            (fadeOut(tween(180, easing = FastOutSlowInEasing)) + scaleOut(
                                targetScale = 0.985f,
                                animationSpec = tween(180, easing = FastOutSlowInEasing)
                            ) + slideOut)
                    },
                    label = "tab-content"
                ) { currentTab ->
                    when (currentTab) {
                        0 -> HomeScreen(
                            tick = tick,
                            onRefresh = { tick++ },
                            onOpenSettings = { tab = 2 },
                            onOpenActivity = { tab = 3 },
                            onOpenUpdates = { tab = 1 },
                            snackbar = snackbar
                        )

                        1 -> UpdateScreen(
                            tick = tick,
                            snackbar = snackbar
                        )

                        2 -> SettingsScreen(
                            tick = tick,
                            onRefresh = { tick++ },
                            onRequestPermissions = {
                                val missing = requiredPermissions.filter {
                                    !hasPermission(context, it)
                                }
                                if (missing.isNotEmpty()) {
                                    permissionLauncher.launch(missing.toTypedArray())
                                } else {
                                    scope.launch {
                                        snackbar.showSnackbar("All permissions are already granted")
                                    }
                                }
                            },
                            onOpenExactAlarmSettings = { openExactAlarmSettings() },
                            onOpenUpdates = { tab = 1 },
                            snackbar = snackbar
                        )

                        else -> ActivityScreen(
                            tick = tick,
                            onRefresh = { tick++ }
                        )
                    }
                }
            }
        }
    }
}





