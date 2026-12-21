package com.voidtoolkit.xposed

import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam

/**
 * Module entry point for the modern Xposed API (libxposed 102).
 *
 * Registered through META-INF/xposed/java_init.list. Scope is dynamic
 * (staticScope=false), so the user adds targets from the app. Hooks land here
 * once the per-feature work starts; for now it just reports that it loaded.
 */
class VoidModule : XposedModule() {

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        Log.i(TAG, "loaded in ${param.processName}, framework $frameworkName API $apiVersion")
    }

    override fun onPackageLoaded(param: PackageLoadedParam) {
        if (!param.isFirstPackage) return
        Log.i(TAG, "active in ${param.packageName}")
        // Feature hooks are added per target later.
    }

    private companion object {
        const val TAG = "Void"
    }
}
