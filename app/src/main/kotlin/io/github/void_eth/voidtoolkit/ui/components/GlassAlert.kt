package io.github.void_eth.voidtoolkit.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import io.github.void_eth.voidtoolkit.ui.theme.VoidThemePalette

/**
 * Centered liquid-glass alert. Fades and settles in gently, in the same
 * glass as the controls menu.
 */
@Composable
fun GlassAlert(
    visible: Boolean,
    backdrop: Backdrop,
    title: String,
    message: String,
    buttonLabel: String,
    onDismiss: () -> Unit,
) {
    val palette = VoidThemePalette.current
    val panelShape = remember { RoundedRectangle(28.dp) }
    val buttonShape = remember { Capsule() }

    BackHandler(enabled = visible, onBack = onDismiss)

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(spring(stiffness = 300f)),
            exit = fadeOut(spring(stiffness = 500f)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x70000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Dismiss",
                        onClick = onDismiss,
                    )
                    .semantics { contentDescription = "Dismiss alert" },
            )
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(spring(stiffness = 300f)) +
                scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 300f),
                ),
            exit = fadeOut(spring(stiffness = 500f)) + scaleOut(targetScale = 0.97f),
        ) {
            Column(
                Modifier
                    .padding(horizontal = 36.dp)
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .semantics { paneTitle = title }
                    .liquidGlass(
                        backdrop = backdrop,
                        shape = panelShape,
                        tint = palette.panelTint,
                        blurRadius = 22.dp,
                        refractionHeight = 18.dp,
                        refractionAmount = 36.dp,
                    )
                    .padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = message,
                    color = palette.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
                LiquidGlass(
                    backdrop = backdrop,
                    shape = buttonShape,
                    modifier = Modifier
                        .padding(top = 20.dp)
                        .fillMaxWidth()
                        .height(48.dp),
                    tint = palette.itemTint,
                    blurRadius = 12.dp,
                    refractionHeight = 6.dp,
                    refractionAmount = 10.dp,
                    onClick = onDismiss,
                    onClickLabel = buttonLabel,
                    motionScale = 0.35f,
                ) {
                    Text(
                        text = buttonLabel,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
