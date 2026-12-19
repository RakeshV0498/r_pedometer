# Health Connect + WorkManager ship consumer rules; keep the HC client defensively.
-keep class androidx.health.** { *; }
-dontwarn androidx.health.**
-keepattributes SourceFile,LineNumberTable
