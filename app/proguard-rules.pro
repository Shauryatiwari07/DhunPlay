# DhunPlay ProGuard / R8 Rules
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Gson & API DTOs
-keep class com.dhunplay.app.data.remote.dto.** { *; }
-keep class com.dhunplay.app.providers.**.dto.** { *; }
-keep class com.google.gson.** { *; }

# Room entities
-keep class com.dhunplay.app.core.database.entity.** { *; }

# OkHttp / Retrofit
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Media3
-keep class androidx.media3.** { *; }
