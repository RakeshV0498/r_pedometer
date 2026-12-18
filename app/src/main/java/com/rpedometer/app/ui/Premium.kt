package com.rpedometer.app.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpedometer.app.domain.ActivitySession
import com.rpedometer.app.domain.LevelInfo
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun isDark() = MaterialTheme.colorScheme.background.luminance() < 0.5f

// ============ Cards & layout ============

@Composable
fun PremiumCard(
    modifier: Modifier = Modifier, padding: Dp = 16.dp, onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    val dark = isDark()
    val border: Brush = if (dark) Brush.linearGradient(listOf(Color.White.copy(0.16f), Color.White.copy(0.03f)))
    else SolidColor(Color(0xFFE2E9F3))
    Column(
        modifier.fillMaxWidth()
            .shadow(if (dark) 0.dp else 8.dp, shape, ambientColor = Color(0x1A1B2B4B), spotColor = Color(0x1A1B2B4B))
            .clip(shape).background(MaterialTheme.colorScheme.surface).border(1.dp, border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp, modifier = Modifier.weight(1f))
        trailing?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

/** Dark hero surface with softly drifting colour glows. */
@Composable
fun HeroBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val t by rememberInfiniteTransition(label = "hero").animateFloat(
        0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "drift",
    )
    Box(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 44.dp, bottomEnd = 44.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF0F2C45), Ink)))
    ) {
        Canvas(Modifier.matchParentSize()) {
            val r1 = size.width * 0.75f
            val c1 = Offset(size.width * (0.15f + 0.25f * t), size.height * 0.28f)
            drawCircle(Brush.radialGradient(listOf(Emerald.copy(0.38f), Color.Transparent), c1, r1), r1, c1)
            val r2 = size.width * 0.65f
            val c2 = Offset(size.width * (0.95f - 0.3f * t), size.height * 0.7f)
            drawCircle(Brush.radialGradient(listOf(Cyan.copy(0.30f), Color.Transparent), c2, r2), r2, c2)
        }
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp), content = content)
    }
}

