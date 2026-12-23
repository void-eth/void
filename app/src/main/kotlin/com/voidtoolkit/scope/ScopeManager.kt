package com.voidtoolkit.scope

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.voidtoolkit.tools.VoidTool
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Talks to LSPosed through the libxposed service.
 *
 * Turning a tool on for an app that is not in scope asks LSPosed to add it.
 * LSPosed shows its own approval notification; the tool is saved once the
 * user approves. Turning the last tool off removes the app from scope.
 */
object ScopeManager : XposedServiceHelper.OnServiceListener {

    private const val TAG = "ScopeManager"

    private lateinit var appContext: Context
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val main = Handler(Looper.getMainLooper())
    private val writeLock = Mutex()

    private val _service = MutableStateFlow<XposedService?>(null)
    val service: StateFlow<XposedService?> = _service.asStateFlow()

    private val _scope = MutableStateFlow<Set<String>>(emptySet())
    val scope: StateFlow<Set<String>> = _scope.asStateFlow()

    /** Enabled tool ids per package, as stored in LSPosed. */
    private val _tools = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val tools: StateFlow<Map<String, Set<String>>> = _tools.asStateFlow()

    /** Tools waiting for a scope approval, per package. */
    private val _waiting = MutableStateFlow<Map<String, Set<VoidTool>>>(emptyMap())
    val waiting: StateFlow<Map<String, Set<VoidTool>>> = _waiting.asStateFlow()

    fun init(context: Context) {
        appContext = context.applicationContext
        XposedServiceHelper.registerListener(this)
    }

    override fun onServiceBind(service: XposedService) {
        Log.i(TAG, "bound to ${service.frameworkName} API ${service.apiVersion}")
        _service.value = service
        refresh()
    }

    override fun onServiceDied(service: XposedService) {
        if (_service.value === service) _service.value = null
    }

    /** Re-reads scope and tools, for example after the user edits scope in LSPosed. */
    fun refresh() {
        val service = _service.value ?: return
        io.launch {
            try {
                _scope.value = service.scope.toSet()
                _tools.value = readTools(service)
            } catch (error: RuntimeException) {
                Log.w(TAG, "refresh failed", error)
            }
        }
    }

    fun setToolEnabled(pkg: String, tool: VoidTool, enabled: Boolean) {
        val service = _service.value
        if (service == null) {
            toast("LSPosed is not connected")
            return
        }
        when {
            !enabled -> io.launch { disable(service, pkg, tool) }
            pkg in _scope.value -> io.launch { saveTool(service, pkg, tool, true) }
            else -> requestScope(service, pkg, tool)
        }
    }

    private fun requestScope(service: XposedService, pkg: String, tool: VoidTool) {
        var alreadyAsked = false
        _waiting.update { waiting ->
            val tools = waiting[pkg]
            alreadyAsked = tools != null
            waiting + (pkg to tools.orEmpty() + tool)
        }
        // One request per app; tools turned on meanwhile ride along.
        if (alreadyAsked) return

        val listener = object : XposedService.OnScopeEventListener {
            override fun onScopeRequestApproved(approved: List<String>) {
                val tools = takeWaiting(pkg)
                io.launch {
                    if (pkg !in approved) {
                        toast("LSPosed did not add the app to the scope")
                        return@launch
                    }
                    _scope.update { it + pkg }
                    if (tools.isEmpty()) {
                        // Every waiting tool was turned off again before approval.
                        removeScope(service, pkg)
                    } else {
                        tools.forEach { saveTool(service, pkg, it, true) }
                    }
                }
            }

            override fun onScopeRequestFailed(message: String) {
                takeWaiting(pkg)
                toast("Scope request failed: $message")
            }
        }
        io.launch {
            try {
                service.requestScope(listOf(pkg), listener)
            } catch (error: RuntimeException) {
                Log.w(TAG, "requestScope failed", error)
                takeWaiting(pkg)
                toast("Could not ask LSPosed for scope")
            }
        }
    }

    private fun takeWaiting(pkg: String): Set<VoidTool> {
        var taken: Set<VoidTool> = emptySet()
        _waiting.update { waiting ->
            taken = waiting[pkg].orEmpty()
            waiting - pkg
        }
        return taken
    }

    private suspend fun disable(service: XposedService, pkg: String, tool: VoidTool) {
        val waiting = _waiting.value[pkg]
        if (waiting != null && tool in waiting) {
            // Keep the request open; the approval handler cleans up.
            _waiting.update { it + (pkg to (it[pkg].orEmpty() - tool)) }
            return
        }
        val remaining = saveTool(service, pkg, tool, false) ?: return
        if (remaining.isEmpty() && pkg in _scope.value) removeScope(service, pkg)
    }

    /** Returns the tools left on for [pkg], or null when saving failed. */
    private suspend fun saveTool(
        service: XposedService,
        pkg: String,
        tool: VoidTool,
        enabled: Boolean,
    ): Set<String>? = writeLock.withLock {
        try {
            val prefs = service.getRemotePreferences(VoidTool.PREFS_GROUP)
            val current = prefs.getStringSet(pkg, null).orEmpty()
            val next = if (enabled) current + tool.id else current - tool.id
            val editor = prefs.edit()
            if (next.isEmpty()) editor.remove(pkg) else editor.putStringSet(pkg, HashSet(next))
            if (!editor.commit()) error("LSPosed rejected the change")
            _tools.update { if (next.isEmpty()) it - pkg else it + (pkg to next) }
            next
        } catch (error: RuntimeException) {
            Log.w(TAG, "saving ${tool.id} for $pkg failed", error)
            toast("Could not save the tool setting")
            null
        }
    }

    private fun removeScope(service: XposedService, pkg: String) {
        try {
            service.removeScope(listOf(pkg))
            _scope.update { it - pkg }
        } catch (error: RuntimeException) {
            Log.w(TAG, "removeScope failed", error)
        }
    }

    private fun readTools(service: XposedService): Map<String, Set<String>> =
        service.getRemotePreferences(VoidTool.PREFS_GROUP).all.mapNotNull { (pkg, value) ->
            (value as? Set<*>)?.filterIsInstance<String>()?.toSet()?.let { pkg to it }
        }.toMap()

    private fun toast(message: String) {
        main.post { Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show() }
    }
}
