# Shizuku — hidden/AIDL binder yüzeyi reflection ile çağrılır
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# Timber
-dontwarn org.jetbrains.annotations.**

# Room entity/dao reflection
-keep class com.pinalive.data.** { *; }
