package io.github.void_eth.voidtoolkit.tools;

import android.net.LinkProperties;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.util.Log;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModuleInterface;

import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

/**
 * Hides active VPN from target apps.
 * Java tier (A-H): hooks Android APIs via libxposed.
 * Native tier (I): hooks getifaddrs/open via bundled .so (loaded separately).
 */
public class VPNHider {
    private static final String TAG = "FlutterTLSBypass";

    private static final int TRANSPORT_VPN = 4;
    private static final int NET_CAPABILITY_NOT_VPN = 15;
    private static final int TYPE_VPN = 17;

    private static final String[] TUNNEL_PREFIXES = {"tun", "ppp", "tap", "wg"};

    private final XposedInterface module;
    private int hookCount = 0;

    public VPNHider(XposedInterface module) {
        this.module = module;
    }

    public void install(XposedModuleInterface.PackageReadyParam param) {
        hookCount = 0;
        ClassLoader cl = param.getDefaultClassLoader();

        // A. NetworkCapabilities
        hookNetworkCapabilities(cl);

        // B. ConnectivityManager
        hookConnectivityManager(cl);

        // C. LinkProperties + NetworkInfo
        hookLinkProperties(cl);
        hookNetworkInfo(cl);

        // D. NetworkInterface enumeration
        hookNetworkInterface(cl);

        // E. Settings queries
        hookSettingsVPN(cl);

        // F. VpnService
        hookVpnService(cl);

        // G. System properties
        hookSystemPropertiesVPN(cl);

        // I. Native tier -- load native hooks
        loadNativeVPNHooks();

        Log.i(TAG, "[VPN] Installed " + hookCount + " VPN hiding hooks for " + param.getPackageName());
    }

    static boolean isTunnelName(String name) {
        if (name == null) return false;
        for (String prefix : TUNNEL_PREFIXES) {
            if (name.startsWith(prefix)) return true;
        }
        return false;
    }

    /** Check if a DNS address looks like it was pushed by a VPN (private range). */
    private static boolean isVpnDnsAddress(String addr) {
        if (addr == null || addr.isEmpty()) return false;
        // Common VPN-pushed DNS ranges: 10.x.x.x, 172.16-31.x.x, 100.64-127.x.x (CGNAT/WG)
        if (addr.startsWith("10.")) return true;
        if (addr.startsWith("100.")) {
            try {
                int second = Integer.parseInt(addr.split("\\.")[1]);
                if (second >= 64 && second <= 127) return true; // CGNAT range (WireGuard)
            } catch (Throwable ignored) {}
        }
        if (addr.startsWith("172.")) {
            try {
                int second = Integer.parseInt(addr.split("\\.")[1]);
                if (second >= 16 && second <= 31) return true;
            } catch (Throwable ignored) {}
        }
        return false;
    }

    // ==================== A. NetworkCapabilities ====================

