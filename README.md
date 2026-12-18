# Step Streak

Android daily-activity tracker focused on walking (also shows cycling, running, hiking) with a streak system to keep you motivated.

- **Zepp + Google Fit**: both apps sync into Android **Health Connect**; the app reads steps, distance and workouts from it (de-duplicated).
  - Zepp: Profile → Add accounts → Health Connect → on.
  - Google Fit: Profile → Settings → Health Connect.
- **Streak**: a day counts when steps ≥ goal (default 8,000). Today not yet done keeps yesterday's streak alive. Milestone badges at 3/7/14/30/60/100/200/365 days.
- **Motivation**: progress ring, context-aware messages, evening reminder (only if goal unmet), 7-day chart, 30-day history.

Build: `./gradlew assembleDebug` (needs Android SDK, JDK 17). Tests: `./gradlew testDebugUnitTest`.
Requires Android 9+ (Health Connect is built in on Android 14+; installable from Play Store before that).

## Features (v2)
Onboarding & profile (height/weight for distance + calories) · animated ring, banners, hourly chart · heart rate & sleep (from Zepp via Health Connect) ·
week/month/year charts, records, insights, heatmap · XP levels, weekly challenges, achievements · rest day that keeps streaks alive ·
km/mi, light/dark theme · evening reminder · home-screen widget · share progress.
