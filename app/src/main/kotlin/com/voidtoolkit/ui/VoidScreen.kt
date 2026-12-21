package com.voidtoolkit.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.voidtoolkit.ui.components.MenuIcon
import com.voidtoolkit.ui.components.MenuSheet
import com.voidtoolkit.ui.components.SearchIcon
import com.voidtoolkit.ui.components.AppRow
import com.voidtoolkit.ui.components.liquidGlass
import com.voidtoolkit.ui.theme.VoidColors

@Composable
fun VoidScreen(vm: VoidViewModel = viewModel()) {
    val backdrop = rememberLayerBackdrop()
    val scope by vm.scope.collectAsState()
    var menuOpen by remember { mutableStateOf(false) }

    val topInset = WindowInsets.statusBars.asPaddingValues()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues()

    Box(Modifier.fillMaxSize()) {

        // ---- Everything captured as the glass backdrop ----
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            VoidBackground()

            val apps = vm.visibleApps
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = topInset.calculateTopPadding() + 92.dp,
                    bottom = bottomInset.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(apps, key = { it.packageName }) { info ->
                    AppRow(
                        info = info,
                        inScope = scope.contains(info.packageName),
                        onClick = { vm.onAppTapped(info) },
                    )
                }
            }
        }

        // ---- Floating glass top bar ----
        TopBar(
            query = vm.query,
            onQuery = vm::onQuery,
            onMenu = { menuOpen = true },
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // ---- Slide-in menu ----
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
                color = VoidColors.Accent,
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
                .clip(RoundedCornerShape(29.dp))
                .liquidGlass(backdrop, RoundedCornerShape(29.dp))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onMenu,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                MenuIcon(Modifier.size(20.dp), VoidColors.OnSurface)
            }

            Spacer(Modifier.width(6.dp))

            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        "Search apps",
                        color = VoidColors.OnSurfaceMuted,
                        fontSize = 16.sp,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = VoidColors.OnSurface, fontSize = 16.sp),
                    cursorBrush = SolidColor(VoidColors.Accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SearchIcon(
                Modifier
                    .size(20.dp)
                    .padding(end = 0.dp),
                VoidColors.OnSurfaceMuted,
            )
            Spacer(Modifier.width(12.dp))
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
            tween(14000, easing = LinearEasing),
            RepeatMode.Reverse,
        ),
        label = "phase",
    )

    Canvas(Modifier.fillMaxSize()) {
        drawRect(
            Brush.verticalGradient(
                listOf(VoidColors.BackgroundTop, VoidColors.BackgroundBottom),
            )
        )
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x807C8CFF), Color(0x00000000)),
                center = Offset(w * (0.2f + 0.3f * phase), h * (0.18f + 0.1f * phase)),
                radius = w * 0.7f,
            ),
            radius = w * 0.7f,
            center = Offset(w * (0.2f + 0.3f * phase), h * (0.18f + 0.1f * phase)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x665CE2A6), Color(0x00000000)),
                center = Offset(w * (0.85f - 0.25f * phase), h * (0.8f - 0.12f * phase)),
                radius = w * 0.6f,
            ),
            radius = w * 0.6f,
            center = Offset(w * (0.85f - 0.25f * phase), h * (0.8f - 0.12f * phase)),
        )
    }
}
