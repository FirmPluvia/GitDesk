# GitDesk ProGuard Rules
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses

# Kotlinx Serialization
-keepclassmembers class kotlinx.serialization.json.** { *; }
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class starx.app.gitdesk.data.remote.dto.**$$serializer { *; }
-keepclassmembers class starx.app.gitdesk.data.remote.dto.** {
    *** Companion;
}
-keepclasseswithmembers class starx.app.gitdesk.data.remote.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class starx.app.gitdesk.domain.model.**$$serializer { *; }
-keepclassmembers class starx.app.gitdesk.domain.model.** {
    *** Companion;
}

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Retrofit & OkHttp
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepattributes Exceptions
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

# Google Tink / Security Crypto compile-time annotations
-dontwarn com.google.errorprone.annotations.**
-dontwarn com.google.j2objc.annotations.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

# libsu & Apache Commons Compress
-keep class com.topjohnwu.superuser.** { *; }
-dontwarn com.topjohnwu.superuser.**
-dontwarn org.apache.commons.compress.**
-dontwarn org.tukaani.xz.**
-dontwarn org.slf4j.**

# JNA & Lazysodium
-keep class com.sun.jna.** { *; }
-keepclassmembers class * extends com.sun.jna.** { *; }
-dontwarn com.sun.jna.**
-keep class com.goterl.lazysodium.** { *; }
-dontwarn com.goterl.lazysodium.**
