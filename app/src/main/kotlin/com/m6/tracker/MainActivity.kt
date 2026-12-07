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
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.m6.tracker.ui.dashboard.DashboardScreen
import com.m6.tracker.ui.dashboard.DashboardViewModel
import com.m6.tracker.ui.history.HistoryScreen
import com.m6.tracker.ui.history.HistoryViewModel
import com.m6.tracker.ui.settings.SettingsScreen
import com.m6.tracker.ui.settings.SettingsViewModel
import com.m6.tracker.ui.splash.SplashOverlay
import com.m6.tracker.ui.theme.M6Colors
import com.m6.tracker.ui.theme.M6Theme

enum class M6Tab(val label: String) {
    TODAY("Today"),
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
    var currentTab by rememberSaveable { mutableStateOf(M6Tab.TODAY) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = M6Colors.OledBlack,
            bottomBar = {
                if (splashCompleted) {
                    Box {
                        HorizontalDivider(color = M6Colors.Hairline, thickness = 1.dp)
                        NavigationBar(
                            containerColor = M6Colors.OledBlack,
                            tonalElevation = 0.dp
                        ) {
                            M6Tab.entries.forEach { tab ->
                                val icon = when (tab) {
                                    M6Tab.TODAY -> Icons.Outlined.Dashboard
                                    M6Tab.HISTORY -> Icons.Outlined.CalendarMonth
                                    M6Tab.SETTINGS -> Icons.Outlined.Settings
                                }
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(imageVector = icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = M6Colors.AcidLime,
                                        selectedTextColor = M6Colors.AcidLime,
                                        unselectedIconColor = M6Colors.MutedSilver,
                                        unselectedTextColor = M6Colors.MutedSilver,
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
            Crossfade(
                targetState = currentTab,
                animationSpec = tween(durationMillis = if (dashState.reduceMotion) 0 else 180),
                label = "tabCrossfade"
            ) { tab ->
                when (tab) {
                    M6Tab.TODAY -> DashboardScreen(viewModel = dashboardVm, modifier = contentModifier)
                    M6Tab.HISTORY -> HistoryScreen(viewModel = historyVm, modifier = contentModifier)
                    M6Tab.SETTINGS -> SettingsScreen(viewModel = settingsVm, modifier = contentModifier)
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
