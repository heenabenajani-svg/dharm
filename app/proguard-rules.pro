# R8 / ProGuard optimization rules for compact release builds.
# Keeps reflection/JNI classes used by Firebase, WebRTC, ML Kit, and Credential Manager.

-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Firestore DTOs and Cloud models
-keep class com.example.cloud.** { *; }

# WebRTC JNI callbacks
-keep class org.webrtc.** { *; }
-dontwarn org.webrtc.**

# ML Kit dynamic components
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

# Credential Manager & Google Sign-In
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

# Strip verbose debug logs in minified release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}

# Suppress benign warnings from optional transitive annotations
-dontwarn javax.annotation.**
-dontwarn java.lang.instrument.**
-dontwarn org.checkerframework.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn com.google.j2objc.annotations.**
-dontwarn com.google.firebase.ai.**