/** Compact hero for secondary tabs. */
@Composable
fun SimpleHero(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit = {}) {
    HeroBox {
        Text(title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
        Text(subtitle, color = Color.White.copy(0.7f), fontSize = 14.sp)
        Spacer(Modifier.height(14.dp))
        content()
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun Shimmer(modifier: Modifier) {
    val x by rememberInfiniteTransition(label = "sh").animateFloat(
        -300f, 1200f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "x",
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier.clip(RoundedCornerShape(20.dp)).background(
            Brush.linearGradient(listOf(base, Color.White.copy(0.12f), base), Offset(x, 0f), Offset(x + 300f, 120f))
        )
    )
}

// ============ Navigation ============

@Composable
fun FloatingNav(selected: Int, items: List<Pair<ImageVector, String>>, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(34.dp)
    Row(
        modifier.navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp)
            .shadow(18.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape).background(MaterialTheme.colorScheme.surface)
            .border(1.dp, if (isDark()) Color.White.copy(0.1f) else Color(0xFFE2E9F3), shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEachIndexed { i, (icon, label) ->
            val sel = i == selected
            val w by animateFloatAsState(if (sel) 1.9f else 1f, tween(300), label = "navw")
            Row(
                Modifier.weight(w).height(50.dp).clip(CircleShape)
                    .background(if (sel) AccentBrush else SolidColor(Color.Transparent))
                    .clickable(remember { MutableInteractionSource() }, null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onSelect(i)
                    },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, label, tint = if (sel) Ink else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
                AnimatedVisibility(sel) {
                    Text(label, color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
fun PillTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier.fillMaxWidth().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp),
    ) {
        options.forEachIndexed { i, o ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).clip(CircleShape)
                    .background(if (sel) AccentBrush else SolidColor(Color.Transparent))
                    .clickable(remember { MutableInteractionSource() }, null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onSelect(i)
                    }.padding(vertical = 9.dp),
                Alignment.Center,
            ) {
                Text(o, color = if (sel) Ink else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(CircleShape)
            .background(if (selected) AccentBrush else SolidColor(MaterialTheme.colorScheme.surfaceVariant))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (selected) Ink else MaterialTheme.colorScheme.onSurface)
    }
}

// ============ Hero widgets ============

@Composable
fun StreakChip(days: Int) {
    val pulse by rememberInfiniteTransition(label = "flame").animateFloat(
        0.9f, 1.2f, infiniteRepeatable(tween(750), RepeatMode.Reverse), label = "scale",
    )
    Row(
        Modifier.clip(CircleShape).background(Color.White.copy(0.12f)).border(1.dp, Color.White.copy(0.18f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.LocalFireDepartment, null, tint = if (days > 0) Gold else Color.White.copy(0.5f),
            modifier = Modifier.size(22.dp).scale(if (days > 0) pulse else 1f),
        )
        Spacer(Modifier.width(4.dp))
        Text("$days", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
    }
}

@Composable
fun LevelBar(level: LevelInfo, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    val p by animateFloatAsState(level.progress, tween(1200, easing = EaseOutCubic), label = "xp")
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(0.08f))
            .border(1.dp, Color.White.copy(0.12f), RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(GoldBrush), Alignment.Center) {
            Text("${level.level}", color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row {
                Text(level.title, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    if (level.next != null) "%,d / %,d XP".format(level.xp, level.next) else "MAX",
                    color = Color.White.copy(0.7f), fontSize = 12.sp,
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { p }, Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = Gold, trackColor = Color.White.copy(0.15f), drawStopIndicator = {},
            )
        }
    }
}

@Composable
fun AnimatedNumber(value: Long, fontSize: Int, color: Color = Color.Unspecified, weight: FontWeight = FontWeight.ExtraBold) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(value) { target = value.toFloat() }
    val v by animateFloatAsState(target, tween(1200, easing = EaseOutCubic), label = "num")
    Text("%,d".format(v.roundToLong()), fontSize = fontSize.sp, fontWeight = weight, color = color, letterSpacing = (-0.5).sp)
}

@Composable
fun ProgressRing(steps: Long, goal: Int, modifier: Modifier = Modifier) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(steps, goal) { target = steps.toFloat() }
    val animated by animateFloatAsState(target, tween(1700, easing = EaseOutCubic), label = "steps")
    val progress = (animated / goal).coerceIn(0f, 1f)
    val done = steps >= goal
    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        0.35f, 0.9f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "ga",
    )
    Box(modifier.size(280.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val tickOuter = size.minDimension / 2
            val tickInner = tickOuter - 9.dp.toPx()
            val lit = (60 * progress).toInt()
            for (i in 0 until 60) {
                val a = Math.toRadians(i * 6.0 - 90)
                val on = i < lit
                drawLine(
                    if (on) Emerald.copy(alpha = if (done) glow else 1f) else Color.White.copy(0.14f),
                    Offset(c.x + (tickInner * cos(a)).toFloat(), c.y + (tickInner * sin(a)).toFloat()),
                    Offset(c.x + (tickOuter * cos(a)).toFloat(), c.y + (tickOuter * sin(a)).toFloat()),
                    strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round,
                )
            }
            val w = 20.dp.toPx()
            val d = (size.minDimension - 2 * 26.dp.toPx()) - w
            val topLeft = Offset(c.x - d / 2, c.y - d / 2)
            val arc = Size(d, d)
            drawArc(Color.White.copy(0.1f), 0f, 360f, false, topLeft, arc, style = Stroke(w))
            rotate(-90f, c) {
                if (done) drawArc(Emerald.copy(alpha = glow * 0.35f), 0f, 360f, false, topLeft, arc, style = Stroke(w + 16.dp.toPx()))
                drawArc(
                    Brush.sweepGradient(listOf(Cyan, Emerald, Cyan), c), 0f, 360f * progress, false,
                    topLeft, arc, style = Stroke(w, cap = StrokeCap.Round),
                )
            }
            val a = Math.toRadians(-90 + 360.0 * progress)
            val r = d / 2
            val tip = Offset(c.x + (r * cos(a)).toFloat(), c.y + (r * sin(a)).toFloat())
            if (progress > 0.01f) {
                drawCircle(Color.White, w / 2 + 2.dp.toPx(), tip)
                drawCircle(Emerald, w / 4, tip)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("STEPS TODAY", color = Color.White.copy(0.6f), fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
            Text("%,d".format(animated.roundToLong()), color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)
            Text("of %,d".format(goal), color = Color.White.copy(0.7f), fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.clip(CircleShape).background(if (done) AccentBrush else SolidColor(Color.White.copy(0.14f)))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    if (done) "GOAL REACHED ✓" else "${(progress * 100).toInt()}%",
                    color = if (done) Ink else Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                )
            }
        }
    }
}

// ============ Banners ============

data class Banner(val emoji: String, val title: String, val body: String, val brush: Brush, val progress: Float? = null)

@Composable
fun BannerPager(banners: List<Banner>) {
    val pager = rememberPagerState { banners.size }
    LaunchedEffect(banners.size) {
        while (true) {
            delay(4500)
            pager.animateScrollToPage((pager.currentPage + 1) % banners.size, animationSpec = tween(700))
        }
    }
    Column {
        HorizontalPager(pager, contentPadding = PaddingValues(horizontal = 20.dp), pageSpacing = 12.dp) { i ->
            BannerCard(banners[i])
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(banners.size) { i ->
                val on = pager.currentPage == i
                val w by animateFloatAsState(if (on) 22f else 7f, label = "dot")
                Box(
                    Modifier.padding(3.dp).height(7.dp).width(w.dp).clip(CircleShape)
                        .background(if (on) AccentBrush else SolidColor(MaterialTheme.colorScheme.surfaceVariant))
                )
            }
        }
    }
}

@Composable
private fun BannerCard(b: Banner) {
    Box(Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(26.dp)).background(b.brush)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(0.13f), 95.dp.toPx(), Offset(size.width - 10.dp.toPx(), 0f))
            drawCircle(Color.White.copy(0.09f), 55.dp.toPx(), Offset(size.width - 120.dp.toPx(), size.height))
            drawCircle(Color.White.copy(0.07f), 30.dp.toPx(), Offset(40.dp.toPx(), size.height))
        }
        Row(Modifier.fillMaxSize().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(b.title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, letterSpacing = (-0.3).sp)
                Spacer(Modifier.height(4.dp))
                Text(b.body, color = Color.White.copy(0.93f), fontSize = 13.sp, lineHeight = 17.sp, maxLines = 3)
                b.progress?.let {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { it }, Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                        color = Color.White, trackColor = Color.White.copy(0.3f), drawStopIndicator = {},
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(b.emoji, fontSize = 48.sp)
        }
    }
}

// ============ Tiles ============

@Composable
fun StatTile(emoji: String, value: String, unit: String, tint: Color, modifier: Modifier = Modifier) {
    PremiumCard(modifier, padding = 14.dp) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(tint.copy(0.16f)), Alignment.Center) { Text(emoji, fontSize = 19.sp) }
        Spacer(Modifier.height(10.dp))
        Text(value, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, maxLines = 1)
        Text(unit, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ============ Charts ============

data class Bar(val label: String, val value: Long, val caption: String, val highlight: Boolean = false)

@Composable
fun BarChart(bars: List<Bar>, goal: Long?, modifier: Modifier = Modifier, labelEvery: Int = 1, height: Dp = 150.dp, unit: String = "steps") {
    if (bars.isEmpty()) return
    var sel by remember(bars) { mutableIntStateOf(-1) }
    val grow = remember { Animatable(0f) }
    LaunchedEffect(bars) { grow.snapTo(0f); grow.animateTo(1f, tween(900, easing = EaseOutCubic)) }
    val max = maxOf(goal ?: 1L, bars.maxOf { it.value }, 1L).toFloat() * 1.12f
    val track = MaterialTheme.colorScheme.surfaceVariant
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val missed = if (isDark()) Color(0xFF3C4B6E) else Color(0xFFB9C6DD)

    Column(modifier) {
        Text(
            if (sel >= 0) "${bars[sel].caption} · %,d $unit".format(bars[sel].value) else "Tap a bar for details",
            fontSize = 12.sp, color = if (sel >= 0) MaterialTheme.colorScheme.onSurface else muted, fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        Canvas(
            Modifier.fillMaxWidth().height(height).pointerInput(bars) {
                detectTapGestures { o -> sel = (o.x / (size.width.toFloat() / bars.size)).toInt().coerceIn(0, bars.lastIndex) }
            }
        ) {
            val slot = size.width / bars.size
            val barW = (slot * 0.62f).coerceAtLeast(3.dp.toPx())
            bars.forEachIndexed { i, b ->
                val x = i * slot + (slot - barW) / 2
                val h = (size.height * (b.value / max) * grow.value).coerceAtLeast(barW)
                drawRoundRect(track, Offset(x, 0f), Size(barW, size.height), CornerRadius(barW / 2), alpha = 0.45f)
                val met = goal != null && b.value >= goal
                val brush = if (met) Brush.verticalGradient(listOf(Emerald, Cyan)) else SolidColor(missed)
                drawRoundRect(brush, Offset(x, size.height - h), Size(barW, h), CornerRadius(barW / 2), alpha = if (i == sel || b.highlight || sel < 0) 1f else 0.55f)
                if (i == sel) drawRoundRect(Color.White, Offset(x, size.height - h), Size(barW, h), CornerRadius(barW / 2), style = Stroke(1.5.dp.toPx()), alpha = 0.7f)
            }
            if (goal != null) {
                val gy = size.height * (1 - goal / max)
                drawLine(muted, Offset(0f, gy), Offset(size.width, gy), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f)), alpha = 0.7f)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            bars.forEachIndexed { i, b ->
                Text(
                    if (i % labelEvery == 0) b.label else "", Modifier.weight(1f), fontSize = 10.sp,
                    color = muted, maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

// ============ Workout row ============

@Composable
fun SessionRow(s: ActivitySession, useMiles: Boolean, modifier: Modifier = Modifier) {
    val tint = when (s.type.name) { "CYCLING" -> Cyan; "RUNNING" -> Flame; "HIKING" -> Violet; else -> Emerald }
    val km = s.distanceMeters / 1000
    PremiumCard(modifier, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp).clip(RoundedCornerShape(16.dp)).background(tint.copy(0.16f)), Alignment.Center) {
                Text(s.type.emoji, fontSize = 25.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(s.type.label, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "${s.start.format(DateTimeFormatter.ofPattern("EEE d MMM · HH:mm"))} · ${s.source}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(if (useMiles) "%.2f mi".format(km * 0.621371) else "%.2f km".format(km), fontWeight = FontWeight.ExtraBold, color = tint)
                Text("${s.duration.toMinutes()} min", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ============ Confetti ============

private class Particle(
    val x: Float = Random.nextFloat(), val startY: Float = -Random.nextFloat() * 0.3f,
    val speed: Float = 0.7f + Random.nextFloat() * 0.9f, val phase: Float = Random.nextFloat() * 6f,
    val spin: Float = (Random.nextFloat() - 0.5f) * 900f,
    val color: Color = listOf(Gold, Flame, Emerald, Cyan, Violet, Rose).random(),
)

@Composable
fun Confetti(onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val particles = remember { List(90) { Particle() } }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(3400, easing = LinearEasing))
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
