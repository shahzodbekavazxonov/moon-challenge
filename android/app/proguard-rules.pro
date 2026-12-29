# Moon Challenge — ProGuard / R8 Rules

# Kotlinx Serialization & Model DTOs
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.moonchallenge.app.core.model.** { *; }
-keep,includedescriptorclasses class com.moonchallenge.app.core.model.**$$serializer { *; }
-keepclassmembers class com.moonchallenge.app.core.model.** {
    *** Companion;
}

# OkHttp & Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
