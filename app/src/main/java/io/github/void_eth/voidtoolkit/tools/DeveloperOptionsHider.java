package io.github.void_eth.voidtoolkit.tools;

import android.util.Log;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModuleInterface;

import java.lang.reflect.Method;

/**
 * Hides developer mode, ADB, and wireless debugging from target apps.
 * Hooks Settings.Global/Secure.getStringForUser and SystemProperties.get
 * to report all developer options as disabled.
 */
public class DeveloperOptionsHider {
    private static final String TAG = "FlutterTLSBypass";

    private static final String[] SETTINGS_KEYS = {
            "development_settings_enabled",
            "adb_enabled",
            "adb_wifi_enabled",
    };

    private static final String[][] PROP_OVERRIDES = {
            {"sys.usb.state", "mtp"},
            {"sys.usb.config", "mtp"},
            {"persist.sys.usb.reboot.func", "mtp"},
            {"init.svc.adbd", "stopped"},
            {"sys.usb.ffs.ready", "0"},
    };

    private final XposedInterface module;

    public DeveloperOptionsHider(XposedInterface module) {
        this.module = module;
    }

    public void install(XposedModuleInterface.PackageReadyParam param) {
        hookSettingsClass("android.provider.Settings$Global", param);
        hookSettingsClass("android.provider.Settings$Secure", param);
        hookSystemProperties(param);
    }

    private void hookSettingsClass(String className, XposedModuleInterface.PackageReadyParam param) {
        try {
            Class<?> settingsClass = Class.forName(className);
            for (Method method : settingsClass.getDeclaredMethods()) {
                if (method.getName().equals("getStringForUser")) {
                    // Fix 3: per-method try/catch
                    try {
                        module.hook(method).intercept(chain -> {
                            Object nameArg = chain.getArg(1);
                            if (nameArg instanceof String) {
                                String name = (String) nameArg;
                                for (String key : SETTINGS_KEYS) {
                                    if (key.equals(name)) {
                                        Log.d(TAG, "[DEV] " + className + "." + name + " -> 0");
                                        return "0";
                                    }
                                }
                            }
                            return chain.proceed();
                        });
                        Log.d(TAG, "[DEV] Hooked " + className + "#getStringForUser");
                    } catch (Throwable t) {
                        Log.w(TAG, "[DEV] Hook failed for " + className + "#getStringForUser: " + t.getMessage());
                    }
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "[DEV] Failed to hook " + className + ": " + t.getMessage());
        }
    }

    private void hookSystemProperties(XposedModuleInterface.PackageReadyParam param) {
        try {
            Class<?> sysPropClass = Class.forName("android.os.SystemProperties",
                    false, param.getDefaultClassLoader());

            for (Method method : sysPropClass.getDeclaredMethods()) {
                String methodName = method.getName();
                if (methodName.equals("get") || methodName.equals("getprop")
                        || methodName.equals("getBoolean") || methodName.equals("getInt")
                        || methodName.equals("getLong")) {
                    // Fix 3: per-method try/catch
                    try {
                        module.hook(method).intercept(chain -> {
                            Object keyArg = chain.getArg(0);
                            if (keyArg instanceof String) {
                                String key = (String) keyArg;
                                for (String[] override : PROP_OVERRIDES) {
                                    if (override[0].equals(key)) {
                                        String fakeValue = override[1];
                                        Log.d(TAG, "[DEV] " + methodName + "(" + key + ") -> " + fakeValue);

                                        Class<?> returnType = method.getReturnType();
                                        if (returnType == boolean.class || returnType == Boolean.class) {
                                            return Boolean.parseBoolean(fakeValue);
                                        } else if (returnType == int.class || returnType == Integer.class) {
                                            try { return Integer.parseInt(fakeValue); }
                                            catch (NumberFormatException e) { return 0; }
                                        } else if (returnType == long.class || returnType == Long.class) {
                                            try { return Long.parseLong(fakeValue); }
                                            catch (NumberFormatException e) { return 0L; }
                                        }
                                        return fakeValue;
                                    }
                                }
                            }
                            return chain.proceed();
                        });
                        Log.d(TAG, "[DEV] Hooked SystemProperties#" + methodName);
                    } catch (Throwable t) {
                        Log.w(TAG, "[DEV] Hook failed for SystemProperties#" + methodName + ": " + t.getMessage());
                    }
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "[DEV] Failed to hook SystemProperties: " + t.getMessage());
        }
    }
}
