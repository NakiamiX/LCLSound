# LCL Sound R8 / ProGuard keep rules
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep class com.lclsound.player.MagiArchiveStore$* { *; }
-dontwarn android.support.**
