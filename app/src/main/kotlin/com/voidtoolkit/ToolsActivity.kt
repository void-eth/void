package com.voidtoolkit

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.voidtoolkit.data.AppInfo
import com.voidtoolkit.data.VoidPrefs
import com.voidtoolkit.scope.ScopeManager
import com.voidtoolkit.ui.ToolsScreen
import com.voidtoolkit.ui.theme.VoidTheme

/** Per-app tool switches. Opened by tapping an app in the list. */
class ToolsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val packageName = intent.getStringExtra(EXTRA_PACKAGE) ?: run {
            finish()
            return
        }
        val label = intent.getStringExtra(EXTRA_LABEL) ?: packageName
        val themeMode = VoidPrefs(this).themeMode
        setContent {
            VoidTheme(themeMode = themeMode) {
                ToolsScreen(packageName = packageName, label = label, onBack = ::finish)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        ScopeManager.refresh()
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
