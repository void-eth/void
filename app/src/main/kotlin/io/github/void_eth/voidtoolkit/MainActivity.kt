package io.github.void_eth.voidtoolkit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.void_eth.voidtoolkit.scope.ScopeManager
import io.github.void_eth.voidtoolkit.ui.VoidScreen
import io.github.void_eth.voidtoolkit.ui.VoidViewModel
import io.github.void_eth.voidtoolkit.ui.theme.VoidTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: VoidViewModel = viewModel()
            VoidTheme(themeMode = vm.themeMode) {
                VoidScreen(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Scope can change in the framework manager while we are away.
        ScopeManager.refresh()
    }
}
