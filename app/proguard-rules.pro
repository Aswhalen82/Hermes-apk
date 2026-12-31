# Keep Kotlinx Serialization generated serializers & annotations
-keepattributes Signature, Exceptions, EnclosingMethod, InnerClasses, *Annotation*
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.hermes.nativeagent.**$$serializer { *; }
-keepclassmembers class com.hermes.nativeagent.** {
    *** Companion;
}
-keepclasseswithmembers class com.hermes.nativeagent.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep all serialized data models & enums (prevents R8 valueOf / default-arg stripping)
-keep class com.hermes.nativeagent.data.model.** { *; }
-keep class com.hermes.nativeagent.core.linux.LinuxRuntimeMode { *; }
-keep class com.hermes.nativeagent.core.env.ExecutionProfile { *; }
-keepclassmembers enum com.hermes.nativeagent.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Android entry points, foreground services, receivers, and WorkManager workers
-keep public class com.hermes.nativeagent.HermesApp { *; }
-keep public class com.hermes.nativeagent.MainActivity { *; }
-keep public class com.hermes.nativeagent.CrashReportActivity { *; }
-keep public class com.hermes.nativeagent.core.linux.HermesLinuxService { *; }
-keep public class com.hermes.nativeagent.core.notify.ApprovalActionReceiver { *; }
-keep public class com.hermes.nativeagent.core.cron.CronWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# OkHttp & Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.jetbrains.kotlinx.**
