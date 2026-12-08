package com.m6.tracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.m6.tracker.domain.LogicalDayClock
import com.m6.tracker.domain.RolloverEngine
import com.m6.tracker.ui.checklist.DailyChecklistScreen
import com.m6.tracker.ui.checklist.LooksMaxingScreen
import com.m6.tracker.ui.checklist.OverallChecklistScreen
import com.m6.tracker.ui.components.M6EaseOutExpo
import com.m6.tracker.ui.components.tactilePress
import com.m6.tracker.ui.dashboard.DashboardUiState
import com.m6.tracker.ui.dashboard.DashboardViewModel
import com.m6.tracker.ui.dashboard.OpenQuoteScreen
import com.m6.tracker.ui.dashboard.formatHms
import com.m6.tracker.ui.dashboard.formatMinutesCompact
import com.m6.tracker.ui.dashboard.formatMsOrHms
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
import com.m6.tracker.ui.theme.MonoTabularStyle

enum class M6Page {
    HOME,
    OVERALL,
    LOOKS_MAXING,
    CHECKLIST,
    STUDY,
    WALK,
    SCREEN_TIME,
    EARNING,
    SLEEP,
    HISTORY,
    SETTINGS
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
    val lifecycleOwner = LocalLifecycleOwner.current
    var splashCompleted by rememberSaveable { mutableStateOf(false) }
    var currentPage by rememberSaveable { mutableStateOf(M6Page.HOME) }
    var drawerOpen by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dashboardVm.refreshScreenTime()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = drawerOpen) {
        drawerOpen = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0E0E13), M6Colors.OledBlack)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar: Top-Left Animated Slide-Menu Trigger + Day Badge on Top-Right
            if (splashCompleted) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val menuInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { drawerOpen = !drawerOpen },
                            interactionSource = menuInteraction,
                            color = M6Colors.CardElevated,
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.dp, M6Colors.HairlineStrong),
                            modifier = Modifier
                                .size(42.dp)
                                .tactilePress(menuInteraction, dashState.reduceMotion)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Menu,
                                    contentDescription = "Open Pages Menu",
                                    tint = M6Colors.BoneText
                                )
                            }
                        }
                        Text(
                            text = "M6",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = M6Colors.BoneText
                        )
                    }

                    Surface(
                        color = M6Colors.CardSurface,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, M6Colors.Hairline)
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                append("DAY ${dashState.dayNumber} ")
                                withStyle(SpanStyle(color = M6Colors.MutedSilver, fontWeight = FontWeight.Normal)) {
                                    append("/ ${LogicalDayClock.TOTAL_PROGRAM_DAYS}")
                                }
                            },
                            style = MonoTabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = M6Colors.BoneText,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Main Content Stage
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = currentPage,
                    transitionSpec = {
                        val dur = if (dashState.reduceMotion) 0 else 280
                        (slideInHorizontally(tween(dur, easing = M6EaseOutExpo)) { it / 5 } +
                            fadeIn(tween(dur))) togetherWith
                            fadeOut(tween(dur / 2))
                    },
                    label = "pageTransition"
                ) { page ->
                    when (page) {
                        M6Page.HOME -> OpenQuoteScreen(reduceMotion = dashState.reduceMotion)
                        M6Page.OVERALL -> OverallChecklistScreen(
                            viewModel = dashboardVm,
                            onNavigatePage = { currentPage = it },
                            onBack = { currentPage = M6Page.HOME }
                        )
                        M6Page.LOOKS_MAXING -> LooksMaxingScreen(
                            viewModel = dashboardVm,
                            onBack = { currentPage = M6Page.HOME }
                        )
                        M6Page.CHECKLIST -> DailyChecklistScreen(
                            viewModel = dashboardVm,
                            onBack = { currentPage = M6Page.HOME }
                        )
                        M6Page.STUDY -> StudyDetailScreen(
                            viewModel = dashboardVm,
                            onBack = { currentPage = M6Page.HOME }
                        )
                        M6Page.WALK -> WalkDetailScreen(
                            viewModel = dashboardVm,
                            onBack = { currentPage = M6Page.HOME }
                        )
                        M6Page.SCREEN_TIME -> ScreenTimeDetailScreen(
                            viewModel = dashboardVm,
                            onBack = { currentPage = M6Page.HOME }
                        )
                        M6Page.EARNING -> EarningDetailScreen(
                            viewModel = dashboardVm,
                            onBack = { currentPage = M6Page.HOME }
                        )
                        M6Page.SLEEP -> SleepDetailScreen(
                            viewModel = dashboardVm,
                            onBack = { currentPage = M6Page.HOME }
                        )
                        M6Page.HISTORY -> {
                            BackHandler { currentPage = M6Page.HOME }
                            HistoryScreen(viewModel = historyVm)
                        }
                        M6Page.SETTINGS -> {
                            BackHandler { currentPage = M6Page.HOME }
                            SettingsScreen(viewModel = settingsVm)
                        }
                    }
                }
            }
        }

        // Animated Slide-Out Left Drawer Scrim
        AnimatedVisibility(
            visible = drawerOpen,
            enter = fadeIn(tween(if (dashState.reduceMotion) 0 else 260)),
            exit = fadeOut(tween(if (dashState.reduceMotion) 0 else 220))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.74f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { drawerOpen = false }
            )
        }

        // Animated Left Slide Bar
        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInHorizontally(
                animationSpec = tween(if (dashState.reduceMotion) 0 else 320, easing = M6EaseOutExpo),
                initialOffsetX = { -it }
            ),
            exit = slideOutHorizontally(
                animationSpec = tween(if (dashState.reduceMotion) 0 else 260, easing = M6EaseOutExpo),
                targetOffsetX = { -it }
            )
        ) {
            TopLeftSlideDrawer(
                currentPage = currentPage,
                state = dashState,
                onSelectPage = { page ->
                    currentPage = page
                    drawerOpen = false
                },
                onClose = { drawerOpen = false }
            )
        }

        if (!splashCompleted) {
            SplashOverlay(
                reduceMotion = dashState.reduceMotion,
                onFinished = { splashCompleted = true }
            )
        }
    }
}

