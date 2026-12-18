package com.rpedometer.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpedometer.app.MainViewModel
import com.rpedometer.app.UiState
import com.rpedometer.app.domain.Weekly
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max

private enum class Editing { NONE, STEPS, POINTS }

@Composable
fun WeeklyGoalScreen(vm: MainViewModel, state: UiState, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val s = state.settings
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf(Editing.NONE) }
    val week = remember(state.stepsByDay, state.sessions, s, offset) { Weekly.summary(offset, state.stepsByDay, state.sessions, s) }
    val recent = remember(state.stepsByDay, s) { Weekly.recentWeeks(state.stepsByDay, s) }
    val fmt = DateTimeFormatter.ofPattern("d MMM")
    val isCurrent = offset == 0
    val stepsLeft = max(0L, week.stepGoal - week.steps)

    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            HeroBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon("←", onBack)
                    Spacer(Modifier.width(12.dp))
                    Text("Weekly goals", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon("‹", { if (offset > -51) offset-- })
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            when (offset) { 0 -> "This week"; -1 -> "Last week"; else -> "${-offset} weeks ago" },
                            color = Color.White, fontWeight = FontWeight.Bold,
                        )
                        Text("${week.start.format(fmt)} – ${week.end.format(fmt)}", color = Color.White.copy(0.7f), fontSize = 12.sp)
                    }
                    RoundIcon("›", { if (offset < 0) offset++ }, enabled = offset < 0)
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth(), Alignment.Center) { DualRing(week.pointsProgress, week.stepProgress, week.points, week.pointsGoal) }
                Spacer(Modifier.height(10.dp))
                Text(
                    when {
                        week.steps >= week.stepGoal && week.points >= week.pointsGoal -> "🎉 Both weekly goals reached!"
                        week.steps >= week.stepGoal -> "🎉 Weekly step goal reached!"
                        isCurrent && week.daysLeft > 0 -> "%,d steps to go — about %,d a day".format(stepsLeft, stepsLeft / week.daysLeft)
                        else -> "%,d steps short of the goal".format(stepsLeft)
                    },
                    color = Color.White, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
            }
        }

        item {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GoalCard("👣 Steps", "%,d".format(week.steps), "of %,d".format(week.stepGoal), Emerald, week.stepProgress, Modifier.weight(1f)) { editing = Editing.STEPS }
                GoalCard("💙 Heart points", "${week.points}", "of ${week.pointsGoal} (est.)", Cyan, week.pointsProgress, Modifier.weight(1f)) { editing = Editing.POINTS }
            }
        }
        item { Text("Tap a card to change its weekly target.", Modifier.padding(horizontal = 24.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }

        item {
            PremiumCard(Modifier.padding(horizontal = 20.dp)) {
                Text("Daily progress", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    week.days.forEach { d ->
                        val p = (d.steps.toFloat() / s.dailyGoal).coerceIn(0f, 1f)
                        val isToday = d.date == LocalDate.now()
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                d.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()), fontSize = 12.sp,
                                fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Normal,
                                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            DayRing(p, d.future, d.steps >= s.dailyGoal)
                        }
                    }
                }
            }
        }

        item {
            PremiumCard(Modifier.padding(horizontal = 20.dp)) {
                Text("Steps per day", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Spacer(Modifier.height(12.dp))
                BarChart(
                    week.days.map { Bar(it.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()), it.steps, it.date.format(DateTimeFormatter.ofPattern("EEE d MMM")), it.date == LocalDate.now()) },
                    s.dailyGoal.toLong(), height = 130.dp,
                )
            }
        }

        item {
            PremiumCard(Modifier.padding(horizontal = 20.dp)) {
                val met = recent.count { it.second }
                Text("Last 8 weeks", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text("You reached the weekly step goal in $met of ${recent.size} weeks", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    recent.forEach { (start, ok) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(10.dp))
                                    .background(if (ok) SolidColor(Emerald) else SolidColor(MaterialTheme.colorScheme.surfaceVariant)),
                                Alignment.Center,
                            ) { if (ok) Text("✓", color = Ink, fontWeight = FontWeight.ExtraBold) }
                            Spacer(Modifier.height(4.dp))
                            Text(start.format(DateTimeFormatter.ofPattern("d/M")), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Heart points are estimated from your workouts (1 point per active minute, 2 for running) and your step pace, since Health Connect doesn't share Google Fit's own score.",
                Modifier.padding(horizontal = 24.dp), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 15.sp,
            )
        }
    }

    when (editing) {
        Editing.STEPS -> NumberInputDialog("Weekly step goal", "steps", Weekly.stepGoal(s), 1000..350_000, { editing = Editing.NONE }) { v ->
            vm.update { it.copy(weeklyStepGoal = v) }; editing = Editing.NONE
        }
        Editing.POINTS -> NumberInputDialog("Weekly heart points", "pts", s.weeklyPointsGoal, 10..2000, { editing = Editing.NONE }) { v ->
            vm.update { it.copy(weeklyPointsGoal = v) }; editing = Editing.NONE
        }
        Editing.NONE -> {}
    }
}

