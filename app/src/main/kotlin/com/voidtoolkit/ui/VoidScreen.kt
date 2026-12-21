package com.voidtoolkit.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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
import com.voidtoolkit.ui.components.MenuIcon
import com.voidtoolkit.ui.components.MenuSheet
import com.voidtoolkit.ui.components.SearchIcon
import com.voidtoolkit.ui.components.liquidGlass

@Composable
fun VoidScreen(vm: VoidViewModel = viewModel()) {
    val backdrop = rememberLayerBackdrop()
    val scope by vm.scope.collectAsState()
    var menuOpen by remember { mutableStateOf(false) }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {

        // Only the wallpaper is captured as the glass backdrop.
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            VoidBackground()
        }

        // Glass rows float over the wallpaper and refract it.
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = topInset + 90.dp,
                bottom = bottomInset + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(vm.visibleApps, key = { it.packageName }) { info ->
                AppRow(
                    info = info,
                    inScope = scope.contains(info.packageName),
                    backdrop = backdrop,
                    onClick = { vm.onAppTapped(info) },
                )
            }
        }

        TopBar(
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
private fun TopBar(
    query: String,
    onQuery: (String) -> Unit,
    onMenu: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val capsule = remember { Capsule() }
    Box(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(capsule)
                .liquidGlass(backdrop, capsule, tint = Color(0x26101018), blurRadius = 8.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(capsule)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onMenu,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                MenuIcon(Modifier.size(20.dp), Color.White)
            }

            Spacer(Modifier.width(6.dp))

            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        "Search apps",
                        style = TextStyle(color = Color(0xCCFFFFFF), fontSize = 16.sp, shadow = topBarShadow),
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp, shadow = topBarShadow),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SearchIcon(Modifier.size(20.dp), Color(0xCCFFFFFF))
            Spacer(Modifier.width(12.dp))
        }
    }
}

private val topBarShadow = Shadow(Color(0x99000000), Offset(0f, 1f), 3f)

@Composable
private fun VoidBackground() {
    val transition = rememberInfiniteTransition(label = "bg")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(16000, easing = LinearEasing),
            RepeatMode.Reverse,
        ),
        label = "phase",
    )

    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(
            Brush.verticalGradient(listOf(Color(0xFF2B1D6E), Color(0xFF0E1746)))
        )

        fun blob(color: Color, fx: Float, fy: Float, fr: Float) {
            val center = Offset(w * fx, h * fy)
            val radius = w * fr
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color, Color(0x00000000)),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }

        blob(Color(0xCC6D5BFF), 0.15f + 0.12f * phase, 0.12f, 0.85f)
        blob(Color(0xBB22C9FF), 0.9f - 0.12f * phase, 0.1f + 0.08f * phase, 0.7f)
        blob(Color(0xB3FF5FA2), 0.95f, 0.45f + 0.1f * phase, 0.65f)
        blob(Color(0xB32BE0B0), 0.1f, 0.82f - 0.1f * phase, 0.75f)
        blob(Color(0x99FFC24D), 0.7f + 0.1f * phase, 0.92f, 0.5f)
    }
}
