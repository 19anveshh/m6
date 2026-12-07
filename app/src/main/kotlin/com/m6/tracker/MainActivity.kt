package com.m6.tracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.m6.tracker.ui.components.M6EaseOutExpo
import com.m6.tracker.ui.dashboard.DashboardScreen
import com.m6.tracker.ui.dashboard.DashboardViewModel
import com.m6.tracker.ui.dashboard.PillarDestination
import com.m6.tracker.ui.history.HistoryScreen
import com.m6.tracker.ui.history.HistoryViewModel
import com.m6.tracker.ui.pillars.EarningDetailScreen
import com.m6.tracker.ui.pillars.ScreenTimeDetailScreen
import com.m6.tracker.ui.pillars.SleepDetailScreen
import com.m6.tracker.ui.pillars.StudyDetailScreen
import com.m6.tracker.ui.pillars.WalkDetailScreen
import com.m6.tracker.ui.settings.SettingsScreen
import com.m6.tracker.ui.settings.SettingsViewModel
import com.m6.tracker.ui.splash.SplashOverlay
import com.m6.tracker.ui.theme.M6Colors
import com.m6.tracker.ui.theme.M6Theme

enum class M6Tab(val label: String) {
    HUB("Today"),
    HISTORY("180 Days"),
    SETTINGS("Backup")
}

class MainActivity : ComponentActivity() {

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(M6Colors.OledBlack.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(M6Colors.OledBlack.toArgb())
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            M6Theme {
                M6Root()
            }
        }
    }
}

@Composable
private fun M6Root() {
    val dashboardVm: DashboardViewModel = viewModel()
    val historyVm: HistoryViewModel = viewModel()
    val settingsVm: SettingsViewModel = viewModel()

    val dashState by dashboardVm.uiState.collectAsStateWithLifecycle()
    var splashCompleted by rememberSaveable { mutableStateOf(false) }
    var currentTab by rememberSaveable { mutableStateOf(M6Tab.HUB) }
    var activePillar by rememberSaveable { mutableStateOf<PillarDestination?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E0E11), M6Colors.OledBlack, M6Colors.OledBlack)
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (splashCompleted && activePillar == null) {
                    Box {
                        HorizontalDivider(color = M6Colors.Hairline, thickness = 1.dp)
                        NavigationBar(
                            containerColor = M6Colors.OledBlack.copy(alpha = 0.94f),
                            tonalElevation = 0.dp
                        ) {
                            M6Tab.entries.forEach { tab ->
                                val icon = when (tab) {
                                    M6Tab.HUB -> Icons.Outlined.RadioButtonChecked
                                    M6Tab.HISTORY -> Icons.Outlined.CalendarMonth
                                    M6Tab.SETTINGS -> Icons.Outlined.Settings
                                }
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(imageVector = icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = M6Colors.PureWhite,
                                        selectedTextColor = M6Colors.PureWhite,
                                        unselectedIconColor = M6Colors.DimSilver,
                                        unselectedTextColor = M6Colors.DimSilver,
                                        indicatorColor = M6Colors.CardElevated
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            val contentModifier = Modifier.padding(innerPadding)

            AnimatedContent(
                targetState = activePillar,
                modifier = contentModifier,
                transitionSpec = {
                    val dur = if (dashState.reduceMotion) 0 else 280
                    if (targetState != null) {
                        (slideInHorizontally(tween(dur, easing = M6EaseOutExpo)) { it / 3 } +
                            fadeIn(tween(dur))) togetherWith
                            fadeOut(tween(dur / 2))
                    } else {
                        fadeIn(tween(dur)) togetherWith
                            (slideOutHorizontally(tween(dur, easing = M6EaseOutExpo)) { it / 3 } +
                                fadeOut(tween(dur)))
                    }
                },
                label = "pillarDetailTransition"
            ) { pillar ->
                if (pillar != null) {
                    when (pillar) {
                        PillarDestination.STUDY -> StudyDetailScreen(
                            viewModel = dashboardVm,
                            onBack = { activePillar = null }
                        )
                        PillarDestination.WALK -> WalkDetailScreen(
                            viewModel = dashboardVm,
                            onBack = { activePillar = null }
                        )
                        PillarDestination.SCREEN_TIME -> ScreenTimeDetailScreen(
                            viewModel = dashboardVm,
                            onBack = { activePillar = null }
                        )
                        PillarDestination.EARNING -> EarningDetailScreen(
                            viewModel = dashboardVm,
                            onBack = { activePillar = null }
                        )
                        PillarDestination.SLEEP -> SleepDetailScreen(
                            viewModel = dashboardVm,
                            onBack = { activePillar = null }
                        )
                    }
                } else {
                    Crossfade(
                        targetState = currentTab,
                        animationSpec = tween(durationMillis = if (dashState.reduceMotion) 0 else 180),
                        label = "tabCrossfade"
                    ) { tab ->
                        when (tab) {
                            M6Tab.HUB -> DashboardScreen(
                                viewModel = dashboardVm,
                                onOpenPillar = { activePillar = it }
                            )
                            M6Tab.HISTORY -> HistoryScreen(viewModel = historyVm)
                            M6Tab.SETTINGS -> SettingsScreen(viewModel = settingsVm)
                        }
                    }
                }
            }
        }

        if (!splashCompleted) {
            SplashOverlay(
                reduceMotion = dashState.reduceMotion,
                onFinished = { splashCompleted = true }
            )
        }
    }
}
