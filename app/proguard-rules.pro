# Project-specific R8/ProGuard rules for HTML Studio

# Preserve line numbers for readable crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve WebView @JavascriptInterface bridges used by CodeMirror 6 and Live Preview console
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.example.ui.editor.EditorJsBridge { *; }
-keep class com.example.ui.editor.PreviewConsoleBridge { *; }

# Keep Room entities and generated database/DAO classes
-keep class com.example.data.db.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Keep enum values/valueOf used for persisted ProjectMode and DataStore settings
-keepclassmembers enum com.example.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
