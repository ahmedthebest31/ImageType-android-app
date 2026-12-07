-keep class com.ahmedsamy.imagetype.util.Template { *; }

# --- Keep Moshi's generated adapters ---
-keep class *JsonAdapter { *; }

# --- Strip logging in release (Correct & Active Implementation) ---
-dontoptimize
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# --- Google Play In-App Review (R8 full mode defensive keeps) ---
-keep class com.google.android.play.core.review.** { *; }
-keep class com.google.android.play.core.ktx.** { *; }
-dontwarn com.google.android.play.core.**