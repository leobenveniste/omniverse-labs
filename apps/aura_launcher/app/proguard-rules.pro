-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn kotlin.**
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Google Home APIs SDK (play-services-home & play-services-home-types)
-keep class com.google.home.** { *; }
-keep interface com.google.home.** { *; }
-keep class com.google.android.gms.home.** { *; }
-keep class com.google.android.gms.internal.home.** { *; }
-dontwarn com.google.home.**
-dontwarn com.google.android.gms.home.**

# Keep kotlinx.coroutines bridge/default-arg methods (e.g., Mutex.unlock$default) called by Home SDK
-keep class kotlinx.coroutines.sync.** { *; }
-keep interface kotlinx.coroutines.sync.** { *; }
-keep class kotlinx.coroutines.** { *; }
-keep interface kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# gRPC & Protobuf (used internally by Google Home SDK)
-keep class io.grpc.** { *; }
-keep interface io.grpc.** { *; }
-dontwarn io.grpc.**
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.protobuf.**

# OkHttp / ErrorProne / Guava annotations referenced by gRPC
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn com.google.errorprone.**
-dontwarn javax.annotation.**
-dontwarn com.google.j2objc.**
-dontwarn org.codehaus.mojo.**
-dontwarn sun.misc.Unsafe
