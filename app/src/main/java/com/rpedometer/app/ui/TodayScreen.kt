package com.rpedometer.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpedometer.app.MainViewModel
import com.rpedometer.app.UiState
import com.rpedometer.app.data.HealthRepository
import com.rpedometer.app.domain.Challenges
import com.rpedometer.app.domain.DayStats
import com.rpedometer.app.domain.Estimates
import com.rpedometer.app.domain.Motivation
import com.rpedometer.app.domain.StreakCalculator
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun TodayScreen(vm: MainViewModel, state: UiState, openRewards: () -> Unit, openWeekly: () -> Unit) {
    val ctx = LocalContext.current
    val s = state.settings
    val goal = s.dailyGoal
    val now = LocalDateTime.now()
    val today = LocalDate.now()
    val d = state.derived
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
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = NavClearance),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                HeroBox {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                greeting(now.hour) + if (s.name.isNotBlank()) ", ${s.name.trim().substringBefore(' ')}" else "",
                                color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp,
                            )
                            Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")), color = Color.White.copy(0.65f), fontSize = 13.sp)
                        }
                        StreakChip(d.streak.current)
                    }
                    Spacer(Modifier.height(10.dp))
                    when {
                        state.loading -> Box(Modifier.fillMaxWidth().height(280.dp), Alignment.Center) { CircularProgressIndicator(color = Emerald) }
                        !state.hasPermission -> {
                            Text("Let's get you moving", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
                            Text("Connect Health Connect to see steps from Zepp and Google Fit.", color = Color.White.copy(0.8f))
                            Text("👟", fontSize = 90.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 10.dp))
                        }
                        else -> {
                            Box(Modifier.fillMaxWidth(), Alignment.Center) { ProgressRing(state.todaySteps, goal) }
                            Text(
                                Motivation.message(state.todaySteps, goal, d.streak, now.hour),
                                color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            )
                            Spacer(Modifier.height(14.dp))
                            LevelBar(d.level, onClick = openRewards)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                Modifier.align(Alignment.CenterHorizontally).clip(CircleShape).background(Color.White.copy(0.1f))
                                    .border(1.dp, Color.White.copy(0.16f), CircleShape)
                                    .clickable { ctx.shareProgress(state.todaySteps, d.streak.current) }
                                    .padding(horizontal = 18.dp, vertical = 9.dp),
                            ) { Text("↗  Share progress", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }

            if (state.loading) {
                items(3) { Shimmer(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(110.dp)) }
                return@LazyColumn
            }
            if (!state.hasPermission) {
                item { ConnectPanel(vm, state) }
                return@LazyColumn
            }

            item { BannerPager(banners(state, today)) }

            item {
                val km = Estimates.distanceKm(state.todaySteps, state.todayDistanceMeters, s.heightCm)
                val (dist, unit) = Estimates.distanceLabel(km, s.useMiles)
                val kcal = Estimates.calories(km, s.weightKg, state.activeKcal)
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("📍", dist, unit, Cyan, Modifier.weight(1f))
                    StatTile("🔥", "$kcal", if (state.activeKcal > 0) "kcal" else "kcal est.", Flame, Modifier.weight(1f))
                    StatTile("⏱️", "${Estimates.activeMinutes(state.todaySteps)}", "active min", Violet, Modifier.weight(1f))
                }
            }

            item { WeeklyGoalCard(state, openWeekly, Modifier.padding(horizontal = 20.dp)) }

            if (state.hasExtras || state.heart != null || state.sleep != null) {
                item {
                    Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile("❤️", state.heart?.avg?.toString() ?: "--", state.heart?.let { "bpm · ${it.min}–${it.max}" } ?: "heart rate", Rose, Modifier.weight(1f))
                        val sl = state.sleep
                        StatTile("😴", sl?.let { "${it.toHours()}h ${it.toMinutes() % 60}m" } ?: "--", "last night", Violet, Modifier.weight(1f))
                    }
                }
            } else {
                item { UnlockExtras(vm) }
            }

            if (state.hourly.isNotEmpty()) {
                item {
                    val peak = state.hourly.indices.maxByOrNull { state.hourly[it] } ?: -1
                    PremiumCard(Modifier.padding(horizontal = 20.dp)) {
                        Text("Today by hour", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        if (peak >= 0 && state.hourly[peak] > 0)
                            Text("Peak at %02d:00 with %,d steps".format(peak, state.hourly[peak]), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        BarChart(
                            state.hourly.mapIndexed { h, v -> Bar("$h", v, "%02d:00".format(h), h == peak) },
                            goal = null, labelEvery = 6, height = 110.dp,
                        )
                    }
                }
            }

            item { WeekRow(d.history.take(7).reversed(), goal) }

            item { SectionTitle("Today's workouts") }
            if (todaySessions.isEmpty()) {
                item {
                    PremiumCard(Modifier.padding(horizontal = 20.dp)) {
                        Text("🚴 No workouts yet", fontWeight = FontWeight.Bold)
                        Text("Walks and rides tracked by Zepp or Google Fit appear here.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                }
            } else {
                items(todaySessions) { SessionRow(it, s.useMiles, Modifier.padding(horizontal = 20.dp)) }
            }
            state.error?.let { item { Text("Couldn't read data: $it", Modifier.padding(20.dp), color = MaterialTheme.colorScheme.error) } }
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

private fun banners(state: UiState, today: LocalDate): List<Banner> {
    val goal = state.settings.dailyGoal
    val s = state.derived.streak
    val first = when {
        s.todayDone -> Banner("🎉", "Goal smashed!", "${s.current}-day streak and counting. Rest easy — or go for a bonus walk.", MintBrush)
        s.current > 0 -> Banner("🔥", "Keep your ${s.current}-day streak", "%,d steps left today. A 20-minute walk covers it.".format((goal - state.todaySteps).coerceAtLeast(0)), FlameBrush)
        else -> Banner("🚀", "Start your streak today", "Hit %,d steps and day one is yours.".format(goal), FlameBrush)
    }
    val (emoji, tip) = Challenges.today(today)
    val second = Banner(emoji, "Today's challenge", tip, VioletBrush)
    val weekly = state.derived.challenges
    val doneCount = weekly.count { it.done }
    val third = Banner("🏆", "Weekly challenges", "$doneCount of ${weekly.size} complete this week. Tap Rewards to see them.", GoldBrush, doneCount / weekly.size.toFloat())
    val next = StreakCalculator.nextMilestone(s.best.coerceAtLeast(s.current))
    val fourth = if (next != null)
        Banner("🏅", "Next badge: $next days", Motivation.streakHint(s), OceanBrush, (s.current.toFloat() / next).coerceIn(0f, 1f))
    else Banner("👑", "Legend", "You've earned every streak badge!", OceanBrush)
    return listOf(first, second, third, fourth)
}

@Composable
private fun WeekRow(days: List<DayStats>, goal: Int) {
    PremiumCard(Modifier.padding(horizontal = 20.dp)) {
        Text("This week", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEachIndexed { i, d ->
                val hit = d.steps >= goal
                val isToday = i == days.lastIndex
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(d.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier.size(38.dp).clip(CircleShape)
                            .background(if (hit) AccentBrush else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.surfaceVariant))
                            .then(if (isToday && !hit) Modifier.border(2.dp, Emerald, CircleShape) else Modifier),
                        Alignment.Center,
                    ) {
                        if (hit) Text("✓", color = Ink, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockExtras(vm: MainViewModel) {
    val connect = rememberConnect(vm)
    PremiumCard(Modifier.padding(horizontal = 20.dp), onClick = connect) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("❤️", fontSize = 30.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Unlock heart rate & sleep", fontWeight = FontWeight.ExtraBold)
                Text("Allow extra access to see data from your Zepp watch.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", fontSize = 26.sp, color = Emerald)
        }
    }
}

@Composable
fun ConnectPanel(vm: MainViewModel, state: UiState) {
    val ctx = LocalContext.current
    val connect = rememberConnect(vm)
    PremiumCard(Modifier.padding(horizontal = 20.dp), padding = 20.dp) {
        when (state.availability) {
            HealthRepository.Availability.UNSUPPORTED -> {
                Text("Health Connect isn't available", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text("Your device doesn't support Health Connect, which is needed to read Zepp and Google Fit data.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HealthRepository.Availability.NEEDS_INSTALL_OR_UPDATE -> {
                Text("Install Health Connect", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text("It's the bridge that lets Zepp and Google Fit share steps with this app.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                GradientButton("Get Health Connect") { ctx.tryStart(vm.repo.installIntent()) }
            }
            else -> {
                Text("Connect in 3 steps", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Text("1️⃣  Turn on Health Connect sync in Zepp and Google Fit")
                Text("2️⃣  Tap below and allow access")
                Text("3️⃣  Walk — your steps appear automatically")
                Spacer(Modifier.height(14.dp))
                GradientButton("Connect Health Connect", onClick = connect)
            }
        }
    }
}

@Composable
fun GradientButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(18.dp)).background(AccentBrush).clickable(onClick = onClick),
        Alignment.Center,
    ) { Text(text, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) }
}
