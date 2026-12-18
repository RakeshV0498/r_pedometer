package com.rpedometer.app.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rpedometer.app.MainViewModel
import com.rpedometer.app.UiState
import com.rpedometer.app.data.HealthRepository
import com.rpedometer.app.domain.ActivitySession
import com.rpedometer.app.domain.Motivation
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val Green = Color(0xFF2E7D32)
private val Orange = Color(0xFFEF6C00)

@Composable
fun AppRoot(vm: MainViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    MaterialTheme(colorScheme = lightColorScheme(primary = Green, primaryContainer = Color(0xFFC8E6C9))) {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(tab == 0, { tab = 0 }, { Icon(Icons.AutoMirrored.Filled.DirectionsWalk, null) }, label = { Text("Today") })
                    NavigationBarItem(tab == 1, { tab = 1 }, { Icon(Icons.Filled.History, null) }, label = { Text("History") })
                    NavigationBarItem(tab == 2, { tab = 2 }, { Icon(Icons.Filled.Settings, null) }, label = { Text("Settings") })
                }
            },
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (tab) {
                    0 -> TodayScreen(vm, state)
                    1 -> HistoryScreen(state)
                    else -> SettingsScreen(vm, state)
                }
            }
        }
    }
}

/** Launches the Health Connect permission dialog. */
@Composable
private fun rememberConnect(vm: MainViewModel): () -> Unit {
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        vm.refresh()
    }
    return { launcher.launch(HealthRepository.requestedPermissions) }
}

private fun Context.tryStart(intent: android.content.Intent) {
    try { startActivity(intent) } catch (_: ActivityNotFoundException) { }
}

@Composable
private fun ConnectCard(vm: MainViewModel, state: UiState) {
    val ctx = LocalContext.current
    val connect = rememberConnect(vm)
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (state.availability) {
                HealthRepository.Availability.UNSUPPORTED -> {
                    Text("Health Connect isn't available on this device.", fontWeight = FontWeight.Bold)
                    Text("Step Streak needs Android's Health Connect to read data from Zepp and Google Fit.")
                }
                HealthRepository.Availability.NEEDS_INSTALL_OR_UPDATE -> {
                    Text("Install Health Connect", fontWeight = FontWeight.Bold)
                    Text("It's the bridge that lets Zepp and Google Fit share your steps with this app.")
                    Button({ ctx.tryStart(vm.repo.installIntent()) }) { Text("Get Health Connect") }
                }
                else -> {
                    Text("Connect your fitness data", fontWeight = FontWeight.Bold)
                    Text("Allow access to steps, distance and workouts synced from Zepp and Google Fit.")
                    Button(connect) { Text("Connect Health Connect") }
                }
            }
        }
    }
}

@Composable
private fun TodayScreen(vm: MainViewModel, state: UiState) {
    val goal = state.settings.dailyGoal
    val hour = LocalDateTime.now().hour
    val today = LocalDate.now()
    val todaySessions = state.sessions.filter { it.start.toLocalDate() == today }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Text("Step Streak", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Green) }
        if (state.loading) {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator() } }
            return@LazyColumn
        }
        if (!state.hasPermission) {
            item { ConnectCard(vm, state) }
            return@LazyColumn
        }
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                ProgressRing(state.todaySteps, goal)
                Spacer(Modifier.height(12.dp))
                Text(
                    Motivation.message(state.todaySteps, goal, state.streak, hour),
                    textAlign = TextAlign.Center, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                )
            }
        }
        item { StreakCard(state) }
        item { WeekChart(state, goal) }
        item { Text("Today's activities", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        if (todaySessions.isEmpty()) {
            item { Text("No tracked workouts yet. Walks and rides recorded by Zepp or Google Fit show up here.") }
        } else {
            items(todaySessions) { SessionRow(it) }
        }
        state.error?.let { item { Text("Couldn't read data: $it", color = MaterialTheme.colorScheme.error) } }
    }
}

