package com.voidtoolkit.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch

// iOS-style press bounce: a quick scale-down on touch, then a springy overshoot
// back to rest on release.
@Composable
fun Modifier.bouncyClick(onClick: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val pressSpec = spring<Float>(dampingRatio = 0.55f, stiffness = 900f)
    val releaseSpec = spring<Float>(dampingRatio = 0.34f, stiffness = 380f)

    return this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    scope.launch { scale.animateTo(0.95f, pressSpec) }
                    val released = tryAwaitRelease()
                    scope.launch { scale.animateTo(1f, releaseSpec) }
                    if (released) onClick()
                },
            )
        }
}
