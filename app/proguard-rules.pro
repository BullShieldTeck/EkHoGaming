# EkHo Gaming ProGuard rules
-dontwarn java.awt.**
-dontwarn javax.naming.**
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
