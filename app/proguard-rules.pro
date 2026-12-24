# Modern Xposed (libxposed) module entry points.
-dontwarn io.github.libxposed.annotation.**
-adaptresourcefilecontents META-INF/xposed/java_init.list
-keep,allowoptimization,allowobfuscation public class * extends io.github.libxposed.api.XposedModule {
    public <init>();
}

# Backdrop liquid-glass toolkit.
-keep class com.kyant.backdrop.** { *; }
-keep class com.kyant.shapes.** { *; }

# Native hooks ported from FlutterTLSBypass. JNI symbol names and the bridge
# must survive R8, and the hook classes are reached only by reflection.
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class io.github.void_eth.voidtoolkit.tools.NativeBridge { *; }
-keep class io.github.void_eth.voidtoolkit.tools.** { *; }
