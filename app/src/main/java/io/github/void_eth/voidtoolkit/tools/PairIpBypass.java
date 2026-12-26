package io.github.void_eth.voidtoolkit.tools;

import android.util.Log;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModuleInterface;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * PairIP Bypass -- defeats Google Play's PairIP wrapper.
 *
 * Two parts:
 *   1. Termination guard: swallows System.exit / Runtime.exit / Runtime.halt /
 *      Process.killProcess calls that come from a com.pairip.* stack frame, so a
 *      failed check can't kill the app.
 *   2. Component neutralizer: once a known PairIP class loads, turns its
 *      void-returning methods into no-ops. The license activity is let through
 *      but finished right away so it never blocks the UI.
 *
 * PairIP classes load late, so a short-lived watcher polls for them (up to 5s)
 * instead of giving up at onPackageReady.
 */
public class PairIpBypass {
    private static final String TAG = "FlutterTLSBypass";

    private static final long DEADLINE_MS = 5000L;
    private static final long POLL_MS = 200L;

    private static final String[] PAIRIP_CLASSES = {
            "com.pairip.SignatureCheck",
            "com.pairip.licensecheck.LicenseClient",
            "com.pairip.licensecheck3.LicenseClientV3",
            "com.pairip.licensecheck.LicenseCheckHelper",
            "com.pairip.licensecheck.LicenseActivity",
    };

    private static final String LICENSE_ACTIVITY = "com.pairip.licensecheck.LicenseActivity";

    private final XposedInterface module;
    private int hookCount = 0;

    public PairIpBypass(XposedInterface module) {
        this.module = module;
    }

    public void install(XposedModuleInterface.PackageReadyParam param) {
        hookCount = 0;
        final ClassLoader cl = param.getDefaultClassLoader();
        final String pkg = param.getPackageName();

        installTermination();

        final Set<String> remaining = new HashSet<>(Arrays.asList(PAIRIP_CLASSES));
        neutralize(cl, remaining);

        if (!remaining.isEmpty()) {
            Thread watcher = new Thread(() -> {
                long deadline = System.currentTimeMillis() + DEADLINE_MS;
                while (!remaining.isEmpty() && System.currentTimeMillis() < deadline) {
                    try {
                        Thread.sleep(POLL_MS);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                    neutralize(cl, remaining);
                }
                if (!remaining.isEmpty()) {
                    Log.w(TAG, "[PairIP] components not located before deadline: " + remaining);
                }
            }, "void-pairip-watcher");
            watcher.setDaemon(true);
            watcher.start();
        }

        Log.i(TAG, "[PairIP] Installed " + hookCount + " PairIP bypass hooks for " + pkg);
    }

    // ==================== 1. Termination guard ====================

    private void installTermination() {
        hookExit(System.class, "exit");
        hookExit(Runtime.class, "exit");
        hookExit(Runtime.class, "halt");
        try {
            hookExit(Class.forName("android.os.Process"), "killProcess");
        } catch (Throwable t) {
            Log.w(TAG, "[PairIP] Process.killProcess hook failed: " + t.getMessage());
        }
    }

    private void hookExit(Class<?> owner, String name) {
        try {
            Method m = owner.getDeclaredMethod(name, int.class);
            module.hook(m).intercept(chain -> {
                if (triggeredByPairIp()) return null; // drop the exit, keep the app alive
                return chain.proceed();
            });
            hookCount++;
        } catch (Throwable t) {
            Log.w(TAG, "[PairIP] " + owner.getName() + "#" + name + " hook failed: " + t.getMessage());
        }
    }

    private static boolean triggeredByPairIp() {
        StackTraceElement[] stack = Thread.currentThread().getStackTrace();
        if (stack == null) return false;
        for (StackTraceElement frame : stack) {
            if (frame != null && frame.getClassName().startsWith("com.pairip.")) return true;
        }
        return false;
    }

    // ==================== 2. Component neutralizer ====================

    private void neutralize(ClassLoader cl, Set<String> remaining) {
        for (String className : new ArrayList<>(remaining)) {
            Class<?> owner;
            try {
                owner = Class.forName(className, false, cl);
            } catch (ClassNotFoundException notLoadedYet) {
                continue; // may still load during the watch window
            } catch (Throwable t) {
                remaining.remove(className);
                continue;
            }
            try {
                if (LICENSE_ACTIVITY.equals(className)) {
                    hookLicenseActivity(owner);
                } else {
                    noOpVoidMethods(owner);
                }
            } catch (Throwable t) {
                Log.w(TAG, "[PairIP] neutralize failed for " + className + ": " + t.getMessage());
            }
            remaining.remove(className);
        }
    }

    private void hookLicenseActivity(Class<?> owner) {
        for (Method m : owner.getDeclaredMethods()) {
            if (!m.getName().equals("onCreate")) continue;
            try {
                module.hook(m).intercept(chain -> {
                    Object result = chain.proceed();
                    try {
                        Object self = chain.getThisObject();
                        if (self != null) self.getClass().getMethod("finish").invoke(self);
                    } catch (Throwable ignored) {
                    }
                    return result;
                });
                hookCount++;
            } catch (Throwable t) {
                Log.w(TAG, "[PairIP] LicenseActivity hook failed: " + t.getMessage());
            }
        }
    }

    private void noOpVoidMethods(Class<?> owner) {
        for (Method m : owner.getDeclaredMethods()) {
            if (Modifier.isAbstract(m.getModifiers())) continue;
            if (m.getReturnType() != void.class) continue;
            try {
                module.hook(m).intercept(chain -> null);
                hookCount++;
            } catch (Throwable t) {
                Log.w(TAG, "[PairIP] " + owner.getName() + "#" + m.getName() + " hook failed: " + t.getMessage());
            }
        }
    }
}
