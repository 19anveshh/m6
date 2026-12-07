# Keep Room entities, DAOs, and database implementations
-keep class com.m6.tracker.data.local.db.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Keep Kotlinx Serialization models & generated serializers for JSON Backup/Restore
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.m6.tracker.data.backup.**$$serializer { *; }
-keepclassmembers class com.m6.tracker.data.backup.** { *** Companion; }
-keepclasseswithmembers class com.m6.tracker.data.backup.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.m6.tracker.data.local.db.**$$serializer { *; }
-keepclassmembers class com.m6.tracker.data.local.db.** { *** Companion; }
-keepclasseswithmembers class com.m6.tracker.data.local.db.** { kotlinx.serialization.KSerializer serializer(...); }

# Keep WorkManager Workers, Services, and BroadcastReceivers instantiated via reflection
-keep class com.m6.tracker.service.** { *; }
-keepclassmembers class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
