package com.rpedometer.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.rpedometer.app.domain.Gamification
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun StatsScreen(state: UiState, openWeekly: () -> Unit) {
    val s = state.settings
    val goal = s.dailyGoal
    val d = state.derived
    val today = LocalDate.now()
    var range by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableStateOf("ALL") }
    val sessions = state.sessions.filter { filter == "ALL" || it.type.name == filter }

    val bars: List<Bar> = remember(state.stepsByDay, range, goal) {
        when (range) {
            0 -> (6 downTo 0).map { today.minusDays(it.toLong()) }.map {
                Bar(it.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()), state.stepsByDay[it] ?: 0L, it.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM")), it == today)
            }
            1 -> (29 downTo 0).map { today.minusDays(it.toLong()) }.map {
                Bar("${it.dayOfMonth}", state.stepsByDay[it] ?: 0L, it.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM")), it == today)
            }
            else -> (11 downTo 0).map { YearMonth.from(today).minusMonths(it.toLong()) }.map { ym ->
                val days = state.stepsByDay.filterKeys { YearMonth.from(it) == ym }
                val avg = if (days.isEmpty()) 0L else days.values.sum() / days.size
                Bar(ym.month.getDisplayName(TextStyle.NARROW, Locale.getDefault()), avg, ym.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " daily avg", ym == YearMonth.from(today))
            }
        }
    }
    val total = bars.sumOf { it.value }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = NavClearance), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            SimpleHero("Statistics", "Trends, records and insights") {
                PillTabs(listOf("Week", "Month", "Year"), range, { range = it })
            }
        }
        item {
            PremiumCard(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(if (range == 2) "Daily average" else "Total steps", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AnimatedNumber(if (range == 2) total / bars.size.coerceAtLeast(1) else total, 30)
                    }
                    if (range != 2) Column(horizontalAlignment = Alignment.End) {
                        Text("Average", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("%,d / day".format(total / bars.size.coerceAtLeast(1)), fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(14.dp))
                BarChart(bars, goal.toLong(), labelEvery = if (range == 1) 5 else 1, height = 160.dp)
            }
        }

        item { WeeklyGoalCard(state, openWeekly, Modifier.padding(horizontal = 20.dp)) }

        item { SectionTitle("Personal records") }
        item {
            val i = d.insights
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RecordTile("🏅", "Best day", "%,d".format(i.bestDay?.steps ?: 0), i.bestDay?.date?.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")) ?: "—", Gold, Modifier.weight(1f))
                    RecordTile("🔥", "Longest streak", "${d.streak.best}", "days", Flame, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RecordTile("🌍", "Lifetime steps", compact(i.lifetime), "last 12 months", Cyan, Modifier.weight(1f))
                    RecordTile("🎯", "Goal hit rate", "${i.goalRate}%", "of active days", Emerald, Modifier.weight(1f))
                }
            }
        }

        item { SectionTitle("Insights") }
        item {
            val i = d.insights
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                i.topWeekday?.let {
                    InsightCard("📆", "You're strongest on ${Gamification.weekdayName(it)}s", "Averaging %,d steps — your most active day of the week.".format(i.topWeekdayAvg))
                }
                if (i.lastMonthSamePeriod > 0) {
                    val pct = ((i.monthSteps - i.lastMonthSamePeriod) * 100.0 / i.lastMonthSamePeriod).roundToInt()
                    InsightCard(
                        if (pct >= 0) "📈" else "📉", "${abs(pct)}% ${if (pct >= 0) "more" else "fewer"} than last month",
                        "%,d steps so far this month vs %,d at this point last month.".format(i.monthSteps, i.lastMonthSamePeriod),
                    )
                }
                InsightCard("⚖️", "30-day average: %,d steps".format(i.avg30), if (i.avg30 >= goal) "You're beating your goal on average. Consider raising it!" else "%,d below your goal on average — small walks add up.".format(goal - i.avg30))
            }
        }

        item { SectionTitle("Last 5 weeks") }
        item { Heatmap(state, goal) }

        item { SectionTitle("Workouts") }
        item {
            Row(Modifier.padding(horizontal = 20.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "All", "WALKING" to "🚶 Walking", "CYCLING" to "🚴 Cycling", "RUNNING" to "🏃 Running", "HIKING" to "🥾 Hiking").forEach { (k, l) ->
                    Chip(l, filter == k) { filter = k }
                }
            }
        }
        if (sessions.isEmpty()) {
            item { Text("Nothing here yet — go move! 🚶", Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(sessions.take(30)) { SessionRow(it, s.useMiles, Modifier.padding(horizontal = 20.dp)) }
        }
    }
}

private fun compact(n: Long) = when {
    n >= 1_000_000 -> "%.1fM".format(n / 1_000_000.0)
    n >= 10_000 -> "%.0fK".format(n / 1000.0)
    else -> "%,d".format(n)
}

@Composable
private fun RecordTile(emoji: String, label: String, value: String, sub: String, tint: Color, modifier: Modifier) {
    PremiumCard(modifier, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 20.sp)
            Spacer(Modifier.width(6.dp))
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = tint, letterSpacing = (-0.5).sp)
        Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InsightCard(emoji: String, title: String, body: String) {
    PremiumCard {
        Row(verticalAlignment = Alignment.Top) {
            Text(emoji, fontSize = 26.sp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Spacer(Modifier.height(2.dp))
                Text(body, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
            }
        }
    }
}

/** 5-week calendar heatmap; brighter = closer to the goal. */
@Composable
private fun Heatmap(state: UiState, goal: Int) {
    val byDate = state.derived.history.associate { it.date to it.steps }
    val today = LocalDate.now()
    val weekStart = today.with(DayOfWeek.MONDAY).minusWeeks(4)
    PremiumCard(Modifier.padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.values().forEach {
                Text(it.getDisplayName(TextStyle.NARROW, Locale.getDefault()), Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (w in 0 until 5) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (dow in 0 until 7) {
                        val date = weekStart.plusDays((w * 7 + dow).toLong())
                        val steps = byDate[date]
                        val visible = !date.isAfter(today) && steps != null
                        val frac = if (steps == null) 0f else (steps.toFloat() / goal).coerceIn(0f, 1f)
                        val bg = when {
                            !visible -> Color.Transparent
                            steps!! >= goal -> Emerald
                            else -> Emerald.copy(alpha = 0.18f + 0.45f * frac)
                        }
                        Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(bg), Alignment.Center) {
                            if (visible) Text(
                                "${date.dayOfMonth}", fontSize = 11.sp,
                                color = if (steps!! >= goal) Ink else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (date == today) FontWeight.ExtraBold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }
    }
}
