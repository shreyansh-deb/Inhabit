# Inhabit ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# Room entities, DAOs, database & KSP-generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.inhabit.app.data.local.** { *; }
-dontwarn androidx.room.**

# DataStore & Preferences models
-keep class com.inhabit.app.data.preferences.** { *; }
-dontwarn androidx.datastore.**

# Jetpack Glance AppWidget & ActionCallback classes
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { <init>(...); *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(...); *; }
-keep class com.inhabit.app.feature.widget.** { *; }

# Manifest components & background alarm/shield engines
-keep public class * extends android.app.Application { *; }
-keep public class * extends android.app.Activity { *; }
-keep public class * extends android.app.Service { <init>(...); *; }
-keep public class * extends android.content.BroadcastReceiver { <init>(...); *; }
-keep class com.inhabit.app.core.alarm.** { *; }
-keep class com.inhabit.app.core.alarm.LockdownOverlayManager$* { *; }
-keep class com.inhabit.app.core.alarm.InhabitAlarmService { *; }
-keep class com.inhabit.app.core.alarm.ReminderFreezeWatcherService { *; }
-keep class com.inhabit.app.core.alarm.FrozenReminderResumer { *; }
-keep class com.inhabit.app.core.shield.** { *; }
-keep class com.inhabit.app.feature.lockdown.** { *; }
-keep class com.inhabit.app.feature.shields.** { *; }
-keep class com.inhabit.app.MainActivity { *; }
-keep class com.inhabit.app.InhabitApplication { *; }

# Auto-Updater, Backup, Crash Handler, Migration, Audio, Glass, Reports & WorkManager
-keep class com.inhabit.app.core.update.** { *; }
-keep class com.inhabit.app.core.update.GitHubReleaseInfo { *; }
-keep class com.inhabit.app.core.backup.** { *; }
-keep class com.inhabit.app.core.backup.InhabitBackupPayload { *; }
-keep class com.inhabit.app.core.backup.BackupPreferencesSnapshot { *; }
-keep class com.inhabit.app.core.crash.** { *; }
-keep class com.inhabit.app.core.migration.** { *; }
-keep class com.inhabit.app.core.audio.** { *; }
-keep class com.inhabit.app.core.haptics.** { *; }
-keep class com.inhabit.app.core.permissions.** { *; }
-keep class com.inhabit.app.core.designsystem.glass.** { *; }
-keep class com.inhabit.app.core.easteregg.** { *; }
-keep class com.inhabit.app.core.reports.** { *; }
-keep class com.inhabit.app.feature.update.** { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class androidx.core.content.FileProvider { *; }
-dontwarn androidx.work.**

# Kotlin Enums & Serialization safety
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepattributes *Annotation*, EnclosingMethod, Signature
-keep,includedescriptorclasses class **$$serializer { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
    public static final ** Companion;
}
-keepclassmembers class * {
    static final ** INSTANCE;
}
-dontwarn kotlinx.serialization.**

# Kotlin Coroutines
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