    private void hookNetworkCapabilities(ClassLoader cl) {
        tryHookClass(cl, "android.net.NetworkCapabilities", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                try {
                    String name = m.getName();
                    if (name.equals("hasTransport") && m.getParameterCount() == 1) {
                        module.hook(m).intercept(chain -> {
                            int transport = (int) chain.getArg(0);
                            if (transport == TRANSPORT_VPN) return false;
                            return chain.proceed();
                        });
                        hookCount++;
                    } else if (name.equals("hasCapability") && m.getParameterCount() == 1) {
                        module.hook(m).intercept(chain -> {
                            int cap = (int) chain.getArg(0);
                            if (cap == NET_CAPABILITY_NOT_VPN) return true;
                            return chain.proceed();
                        });
                        hookCount++;
                    } else if (name.equals("getTransportTypes") && m.getReturnType() == int[].class) {
                        // API 31+: remove TRANSPORT_VPN from the array
                        module.hook(m).intercept(chain -> {
                            int[] result = (int[]) chain.proceed();
                            if (result == null) return result;
                            int count = 0;
                            for (int t : result) { if (t != TRANSPORT_VPN) count++; }
                            if (count == result.length) return result;
                            int[] filtered = new int[count];
                            int i = 0;
                            for (int t : result) { if (t != TRANSPORT_VPN) filtered[i++] = t; }
                            return filtered;
                        });
                        hookCount++;
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "[VPN] NetworkCapabilities hook failed: " + t.getMessage());
                }
            }
        });
    }

    // ==================== B. ConnectivityManager ====================

    private void hookConnectivityManager(ClassLoader cl) {
        tryHookClass(cl, "android.net.ConnectivityManager", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                try {
                    String name = m.getName();
                    if (name.equals("getNetworkInfo") && m.getParameterCount() == 1
                            && m.getParameterTypes()[0] == int.class) {
                        module.hook(m).intercept(chain -> {
                            int type = (int) chain.getArg(0);
                            if (type == TYPE_VPN) return null;
                            return chain.proceed();
                        });
                        hookCount++;
                    } else if (name.equals("getAllNetworkInfo") && m.getParameterCount() == 0) {
                        module.hook(m).intercept(chain -> {
                            NetworkInfo[] infos = (NetworkInfo[]) chain.proceed();
                            if (infos == null) return infos;
                            List<NetworkInfo> filtered = new ArrayList<>();
                            for (NetworkInfo info : infos) {
                                if (info != null && info.getType() != TYPE_VPN) {
                                    filtered.add(info);
                                }
                            }
                            return filtered.toArray(new NetworkInfo[0]);
                        });
                        hookCount++;
                    } else if (name.equals("getDefaultProxy") && m.getParameterCount() == 0) {
                        // Fix 4: Only hide proxy when VPN is the source, not for WiFi/corporate proxies
                        module.hook(m).intercept(chain -> {
                            Object proxy = chain.proceed();
                            if (proxy == null) return null;
                            // Check if a VPN transport is active -- if not, keep the proxy
                            try {
                                Object cm = chain.getThisObject();
                                Method getActiveCaps = cm.getClass().getMethod(
                                        "getNetworkCapabilities",
                                        Class.forName("android.net.Network"));
                                Method getActive = cm.getClass().getMethod("getActiveNetwork");
                                Object activeNet = getActive.invoke(cm);
                                if (activeNet != null) {
                                    Object caps = getActiveCaps.invoke(cm, activeNet);
                                    if (caps != null) {
                                        Method hasTrans = caps.getClass().getMethod("hasTransport", int.class);
                                        Boolean isVpn = (Boolean) hasTrans.invoke(caps, TRANSPORT_VPN);
                                        if (Boolean.TRUE.equals(isVpn)) return null;
                                    }
                                }
                            } catch (Throwable ignored) {}
                            return proxy;
                        });
                        hookCount++;
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "[VPN] ConnectivityManager hook failed: " + t.getMessage());
                }
            }
        });
    }

    // ==================== C. LinkProperties + NetworkInfo ====================

    private void hookLinkProperties(ClassLoader cl) {
        tryHookClass(cl, "android.net.LinkProperties", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                try {
                    if (m.getName().equals("getInterfaceName") && m.getParameterCount() == 0) {
                        module.hook(m).intercept(chain -> {
                            String iface = (String) chain.proceed();
                            if (isTunnelName(iface)) return null;
                            return iface;
                        });
                        hookCount++;
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "[VPN] LinkProperties hook failed: " + t.getMessage());
                }
            }
        });
    }

    private void hookNetworkInfo(ClassLoader cl) {
        tryHookClass(cl, "android.net.NetworkInfo", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                try {
                    if (m.getName().equals("getType") && m.getParameterCount() == 0
                            && m.getReturnType() == int.class) {
                        module.hook(m).intercept(chain -> {
                            int type = (int) chain.proceed();
                            if (type == TYPE_VPN) return 1; // TYPE_WIFI
                            return type;
                        });
                        hookCount++;
                    } else if (m.getName().equals("getTypeName") && m.getParameterCount() == 0) {
                        module.hook(m).intercept(chain -> {
                            String typeName = (String) chain.proceed();
                            if ("VPN".equalsIgnoreCase(typeName)) return "WIFI";
                            return typeName;
                        });
                        hookCount++;
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "[VPN] NetworkInfo hook failed: " + t.getMessage());
                }
            }
        });
    }

    // ==================== D. NetworkInterface ====================

    private void hookNetworkInterface(ClassLoader cl) {
        tryHookClass(cl, "java.net.NetworkInterface", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                try {
                    String name = m.getName();
                    if (name.equals("getNetworkInterfaces") && m.getParameterCount() == 0) {
                        module.hook(m).intercept(chain -> {
                            Enumeration<NetworkInterface> original =
                                    (Enumeration<NetworkInterface>) chain.proceed();
                            if (original == null) return null;
                            List<NetworkInterface> filtered = new ArrayList<>();
                            while (original.hasMoreElements()) {
                                NetworkInterface ni = original.nextElement();
                                if (ni != null && !isTunnelName(ni.getName())) {
                                    filtered.add(ni);
                                }
                            }
                            return Collections.enumeration(filtered);
                        });
                        hookCount++;
                    } else if (name.equals("getByName") && m.getParameterCount() == 1
                            && m.getParameterTypes()[0] == String.class) {
                        module.hook(m).intercept(chain -> {
                            String ifName = (String) chain.getArg(0);
                            if (isTunnelName(ifName)) return null;
                            return chain.proceed();
                        });
                        hookCount++;
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "[VPN] NetworkInterface hook failed: " + t.getMessage());
                }
            }
        });
    }

    // ==================== E. Settings ====================

    private void hookSettingsVPN(ClassLoader cl) {
        String[] settingsClasses = {
                "android.provider.Settings$Secure",
                "android.provider.Settings$Global",
        };
        String[] vpnKeys = {"always_on_vpn_app", "always_on_vpn_lockdown"};

        for (String className : settingsClasses) {
            tryHookClass(cl, className, clazz -> {
                for (Method m : clazz.getDeclaredMethods()) {
                    try {
                        String mName = m.getName();
                        if ((mName.equals("getString") || mName.equals("getStringForUser"))
                                && m.getParameterCount() >= 2) {
                            module.hook(m).intercept(chain -> {
                                Object keyArg = chain.getArg(1);
                                if (keyArg instanceof String) {
                                    for (String vpnKey : vpnKeys) {
                                        if (vpnKey.equals(keyArg)) return null;
                                    }
                                }
                                return chain.proceed();
                            });
                            hookCount++;
                        } else if (mName.equals("getInt") && m.getParameterCount() >= 2) {
                            module.hook(m).intercept(chain -> {
                                Object keyArg = chain.getArg(1);
                                if (keyArg instanceof String) {
                                    for (String vpnKey : vpnKeys) {
                                        if (vpnKey.equals(keyArg)) return 0;
                                    }
                                }
                                return chain.proceed();
                            });
                            hookCount++;
                        }
                    } catch (Throwable t) {
                        Log.w(TAG, "[VPN] Settings hook failed: " + t.getMessage());
                    }
                }
            });
        }
    }

    // ==================== F. VpnService ====================

    private void hookVpnService(ClassLoader cl) {
        tryHookClass(cl, "android.net.VpnService", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                try {
                    if (m.getName().equals("prepare") && m.getParameterCount() == 1) {
                        module.hook(m).intercept(chain -> null);
                        hookCount++;
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "[VPN] VpnService hook failed: " + t.getMessage());
                }
            }
        });
    }

    // ==================== G. System properties ====================

    private void hookSystemPropertiesVPN(ClassLoader cl) {
        tryHookClass(cl, "android.os.SystemProperties", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                try {
                    if (m.getName().equals("get") && m.getParameterCount() >= 1) {
                        module.hook(m).intercept(chain -> {
                            String key = (String) chain.getArg(0);
                            if (key != null && key.startsWith("net.dns")) {
                                // Fix 5: Only blank DNS that resolves to VPN tunnel addresses
                                // Check if the value points to a typical VPN DNS (10.x, 172.16-31.x)
                                String value = (String) chain.proceed();
                                if (value != null && isVpnDnsAddress(value)) {
                                    return "";
                                }
                                return value;
                            }
                            return chain.proceed();
                        });
                        hookCount++;
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "[VPN] SystemProperties hook failed: " + t.getMessage());
                }
            }
        });
    }

    // ==================== I. Native tier ====================

    private void loadNativeVPNHooks() {
        // The native lib (libfluttertls.so) is already loaded by NativeBridge.
        // Call native method to install VPN-hiding hooks (getifaddrs filter, /proc filter).
        try {
            if (NativeBridge.isLoaded()) {
                NativeBridge.installVPNHooks();
                hookCount++;
                Log.i(TAG, "[VPN] Native VPN hooks installed");
            } else {
                Log.w(TAG, "[VPN] Native lib not loaded, skipping native VPN hooks");
            }
        } catch (Throwable t) {
            Log.w(TAG, "[VPN] Native VPN hooks failed: " + t.getMessage());
        }
    }

    // ==================== Utility ====================

    private void tryHookClass(ClassLoader cl, String className, ClassHooker hooker) {
        try {
            Class<?> clazz;
            if (cl != null) {
                clazz = Class.forName(className, true, cl);
            } else {
                clazz = Class.forName(className);
            }
            hooker.hook(clazz);
            Log.d(TAG, "[VPN] Hooked " + className);
        } catch (ClassNotFoundException e) {
            // Expected for classes not in this app
        } catch (Throwable t) {
            Log.w(TAG, "[VPN] Failed " + className + ": " + t.getMessage());
        }
    }

    @FunctionalInterface
    private interface ClassHooker {
        void hook(Class<?> clazz) throws Throwable;
    }
}
