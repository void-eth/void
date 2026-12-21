# Modern Xposed (libxposed) module entry points.
-dontwarn io.github.libxposed.annotation.**
-adaptresourcefilecontents META-INF/xposed/java_init.list
-keep,allowoptimization,allowobfuscation public class * extends io.github.libxposed.api.XposedModule {
    public <init>();
}

# Backdrop liquid-glass toolkit.
-keep class com.kyant.backdrop.** { *; }
-keep class com.kyant.shapes.** { *; }
