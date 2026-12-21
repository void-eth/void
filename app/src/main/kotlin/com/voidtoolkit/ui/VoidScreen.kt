package com.voidtoolkit.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.shapes.Capsule
import com.voidtoolkit.ui.components.AppRow
import com.voidtoolkit.ui.components.LiquidGlass
import com.voidtoolkit.ui.components.MenuIcon
import com.voidtoolkit.ui.components.MenuSheet
import com.voidtoolkit.ui.components.SearchIcon

@Composable
fun VoidScreen(vm: VoidViewModel = viewModel()) {
    val backdrop = rememberLayerBackdrop()
    val scope by vm.scope.collectAsState()
    var menuOpen by remember { mutableStateOf(false) }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {

        // AMOLED wallpaper + the app list are the backdrop the glass refracts.
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            VoidBackground()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = topInset + 86.dp,
                    bottom = bottomInset + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(vm.visibleApps, key = { it.packageName }) { info ->
                    AppRow(
                        info = info,
                        inScope = scope.contains(info.packageName),
                        onClick = { vm.onAppTapped(info) },
                    )
                }
            }
        }

        SearchChrome(
            query = vm.query,
            onQuery = vm::onQuery,
            onMenu = { menuOpen = true },
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        MenuSheet(
            visible = menuOpen,
            backdrop = backdrop,
            filter = vm.filter,
            sort = vm.sortOrder,
            onFilter = { vm.updateFilter(it); menuOpen = false },
            onSort = { vm.updateSort(it); menuOpen = false },
            onDismiss = { menuOpen = false },
        )

        if (vm.isLoading) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun SearchChrome(
    query: String,
    onQuery: (String) -> Unit,
    onMenu: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val capsule = remember { Capsule() }
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiquidGlass(
            backdrop = backdrop,
            shape = capsule,
            modifier = Modifier.size(56.dp),
            tint = Color(0x14FFFFFF),
            onClick = onMenu,
        ) {
            MenuIcon(Modifier.align(Alignment.Center).size(20.dp), Color.White)
        }

        LiquidGlass(
            backdrop = backdrop,
            shape = capsule,
            modifier = Modifier
                .weight(1f)
                .height(56.dp),
            tint = Color(0x14FFFFFF),
        ) {
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Search apps", color = Color(0xB3FFFFFF), fontSize = 16.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQuery,
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                        cursorBrush = SolidColor(Color.White),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                SearchIcon(Modifier.size(20.dp), Color(0xB3FFFFFF))
            }
        }
    }
}

@Composable
private fun VoidBackground() {
    val transition = rememberInfiniteTransition(label = "bg")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(18000, easing = LinearEasing),
            RepeatMode.Reverse,
        ),
        label = "phase",
    )

    Canvas(Modifier.fillMaxSize()) {
        drawRect(Color(0xFF000000))
        val w = size.width
        val h = size.height

        fun glow(color: Color, fx: Float, fy: Float, fr: Float) {
            val center = Offset(w * fx, h * fy)
            val radius = w * fr
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(color, Color(0x00000000)),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }

        // Barely-there ambient so the glass has something to catch on pure black.
        glow(Color(0x146D5BFF), 0.12f + 0.08f * phase, 0.08f, 0.8f)
        glow(Color(0x1022C9FF), 0.9f - 0.08f * phase, 0.95f, 0.7f)
    }
}
