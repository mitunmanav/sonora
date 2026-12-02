# ADB pairing discovers the optional TLS provider by name.
-keep class org.conscrypt.Conscrypt { *; }
-keep class io.github.muntashirakon.crypto.** { *; }
# Optional Android 4.x socket adapters; this APK starts at Android 6/API 23.
-dontwarn com.android.org.conscrypt.SSLParametersImpl
-dontwarn org.apache.harmony.xnet.provider.jsse.SSLParametersImpl
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
