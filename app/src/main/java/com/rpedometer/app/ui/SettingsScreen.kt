package com.rpedometer.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpedometer.app.MainViewModel
import com.rpedometer.app.UiState
import com.rpedometer.app.data.HealthRepository
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(vm: MainViewModel, state: UiState) {
    val ctx = LocalContext.current
    val s = state.settings
    var goal by remember(s.dailyGoal) { mutableFloatStateOf(s.dailyGoal.toFloat()) }
    val connect = rememberConnect(vm)
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            GradientHeader {
                Text("Settings", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("Goals, reminders and connected apps", color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(8.dp))
            }
        }
        item {
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), elevation = CardDefaults.cardElevation(2.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("🎯 Daily step goal", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("%,d steps".format(goal.roundToInt()), fontSize = 26.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                    Slider(
                        value = goal, onValueChange = { goal = it },
                        onValueChangeFinished = { vm.setGoal(goal.roundToInt()) },
                        valueRange = 2000f..25000f, steps = 45,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5000, 8000, 10000, 12000).forEach { g ->
                            FilterChip(s.dailyGoal == g, { goal = g.toFloat(); vm.setGoal(g) }, { Text("%,d".format(g)) })
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Your streak grows every day you reach this goal.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), elevation = CardDefaults.cardElevation(2.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("🔔 Evening reminder", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Only nudges you if the goal isn't reached yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(s.remindersEnabled, { on ->
                            if (on && Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            vm.setReminders(on)
                        })
                    }
                    if (s.remindersEnabled) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Remind me at %02d:00".format(s.reminderHour), Modifier.weight(1f))
                            OutlinedButton({ vm.setReminderHour((s.reminderHour + 23) % 24) }) { Text("−") }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton({ vm.setReminderHour((s.reminderHour + 1) % 24) }) { Text("+") }
                        }
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), elevation = CardDefaults.cardElevation(2.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🔗 Connected apps", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        if (state.hasPermission) "✅ Health Connect connected" else "⚠️ Not connected yet",
                        color = if (state.hasPermission) MaterialTheme.colorScheme.primary else Flame, fontWeight = FontWeight.SemiBold,
                    )
                    AppHint("⌚ Zepp", "Profile → Add accounts → Health Connect → turn on")
                    AppHint("💪 Google Fit", "Profile → Settings → Health Connect → allow writing steps")
                    Text("Both apps write to Health Connect; Step Streak reads the combined totals so nothing is counted twice.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!state.hasPermission && state.availability == HealthRepository.Availability.AVAILABLE) {
                        Button(connect, Modifier.fillMaxWidth()) { Text("Grant access") }
                    }
                    OutlinedButton({ ctx.tryStart(vm.repo.settingsIntent()) }, Modifier.fillMaxWidth()) { Text("Open Health Connect settings") }
                }
            }
        }
    }
}

@Composable
private fun AppHint(name: String, how: String) {
    Column {
        Text(name, fontWeight = FontWeight.SemiBold)
        Text(how, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
