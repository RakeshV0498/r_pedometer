package com.rpedometer.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpedometer.app.MainViewModel
import com.rpedometer.app.UiState
import com.rpedometer.app.data.HealthRepository
import com.rpedometer.app.domain.Challenges
import com.rpedometer.app.domain.Estimates
import com.rpedometer.app.domain.Motivation
import com.rpedometer.app.domain.StreakCalculator
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(vm: MainViewModel, state: UiState) {
    val goal = state.settings.dailyGoal
    val now = LocalDateTime.now()
    val today = LocalDate.now()
    val todaySessions = state.sessions.filter { it.start.toLocalDate() == today }
    val goalDone = state.hasPermission && state.todaySteps >= goal
    var confetti by remember { mutableStateOf(false) }

    LaunchedEffect(goalDone) {
        if (goalDone && vm.confettiShownFor != today) {
            vm.confettiShownFor = today
            confetti = true
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                GradientHeader {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(greeting(now.hour), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")), color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                        }
                        StreakChip(state.streak.current)
                    }
                    Spacer(Modifier.height(8.dp))
                    when {
                        state.loading -> Box(Modifier.fillMaxWidth().height(250.dp), Alignment.Center) { CircularProgressIndicator(color = Color.White) }
                        !state.hasPermission -> {
                            Text("Let's get you moving", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Connect Zepp and Google Fit through Health Connect to see your steps.", color = Color.White.copy(alpha = 0.9f))
                            Spacer(Modifier.height(8.dp))
                            Text("👟", fontSize = 80.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                        }
                        else -> {
                            Box(Modifier.fillMaxWidth(), Alignment.Center) { ProgressRing(state.todaySteps, goal) }
                            Text(
                                Motivation.message(state.todaySteps, goal, state.streak, now.hour),
                                color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }

            if (!state.loading && !state.hasPermission) {
                item { ConnectPanel(vm, state) }
                return@LazyColumn
            }
            if (state.loading) return@LazyColumn

            item { BannerPager(banners(state, goal, today)) }

            item {
                val km = Estimates.distanceKm(state.todaySteps, state.todayDistanceMeters)
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("📍", "%.2f".format(km), "km", Sky, Modifier.weight(1f))
                    StatTile("🔥", "${Estimates.calories(state.todaySteps)}", "kcal est.", Flame, Modifier.weight(1f))
                    StatTile("⏱️", "${Estimates.activeMinutes(state.todaySteps)}", "active min est.", Grape, Modifier.weight(1f))
                }
            }

            item { WeekStreakRow(state.history.take(7).reversed(), goal) }
            item { WeeklyChart(state.history.take(7).reversed(), goal) }

            item { Text("Today's workouts", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
            if (todaySessions.isEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Text(
                            "🚴 No workouts yet. Walks and rides tracked by Zepp or Google Fit appear here.",
                            Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(todaySessions) { SessionRow(it, Modifier.padding(horizontal = 16.dp)) }
            }
            state.error?.let { item { Text("Couldn't read data: $it", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) } }
        }
        if (confetti) Confetti { confetti = false }
    }
}

private fun greeting(hour: Int) = when {
    hour < 5 -> "Night owl 🌙"
    hour < 12 -> "Good morning ☀️"
    hour < 17 -> "Good afternoon 🌤️"
    else -> "Good evening 🌆"
}

private fun banners(state: UiState, goal: Int, today: LocalDate): List<Banner> {
    val s = state.streak
    val first = when {
        s.todayDone -> Banner("🎉", "Goal smashed!", "${s.current}-day streak and counting. Rest easy — or go for a bonus walk.", HeroBrush)
        s.current > 0 -> Banner("🔥", "Keep the ${s.current}-day streak alive", "%,d steps left today. A 20-minute walk covers it.".format((goal - state.todaySteps).coerceAtLeast(0)), FlameBrush)
        else -> Banner("🚀", "Start your streak today", "Hit %,d steps and day one is yours.".format(goal), FlameBrush)
    }
    val (emoji, tip) = Challenges.today(today)
    val second = Banner(emoji, "Today's challenge", tip, GrapeBrush)
    val next = StreakCalculator.nextMilestone(s.best.coerceAtLeast(s.current))
    val third = if (next != null) {
        Banner("🏅", "Next badge: $next days", Motivation.streakHint(s), SkyBrush, (s.current.toFloat() / next).coerceIn(0f, 1f))
    } else Banner("👑", "Legend", "You've earned every badge. Keep going!", SkyBrush)
    return listOf(first, second, third)
}

@Composable
private fun ConnectPanel(vm: MainViewModel, state: UiState) {
    val ctx = LocalContext.current
    val connect = rememberConnect(vm)
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (state.availability) {
                HealthRepository.Availability.UNSUPPORTED -> {
                    Text("Health Connect isn't available", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Your device doesn't support Health Connect, which is needed to read Zepp and Google Fit data.")
                }
                HealthRepository.Availability.NEEDS_INSTALL_OR_UPDATE -> {
                    Text("Install Health Connect", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("It's the bridge that lets Zepp and Google Fit share steps with this app.")
                    Button({ ctx.tryStart(vm.repo.installIntent()) }, Modifier.fillMaxWidth()) { Text("Get Health Connect") }
                }
                else -> {
                    Text("Connect in 3 steps", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("1️⃣  Turn on Health Connect sync in Zepp and Google Fit")
                    Text("2️⃣  Tap the button below and allow access")
                    Text("3️⃣  Walk! Your steps appear here automatically")
                    Button(connect, Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(16.dp)) { Text("Connect Health Connect") }
                }
            }
        }
    }
}
