package com.rpedometer.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpedometer.app.MainViewModel
import com.rpedometer.app.UiState
import com.rpedometer.app.data.HealthRepository
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(vm: MainViewModel, state: UiState) {
    val ctx = LocalContext.current
    val s = state.settings
    val connect = rememberConnect(vm)
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val askLive = rememberLivePermissions { vm.refresh() }
    var goal by remember(s.dailyGoal) { mutableFloatStateOf(s.dailyGoal.toFloat()) }
    var name by remember { mutableStateOf(s.name) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = NavClearance), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            SimpleHero("Profile", "Make Step Streak yours") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(64.dp).clip(CircleShape).background(AccentBrush), Alignment.Center) {
                        Text(s.name.trim().take(1).uppercase().ifEmpty { "🚶" }, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(s.name.ifBlank { "Walker" }, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Level ${state.derived.level.level} · ${state.derived.level.title}", color = Color.White.copy(0.7f))
                    }
                }
            }
        }

        item {
            SettingCard("👤 About you", "Used to estimate distance and calories") {
                OutlinedTextField(
                    name, { name = it; vm.update { st -> st.copy(name = it) } },
                    Modifier.fillMaxWidth(), label = { Text("Your name") }, singleLine = true, shape = RoundedCornerShape(16.dp),
                )
                Spacer(Modifier.height(10.dp))
                NumberStepper("Height", s.heightCm, "cm", 100..230, { v -> vm.update { it.copy(heightCm = v) } })
                NumberStepper("Weight", s.weightKg, "kg", 20..300, { v -> vm.update { it.copy(weightKg = v) } })
            }
        }

        item {
            SettingCard("🎯 Daily goal", "Your streak grows every day you reach it") {
                NumberStepper("Steps per day", s.dailyGoal, "steps", 1000..50000, { v -> goal = v.toFloat(); vm.update(true) { it.copy(dailyGoal = v) } }, step = 500)
                Slider(
                    goal, { goal = it }, onValueChangeFinished = { vm.update(true) { it.copy(dailyGoal = (goal / 250).roundToInt() * 250) } },
                    valueRange = 2000f..25000f,
                    colors = SliderDefaults.colors(
                        thumbColor = Emerald, activeTrackColor = Emerald,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent,
                    ),
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5000, 8000, 10000, 12000, 15000).forEach { g ->
                        Chip("%,d".format(g), s.dailyGoal == g) { goal = g.toFloat(); vm.update(true) { it.copy(dailyGoal = g) } }
                    }
                }
            }
        }

        item {
            SettingCard("😴 Rest day", "One day a week that never breaks your streak") {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("None", s.restDay == 0) { vm.update(true) { it.copy(restDay = 0) } }
                    DayOfWeek.values().forEach { dow ->
                        Chip(dow.getDisplayName(TextStyle.SHORT, Locale.getDefault()), s.restDay == dow.value) { vm.update(true) { it.copy(restDay = dow.value) } }
                    }
                }
            }
        }

        item {
            SettingCard("🎨 Appearance & units") {
                Text("Theme", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                PillTabs(listOf("System", "Light", "Dark"), s.themeMode, { m -> vm.update { it.copy(themeMode = m) } })
                Spacer(Modifier.height(12.dp))
                Text("Distance", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                PillTabs(listOf("Kilometres", "Miles"), if (s.useMiles) 1 else 0, { m -> vm.update { it.copy(useMiles = m == 1) } })
            }
        }

        item {
            SettingCard("📌 Live step counter", "Keeps today's steps in your notification bar") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (s.liveNotification) "On" else "Off", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Switch(
                        s.liveNotification,
                        { on ->
                            vm.update { it.copy(liveNotification = on) }
                            if (on) askLive()
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = Emerald, checkedThumbColor = Ink),
                    )
                }
                Text("Refreshes every couple of minutes. It needs the Notifications and Physical activity permissions — if it never appears, allow both for Step Streak in system settings.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            SettingCard("📏 Step source & accuracy", "Steps look too high? Check which app is counting them") {
                Text("Today, by app", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                SourceLine("Health Connect merged", state.mergedToday, bold = true)
                if (state.sources.isEmpty()) Text("No step data found yet.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.sources.forEach { SourceLine(it.label, it.stepsToday) }
                Spacer(Modifier.height(10.dp))
                Text("Count steps from", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Auto (merged)", s.stepSource.isBlank()) { vm.update(true) { it.copy(stepSource = "") } }
                    state.sources.forEach { src ->
                        Chip(src.label, s.stepSource == src.packageName) { vm.update(true) { it.copy(stepSource = src.packageName) } }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Watches count wrist movement, so they often read higher than a phone. If one source is much larger than the others, pick the one that matches your real activity.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 16.sp,
                )
            }
        }

        item {
            SettingCard("🔔 Evening reminder", "Only nudges you if today's goal isn't reached (and never on your rest day)") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (s.remindersEnabled) "On" else "Off", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Switch(
                        s.remindersEnabled,
                        { on ->
                            if (on && Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS)
                            vm.update { it.copy(remindersEnabled = on) }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = Emerald, checkedThumbColor = Ink),
                    )
                }
                if (s.remindersEnabled) Stepper(
                    "Time", "%02d:00".format(s.reminderHour),
                    { vm.update { it.copy(reminderHour = (it.reminderHour + 23) % 24) } },
                    { vm.update { it.copy(reminderHour = (it.reminderHour + 1) % 24) } },
                )
            }
        }

        item {
            SettingCard("🔗 Connected apps") {
                Text(
                    if (state.hasPermission) "✅ Health Connect connected" else "⚠️ Not connected yet",
                    fontWeight = FontWeight.Bold, color = if (state.hasPermission) Emerald else Flame,
                )
                Spacer(Modifier.height(8.dp))
                Hint("⌚ Zepp", "Profile → Add accounts → Health Connect → turn on")
                Hint("💪 Google Fit", "Profile → Settings → Health Connect → allow writing steps")
                Text("Both write to Health Connect; Step Streak reads the combined totals so nothing is counted twice.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                if (state.availability == HealthRepository.Availability.AVAILABLE && (!state.hasPermission || !state.hasExtras)) {
                    GradientButton(if (state.hasPermission) "Allow heart rate & sleep" else "Grant access", onClick = connect)
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedButton({ ctx.tryStart(vm.repo.settingsIntent()) }, Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(16.dp)) {
                    Text("Open Health Connect settings")
                }
            }
        }

        item {
            SettingCard("📱 Home-screen widget") {
                Text("Long-press your home screen → Widgets → Step Streak to keep today's steps and streak one glance away.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { Text("Step Streak 1.0", Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
fun SettingCard(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    PremiumCard(Modifier.padding(horizontal = 20.dp)) {
        Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        subtitle?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
        RoundButton("−", onMinus)
        Text(value, Modifier.widthIn(min = 76.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontWeight = FontWeight.ExtraBold)
        RoundButton("+", onPlus)
    }
}

@Composable
private fun RoundButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = onClick),
        Alignment.Center,
    ) { Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun Hint(name: String, how: String) {
    Column(Modifier.padding(vertical = 3.dp)) {
        Text(name, fontWeight = FontWeight.SemiBold)
        Text(how, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SourceLine(label: String, steps: Long, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, Modifier.weight(1f), fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Normal)
        Text("%,d".format(steps), fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold)
    }
}
