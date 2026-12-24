package io.github.void_eth.voidtoolkit.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import io.github.void_eth.voidtoolkit.data.AppFilter
import io.github.void_eth.voidtoolkit.data.SortOrder
import io.github.void_eth.voidtoolkit.data.ThemeMode
import io.github.void_eth.voidtoolkit.ui.theme.VoidThemePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val MenuPanelShape = RoundedCornerShape(28.dp)

@Composable
fun MenuSheet(
    visible: Boolean,
    backdrop: Backdrop,
    filter: AppFilter,
    sort: SortOrder,
    themeMode: ThemeMode,
    onTheme: (ThemeMode) -> Unit,
    onFilter: (AppFilter) -> Unit,
    onSort: (SortOrder) -> Unit,
    onCredits: () -> Unit,
    onDismiss: () -> Unit,
) {
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val palette = VoidThemePalette.current
    val closeFocus = remember { FocusRequester() }

    LaunchedEffect(visible) {
        if (visible) {
            try {
                closeFocus.requestFocus()
            } catch (_: IllegalStateException) {
                // The menu may leave composition before focus attaches.
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(spring(stiffness = 500f)),
            exit = fadeOut(spring(stiffness = 700f)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x70000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Close controls",
                        onClick = onDismiss,
                    )
                    .semantics { contentDescription = "Dismiss controls" },
            )
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(spring(stiffness = 420f)) +
                scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                ) +
                slideInVertically(
                    initialOffsetY = { it / 4 },
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                ),
            exit = fadeOut(spring(stiffness = 700f)) +
                scaleOut(targetScale = 0.96f) +
                slideOutVertically(targetOffsetY = { it / 5 }),
        ) {
            Column(
                Modifier
                    .widthIn(max = 370.dp)
                    .fillMaxWidth()
                    .padding(
                        start = 18.dp,
                        end = 18.dp,
                        top = topInset + 8.dp,
                        bottom = bottomInset + 78.dp,
                    ),
                horizontalAlignment = Alignment.End,
            ) {
                LiquidGlass(
                    backdrop = backdrop,
                    shape = Capsule(),
                    modifier = Modifier
                        .size(48.dp)
                        .focusRequester(closeFocus)
                        .semantics { contentDescription = "Close controls" },
                    tint = palette.chromeTint,
                    blurRadius = 5.dp,
                    onClick = onDismiss,
                    onClickLabel = "Close controls",
                    motionScale = 0.35f,
                ) {
                    CloseIcon(Modifier.align(Alignment.Center).size(17.dp), palette.textPrimary)
                }

                Spacer(Modifier.height(8.dp))

                Box(
                    Modifier
                        // Shrinks to fit short or landscape screens; the list scrolls.
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .heightIn(max = 510.dp)
                        .semantics { paneTitle = "App controls" }
                        .liquidGlass(
                            backdrop = backdrop,
                            shape = MenuPanelShape,
                            tint = palette.panelTint,
                            blurRadius = 22.dp,
                            refractionHeight = 18.dp,
                            refractionAmount = 36.dp,
                        ),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp),
                    ) {
                        MenuHeader()

                        LiquidTabs(
                            selectedIndex = { themeMode.ordinal },
                            onSelected = { index -> onTheme(ThemeMode.entries[index]) },
                            backdrop = backdrop,
                            count = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                        ) {
                            LiquidTab(onClick = { onTheme(ThemeMode.SYSTEM) }) {
                                Text("System", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                            }
                            LiquidTab(onClick = { onTheme(ThemeMode.LIGHT) }) {
                                Text("White", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                            }
                            LiquidTab(onClick = { onTheme(ThemeMode.DARK) }) {
                                Text("Dark", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                            }
                        }

                        MenuDivider()
                        MenuSectionLabel("Show apps")

                        Column(
                            modifier = Modifier.selectableGroup(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            GlassMenuItem(
                                backdrop = backdrop,
                                icon = ControlGlyph.PERSON,
                                label = "User apps",
                                selected = filter == AppFilter.USER_APPS,
                            ) { onFilter(AppFilter.USER_APPS) }
                            GlassMenuItem(
                                backdrop = backdrop,
                                icon = ControlGlyph.SYSTEM,
                                label = "System apps",
                                selected = filter == AppFilter.SYSTEM_APPS,
                            ) { onFilter(AppFilter.SYSTEM_APPS) }
                            GlassMenuItem(
                                backdrop = backdrop,
                                icon = ControlGlyph.GRID,
                                label = "All apps",
                                selected = filter == AppFilter.ALL_APPS,
                            ) { onFilter(AppFilter.ALL_APPS) }
                        }

                        MenuDivider()
                        MenuSectionLabel("Sort by")

                        Column(
                            modifier = Modifier.selectableGroup(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            GlassMenuItem(
                                backdrop = backdrop,
                                icon = ControlGlyph.RECENT,
                                label = "Recently installed",
                                selected = sort == SortOrder.INSTALL_DESC,
                            ) { onSort(SortOrder.INSTALL_DESC) }
                            GlassMenuItem(
                                backdrop = backdrop,
                                icon = ControlGlyph.OLDEST,
                                label = "Oldest installed",
                                selected = sort == SortOrder.INSTALL_ASC,
                            ) { onSort(SortOrder.INSTALL_ASC) }
                            GlassMenuItem(
                                backdrop = backdrop,
                                icon = ControlGlyph.NAME,
                                label = "Name, A to Z",
                                selected = sort == SortOrder.NAME,
                            ) { onSort(SortOrder.NAME) }
                        }

                        MenuDivider()
                        MenuSectionLabel("About")

                        GlassMenuAction(
                            backdrop = backdrop,
                            icon = ControlGlyph.INFO,
                            label = "Credits",
                            onClick = onCredits,
                        )

                        MenuDivider()
                        Text(
                            text = "Tap an app to open its tools.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuHeader() {
    Text(
        text = "App controls",
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .semantics { heading() },
    )
}

@Composable
private fun GlassMenuItem(
    backdrop: Backdrop,
    icon: ControlGlyph,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = VoidThemePalette.current
    val shape = remember { RoundedRectangle(18.dp) }
    LiquidGlass(
        backdrop = backdrop,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .semantics { this.selected = selected },
        tint = if (selected) palette.selectedTint else palette.itemTint,
        blurRadius = 12.dp,
        refractionHeight = 6.dp,
        refractionAmount = 10.dp,
        onClick = onClick,
        onClickLabel = "Select $label",
        role = Role.RadioButton,
        motionScale = 0.35f,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                ControlIcon(icon, Modifier.size(20.dp), MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Start,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    CheckIcon(Modifier.size(16.dp), MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun GlassMenuAction(
    backdrop: Backdrop,
    icon: ControlGlyph,
    label: String,
    onClick: () -> Unit,
) {
    val palette = VoidThemePalette.current
    val shape = remember { RoundedRectangle(18.dp) }
    LiquidGlass(
        backdrop = backdrop,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        tint = palette.itemTint,
        blurRadius = 12.dp,
        refractionHeight = 6.dp,
        refractionAmount = 10.dp,
        onClick = onClick,
        onClickLabel = label,
        motionScale = 0.35f,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                ControlIcon(icon, Modifier.size(20.dp), MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Start,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                ChevronIcon(Modifier.size(15.dp), MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MenuSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 10.sp,
        letterSpacing = 1.1.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 14.dp, top = 2.dp, bottom = 5.dp),
    )
}

@Composable
private fun MenuDivider() {
    val palette = VoidThemePalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .height(1.dp)
            .background(palette.divider),
    )
}

private enum class ControlGlyph { PERSON, SYSTEM, GRID, RECENT, OLDEST, NAME, INFO }

@Composable
private fun ControlIcon(
    glyph: ControlGlyph,
    modifier: Modifier = Modifier,
    color: Color,
) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.075f
        val style = Stroke(stroke, cap = StrokeCap.Round)
        val w = size.width
        val h = size.height

        when (glyph) {
            ControlGlyph.PERSON -> {
                drawCircle(color, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.31f), style = style)
                drawArc(
                    color = color,
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(w * 0.2f, h * 0.48f),
                    size = Size(w * 0.6f, h * 0.5f),
                    style = style,
                )
            }

            ControlGlyph.SYSTEM -> {
                drawCircle(color, radius = w * 0.19f, center = Offset(w / 2f, h / 2f), style = style)
                repeat(8) { index ->
                    val angle = index * PI.toFloat() / 4f
                    drawLine(
                        color,
                        Offset(w / 2f + cos(angle) * w * 0.27f, h / 2f + sin(angle) * h * 0.27f),
                        Offset(w / 2f + cos(angle) * w * 0.39f, h / 2f + sin(angle) * h * 0.39f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            }

            ControlGlyph.GRID -> {
                val cell = w * 0.25f
                val gap = w * 0.12f
                val start = w * 0.19f
                repeat(2) { row ->
                    repeat(2) { column ->
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(start + column * (cell + gap), start + row * (cell + gap)),
                            size = Size(cell, cell),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.05f),
                            style = style,
                        )
                    }
                }
            }

            ControlGlyph.RECENT, ControlGlyph.OLDEST -> {
                drawCircle(color, radius = w * 0.36f, center = Offset(w / 2f, h / 2f), style = style)
                drawLine(color, Offset(w / 2f, h / 2f), Offset(w / 2f, h * 0.28f), stroke, StrokeCap.Round)
                val endX = if (glyph == ControlGlyph.RECENT) w * 0.68f else w * 0.32f
                drawLine(color, Offset(w / 2f, h / 2f), Offset(endX, h * 0.6f), stroke, StrokeCap.Round)
            }

            ControlGlyph.NAME -> {
                drawLine(color, Offset(w * 0.22f, h * 0.28f), Offset(w * 0.78f, h * 0.28f), stroke, StrokeCap.Round)
                drawLine(color, Offset(w * 0.22f, h * 0.5f), Offset(w * 0.65f, h * 0.5f), stroke, StrokeCap.Round)
                drawLine(color, Offset(w * 0.22f, h * 0.72f), Offset(w * 0.52f, h * 0.72f), stroke, StrokeCap.Round)
            }

            ControlGlyph.INFO -> {
                drawCircle(color, radius = w * 0.38f, center = Offset(w / 2f, h / 2f), style = style)
                drawCircle(color, radius = stroke * 0.6f, center = Offset(w / 2f, h * 0.32f))
                drawLine(color, Offset(w / 2f, h * 0.46f), Offset(w / 2f, h * 0.7f), stroke, StrokeCap.Round)
            }
        }
    }
}