@Composable
private fun TopLeftSlideDrawer(
    currentPage: M6Page,
    state: DashboardUiState,
    onSelectPage: (M6Page) -> Unit,
    onClose: () -> Unit
) {
    val studyDone = state.studyLiveSeconds >= state.studyTargetMinutes * 60L
    val walkDone = state.walkLiveSeconds >= RolloverEngine.WALK_TARGET_MINUTES * 60L
    val earnDone = state.earningLoggedInr >= state.earningTargetInr
    val sleepDone = state.sleepLoggedMinutesToday >= RolloverEngine.SLEEP_TARGET_MINUTES.toLong()
    val items = listOf(
        Triple(M6Page.HOME, "Home", "Quote"),
        Triple(M6Page.OVERALL, "Overall Checklist", "${state.overallCompletedCount} / ${state.overallTotalCount}"),
        Triple(M6Page.LOOKS_MAXING, "Looks Maxing", "${state.looksDoneToday} / ${state.looksTotalToday}"),
        Triple(M6Page.CHECKLIST, "Daily Checklist", "${state.customChecklistDoneToday} / ${state.checklistTemplates.size}"),
        Triple(M6Page.STUDY, "Study Focus", if (studyDone) "✓ ${formatHms(state.studyLiveSeconds)}" else formatHms(state.studyLiveSeconds)),
        Triple(M6Page.WALK, "Dedicated Walk", if (walkDone) "✓ ${formatMsOrHms(state.walkLiveSeconds)}" else "${formatMsOrHms(state.walkLiveSeconds)} • ${state.walkLiveSteps} st"),
        Triple(M6Page.SCREEN_TIME, "Screen Time", if (state.hasUsageAccess) formatMinutesCompact(state.screenTimeMinutes) else "Allow Access"),
        Triple(M6Page.EARNING, "Daily Earning", if (earnDone) "✓ ₹${state.earningLoggedInr}" else "₹${state.earningLoggedInr} / ₹${state.earningTargetInr}"),
        Triple(
            M6Page.SLEEP,
            "Sleep",
            when {
                state.sleepRunning -> formatHms(state.sleepLiveElapsedSeconds)
                sleepDone -> "✓ 6h+ (${formatMinutesCompact(state.sleepDisplayMinutes.toInt())})"
                else -> formatMinutesCompact(state.sleepDisplayMinutes.toInt())
            }
        ),
        Triple(M6Page.HISTORY, "Heatmap & Graphs", "Day ${state.dayNumber}"),
        Triple(M6Page.SETTINGS, "Backup & Settings", "JSON")
    )

    Surface(
        color = Color.Transparent,
        border = BorderStroke(1.dp, M6Colors.HairlineStrong),
        shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        modifier = Modifier
            .width(292.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF14141A), Color(0xFF060608))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "M6 Pages",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.MutedSilver
                )
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close Menu",
                        tint = M6Colors.BoneText
                    )
                }
            }

            HorizontalDivider(color = M6Colors.Hairline)
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                items.forEach { (page, title, badge) ->
                    val selected = page == currentPage
                    Surface(
                        onClick = { onSelectPage(page) },
                        color = if (selected) M6Colors.CardElevated else Color.Transparent,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) M6Colors.HairlineStrong else Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) M6Colors.PureWhite else M6Colors.MutedSilver
                            )
                            Text(
                                text = badge,
                                style = MonoTabularStyle.copy(fontSize = 11.sp),
                                color = if (selected) M6Colors.PureWhite else M6Colors.DimSilver
                            )
                        }
                    }
                }
            }
        }
    }
}
