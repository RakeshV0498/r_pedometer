package com.rpedometer.app.ui

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpedometer.app.UiState
import com.rpedometer.app.domain.Achievement
import com.rpedometer.app.domain.Challenge

@Composable
fun RewardsScreen(state: UiState) {
    val d = state.derived
    val done = d.challenges.count { it.done }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = NavClearance), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            SimpleHero("Rewards", "Level up with every step") {
                LevelBar(d.level)
                Spacer(Modifier.height(6.dp))
                Text(
                    d.level.next?.let { "%,d XP to level ${d.level.level + 1}".format(it - d.level.xp) } ?: "Max level reached!",
                    color = androidx.compose.ui.graphics.Color.White.copy(0.7f), fontSize = 12.sp,
                )
                Text("Earn 1 XP per 100 steps, +25 XP each day you reach your goal.", color = androidx.compose.ui.graphics.Color.White.copy(0.55f), fontSize = 11.sp)
            }
        }
        item { SectionTitle("Weekly challenges", trailing = "$done/${d.challenges.size} done · resets Monday") }
        items(d.challenges) { ChallengeCard(it) }
        item { SectionTitle("Achievements", trailing = "${d.achievements.count { it.unlocked }}/${d.achievements.size}") }
        items(d.achievements.chunked(3)) { row ->
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { AchievementTile(it, Modifier.weight(1f)) }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ChallengeCard(c: Challenge) {
    val p by animateFloatAsState(c.progress, tween(1000, easing = EaseOutCubic), label = "ch")
    PremiumCard(Modifier.padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(if (c.done) AccentBrush else SolidColor(MaterialTheme.colorScheme.surfaceVariant)), Alignment.Center) {
                Text(if (c.done) "✓" else c.emoji, fontSize = if (c.done) 22.sp else 22.sp, color = if (c.done) Ink else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(c.title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text(c.desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { p }, Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            color = if (c.done) Emerald else Cyan, trackColor = MaterialTheme.colorScheme.surfaceVariant, drawStopIndicator = {},
        )
        Spacer(Modifier.height(6.dp))
        Text(if (c.done) "Completed 🎉" else c.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (c.done) Emerald else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AchievementTile(a: Achievement, modifier: Modifier) {
    PremiumCard(modifier.alpha(if (a.unlocked) 1f else 0.5f), padding = 12.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(58.dp).clip(CircleShape).background(if (a.unlocked) GoldBrush else SolidColor(MaterialTheme.colorScheme.surfaceVariant)),
                Alignment.Center,
            ) { Text(if (a.unlocked) a.emoji else "🔒", fontSize = 26.sp) }
            Spacer(Modifier.height(8.dp))
            Text(a.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1)
            Text(a.desc, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, lineHeight = 13.sp, minLines = 2, maxLines = 2)
        }
    }
}
