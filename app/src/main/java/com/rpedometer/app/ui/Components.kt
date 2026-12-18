package com.rpedometer.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpedometer.app.domain.ActivitySession
import com.rpedometer.app.domain.DayStats
import com.rpedometer.app.domain.StreakCalculator
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

// ---------- Header ----------

@Composable
fun GradientHeader(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .background(HeroBrush)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        content = content,
    )
}

@Composable
fun StreakChip(days: Int) {
    val pulse by rememberInfiniteTransition(label = "flame").animateFloat(
        0.88f, 1.18f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "scale",
    )
    Row(
        Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.LocalFireDepartment, null,
            tint = if (days > 0) Color(0xFFFFC95E) else Color.White.copy(alpha = 0.6f),
            modifier = Modifier.size(22.dp).scale(if (days > 0) pulse else 1f),
        )
        Spacer(Modifier.width(4.dp))
        Text("$days", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

// ---------- Progress ring ----------

@Composable
fun ProgressRing(steps: Long, goal: Int, modifier: Modifier = Modifier) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(steps, goal) { target = steps.toFloat() }
    val animated by animateFloatAsState(target, tween(1500, easing = EaseOutCubic), label = "steps")
    val progress = (animated / goal).coerceIn(0f, 1f)
    val done = steps >= goal

    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        0.25f, 0.6f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "glowAlpha",
    )

    Box(modifier.size(250.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(14.dp)) {
            val w = 26.dp.toPx()
            val inset = w / 2
            val arcSize = Size(size.width - w, size.height - w)
            val topLeft = Offset(inset, inset)
            drawArc(Color.White.copy(alpha = 0.22f), 0f, 360f, false, topLeft, arcSize, style = Stroke(w))
            if (done) drawArc(Color.White.copy(alpha = glow), -90f, 360f, false, topLeft, arcSize, style = Stroke(w + 14.dp.toPx()))
            drawArc(
                Brush.sweepGradient(listOf(Color(0xFFFFE27A), Color.White, Color(0xFFFFE27A))),
                -90f, 360f * progress, false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Round),
            )
            // knob at the arc tip
            val angle = Math.toRadians((-90 + 360.0 * progress))
            val r = (size.width - w) / 2
            drawCircle(
                Color.White, w / 2 + 3.dp.toPx(),
                Offset(size.width / 2 + (r * cos(angle)).toFloat(), size.height / 2 + (r * sin(angle)).toFloat()),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("👣", fontSize = 26.sp)
            Text("%,d".format(animated.roundToLong()), color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold)
            Text("of %,d steps".format(goal), color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
        }
    }
}

// ---------- Banners ----------

data class Banner(val emoji: String, val title: String, val body: String, val brush: Brush, val progress: Float? = null)

@Composable
fun BannerPager(banners: List<Banner>) {
    val pager = rememberPagerState { banners.size }
    LaunchedEffect(banners.size) {
        while (true) {
            delay(4500)
            pager.animateScrollToPage((pager.currentPage + 1) % banners.size)
        }
    }
    Column {
        HorizontalPager(pager, contentPadding = PaddingValues(horizontal = 16.dp), pageSpacing = 12.dp) { i ->
            BannerCard(banners[i])
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(banners.size) { i ->
                val on = pager.currentPage == i
                val w by animateFloatAsState(if (on) 20f else 7f, label = "dot")
                Box(
                    Modifier.padding(3.dp).height(7.dp).width(w.dp).clip(CircleShape)
                        .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        }
    }
}

@Composable
private fun BannerCard(b: Banner) {
    Box(Modifier.fillMaxWidth().height(128.dp).clip(RoundedCornerShape(24.dp)).background(b.brush)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(alpha = 0.12f), 90.dp.toPx(), Offset(size.width - 20.dp.toPx(), 10.dp.toPx()))
            drawCircle(Color.White.copy(alpha = 0.10f), 50.dp.toPx(), Offset(size.width - 110.dp.toPx(), size.height))
        }
        Row(Modifier.fillMaxSize().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(b.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(4.dp))
                Text(b.body, color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp, lineHeight = 17.sp, maxLines = 3)
                b.progress?.let {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { it }, Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                        color = Color.White, trackColor = Color.White.copy(alpha = 0.3f),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(b.emoji, fontSize = 46.sp)
        }
    }
}

// ---------- Stat tiles ----------

@Composable
fun StatTile(emoji: String, value: String, unit: String, tint: Color, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(tint.copy(alpha = 0.15f)), Alignment.Center) { Text(emoji, fontSize = 20.sp) }
            Spacer(Modifier.height(8.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(unit, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------- Week streak row ----------

@Composable
fun WeekStreakRow(days: List<DayStats>, goal: Int) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("This week", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                days.forEachIndexed { idx, d ->
                    val hit = d.steps >= goal
                    val isToday = idx == days.lastIndex
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            d.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            Modifier.size(38.dp).clip(CircleShape).background(
                                when {
                                    hit -> Brush.linearGradient(listOf(Teal, Mint))
                                    else -> Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant))
                                }
                            ),
                            Alignment.Center,
                        ) {
                            when {
                                hit -> Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                isToday -> Text("•", color = Flame, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- Weekly chart ----------

@Composable
fun WeeklyChart(days: List<DayStats>, goal: Int) {
    val max = maxOf(goal.toLong(), days.maxOfOrNull { it.steps } ?: 0L).toFloat() * 1.1f
    val grow = remember { Animatable(0f) }
    LaunchedEffect(days) { grow.snapTo(0f); grow.animateTo(1f, tween(900, easing = EaseOutCubic)) }
    val barTrack = MaterialTheme.colorScheme.surfaceVariant
    val lineColor = MaterialTheme.colorScheme.onSurfaceVariant
    val avg = if (days.isEmpty()) 0 else days.sumOf { it.steps } / days.size

    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Weekly activity", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text("avg %,d".format(avg), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
            Canvas(Modifier.fillMaxWidth().height(130.dp)) {
                val n = days.size
                val slot = size.width / n
                val barW = slot * 0.5f
                days.forEachIndexed { i, d ->
                    val x = i * slot + (slot - barW) / 2
                    val h = size.height * (d.steps / max) * grow.value
                    drawRoundRect(barTrack, Offset(x, 0f), Size(barW, size.height), androidx.compose.ui.geometry.CornerRadius(barW / 2), alpha = 0.5f)
                    val brush = if (d.steps >= goal) Brush.verticalGradient(listOf(Mint, Teal)) else Brush.verticalGradient(listOf(Color(0xFFFFB45E), Flame))
                    drawRoundRect(brush, Offset(x, size.height - h), Size(barW, h.coerceAtLeast(barW)), androidx.compose.ui.geometry.CornerRadius(barW / 2))
                }
                val gy = size.height * (1 - goal / max)
                drawLine(lineColor, Offset(0f, gy), Offset(size.width, gy), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f)), alpha = 0.6f)
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                days.forEach { d ->
                    Text(
                        d.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text("- - -  goal %,d".format(goal), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------- Badges ----------

@Composable
fun BadgesRow(bestStreak: Int) {
    Column {
        Text("Achievements", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(10.dp))
        androidx.compose.foundation.lazy.LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(StreakCalculator.MILESTONES.size) { i ->
                val m = StreakCalculator.MILESTONES[i]
                val unlocked = bestStreak >= m
                val scale by animateFloatAsState(if (unlocked) 1f else 0.92f, label = "badge")
                Column(Modifier.width(78.dp).scale(scale), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(66.dp).clip(CircleShape).background(
                            if (unlocked) Brush.linearGradient(listOf(Gold, Flame))
                            else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant))
                        ),
                        Alignment.Center,
                    ) {
                        if (unlocked) Text(badgeEmoji(m), fontSize = 30.sp)
                        else Icon(Icons.Filled.Lock, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("$m days", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun badgeEmoji(m: Int) = when {
    m >= 365 -> "👑"
    m >= 100 -> "🏆"
    m >= 30 -> "🥇"
    m >= 14 -> "🥈"
    m >= 7 -> "🥉"
    else -> "⭐"
}

// ---------- Workout row ----------

@Composable
fun SessionRow(s: ActivitySession, modifier: Modifier = Modifier) {
    val tint = when (s.type.name) { "CYCLING" -> Sky; "RUNNING" -> Flame; "HIKING" -> Grape; else -> Mint }
    Card(modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(tint.copy(alpha = 0.15f)), Alignment.Center) {
                Text(s.type.emoji, fontSize = 24.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.type.label, fontWeight = FontWeight.Bold)
                Text(
                    "${s.start.format(DateTimeFormatter.ofPattern("EEE d MMM · HH:mm"))} · ${s.source}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("%.2f km".format(s.distanceMeters / 1000), fontWeight = FontWeight.Bold, color = tint)
                Text("${s.duration.toMinutes()} min", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---------- Confetti ----------

private class Particle(
    val x: Float = Random.nextFloat(), val startY: Float = -Random.nextFloat() * 0.3f,
    val speed: Float = 0.7f + Random.nextFloat() * 0.9f, val phase: Float = Random.nextFloat() * 6f,
    val spin: Float = (Random.nextFloat() - 0.5f) * 900f, val color: Color = listOf(Gold, Flame, Mint, Sky, Grape, Color(0xFFFF5C8A)).random(),
)

@Composable
fun Confetti(onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val particles = remember { List(80) { Particle() } }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(3200, easing = LinearEasing))
        onDone()
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = progress.value
        val alpha = if (t > 0.75f) (1f - t) / 0.25f else 1f
        particles.forEach { p ->
            val x = (p.x + sin(t * 8f + p.phase) * 0.03f) * size.width
            val y = (p.startY + t * p.speed * 1.3f) * size.height
            rotate(p.spin * t, Offset(x, y)) {
                drawRect(p.color, Offset(x - 8f, y - 5f), Size(16f, 10f), alpha = alpha.coerceIn(0f, 1f))
            }
        }
    }
}
