# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
# Release hardening: strip source file/line metadata and obfuscate app classes.
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*

# Keep every method exposed to the WebView through addJavascriptInterface.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep the concrete bridge class and its public API used by the HTML/JS layer.
-keep class com.amozeshyar.app.MainActivity$AndroidBridge { *; }
-keepclassmembers class com.amozeshyar.app.MainActivity$AndroidBridge {
    public *;
}
