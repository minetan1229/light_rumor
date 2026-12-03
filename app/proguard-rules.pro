-keep class com.lightrumor.** { *; }
-keepclassmembers class com.lightrumor.** {
    native <methods>;
}
-keep interface com.lightrumor.ProgressCallback { *; }
-keep class * implements com.lightrumor.ProgressCallback {
    void onProgress(float, java.lang.String);
}
