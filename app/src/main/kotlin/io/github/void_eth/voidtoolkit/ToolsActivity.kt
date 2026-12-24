package io.github.void_eth.voidtoolkit

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.void_eth.voidtoolkit.data.AppInfo
import io.github.void_eth.voidtoolkit.data.VoidPrefs
import io.github.void_eth.voidtoolkit.scope.ScopeManager
import io.github.void_eth.voidtoolkit.ui.ToolsScreen
import io.github.void_eth.voidtoolkit.ui.theme.VoidTheme

/** Per-app tool switches. Opened by tapping an app in the list. */
class ToolsActivity : ComponentActivity() {

    /** The app whose tools are shown (not to be confused with [getPackageName]). */
    private var target: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val target = intent.getStringExtra(EXTRA_PACKAGE) ?: run {
            finish()
            return
        }
        this.target = target
        val label = intent.getStringExtra(EXTRA_LABEL) ?: target
        ScopeManager.startEditing(target)
        val themeMode = VoidPrefs(this).themeMode
        setContent {
            VoidTheme(themeMode = themeMode) {
                ToolsScreen(packageName = target, label = label, onBack = ::finish)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        ScopeManager.refresh()
    }

    override fun onDestroy() {
        // A rotation recreates the screen; only a real exit releases scope.
        val target = target
        if (isFinishing && target != null) ScopeManager.stopEditing(target)
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_PACKAGE = "package"
        private const val EXTRA_LABEL = "label"

        fun open(context: Context, app: AppInfo) {
            context.startActivity(
                Intent(context, ToolsActivity::class.java)
                    .putExtra(EXTRA_PACKAGE, app.packageName)
                    .putExtra(EXTRA_LABEL, app.label),
            )
        }
    }
}
