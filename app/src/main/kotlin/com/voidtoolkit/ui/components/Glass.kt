package com.voidtoolkit.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.voidtoolkit.ui.theme.VoidColors

// Liquid-glass surface (Kyant0 backdrop). Blurs + refracts whatever is behind
// it through [shape]. Degrades to a flat tint on pre-12/13 devices.
fun Modifier.liquidGlass(
    backdrop: Backdrop,
    shape: Shape,
    tint: Color = VoidColors.GlassTint,
    blurRadius: Dp = 6.dp,
    refractionHeight: Dp = 18.dp,
    refractionAmount: Dp = 34.dp,
): Modifier = this.drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        vibrancy()
        blur(blurRadius.toPx())
        lens(refractionHeight.toPx(), refractionAmount.toPx())
    },
    onDrawSurface = {
        if (tint.isSpecified) {
            drawRect(tint)
        }
    },
)