@Composable
private fun ProgressRing(steps: Long, goal: Int) {
    val progress = (steps.toFloat() / goal).coerceIn(0f, 1f)
    val done = steps >= goal
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.size(240.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(12.dp)) {
            val stroke = Stroke(width = 28.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, 0f, 360f, false, style = stroke)
            drawArc(if (done) Green else Orange, -90f, 360f * progress, false, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("%,d".format(steps), fontSize = 44.sp, fontWeight = FontWeight.Bold)
            Text("of %,d steps".format(goal), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${(progress * 100).roundToInt()}%", fontWeight = FontWeight.SemiBold, color = if (done) Green else Orange)
        }
    }
}

@Composable
private fun StreakCard(state: UiState) {
    val s = state.streak
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.LocalFireDepartment, null,
                tint = if (s.current > 0) Orange else Color.Gray, modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${s.current}-day streak", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(Motivation.streakHint(s), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!s.todayDone && s.current > 0) Text("Reach your goal today to keep it!", color = Orange, fontWeight = FontWeight.SemiBold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Best", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${s.best}", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun WeekChart(state: UiState, goal: Int) {
    val days = state.history.take(7).reversed()
    val max = maxOf(goal.toLong(), days.maxOfOrNull { it.steps } ?: 0L).toFloat()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Last 7 days", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                days.forEach { d ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Box(
                            Modifier.width(22.dp).height((80 * d.steps / max).dp.coerceAtLeast(3.dp))
                                .background(if (d.steps >= goal) Green else Orange.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        )
                        Text(d.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}


@Composable
private fun SessionRow(s: ActivitySession) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.type.emoji, fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.type.label, fontWeight = FontWeight.SemiBold)
                Text(
                    "${s.start.format(DateTimeFormatter.ofPattern("EEE d MMM, HH:mm"))} · via ${s.source}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("%.2f km".format(s.distanceMeters / 1000), fontWeight = FontWeight.SemiBold)
                Text("${s.duration.toMinutes()} min", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun HistoryScreen(state: UiState) {
    val goal = state.settings.dailyGoal
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Last 30 days", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        if (!state.hasPermission) item { Text("Connect Health Connect on the Today tab to see your history.") }
        items(state.history) { d ->
            val hit = d.steps >= goal
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (hit) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, null, tint = if (hit) Green else Color.Gray)
                Spacer(Modifier.width(12.dp))
                Text(d.date.format(DateTimeFormatter.ofPattern("EEE, d MMM")), Modifier.weight(1f))
                Text("%,d".format(d.steps), fontWeight = FontWeight.SemiBold)
            }
        }
        val rides = state.sessions.filter { it.type != com.rpedometer.app.domain.ActivityType.OTHER }
        if (rides.isNotEmpty()) {
            item { Spacer(Modifier.height(8.dp)); Text("Workouts", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            items(rides) { SessionRow(it) }
        }
    }
}

@Composable
private fun SettingsScreen(vm: MainViewModel, state: UiState) {
    val ctx = LocalContext.current
    val s = state.settings
    var goal by remember(s.dailyGoal) { mutableFloatStateOf(s.dailyGoal.toFloat()) }
    val connect = rememberConnect(vm)
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("Settings", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Daily step goal", fontWeight = FontWeight.Bold)
                    Text("%,d steps".format(goal.roundToInt()), fontSize = 22.sp, color = Green, fontWeight = FontWeight.Bold)
                    Slider(
                        value = goal, onValueChange = { goal = it },
                        onValueChangeFinished = { vm.setGoal(goal.roundToInt()) },
                        valueRange = 2000f..25000f, steps = 45,
                    )
                    Text("Your streak counts every day you reach this goal.", fontSize = 12.sp)
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Evening reminder", fontWeight = FontWeight.Bold)
                            Text("Nudges you only if you haven't hit your goal.", fontSize = 12.sp)
                        }
                        Switch(s.remindersEnabled, { on ->
                            if (on && Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            vm.setReminders(on)
                        })
                    }
                    if (s.remindersEnabled) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Time: %02d:00".format(s.reminderHour), Modifier.weight(1f))
                            OutlinedButton({ vm.setReminderHour((s.reminderHour + 23) % 24) }) { Text("−") }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton({ vm.setReminderHour((s.reminderHour + 1) % 24) }) { Text("+") }
                        }
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Connected apps", fontWeight = FontWeight.Bold)
                    Text(
                        if (state.hasPermission) "✅ Connected to Health Connect" else "Not connected yet",
                        color = if (state.hasPermission) Green else Orange,
                    )
                    Text("Zepp: open Zepp → Profile → Add accounts → Health Connect, and switch it on.", fontSize = 13.sp)
                    Text("Google Fit: open Fit → Profile → Settings → Health Connect, and allow it to write steps.", fontSize = 13.sp)
                    Text("Both apps write to Health Connect; this app reads the combined, de-duplicated totals.", fontSize = 13.sp)
                    if (!state.hasPermission && state.availability == HealthRepository.Availability.AVAILABLE) {
                        Button(connect) { Text("Grant access") }
                    }
                    OutlinedButton({ ctx.tryStart(vm.repo.settingsIntent()) }) { Text("Open Health Connect settings") }
                }
            }
        }
    }
}
