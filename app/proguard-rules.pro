-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface

-dontwarn org.jetbrains.annotations.**

-keep class com.appsflyer.** { *; }
-keep class com.android.installreferrer.** { *; }
-dontwarn com.appsflyer.**

-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**

-keep class androidx.security.crypto.** { *; }

-keep class com.icelegendsadventure.icelegendsgame.IceLegendsApp
-keep class com.icelegendsadventure.icelegendsgame.MainActivity
-keep class com.icelegendsadventure.icelegendsgame.GameStore { *; }
-keep class com.icelegendsadventure.icelegendsgame.AssetBitmaps { *; }
-keep class com.icelegendsadventure.icelegendsgame.ui.** { *; }
-keep class com.icelegendsadventure.icelegendsgame.slot.** { *; }
-keep class com.icelegendsadventure.icelegendsgame.audio.** { *; }
-keep class com.icelegendsadventure.icelegendsgame.rime.RimeBootActivity
-keep class com.icelegendsadventure.icelegendsgame.rime.RimePaneActivity
-keep class com.icelegendsadventure.icelegendsgame.rime.RimeAskActivity
-keep class com.icelegendsadventure.icelegendsgame.rime.RimeStillActivity
-keep class com.icelegendsadventure.icelegendsgame.rime.wire.RimePingService
-keepclassmembers class com.icelegendsadventure.icelegendsgame.rime.wire.RimePan$FocusBridge {
    <methods>;
}

-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}
