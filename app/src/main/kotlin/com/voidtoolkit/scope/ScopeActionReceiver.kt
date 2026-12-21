package com.voidtoolkit.scope

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat

/** Handles the Approve / Dismiss buttons on a scope-request notification. */
class ScopeActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: return
        when (intent.action) {
            ACTION_APPROVE -> ScopeManager.addToScope(pkg)
            ACTION_DISMISS -> Unit
        }
        NotificationManagerCompat.from(context).cancel(pkg.hashCode())
    }

    companion object {
        const val ACTION_APPROVE = "com.voidtoolkit.scope.APPROVE"
        const val ACTION_DISMISS = "com.voidtoolkit.scope.DISMISS"
        const val EXTRA_PACKAGE = "package"
    }
}
