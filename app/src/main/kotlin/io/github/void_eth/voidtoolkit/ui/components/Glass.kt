package io.github.void_eth.voidtoolkit.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

// Static liquid-glass surface (no interaction). Used for panels like the menu.
fun Modifier.liquidGlass(
    backdrop: Backdrop,
    shape: Shape,
    tint: Color = Color.Unspecified,
    blurRadius: Dp = 0.dp,
    refractionHeight: Dp = 16.dp,
    refractionAmount: Dp = 32.dp,
): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        vibrancy()
        if (blurRadius > 0.dp) blur(blurRadius.toPx())
        lens(refractionHeight.toPx(), refractionAmount.toPx())
    },
    onDrawSurface = { if (tint.isSpecified) drawRect(tint) },
)

// Interactive liquid-glass container. The whole surface squishes toward the
// finger and shows a moving specular highlight, matching the iOS feel.
//
// Pass a null backdrop for surfaces that sit on the flat page background.
// Blurring and refracting a single solid color gives back the same color, so
// those surfaces keep the rim, shadow, tint and press motion but skip the
// sampling work. That is most of the cost when a long list scrolls.
@Composable
fun LiquidGlass(
    backdrop: Backdrop?,
    shape: Shape,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    blurRadius: Dp = 2.dp,
    refractionHeight: Dp = 12.dp,
    refractionAmount: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    role: Role = Role.Button,
    isInteractive: Boolean = onClick != null,
    motionScale: Float = 1f,
    content: @Composable BoxScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(scope) }
    // drawBackdrop does not redraw when only its surface lambda changes, so a
    // theme switch could leave the old tint on screen. Reading the tint from
    // state inside the draw makes a new tint redraw the surface.
    val currentTint by rememberUpdatedState(tint)

    Box(
        modifier
            .drawBackdrop(
                backdrop = backdrop ?: emptyBackdrop(),
                shape = { shape },
                effects = {
                    if (backdrop != null) {
                        vibrancy()
                        if (blurRadius > 0.dp) blur(blurRadius.toPx())
                        lens(refractionHeight.toPx(), refractionAmount.toPx())
                    }
                },
                layerBlock = if (isInteractive) {
                    {
                        val w = size.width
                        val h = size.height
                        val progress = highlight.pressProgress
                        val scale = lerp(1f, 1f + 2f.dp.toPx() * motionScale / h, progress)

                        val maxOffset = size.minDimension
                        val initialDerivative = 0.018f * motionScale
                        val off = highlight.offset
                        translationX = maxOffset * tanh(initialDerivative * off.x / maxOffset)
                        translationY = maxOffset * tanh(initialDerivative * off.y / maxOffset)

                        val maxDragScale = 2f.dp.toPx() * motionScale / h
                        val angle = atan2(off.y, off.x)
                        scaleX = scale + maxDragScale * abs(cos(angle) * off.x / size.maxDimension) *
                            (w / h).fastCoerceAtMost(1f)
                        scaleY = scale + maxDragScale * abs(sin(angle) * off.y / size.maxDimension) *
                            (h / w).fastCoerceAtMost(1f)
                    }
                } else {
                    null
                },
                onDrawSurface = { if (currentTint.isSpecified) drawRect(currentTint) },
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = null,
                        indication = null,
                        role = role,
                        onClickLabel = onClickLabel,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .then(
                if (isInteractive) {
                    Modifier
                        .then(highlight.modifier)
                        .then(highlight.gestureModifier)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
