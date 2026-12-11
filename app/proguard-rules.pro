# R8 Optimization & Keep Rules for Aether Browser WebView Wrapper
-optimizationpasses 5
-allowaccessmodification
-repackageclasses 'o'

# Keep AndroidX WebKit & WebViewAssetLoader entry points
-keep class androidx.webkit.** { *; }
-dontwarn androidx.webkit.**

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
