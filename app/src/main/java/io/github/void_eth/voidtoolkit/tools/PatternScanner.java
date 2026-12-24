package io.github.void_eth.voidtoolkit.tools;

import android.util.Log;

public class PatternScanner {
    private static final String TAG = "FlutterTLSBypass";

    private static final String[][] ARM64_PATTERNS = {
        {"F? 0F 1C F8 F? 5? 01 A9 F? 5? 02 A9 F? ?? 03 A9 ?? ?? ?? ?? 68 1A 40 F9",
         "0", "ARM64 pattern 1"},
        {"F? 43 01 D1 FE 67 01 A9 F8 5F 02 A9 F6 57 03 A9 F4 4F 04 A9 13 00 40 F9 F4 03 00 AA 68 1A 40 F9",
         "0", "ARM64 pattern 2"},
        {"FF 43 01 D1 FE 67 01 A9 ?? ?? 06 94 ?? 7? 06 94 68 1A 40 F9 15 15 41 F9 B5 00 00 B4 B6 4A 40 F9",
         "0", "ARM64 pattern 3"},
        {"FF ?3 01 D1 F? ?? 01 A9 ?? ?? ?? 94 ?? ?? ?? 52 48 00 00 39 1A 50 40 F9 DA 02 00 B4 48 03 40 F9",
         "1", "ARM64 ssl_crypto_x509_session_verify_cert_chain"},
        {"FE 0F 1C F8 ?? ?? ?? 94 ?? 00 40 F9 ?? 03 00 AA 68 1A 40 F9",
         "0", "ARM64 Flutter 3.x+"},
        {"FF C3 01 D1 FD 7B 01 A9 FC 6F 0C 94 08 C0 46 39 C8 00 00 34 F4 03 1F 2A E0 03 14 2A 65 70 0C 94",
         "1", "ARM64 Android 16+ ssl_crypto_x509"},
    };

    private static final String[][] ARM_PATTERNS = {
        {"2D E9 F? 4? D0 F8 00 80 81 46 D8 F8 18 00 D0 F8",
         "0", "ARM 32-bit pattern"},
    };

    private static final String[][] X64_PATTERNS = {
        {"55 41 57 41 56 41 55 41 54 53 50 49 89 FE 48 8B 1F 48 8B 43 30 4C 8B B8 D0 01 00 00 4D 85 FF 74 67 4D 8B A6 00 08 00 00",
         "0", "x64 pattern newest"},
        {"55 41 57 41 56 41 55 41 54 53 50 49 89 F? 4? 8B ?? 4? 8B 4? 30 4C 8B ?? ?? 0? 00 00 4D 85 ?? 74 1? 4D 8B",
         "0", "x64 pattern 1"},
        {"55 41 57 41 56 41 55 41 54 53 48 83 EC 18 49 89 FF 48 8B 1F 48 8B 43 30 4C 8B A0 28 02 00 00 4D 85 E4 74",
         "0", "x64 pattern 2"},
        {"55 41 57 41 56 41 55 41 54 53 48 83 EC 18 49 89 FE 4C 8B 27 49 8B 44 24 30 48 8B 98 D0 01 00 00 48 85 DB",
         "0", "x64 pattern 3"},
    };

    private static final String[][] X86_PATTERNS = {
        {"55 89 E5 53 57 56 83 E4 F0 83 EC 20 E8 00 00 00 00 5B 81 C3 2B 79 66 00 8B 7D 08 8B 17 8B 42 18 8B 80 88 01",
         "0", "x86 pattern"},
    };

    public static String[][] getPatternsForArch(String arch) {
        switch (arch) {
            case "arm64": return ARM64_PATTERNS;
            case "arm":   return ARM_PATTERNS;
            case "x86_64": return X64_PATTERNS;
            case "x86":   return X86_PATTERNS;
            default:
                Log.w(TAG, "[WARN] Unknown architecture: " + arch);
                return new String[0][0];
        }
    }

    public static long scanFile(String filePath, String arch, int[] retval) {
        NativeBridge bridge = new NativeBridge();
        String[][] patterns = getPatternsForArch(arch);

        for (String[] entry : patterns) {
            String pattern = entry[0];
            int rv = Integer.parseInt(entry[1]);
            String desc = entry[2];

            Log.d(TAG, "[DEBUG] Trying file pattern: " + desc);

            long offset = bridge.findPatternInFile(filePath, pattern);
            if (offset >= 0) {
                Log.i(TAG, "[INFO] Match: " + desc + " at file offset 0x" + Long.toHexString(offset));
                retval[0] = rv;
                return offset;
            }
        }

        Log.w(TAG, "[WARN] No pattern matched in file for " + arch);
        return -1;
    }

    public static long scanMemory(long baseAddr, long size, String arch, int[] retval) {
        NativeBridge bridge = new NativeBridge();
        String[][] patterns = getPatternsForArch(arch);

        for (String[] entry : patterns) {
            String pattern = entry[0];
            int rv = Integer.parseInt(entry[1]);
            String desc = entry[2];

            Log.d(TAG, "[DEBUG] Trying memory pattern: " + desc);

            // Use segment-aware scan that only reads mapped pages
            long offset = bridge.scanModuleForPattern("libflutter.so", pattern);
            if (offset >= 0) {
                Log.i(TAG, "[INFO] Match: " + desc + " at offset 0x" + Long.toHexString(offset));
                retval[0] = rv;
                return offset;
            }
        }

        Log.w(TAG, "[WARN] No pattern matched in memory for " + arch);
        return -1;
    }
}
