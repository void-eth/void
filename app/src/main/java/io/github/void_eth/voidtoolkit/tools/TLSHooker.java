package io.github.void_eth.voidtoolkit.tools;

import android.os.Build;
import android.util.Log;

public class TLSHooker {
    private static final String TAG = "FlutterTLSBypass";
    private static final int MAX_WAIT_MS = 30000;
    private static final int POLL_INTERVAL_MS = 200;
    private static final String FLUTTER_LIB = "libflutter.so";

    private static volatile boolean hookAttempted = false;

    private final String packageName;
    private final FlutterDetector detector; // nullable
    private volatile boolean hooked = false;

    public TLSHooker(String packageName, FlutterDetector detector) {
        this.packageName = packageName;
        this.detector = detector;
    }

    public void startHooking() {
        if (hookAttempted) {
            Log.d(TAG, "[DEBUG] Hook already attempted for this process, skipping");
            return;
        }

        if (!NativeBridge.isLoaded()) {
            Log.e(TAG, "[ERROR] Native library not loaded, cannot hook");
            // Don't set hookAttempted -- let a later call retry after lib loads
            return;
        }

        hookAttempted = true;

        Thread hookThread = new Thread(this::waitAndHook, "FlutterTLSBypass-Hook");
        hookThread.setDaemon(true);
        hookThread.start();
    }

    private void waitAndHook() {
        Log.i(TAG, "[INFO] Waiting for libflutter.so in " + packageName);

        // Also try reading maps from Java as fallback
        NativeBridge bridge = new NativeBridge();
        long startTime = System.currentTimeMillis();
        long baseAddr = 0;
        long moduleSize = 0;
        int pollCount = 0;

        while (System.currentTimeMillis() - startTime < MAX_WAIT_MS) {
            baseAddr = bridge.getModuleBase(FLUTTER_LIB);
            pollCount++;
            if (pollCount <= 3 || pollCount % 20 == 0) {
                Log.d(TAG, "[DEBUG] Poll #" + pollCount + " base=0x" + Long.toHexString(baseAddr));
                // Also try Java-based maps reading
                long javaBase = findModuleBaseJava(FLUTTER_LIB);
                Log.d(TAG, "[DEBUG] Java maps base=0x" + Long.toHexString(javaBase));
                if (javaBase != 0 && baseAddr == 0) {
                    baseAddr = javaBase;
                }
            }
            if (baseAddr != 0) {
                moduleSize = bridge.getModuleSize(FLUTTER_LIB);
                Log.i(TAG, "[INFO] libflutter.so loaded at 0x" + Long.toHexString(baseAddr)
                        + " size 0x" + Long.toHexString(moduleSize));
                break;
            }
            try {
                Thread.sleep(POLL_INTERVAL_MS);
            } catch (InterruptedException e) {
                Log.w(TAG, "[WARN] Hook thread interrupted");
                return;
            }
        }

        if (baseAddr == 0) {
            Log.w(TAG, "[WARN] libflutter.so not loaded after timeout in " + packageName);
            return;
        }

        // Small delay to let the library fully initialize
        try {
            Thread.sleep(100);
        } catch (InterruptedException ignored) {
        }

        String arch = getArchitecture();
        Log.i(TAG, "[INFO] Scanning " + arch + " patterns in memory");

        hookFromMemory(baseAddr, moduleSize, bridge, arch);

        if (!hooked && detector != null && detector.getFlutterLibPath() != null) {
            Log.i(TAG, "[INFO] Memory scan failed, trying file scan");
            hookFromFile(detector.getFlutterLibPath(), bridge, arch);
        }
    }

    private String getArchitecture() {
        if (detector != null && detector.getArchitecture() != null) {
            return detector.getArchitecture();
        }
        // Detect from system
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

    private void hookFromMemory(long baseAddr, long moduleSize, NativeBridge bridge, String arch) {
        int[] retval = new int[1];
        long offset = PatternScanner.scanMemory(baseAddr, moduleSize, arch, retval);
        if (offset < 0) {
            Log.w(TAG, "[WARN] No pattern match in memory for " + arch);
            return;
        }

        long targetAddr = baseAddr + offset;
        installHook(bridge, targetAddr, retval[0]);
    }

    private void hookFromFile(String libPath, NativeBridge bridge, String arch) {
        int[] retval = new int[1];
        long offset = PatternScanner.scanFile(libPath, arch, retval);
        if (offset < 0) {
            Log.e(TAG, "[ERROR] No pattern match in file either");
            return;
        }

        long baseAddr = bridge.getModuleBase(FLUTTER_LIB);
        if (baseAddr == 0) {
            Log.e(TAG, "[ERROR] libflutter.so base not found for file offset hook");
            return;
        }

        long targetAddr = baseAddr + offset;
        installHook(bridge, targetAddr, retval[0]);
    }

    private void installHook(NativeBridge bridge, long targetAddr, int retval) {
        Log.i(TAG, "[INFO] Hooking at 0x" + Long.toHexString(targetAddr)
                + " retval=" + retval + " for " + packageName);

        int result = bridge.hookFunction(targetAddr, retval);
        if (result == 0) {
            hooked = true;
            Log.i(TAG, "[INFO] TLS bypass ACTIVE for " + packageName);
        } else {
            Log.e(TAG, "[ERROR] Hook failed with code " + result + " for " + packageName);
        }
    }

    public boolean isHooked() {
        return hooked;
    }

    private static long findModuleBaseJava(String moduleName) {
        try (java.io.BufferedReader br = new java.io.BufferedReader(
                new java.io.FileReader("/proc/self/maps"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.contains(moduleName) && (line.contains("r-xp") || line.contains("r--p"))) {
                    String addrPart = line.split("-")[0];
                    return Long.parseLong(addrPart, 16);
                }
            }
        } catch (Throwable t) {
            Log.e(TAG, "[ERROR] Java maps read failed: " + t.getMessage());
        }
        return 0;
    }
}
