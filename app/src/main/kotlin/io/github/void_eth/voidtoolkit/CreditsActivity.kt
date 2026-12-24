package io.github.void_eth.voidtoolkit

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.net.toUri
import io.github.void_eth.voidtoolkit.data.VoidPrefs
import io.github.void_eth.voidtoolkit.ui.CreditsScreen
import io.github.void_eth.voidtoolkit.ui.theme.VoidTheme

/** Credits for the developer and the projects Void drew on. */
class CreditsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val themeMode = VoidPrefs(this).themeMode
        setContent {
            VoidTheme(themeMode = themeMode) {
                CreditsScreen(onBack = ::finish, onOpenUrl = ::openUrl)
            }
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "No browser to open the link", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        fun open(context: Context) {
            context.startActivity(Intent(context, CreditsActivity::class.java))
        }
    }
}
