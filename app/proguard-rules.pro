# R8 / ProGuard rules for Offline VN Anti-Scam (v1.0)

# Keep readable source file names and line numbers for Play Console crash deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Core security models and registries
-keep class vn.antiscam.core.security.model.** { *; }
-keep class vn.antiscam.core.security.registry.** { *; }

# Core data Room database, entities, and DAOs
-keep class vn.antiscam.core.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Android Manifest entry points
-keep public class vn.antiscam.android.AntiScamApplication { public <init>(); }
-keep public class vn.antiscam.android.MainActivity { public <init>(); }
-keep public class vn.antiscam.android.ui.alert.FullScreenAlertActivity { public <init>(); }
-keep public class vn.antiscam.android.service.ScamNotificationListener { public <init>(); }
-keep public class vn.antiscam.android.service.ProtectionForegroundService { public <init>(); }
-keep public class vn.antiscam.android.receiver.BootReceiver { public <init>(); }
-keep public class vn.antiscam.android.receiver.PackageAddedReceiver { public <init>(); }

# Strip any Android debug logging in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}
