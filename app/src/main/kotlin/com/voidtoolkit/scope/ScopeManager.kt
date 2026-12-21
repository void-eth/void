package com.voidtoolkit.scope

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Keeps the set of packages that are in the module scope.
 *
 * At this stage scope lives in SharedPreferences and adds go through an approval
 * notification. The actual Xposed wiring comes later.
 */
object ScopeManager {

    const val CHANNEL_ID = "void_scope_requests"
    private const val PREFS = "void_scope"
    private const val KEY = "packages"

    private lateinit var appContext: Context
    private lateinit var prefs: SharedPreferences

    private val _scope = MutableStateFlow<Set<String>>(emptySet())
    val scope: StateFlow<Set<String>> = _scope.asStateFlow()

    private val listener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY) _scope.value = read()
        }

    fun init(context: Context) {
        appContext = context.applicationContext
        prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _scope.value = read()
        prefs.registerOnSharedPreferenceChangeListener(listener)
        createChannel()
    }

    private fun read(): Set<String> =
        prefs.getStringSet(KEY, emptySet())?.toSet() ?: emptySet()

    fun isInScope(pkg: String): Boolean = _scope.value.contains(pkg)

    fun addToScope(pkg: String) {
        prefs.edit().putStringSet(KEY, read() + pkg).apply()
    }

    fun removeFromScope(pkg: String) {
        prefs.edit().putStringSet(KEY, read() - pkg).apply()
    }

    /**
     * Toggle handler for a list tap.
     * Already in scope -> remove immediately. Not in scope -> ask via notification.
     */
    fun onAppTapped(pkg: String, label: String) {
        if (isInScope(pkg)) {
            removeFromScope(pkg)
            cancelRequest(pkg)
        } else {
            requestScope(pkg, label)
        }
    }

    private fun requestScope(pkg: String, label: String) {
        val notifications = NotificationManagerCompat.from(appContext)
        if (!notifications.areNotificationsEnabled()) {
            Toast.makeText(
                appContext,
                "Enable Void notifications to approve scope requests.",
                Toast.LENGTH_LONG,
            ).show()
            return
        }

        val approve = PendingIntent.getBroadcast(
            appContext,
            pkg.hashCode(),
            Intent(appContext, ScopeActionReceiver::class.java).apply {
                action = ScopeActionReceiver.ACTION_APPROVE
                putExtra(ScopeActionReceiver.EXTRA_PACKAGE, pkg)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismiss = PendingIntent.getBroadcast(
            appContext,
            pkg.hashCode() + 1,
            Intent(appContext, ScopeActionReceiver::class.java).apply {
                action = ScopeActionReceiver.ACTION_DISMISS
                putExtra(ScopeActionReceiver.EXTRA_PACKAGE, pkg)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_add)
            .setContentTitle("Add to Void scope")
            .setContentText("Add \"$label\" to the module scope?")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDeleteIntent(dismiss)
            .addAction(android.R.drawable.ic_menu_add, "Approve", approve)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", dismiss)
            .build()

        runCatching {
            notifications.notify(pkg.hashCode(), notification)
        }.onFailure {
            Toast.makeText(
                appContext,
                "Could not show the scope request.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    private fun cancelRequest(pkg: String) {
        try {
            NotificationManagerCompat.from(appContext).cancel(pkg.hashCode())
        } catch (_: RuntimeException) {
            // Cancellation failure does not change scope state.
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Scope requests",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = "Approvals to add apps to the Void module scope." }
            val mgr = appContext.getSystemService(NotificationManager::class.java)
            mgr?.createNotificationChannel(channel)
        }
    }
}
