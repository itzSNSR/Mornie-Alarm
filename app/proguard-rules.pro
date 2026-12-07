# Mornie Alarm release rules.

# Room generated implementations are referenced reflectively by name.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# kotlinx.serialization generated serializers for backup/update payloads.
-keepattributes *Annotation*, InnerClasses
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    *** serializer(...);
}
-keepclasseswithmembers class ** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Glance/Compose keep what the runtime instantiates.
-keep class androidx.glance.** { *; }
-keep class com.mornie.alarm.widget.** { *; }

# ZXing decodes via reflective class names in a few code paths.
-keep class com.google.zxing.** { *; }
