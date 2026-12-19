package com.rpedometer.app.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpedometer.app.MainViewModel
import com.rpedometer.app.UiState
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(vm: MainViewModel, state: UiState) {
    val pager = rememberPagerState { 3 }
    val scope = rememberCoroutineScope()
    val s = state.settings
    val connect = rememberConnect(vm)
    var name by remember { mutableStateOf(s.name) }
    val notif = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }

    Box(Modifier.fillMaxSize()) {
        HeroBox(Modifier.fillMaxSize().clip(RoundedCornerShape(0.dp))) {}
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp)) {
            HorizontalPager(pager, Modifier.weight(1f), userScrollEnabled = false) { page ->
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    when (page) {
                        0 -> {
                            val bob by rememberInfiniteTransition(label = "b").animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "s")
                            Text("👟", fontSize = 110.sp, modifier = Modifier.scale(bob))
                            Spacer(Modifier.height(24.dp))
                            Text("Walk. Streak.\nLevel up.", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, lineHeight = 42.sp, letterSpacing = (-1).sp)
                            Spacer(Modifier.height(12.dp))
                            Text("Turn every step from your Zepp watch and Google Fit into streaks, badges and weekly challenges.", color = Color.White.copy(0.75f), textAlign = TextAlign.Center)
                        }
                        1 -> {
                            Text("Let's personalise", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                            Text("For accurate distance & calories", color = Color.White.copy(0.7f))
                            Spacer(Modifier.height(20.dp))
                            PremiumCard {
                                OutlinedTextField(
                                    name, { name = it; vm.update { st -> st.copy(name = it) } },
                                    Modifier.fillMaxWidth(), label = { Text("Your name (optional)") }, singleLine = true, shape = RoundedCornerShape(16.dp),
                                )
                                Spacer(Modifier.height(8.dp))
                                NumberStepper("Height", s.heightCm, "cm", 100..230, { v -> vm.update { it.copy(heightCm = v) } })
                                NumberStepper("Weight", s.weightKg, "kg", 20..300, { v -> vm.update { it.copy(weightKg = v) } })
                                Spacer(Modifier.height(8.dp))
                                Text("Daily step goal", fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(5000, 8000, 10000, 12000).forEach { g -> Chip("%,d".format(g), s.dailyGoal == g) { vm.update { it.copy(dailyGoal = g) } } }
                                }
                            }
                        }
                        else -> {
                            Text("🔗", fontSize = 90.sp)
                            Spacer(Modifier.height(16.dp))
                            Text("Connect your data", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Zepp and Google Fit share steps through Health Connect.\n\n1. In Zepp: Profile → Add accounts → Health Connect\n2. In Google Fit: Profile → Settings → Health Connect\n3. Tap below to allow Step Streak to read them",
                                color = Color.White.copy(0.8f), textAlign = TextAlign.Center, lineHeight = 21.sp,
                            )
                            Spacer(Modifier.height(20.dp))
                            GradientButton("Connect Health Connect", onClick = connect)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.Center) {
                repeat(3) { i ->
                    Box(Modifier.padding(3.dp).size(if (pager.currentPage == i) 22.dp else 8.dp, 8.dp).clip(CircleShape).background(if (pager.currentPage == i) Emerald else Color.White.copy(0.3f)))
                }
            }
            val last = pager.currentPage == 2
            GradientButton(if (last) "Start walking" else "Continue") {
                if (last) {
                    if (android.os.Build.VERSION.SDK_INT >= 33) notif.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    vm.update { it.copy(onboarded = true) }
                }
                else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            }
            if (last) Text("You can connect later in Profile", Modifier.fillMaxWidth().padding(top = 10.dp), color = Color.White.copy(0.55f), textAlign = TextAlign.Center, fontSize = 12.sp)
        }
    }
}