@Composable
private fun RoundIcon(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(if (enabled) 0.16f else 0.06f))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        Alignment.Center,
    ) { Text(text, color = Color.White.copy(if (enabled) 1f else 0.4f), fontSize = 22.sp, fontWeight = FontWeight.Bold) }
}

/** Outer ring = heart points (blue), inner ring = steps (green), like Google Fit's goal rings. */
@Composable
private fun DualRing(points: Float, steps: Float, pointsValue: Int, pointsGoal: Int) {
    val a by animateFloatAsState(points, tween(1400, easing = EaseOutCubic), label = "pts")
    val b by animateFloatAsState(steps, tween(1400, easing = EaseOutCubic), label = "stp")
    Box(Modifier.size(230.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 20.dp.toPx()
            fun ring(inset: Float, progress: Float, color: Color) {
                val d = size.minDimension - inset * 2 - w
                val tl = Offset(center.x - d / 2, center.y - d / 2)
                drawArc(Color.White.copy(0.14f), 0f, 360f, false, tl, Size(d, d), style = Stroke(w))
                drawArc(color, -90f, 360f * progress, false, tl, Size(d, d), style = Stroke(w, cap = StrokeCap.Round))
            }
            ring(4.dp.toPx(), a, Color(0xFF8CC4FF))
            ring(4.dp.toPx() + w + 8.dp.toPx(), b, Color(0xFFB5F5DC))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$pointsValue", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)
            Text("of $pointsGoal pts", color = Color.White.copy(0.75f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun GoalCard(title: String, value: String, sub: String, tint: Color, progress: Float, modifier: Modifier, onClick: () -> Unit) {
    val p by animateFloatAsState(progress, tween(1000, easing = EaseOutCubic), label = "gc")
    PremiumCard(modifier, padding = 14.dp, onClick = onClick) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = tint, letterSpacing = (-0.5).sp)
        Text("$sub  ✎", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(p).clip(CircleShape).background(tint))
        }
    }
}

@Composable
private fun DayRing(progress: Float, future: Boolean, hit: Boolean) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.size(38.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 4.dp.toPx()
            val d = size.minDimension - w
            val tl = Offset(w / 2, w / 2)
            drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(w), alpha = if (future) 0.5f else 1f)
            if (!future) drawArc(Emerald, -90f, 360f * progress, false, tl, Size(d, d), style = Stroke(w, cap = StrokeCap.Round))
        }
        if (hit) Text("✓", fontSize = 14.sp, color = Emerald, fontWeight = FontWeight.ExtraBold)
    }
}

/** Compact card that opens the weekly goals screen. */
@Composable
fun WeeklyGoalCard(state: UiState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val w = remember(state.stepsByDay, state.sessions, state.settings) { Weekly.summary(0, state.stepsByDay, state.sessions, state.settings) }
    val sp by animateFloatAsState(w.stepProgress, tween(1000, easing = EaseOutCubic), label = "wsp")
    PremiumCard(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Weekly goal", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text("%,d of %,d steps · ${w.points} pts".format(w.steps, w.stepGoal), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(sp).clip(CircleShape).background(Emerald))
        }
    }
}
