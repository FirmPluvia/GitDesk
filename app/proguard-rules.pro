# GitDrop ProGuard Rules
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses

# Kotlinx Serialization
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.gitdrop.app.data.remote.dto.**$$serializer { *; }
-keepclassmembers class com.gitdrop.app.data.remote.dto.** {
    *** Companion;
}
-keepclasseswithmembers class com.gitdrop.app.data.remote.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepattributes Exceptions

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**

# Apache Commons Compress (used in Stage 2+)
-dontwarn org.apache.commons.compress.**
