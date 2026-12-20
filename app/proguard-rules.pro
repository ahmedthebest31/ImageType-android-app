-keep class com.ahmedsamy.imagetype.util.Template { *; }

# --- Strip logging in release ---
# -assumenosideeffects only works when R8 is allowed to optimize. -dontoptimize
# used to be set here, which silently made the block below do nothing, so the
# release build kept every Log call it was meant to remove.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
