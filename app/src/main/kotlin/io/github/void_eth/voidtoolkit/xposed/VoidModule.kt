package io.github.void_eth.voidtoolkit.xposed

import android.app.Application
import android.content.pm.ApplicationInfo
import android.util.Log
import io.github.void_eth.voidtoolkit.tools.DeveloperOptionsHider
import io.github.void_eth.voidtoolkit.tools.FlutterDetector
import io.github.void_eth.voidtoolkit.tools.PairIpBypass
import io.github.void_eth.voidtoolkit.tools.SSLUnpinner
import io.github.void_eth.voidtoolkit.tools.TLSHooker
import io.github.void_eth.voidtoolkit.tools.VPNHider
import io.github.void_eth.voidtoolkit.tools.VoidTool
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam

/**
 * Module entry point for the modern Xposed API (libxposed 102).
 *
 * Registered through META-INF/xposed/java_init.list. Scope is dynamic
 * (staticScope=false): the app requests it when the user turns on a tool.
 * Each hooked app reads its enabled tools from remote preferences and runs
 * the matching hooks.
 *
 * The Flutter TLS bypass starts as early as possible (onModuleLoaded and
 * onPackageLoaded), since it has to catch libflutter.so while it loads. The
 * rest run in onPackageReady, where the app classloader is ready.
 */
class VoidModule : XposedModule() {

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        val process = param.processName
        log(Log.INFO, TAG, "loaded in $process, $frameworkName API $apiVersion")
        if (VoidTool.TLS.id in enabledTools(basePackage(process))) {
            startTls(process, currentApplication()?.applicationInfo)
        }
    }

    override fun onPackageLoaded(param: PackageLoadedParam) {
        val pkg = param.packageName
        if (VoidTool.TLS.id in enabledTools(pkg)) {
            startTls(pkg, param.applicationInfo)
        }
    }

    override fun onPackageReady(param: PackageReadyParam) {
        val pkg = param.packageName
        if (pkg.startsWith("android") || pkg.startsWith("com.android")) return

        val tools = enabledTools(pkg)
        if (tools.isEmpty()) return
        log(Log.INFO, TAG, "$pkg tools: ${tools.joinToString()}")

        if (VoidTool.DEV.id in tools) {
            runCatching { DeveloperOptionsHider(this).install(param) }
                .onFailure { log(Log.WARN, TAG, "dev options hide failed for $pkg: ${it.message}") }
        }
        if (VoidTool.SSL.id in tools) {
            runCatching { SSLUnpinner(this).install(param) }
                .onFailure { log(Log.WARN, TAG, "ssl unpinning failed for $pkg: ${it.message}") }
        }
        if (VoidTool.VPN.id in tools) {
            runCatching { VPNHider(this).install(param) }
                .onFailure { log(Log.WARN, TAG, "vpn hiding failed for $pkg: ${it.message}") }
        }
        if (VoidTool.PAIRIP.id in tools) {
            runCatching { PairIpBypass(this).install(param) }
                .onFailure { log(Log.WARN, TAG, "pairip bypass failed for $pkg: ${it.message}") }
        }
    }

    private fun enabledTools(pkg: String): Set<String> =
        try {
            getRemotePreferences(VoidTool.PREFS_GROUP).getStringSet(pkg, null).orEmpty()
        } catch (error: RuntimeException) {
            emptySet()
        }

    private fun startTls(packageName: String, appInfo: ApplicationInfo?) {
        try {
            val detector = appInfo?.let { FlutterDetector(it) }
            if (detector != null && detector.isFlutterApp) {
                log(Log.INFO, TAG, "Flutter app detected: $packageName")
                TLSHooker(packageName, detector).startHooking()
            } else {
                TLSHooker(packageName, null).startHooking()
            }
        } catch (error: Throwable) {
            TLSHooker(packageName, null).startHooking()
        }
    }

    // A ":suffix" marks a sub-process; its tools follow the base package.
    private fun basePackage(process: String): String = process.substringBefore(':')

    private fun currentApplication(): Application? =
        try {
            val at = Class.forName("android.app.ActivityThread")
            val current = at.getMethod("currentActivityThread").invoke(null)
            current?.let { at.getMethod("getApplication").invoke(it) as? Application }
        } catch (error: Throwable) {
            null
        }

    private companion object {
        const val TAG = "Void"
    }
}
