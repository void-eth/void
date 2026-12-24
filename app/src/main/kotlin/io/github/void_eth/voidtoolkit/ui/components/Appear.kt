package io.github.void_eth.voidtoolkit.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val APPEAR_WINDOW_MS = 250L
private const val APPEAR_DURATION_MS = 180

/**
 * Fades a row in and lets it rise into place, but only when it shows up
 * right after the search changed ([changedAt], uptime millis). Rows that
 * scroll into view later, or that were already on screen, stay still.
 */
@Composable
fun Modifier.appearAfterSearch(
    changedAt: Long,
    delayMillis: Int = 0,
    rise: Dp = 10.dp,
): Modifier {
    val progress = remember {
        val fresh = SystemClock.uptimeMillis() - changedAt < APPEAR_WINDOW_MS
        Animatable(if (fresh) 0f else 1f)
    }
    LaunchedEffect(progress) {
        if (progress.value < 1f) {
            progress.animateTo(1f, tween(APPEAR_DURATION_MS, delayMillis, FastOutSlowInEasing))
        }
    }
    return graphicsLayer {
        val value = progress.value
        if (value < 1f) {
            alpha = value
            translationY = (1f - value) * rise.toPx()
        }
    }
}
