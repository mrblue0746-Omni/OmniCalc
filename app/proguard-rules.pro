# Keep math engine classes and data models safe under R8 minification
-keep class com.omnicalc.app.engine.** { *; }
-keep class com.omnicalc.app.data.** { *; }
-keep class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
