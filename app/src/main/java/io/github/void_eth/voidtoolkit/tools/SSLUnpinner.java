package io.github.void_eth.voidtoolkit.tools;

import android.net.http.SslError;
import android.util.Log;
import android.webkit.SslErrorHandler;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModuleInterface;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.List;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

/**
 * Multi SSL Unpinning -- hooks every known Android SSL pinning method.
 * Framework classes first (never obfuscated), then per-library hooks.
 * Each hook is isolated in try/catch so a missing class can't abort the rest.
 */
public class SSLUnpinner {
    private static final String TAG = "Void";

    private static final X509TrustManager TRUST_ALL = new X509TrustManager() {
        @Override public void checkClientTrusted(X509Certificate[] chain, String authType) {}
        @Override public void checkServerTrusted(X509Certificate[] chain, String authType) {}
        @Override public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
    };

    private static final TrustManager[] TRUST_ALL_ARRAY = new TrustManager[]{TRUST_ALL};

    private final XposedInterface module;
    private int hookCount = 0;

    public SSLUnpinner(XposedInterface module) {
        this.module = module;
    }

    public void install(XposedModuleInterface.PackageReadyParam param) {
        hookCount = 0;
        ClassLoader cl = param.getDefaultClassLoader();

        // A. Framework core
        hookConscryptTrustManagerImpl(cl);
        hookSSLContextInit();
        hookTrustManagerFactory();
        hookHttpsURLConnection();
        hookConscryptOpenSSL(cl);
        hookConscryptCertPinManager(cl);

        // B. Network security config
        hookNetworkSecurityConfig(cl);
        hookNetworkSecurityTrustManager(cl);
        hookRootTrustManager(cl);

        // C. OkHttp
        hookOkHttp3CertificatePinner(cl);
        hookOkHttp2CertificatePinner(cl);
        hookAndroidOkHttpCertificatePinner(cl);

        // D. Hostname verifiers
        hookOkHostnameVerifiers(cl);

        // E. Hybrid frameworks
        hookCordova(cl);

        // F. Other libraries
        hookTrustKit(cl);
        hookAppmattus(cl);

        // G. WebView
        hookWebViewSslErrors(cl);

        // H. Apache HTTP legacy
        hookApacheHttp(cl);

        Log.i(TAG, "[SSL] Installed " + hookCount + " SSL unpinning hooks for " + param.getPackageName());
    }

    // ==================== A. Framework core ====================

