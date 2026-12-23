package com.voidtoolkit.xposed

import android.app.Application
import android.app.Instrumentation
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.voidtoolkit.tools.VoidTool
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam

/**
 * Module entry point for the modern Xposed API (libxposed 102).
 *
 * Registered through META-INF/xposed/java_init.list. Scope is dynamic
 * (staticScope=false): the app requests it when the user turns on a tool.
 * Each hooked app reads its enabled tools from remote preferences and runs
 * them once its Application has been created.
 */
class VoidModule : XposedModule() {

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        log(Log.INFO, TAG, "loaded in ${param.processName}, $frameworkName API $apiVersion")
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (!param.isFirstPackage) return

        val tools = try {
            val ids = getRemotePreferences(VoidTool.PREFS_GROUP)
                .getStringSet(param.packageName, null)
                .orEmpty()
            VoidTool.fromIds(ids)
        } catch (error: RuntimeException) {
            log(Log.WARN, TAG, "cannot read tools for ${param.packageName}", error)
            return
        }
        if (tools.isEmpty()) return
        log(Log.INFO, TAG, "${param.packageName}: ${tools.joinToString { it.id }}")

        // Runs right after Application.onCreate, so the app is ready for UI.
        val callOnCreate = Instrumentation::class.java
            .getDeclaredMethod("callApplicationOnCreate", Application::class.java)
        hook(callOnCreate).intercept { chain ->
            val result = chain.proceed()
            val app = chain.getArg(0) as Application
            Handler(Looper.getMainLooper()).post {
                tools.forEach { Toast.makeText(app, it.message, Toast.LENGTH_SHORT).show() }
            }
            result
        }
    }

    private companion object {
        const val TAG = "Void"
    }
}
