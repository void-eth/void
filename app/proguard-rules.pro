# Keep the Xposed/LSPosed module entry points so the framework can load them.
-keep class com.voidtoolkit.xposed.** { *; }

# Backdrop liquid-glass library uses RuntimeShader reflection on some paths.
-keep class com.kyant.backdrop.** { *; }
-keep class com.kyant.shapes.** { *; }
