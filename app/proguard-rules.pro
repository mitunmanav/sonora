# AGP generates constructor roots for all manifest components, including private
# activities. No app-name reflection or JNI requires additional keep rules.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
