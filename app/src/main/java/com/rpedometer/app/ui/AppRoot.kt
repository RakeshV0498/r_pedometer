package com.rpedometer.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rpedometer.app.MainViewModel
import com.rpedometer.app.data.HealthRepository

@Composable
fun AppRoot(vm: MainViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var weekly by rememberSaveable { mutableStateOf(false) }

    val ctx = androidx.compose.ui.platform.LocalContext.current
    val askLive = rememberLivePermissions { vm.refresh() }
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.settings.onboarded, state.settingsLoaded) {
        if (state.settingsLoaded && state.settings.onboarded && !asked && state.settings.liveNotification) {
            asked = true
            askLive()
        }
    }

    var crash by remember {
        mutableStateOf(com.rpedometer.app.StepApp.crashFile(ctx).takeIf { it.exists() }?.readText())
    }

    StepTheme(state.settings.themeMode) {
        crash?.let { trace ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = {},
                title = { androidx.compose.material3.Text("The app crashed last time") },
                text = {
                    androidx.compose.material3.Text(
                        trace.take(1500), fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp),
                        modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    )
                },
                confirmButton = {
                    androidx.compose.material3.TextButton({
                        ctx.tryStart(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, trace) }, "Share crash report"))
                    }) { androidx.compose.material3.Text("Share") }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton({
                        com.rpedometer.app.StepApp.crashFile(ctx).delete(); crash = null
                    }) { androidx.compose.material3.Text("Dismiss") }
                },
            )
        }
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            when {
                !state.settingsLoaded -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                !state.settings.onboarded -> OnboardingScreen(vm, state)
                else -> {
                    AnimatedContent(
                        tab, Modifier.fillMaxSize(),
                        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) }, label = "tab",
                    ) { t ->
                        when (t) {
                            0 -> TodayScreen(vm, state, openRewards = { tab = 2 }, openWeekly = { weekly = true })
                            1 -> StatsScreen(state) { weekly = true }
                            2 -> RewardsScreen(state)
                            else -> ProfileScreen(vm, state)
                        }
                    }
                    if (!weekly) FloatingNav(
                        tab,
                        listOf(
                            Icons.AutoMirrored.Filled.DirectionsWalk to "Today",
                            Icons.Filled.Insights to "Stats",
                            Icons.Filled.EmojiEvents to "Rewards",
                            Icons.Filled.Person to "Profile",
                        ),
                        { tab = it }, Modifier.align(Alignment.BottomCenter),
                    )
                    AnimatedVisibility(weekly, enter = slideInHorizontally { it } + fadeIn(), exit = slideOutHorizontally { it } + fadeOut()) {
                        WeeklyGoalScreen(vm, state) { weekly = false }
                    }
                }
            }
        }
    }
}

/** Space so scrolling content clears the floating nav bar. */
val NavClearance = 120.dp

/** Launches the Health Connect permission dialog. */
@Composable
fun rememberConnect(vm: MainViewModel): () -> Unit {
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        vm.refresh()
    }
    return { launcher.launch(HealthRepository.requestedPermissions) }
}

fun Context.tryStart(intent: Intent) {
    try { startActivity(intent) } catch (_: ActivityNotFoundException) { }
}

fun Context.shareProgress(steps: Long, streak: Int) {
    val text = "I walked %,d steps today 👟 and I'm on a $streak-day streak 🔥 — tracked with Step Streak!".format(steps)
    tryStart(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
    }, "Share your progress"))
}

/**
 * Asks for what the live step banner needs: notifications (Android 13+) and Physical activity
 * (Android 14+ requires it for a health foreground service). Only missing ones are requested.
 */
@Composable
fun rememberLivePermissions(onResult: () -> Unit): () -> Unit {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val launcher = rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { onResult() }
    return {
        val needed = buildList {
            if (android.os.Build.VERSION.SDK_INT >= 33) add(android.Manifest.permission.POST_NOTIFICATIONS)
            if (android.os.Build.VERSION.SDK_INT >= 29) add(android.Manifest.permission.ACTIVITY_RECOGNITION)
        }.filter {
            androidx.core.content.ContextCompat.checkSelfPermission(ctx, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (needed.isEmpty()) onResult() else launcher.launch(needed.toTypedArray())
    }
}
