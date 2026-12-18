package com.rpedometer.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpedometer.app.UiState
import com.rpedometer.app.domain.ActivityType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ProgressScreen(state: UiState) {
    val goal = state.settings.dailyGoal
    var filter by rememberSaveable { mutableStateOf("ALL") }
    val sessions = state.sessions.filter { filter == "ALL" || it.type.name == filter }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            GradientHeader {
                Text("Your progress", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(12.dp))
                val hist = state.history
                val hit = hist.count { it.steps >= goal }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    HeaderStat("%,d".format(hist.sumOf { it.steps }), "steps · 5 wks")
                    HeaderStat("%,d".format(if (hist.isEmpty()) 0 else hist.sumOf { it.steps } / hist.size), "daily avg")
                    HeaderStat("$hit/${hist.size}", "goals hit")
                    HeaderStat("${state.streak.best}", "best streak")
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        item { BadgesRow(state.streak.best) }
        item { Heatmap(state, goal) }
        item {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Workouts", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                listOf("ALL" to "All", "WALKING" to "🚶", "CYCLING" to "🚴", "RUNNING" to "🏃").forEach { (k, label) ->
                    FilterChip(filter == k, { filter = k }, { Text(label) })
                }
            }
        }
        if (sessions.isEmpty()) {
            item { Text("Nothing here yet — go move! 🚶", Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(sessions.take(30)) { SessionRow(it, Modifier.padding(horizontal = 16.dp)) }
        }
    }
}

@Composable
private fun HeaderStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
    }
}

/** 5-week calendar heatmap; darker green = closer to / past the goal. */
@Composable
private fun Heatmap(state: UiState, goal: Int) {
    val byDate = state.history.associate { it.date to it.steps }
    val today = LocalDate.now()
    val weekStart = today.with(DayOfWeek.MONDAY).minusWeeks(4)
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Last 5 weeks", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Row(Modifier.fillMaxWidth()) {
                DayOfWeek.values().forEach {
                    Text(it.getDisplayName(TextStyle.NARROW, Locale.getDefault()), Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            for (w in 0 until 5) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (d in 0 until 7) {
                        val date = weekStart.plusDays((w * 7 + d).toLong())
                        val steps = byDate[date]
                        val frac = if (steps == null) 0f else (steps.toFloat() / goal).coerceIn(0f, 1f)
                        val bg = when {
                            date.isAfter(today) || steps == null -> Color.Transparent
                            steps >= goal -> Teal
                            else -> Mint.copy(alpha = 0.12f + 0.45f * frac)
                        }
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(bg)
                                .then(if (date == today) Modifier.background(Color.Transparent) else Modifier),
                            Alignment.Center,
                        ) {
                            if (!date.isAfter(today) && steps != null) {
                                Text(
                                    "${date.dayOfMonth}", fontSize = 11.sp,
                                    color = if (steps >= goal) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (date == today) FontWeight.ExtraBold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
