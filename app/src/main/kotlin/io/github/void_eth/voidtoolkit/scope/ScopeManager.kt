package io.github.void_eth.voidtoolkit.scope

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import io.github.void_eth.voidtoolkit.tools.VoidTool
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Talks to the Xposed framework (LSPosed or Vector) through the libxposed
 * service.
 *
 * Turning a tool on for an app that is not in scope asks the framework to add
 * it. The framework shows its own approval notification; the tool is saved
 * once the user approves.
 *
 * An app with no tools on stays in scope while its Tools screen is open, so
 * switching from one tool to another does not ask the framework again. It leaves
 * the scope when the screen closes, or on the next refresh if Void was
 * killed first.
 */
object ScopeManager : XposedServiceHelper.OnServiceListener {

    private const val TAG = "ScopeManager"
    private const val FRAMEWORK_PREFS = "void_framework"
    private const val KEY_FRAMEWORK = "name"
    private const val BIND_TIMEOUT_MS = 2000L

    private lateinit var appContext: Context
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val main = Handler(Looper.getMainLooper())
    private val writeLock = Mutex()

    private val _service = MutableStateFlow<XposedService?>(null)
    val service: StateFlow<XposedService?> = _service.asStateFlow()

    private val _scope = MutableStateFlow<Set<String>>(emptySet())
    val scope: StateFlow<Set<String>> = _scope.asStateFlow()

    /** Enabled tool ids per package, as stored in the framework. */
    private val _tools = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val tools: StateFlow<Map<String, Set<String>>> = _tools.asStateFlow()

    /** Tools waiting for a scope approval, per package. */
    private val _waiting = MutableStateFlow<Map<String, Set<VoidTool>>>(emptyMap())
    val waiting: StateFlow<Map<String, Set<VoidTool>>> = _waiting.asStateFlow()

    /** Packages whose Tools screen is open right now. */
    private val editing = MutableStateFlow<Set<String>>(emptySet())

    private val _status = MutableStateFlow(ModuleStatus.CHECKING)
    val status: StateFlow<ModuleStatus> = _status.asStateFlow()

    /**
     * Framework name as it calls itself ("LSPosed", "Vector"). Remembered from
     * the last connection so an inactive module can still name it.
     */
    private val _framework = MutableStateFlow<String?>(null)
    val framework: StateFlow<String?> = _framework.asStateFlow()

    private lateinit var frameworkPrefs: SharedPreferences

    fun init(context: Context) {
        appContext = context.applicationContext
        // Device protected: the framework can hand over its binder before unlock.
        frameworkPrefs = appContext.createDeviceProtectedStorageContext()
            .getSharedPreferences(FRAMEWORK_PREFS, Context.MODE_PRIVATE)
        _framework.value = frameworkPrefs.getString(KEY_FRAMEWORK, null)
        XposedServiceHelper.registerListener(this)
        // An enabled module gets the binder right after launch.
        io.launch {
            delay(BIND_TIMEOUT_MS)
            _status.compareAndSet(ModuleStatus.CHECKING, ModuleStatus.INACTIVE)
        }
    }

    override fun onServiceBind(service: XposedService) {
        val name = try {
            service.frameworkName
        } catch (error: RuntimeException) {
            null
        }
        Log.i(TAG, "bound to $name API ${service.apiVersion}")
        _service.value = service
        _status.value = ModuleStatus.ACTIVE
        if (name != null && name != _framework.value) {
            _framework.value = name
            frameworkPrefs.edit().putString(KEY_FRAMEWORK, name).apply()
        }
        refresh()
    }

    override fun onServiceDied(service: XposedService) {
        if (_service.value === service) {
            _service.value = null
            _status.value = ModuleStatus.INACTIVE
        }
    }

    /** What to call the framework in the UI. */
    fun frameworkLabel(name: String? = _framework.value): String = name ?: "LSPosed or Vector"

    /**
     * Re-reads scope and tools, for example after the user edits scope in
     * the framework manager, then drops apps that have no tools on and no open Tools screen.
     */
    fun refresh() {
        val service = _service.value ?: return
        io.launch {
            try {
                // Under the write lock so a tool being saved is never missed.
                writeLock.withLock {
                    val scope = service.scope.toSet()
                    val tools = readTools(service)
                    _scope.value = scope
                    _tools.value = tools
                    val keep = editing.value + _waiting.value.keys
                    scope.filter { it !in tools && it !in keep }
                        .forEach { removeScope(service, it) }
                }
            } catch (error: RuntimeException) {
                Log.w(TAG, "refresh failed", error)
            }
        }
    }

    /** The Tools screen for [pkg] opened. */
    fun startEditing(pkg: String) {
        editing.update { it + pkg }
    }

    /** The Tools screen for [pkg] closed; release the scope if no tool is on. */
    fun stopEditing(pkg: String) {
        editing.update { it - pkg }
        refresh()
    }

    fun setToolEnabled(pkg: String, tool: VoidTool, enabled: Boolean) {
        val service = _service.value
        if (service == null) {
            toast("Void is not active in ${frameworkLabel()}")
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
                io.launch {
                    if (pkg !in approved) {
                        takeWaiting(pkg)
                        toast("${frameworkLabel()} did not add the app to the scope")
                        return@launch
                    }
                    // From here on, new switches save directly.
                    _scope.update { it + pkg }
                    // Save while the app is still marked as waiting, so a
                    // refresh cannot drop the scope halfway through.
                    val saved = _waiting.value[pkg].orEmpty()
                    saved.forEach { saveTool(service, pkg, it, true) }
                    val latest = takeWaiting(pkg)
                    (saved - latest).forEach { saveTool(service, pkg, it, false) }
                    (latest - saved).forEach { saveTool(service, pkg, it, true) }
                    // All waiting tools were turned off before approval and the
                    // screen is already closed, so nothing needs the scope.
                    if (pkg !in editing.value) refresh()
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
                toast("Could not ask ${frameworkLabel()} for scope")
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
        if (tool in _waiting.value[pkg].orEmpty()) {
            // Keep the request open; the approval handler cleans up.
            _waiting.update { it + (pkg to (it[pkg].orEmpty() - tool)) }
            return
        }
        // Scope stays while the screen is open; stopEditing releases it.
        saveTool(service, pkg, tool, false)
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
            if (!editor.commit()) error("framework rejected the change")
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
