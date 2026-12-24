package io.github.void_eth.voidtoolkit.tools;

import android.content.pm.ApplicationInfo;
import android.os.Build;
import android.util.Log;

import java.io.File;

public class FlutterDetector {
    private static final String TAG = "FlutterTLSBypass";

    private final ApplicationInfo appInfo;
    private String flutterLibPath;
    private String architecture;
    private boolean isFlutter;

    public FlutterDetector(ApplicationInfo appInfo) {
        this.appInfo = appInfo;
        detect();
    }

    private void detect() {
        String nativeLibDir = appInfo.nativeLibraryDir;
        if (nativeLibDir != null) {
            File libFile = new File(nativeLibDir, "libflutter.so");
            if (libFile.exists()) {
                flutterLibPath = libFile.getAbsolutePath();
                architecture = detectArchFromPath(nativeLibDir);
                isFlutter = true;
                Log.d(TAG, "[DEBUG] Found libflutter.so at: " + flutterLibPath);
                return;
            }
        }

        String sourceDir = appInfo.sourceDir;
        if (sourceDir != null) {
            String baseDir = sourceDir.substring(0, sourceDir.lastIndexOf('/'));
            String[] archDirs = {"arm64", "arm", "x86_64", "x86"};
            for (String arch : archDirs) {
                File libFile = new File(baseDir + "/lib/" + arch + "/libflutter.so");
                if (libFile.exists()) {
                    flutterLibPath = libFile.getAbsolutePath();
                    architecture = arch;
                    isFlutter = true;
                    Log.d(TAG, "[DEBUG] Found libflutter.so at: " + flutterLibPath);
                    return;
                }
            }
        }

        String dataDir = appInfo.dataDir;
        if (dataDir != null) {
            File libFile = new File(dataDir + "/lib/libflutter.so");
            if (libFile.exists()) {
                flutterLibPath = libFile.getAbsolutePath();
                architecture = detectArchFromSystem();
                isFlutter = true;
                Log.d(TAG, "[DEBUG] Found libflutter.so in data dir: " + flutterLibPath);
                return;
            }
        }

        isFlutter = false;
    }

    private String detectArchFromPath(String path) {
        if (path.contains("arm64") || path.contains("aarch64")) return "arm64";
        if (path.contains("x86_64")) return "x86_64";
        if (path.contains("x86")) return "x86";
        if (path.contains("arm")) return "arm";
        return detectArchFromSystem();
    }

    private String detectArchFromSystem() {
        String[] abis = Build.SUPPORTED_ABIS;
        if (abis.length > 0) {
            String abi = abis[0];
            if (abi.contains("arm64")) return "arm64";
            if (abi.contains("x86_64")) return "x86_64";
            if (abi.contains("x86")) return "x86";
            if (abi.contains("arm")) return "arm";
        }
        return "arm64";
    }

    public boolean isFlutterApp() {
        return isFlutter;
    }

    public String getFlutterLibPath() {
        return flutterLibPath;
    }

    public String getArchitecture() {
        return architecture;
    }
}
