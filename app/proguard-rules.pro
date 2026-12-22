# Room & Serialization keep rules
-keepclassmembers class * extends androidx.room.RoomDatabase { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclassmembers class com.hdplayer.feature.updater.** { *; }
# Media3
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
# Tink
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