    private void hookConscryptTrustManagerImpl(ClassLoader cl) {
        String[] classNames = {
                "com.android.org.conscrypt.TrustManagerImpl",
                "org.conscrypt.TrustManagerImpl",
        };
        for (String className : classNames) {
            tryHookClass(cl, className, clazz -> {
                for (Method m : clazz.getDeclaredMethods()) {
                    try {
                        String name = m.getName();
                        if (name.equals("verifyChain")) {
                            // Returns List<X509Certificate> -- return the untrusted chain (arg 0)
                            module.hook(m).intercept(chain -> chain.getArg(0));
                            hookCount++;
                        } else if (name.equals("checkServerTrusted")) {
                            Class<?> ret = m.getReturnType();
                            if (ret == void.class) {
                                module.hook(m).intercept(chain -> null);
                            } else if (List.class.isAssignableFrom(ret)) {
                                module.hook(m).intercept(chain -> {
                                    Object arg0 = chain.getArg(0);
                                    if (arg0 instanceof X509Certificate[]) {
                                        return Arrays.asList((X509Certificate[]) arg0);
                                    }
                                    return chain.proceed();
                                });
                            }
                            hookCount++;
                        } else if (name.equals("checkClientTrusted")) {
                            if (m.getReturnType() == void.class) {
                                module.hook(m).intercept(chain -> null);
                                hookCount++;
                            }
                        }
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] Hook failed for " + className + "#" + m.getName() + ": " + t.getMessage());
                    }
                }
            });
        }
    }

    private void hookSSLContextInit() {
        tryHookClass(null, "javax.net.ssl.SSLContext", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals("init") && m.getParameterCount() == 3) {
                    try {
                        module.hook(m).intercept(chain -> {
                            // Replace TrustManager[] (arg 1) with trust-all, keep everything else
                            try {
                                Object km = chain.getArg(0);
                                Object sr = chain.getArg(2);
                                return chain.proceed(new Object[]{km, TRUST_ALL_ARRAY, sr});
                            } catch (Throwable t) {
                                // If arg manipulation fails, just proceed normally
                                return chain.proceed();
                            }
                        });
                        hookCount++;
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] SSLContext.init hook failed: " + t.getMessage());
                    }
                }
            }
        });
    }

    private void hookTrustManagerFactory() {
        tryHookClass(null, "javax.net.ssl.TrustManagerFactory", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals("getTrustManagers") && m.getParameterCount() == 0) {
                    try {
                        module.hook(m).intercept(chain -> TRUST_ALL_ARRAY);
                        hookCount++;
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] TrustManagerFactory hook failed: " + t.getMessage());
                    }
                }
            }
        });
    }

    private void hookHttpsURLConnection() {
        tryHookClass(null, "javax.net.ssl.HttpsURLConnection", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                try {
                    String name = m.getName();
                    if (name.equals("setDefaultHostnameVerifier")
                            || name.equals("setHostnameVerifier")
                            || name.equals("setSSLSocketFactory")) {
                        module.hook(m).intercept(chain -> null);
                        hookCount++;
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "[SSL] HttpsURLConnection hook failed: " + t.getMessage());
                }
            }
        });
    }

    private void hookConscryptOpenSSL(ClassLoader cl) {
        String[] classNames = {
                "com.android.org.conscrypt.OpenSSLSocketImpl",
                "com.android.org.conscrypt.OpenSSLEngineSocketImpl",
                "org.apache.harmony.xnet.provider.jsse.OpenSSLSocketImpl",
        };
        for (String className : classNames) {
            tryHookClass(cl, className, clazz -> {
                for (Method m : clazz.getDeclaredMethods()) {
                    if (m.getName().equals("verifyCertificateChain")) {
                        try {
                            module.hook(m).intercept(chain -> null);
                            hookCount++;
                        } catch (Throwable t) {
                            Log.w(TAG, "[SSL] " + className + " hook failed: " + t.getMessage());
                        }
                    }
                }
            });
        }
    }

    private void hookConscryptCertPinManager(ClassLoader cl) {
        String[] classNames = {
                "com.android.org.conscrypt.CertPinManager",
                "com.commonsware.cwac.netsecurity.conscrypt.CertPinManager",
        };
        for (String className : classNames) {
            tryHookClass(cl, className, clazz -> {
                for (Method m : clazz.getDeclaredMethods()) {
                    try {
                        if (m.getName().equals("isChainValid")) {
                            module.hook(m).intercept(chain -> true);
                            hookCount++;
                        } else if (m.getName().equals("checkChainPinning")) {
                            module.hook(m).intercept(chain -> null);
                            hookCount++;
                        }
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] CertPinManager hook failed: " + t.getMessage());
                    }
                }
            });
        }
    }

    // ==================== B. Network security config ====================

    private void hookNetworkSecurityConfig(ClassLoader cl) {
        tryHookClass(cl, "android.security.net.config.NetworkSecurityConfig", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals("getPins")) {
                    try {
                        Class<?> pinSetClass = Class.forName("android.security.net.config.PinSet");
                        Object emptyPinSet = pinSetClass.getField("EMPTY_PINSET").get(null);
                        if (emptyPinSet != null) {
                            module.hook(m).intercept(chain -> emptyPinSet);
                            hookCount++;
                        }
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] PinSet hook failed: " + t.getMessage());
                    }
                }
            }
        });
    }

    private void hookNetworkSecurityTrustManager(ClassLoader cl) {
        hookCheckServerTrusted(cl, "android.security.net.config.NetworkSecurityTrustManager");
    }

    private void hookRootTrustManager(ClassLoader cl) {
        hookCheckServerTrusted(cl, "android.security.net.config.RootTrustManager");
    }

    /** Shared helper: no-op void checkServerTrusted, return chain for List-returning ones. */
    private void hookCheckServerTrusted(ClassLoader cl, String className) {
        tryHookClass(cl, className, clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                if (!m.getName().equals("checkServerTrusted")) continue;
                try {
                    Class<?> ret = m.getReturnType();
                    if (ret == void.class) {
                        module.hook(m).intercept(chain -> null);
                    } else if (List.class.isAssignableFrom(ret)) {
                        module.hook(m).intercept(chain -> {
                            Object arg0 = chain.getArg(0);
                            if (arg0 instanceof X509Certificate[]) {
                                return Arrays.asList((X509Certificate[]) arg0);
                            }
                            return chain.proceed();
                        });
                    } else {
                        // Unknown return type -- skip to avoid crash
                        continue;
                    }
                    hookCount++;
                } catch (Throwable t) {
                    Log.w(TAG, "[SSL] " + className + "#checkServerTrusted hook failed: " + t.getMessage());
                }
            }
        });
    }

    // ==================== C. OkHttp ====================

    private void hookOkHttp3CertificatePinner(ClassLoader cl) {
        tryHookClass(cl, "okhttp3.CertificatePinner", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                try {
                    String name = m.getName();
                    // check() is void, check$okhttp() is void -- safe to no-op
                    if (name.equals("check") || name.equals("check$okhttp")) {
                        if (m.getReturnType() == void.class) {
                            module.hook(m).intercept(chain -> null);
                        } else {
                            // Some versions return CertificatePinner itself -- proceed without check
                            module.hook(m).intercept(chain -> chain.proceed());
                        }
                        hookCount++;
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "[SSL] OkHttp3 CertificatePinner hook failed: " + t.getMessage());
                }
            }
        });
    }

    private void hookOkHttp2CertificatePinner(ClassLoader cl) {
        hookVoidCheckMethods(cl, "com.squareup.okhttp.CertificatePinner");
    }

    private void hookAndroidOkHttpCertificatePinner(ClassLoader cl) {
        hookVoidCheckMethods(cl, "com.android.okhttp.CertificatePinner");
    }

    /** Hook all check() methods as no-op for a CertificatePinner class. */
    private void hookVoidCheckMethods(ClassLoader cl, String className) {
        tryHookClass(cl, className, clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals("check")) {
                    try {
                        if (m.getReturnType() == void.class) {
                            module.hook(m).intercept(chain -> null);
                        } else {
                            module.hook(m).intercept(chain -> chain.proceed());
                        }
                        hookCount++;
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] " + className + "#check hook failed: " + t.getMessage());
                    }
                }
            }
        });
    }

    // ==================== D. Hostname verifiers ====================

    private void hookOkHostnameVerifiers(ClassLoader cl) {
        String[] classNames = {
                "okhttp3.internal.tls.OkHostnameVerifier",
                "com.squareup.okhttp.internal.tls.OkHostnameVerifier",
                "com.android.okhttp.internal.tls.OkHostnameVerifier",
        };
        for (String className : classNames) {
            tryHookClass(cl, className, clazz -> {
                for (Method m : clazz.getDeclaredMethods()) {
                    if (m.getName().equals("verify") && m.getReturnType() == boolean.class) {
                        try {
                            module.hook(m).intercept(chain -> true);
                            hookCount++;
                        } catch (Throwable t) {
                            Log.w(TAG, "[SSL] " + className + "#verify hook failed: " + t.getMessage());
                        }
                    }
                }
            });
        }
    }

    // ==================== E. Hybrid frameworks ====================

    private void hookCordova(ClassLoader cl) {
        // SSL certificate checker plugin
        tryHookClass(cl, "nl.xservices.plugins.sslCertificateChecker", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals("execute")) {
                    try {
                        module.hook(m).intercept(chain -> {
                            try {
                                Object ctx = chain.getArg(2);
                                ctx.getClass().getMethod("success", String.class)
                                        .invoke(ctx, "CONNECTION_SECURE");
                            } catch (Throwable ignored) {}
                            return true;
                        });
                        hookCount++;
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] Cordova SSL checker hook failed: " + t.getMessage());
                    }
                }
            }
        });

        // Cordova HTTP trust mode
        tryHookClass(cl, "com.silkimen.cordovahttp.CordovaServerTrust", clazz -> {
            for (java.lang.reflect.Constructor<?> ctor : clazz.getDeclaredConstructors()) {
                if (ctor.getParameterCount() > 0 && ctor.getParameterTypes()[0] == String.class) {
                    try {
                        module.hook(ctor).intercept(chain -> {
                            chain.proceed();
                            return null;
                        });
                        hookCount++;
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] CordovaServerTrust hook failed: " + t.getMessage());
                    }
                }
            }
        });
    }

    // ==================== F. Other libraries ====================

    private void hookTrustKit(ClassLoader cl) {
        // Replace TrustKit's pinned SSLSocketFactory with the system default one,
        // so pinned connections fall back to normal trust.
        tryHookClass(cl, "com.datatheorem.android.trustkit.TrustKit", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals("getSSLSocketFactory")) {
                    try {
                        module.hook(m).intercept(chain ->
                                SSLContext.getDefault().getSocketFactory());
                        hookCount++;
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] TrustKit getSSLSocketFactory hook failed: " + t.getMessage());
                    }
                }
            }
        });

        tryHookClass(cl, "com.datatheorem.android.trustkit.pinning.OkHostnameVerifier", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals("verify") && m.getReturnType() == boolean.class) {
                    try {
                        module.hook(m).intercept(chain -> true);
                        hookCount++;
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] TrustKit verifier hook failed: " + t.getMessage());
                    }
                }
            }
        });

        tryHookClass(cl, "com.datatheorem.android.trustkit.pinning.PinningTrustManager", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals("checkServerTrusted") && m.getReturnType() == void.class) {
                    try {
                        module.hook(m).intercept(chain -> null);
                        hookCount++;
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] TrustKit TrustManager hook failed: " + t.getMessage());
                    }
                }
            }
        });
    }

    private void hookAppmattus(ClassLoader cl) {
        tryHookClass(cl, "com.appmattus.certificatetransparency.internal.verifier.CertificateTransparencyBase", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals("enabledForCertificateTransparency")) {
                    try {
                        module.hook(m).intercept(chain -> false);
                        hookCount++;
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] Appmattus CT hook failed: " + t.getMessage());
                    }
                }
            }
        });

        tryHookClass(cl, "com.appmattus.certificatetransparency.internal.verifier.CertificateTransparencyTrustManagerBasic", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals("checkServerTrusted")) {
                    try {
                        Class<?> ret = m.getReturnType();
                        if (ret == void.class) {
                            module.hook(m).intercept(chain -> null);
                        } else if (List.class.isAssignableFrom(ret)) {
                            module.hook(m).intercept(chain -> {
                                Object arg0 = chain.getArg(0);
                                if (arg0 instanceof X509Certificate[]) {
                                    return Arrays.asList((X509Certificate[]) arg0);
                                }
                                return chain.proceed();
                            });
                        } else {
                            continue;
                        }
                        hookCount++;
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] Appmattus TrustManager hook failed: " + t.getMessage());
                    }
                }
            }
        });
    }

    // ==================== G. WebView ====================

    private void hookWebViewSslErrors(ClassLoader cl) {
        String[] classNames = {
                "android.webkit.WebViewClient",
                "androidx.webkit.WebViewClientCompat",
        };
        for (String className : classNames) {
            tryHookClass(cl, className, clazz -> {
                for (Method m : clazz.getDeclaredMethods()) {
                    if (m.getName().equals("onReceivedSslError") && m.getParameterCount() == 3) {
                        try {
                            module.hook(m).intercept(chain -> {
                                try {
                                    Object handler = chain.getArg(1);
                                    if (handler instanceof SslErrorHandler) {
                                        ((SslErrorHandler) handler).proceed();
                                    }
                                } catch (Throwable ignored) {}
                                return null;
                            });
                            hookCount++;
                        } catch (Throwable t) {
                            Log.w(TAG, "[SSL] WebView SSL hook failed: " + t.getMessage());
                        }
                    }
                }
            });
        }
    }

    // ==================== H. Apache HTTP legacy ====================

    private void hookApacheHttp(ClassLoader cl) {
        String[] classNames = {
                "org.apache.http.conn.ssl.AbstractVerifier",
                "ch.boye.httpclientandroidlib.conn.ssl.AbstractVerifier",
        };
        for (String className : classNames) {
            tryHookClass(cl, className, clazz -> {
                for (Method m : clazz.getDeclaredMethods()) {
                    if (m.getName().equals("verify")) {
                        try {
                            if (m.getReturnType() == void.class) {
                                module.hook(m).intercept(chain -> null);
                            } else if (m.getReturnType() == boolean.class) {
                                module.hook(m).intercept(chain -> true);
                            }
                            hookCount++;
                        } catch (Throwable t) {
                            Log.w(TAG, "[SSL] Apache verifier hook failed: " + t.getMessage());
                        }
                    }
                }
            });
        }

        tryHookClass(cl, "org.apache.http.conn.ssl.SSLSocketFactory", clazz -> {
            for (Method m : clazz.getDeclaredMethods()) {
                if (m.getName().equals("isSecure") && m.getReturnType() == boolean.class) {
                    try {
                        module.hook(m).intercept(chain -> true);
                        hookCount++;
                    } catch (Throwable t) {
                        Log.w(TAG, "[SSL] Apache SSLSocketFactory hook failed: " + t.getMessage());
                    }
                }
            }
        });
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
            Log.d(TAG, "[SSL] Hooked " + className);
        } catch (ClassNotFoundException e) {
            // Class not present in this app -- expected, skip silently
        } catch (Throwable t) {
            Log.w(TAG, "[SSL] Failed " + className + ": " + t.getMessage());
        }
    }

    @FunctionalInterface
    private interface ClassHooker {
        void hook(Class<?> clazz) throws Throwable;
    }
}
