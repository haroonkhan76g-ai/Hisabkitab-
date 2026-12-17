# HisabKitab R8 / ProGuard Release Rules

# Preserve line numbers for readable release crash traces while hiding source filenames
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Preserve Room database, generated implementations, DAOs, entities, and TypeConverters
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class com.hisabkitab.app.models.** { *; }
-keep @androidx.room.Dao interface com.hisabkitab.app.database.dao.** { *; }
-keep class com.hisabkitab.app.database.HisabKitabDatabase { *; }
-keep class com.hisabkitab.app.database.HisabKitabDatabase_Impl { *; }
-keep class com.hisabkitab.app.database.Converters { *; }

# Preserve enum constant names and valueOf/entries used in SQLite converters and JSON backups/stores
-keep enum com.hisabkitab.app.models.** { *; }
-keep enum com.hisabkitab.app.settings.** { *; }
-keep enum com.hisabkitab.app.utilities.** { *; }

# Preserve WorkManager workers instantiated via reflection by WorkerFactory
-keep class com.hisabkitab.app.workers.** extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Preserve BroadcastReceivers and Activities declared in AndroidManifest.xml
-keep public class com.hisabkitab.app.MainActivity
-keep public class com.hisabkitab.app.workers.RecurringBootReceiver {
    public <init>();
}
-keep public class com.hisabkitab.app.workers.NotificationActionReceiver {
    public <init>();
}

# Preserve BiometricPrompt callbacks and FragmentActivity integration
-keepclassmembers class * extends androidx.biometric.BiometricPrompt$AuthenticationCallback {
    public *;
}

# Preserve androidx.annotation.Keep and custom backup/model serialization classes
-keep,allowobfuscation @interface androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Coroutines & DataStore safety
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.flow.**
-dontwarn org.slf4j.**
