package io.github.void_eth.voidtoolkit.tools;

import android.os.Build;
import android.util.Log;

import java.io.File;
import java.lang.reflect.Field;

public class NativeBridge {
    private static final String TAG = "FlutterTLSBypass";
    private static boolean loaded = false;

    static {
        try {
            System.loadLibrary("fluttertls");
            loaded = true;
            Log.i(TAG, "[INFO] Native library loaded via loadLibrary");
        } catch (UnsatisfiedLinkError e1) {
            Log.w(TAG, "[WARN] loadLibrary failed: " + e1.getMessage());
            loaded = tryDirectLoad();
        }
    }

    private static boolean tryDirectLoad() {
        String abi = Build.SUPPORTED_ABIS[0];
        // Map ABI name to the directory name Android uses for extracted libs
        // Android extracts to lib/<arch> not lib/<abi>
        String archDir = mapAbiToDir(abi);

        // Strategy 1: Find the module APK path from the classloader string
        // The classloader toString contains the APK path
        String clsStr = NativeBridge.class.getClassLoader().toString();
        Log.d(TAG, "[DEBUG] ClassLoader: " + clsStr);

        String apkPath = extractApkPath(clsStr);
        if (apkPath != null) {
            String apkDir = new File(apkPath).getParent();
            Log.d(TAG, "[DEBUG] Module APK dir: " + apkDir);

            // Try extracted path: <apk-dir>/lib/<archDir>/libfluttertls.so
            String[] tryDirs = { archDir, abi };
            for (String dir : tryDirs) {
                String path = apkDir + "/lib/" + dir + "/libfluttertls.so";
                if (tryLoad(path)) return true;
            }
        }

        // Strategy 2: Use ApplicationInfo nativeLibraryDir if available
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object current = at.getMethod("currentActivityThread").invoke(null);
            if (current != null) {
                Object boundApp = at.getField("mBoundApplication").get(current);
                if (boundApp != null) {
                    Field appInfoField = boundApp.getClass().getField("appInfo");
                    Object appInfo = appInfoField.get(boundApp);
                    if (appInfo != null) {
                        String nativeLibDir = (String) appInfo.getClass()
                                .getField("nativeLibraryDir").get(appInfo);
                        if (nativeLibDir != null) {
                            String path = nativeLibDir + "/libfluttertls.so";
                            if (tryLoad(path)) return true;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        // Strategy 3: Brute-force common paths
        String[] paths = {
            "/data/data/io.github.void_eth.voidtoolkit/lib/libfluttertls.so",
        };
        for (String path : paths) {
            if (tryLoad(path)) return true;
        }

        Log.e(TAG, "[ERROR] Could not load native library from any path");
        return false;
    }

    private static String extractApkPath(String classLoaderStr) {
        // Pattern: "module=/data/app/.../base.apk"
        int idx = classLoaderStr.indexOf("module=");
        if (idx >= 0) {
            int start = idx + 7;
            int end = classLoaderStr.indexOf(",", start);
            if (end < 0) end = classLoaderStr.indexOf("]", start);
            if (end < 0) end = classLoaderStr.length();
            return classLoaderStr.substring(start, end).trim();
        }
        // Fallback: look for /data/app path
        idx = classLoaderStr.indexOf("/data/app/");
        if (idx >= 0) {
            int end = classLoaderStr.indexOf(".apk", idx);
            if (end >= 0) {
                return classLoaderStr.substring(idx, end + 4);
            }
        }
        return null;
    }

    private static boolean tryLoad(String path) {
        File f = new File(path);
        if (!f.exists()) {
            Log.d(TAG, "[DEBUG] Not found: " + path);
            return false;
        }
        try {
            System.load(path);
            Log.i(TAG, "[INFO] Native library loaded from: " + path);
            return true;
        } catch (UnsatisfiedLinkError e) {
            Log.w(TAG, "[WARN] Load failed for " + path + ": " + e.getMessage());
            return false;
        }
    }

    private static String mapAbiToDir(String abi) {
        switch (abi) {
            case "arm64-v8a": return "arm64";
            case "armeabi-v7a": return "arm";
            default: return abi;
        }
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public native long findPatternInFile(String filePath, String pattern);
    public native long findPatternInMemory(long baseAddr, long size, String pattern);
    public native long scanModuleForPattern(String moduleName, String pattern);
    public native int hookFunction(long targetAddr, int retval);
    public native int unhookFunction(long targetAddr);
    public native long getModuleBase(String moduleName);
    public native long getModuleSize(String moduleName);
    public static native void installVPNHooks();
}
