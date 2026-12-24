package io.github.void_eth.voidtoolkit.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.RoundedRectangle
import io.github.void_eth.voidtoolkit.data.AppInfo
import io.github.void_eth.voidtoolkit.data.IconCache
import io.github.void_eth.voidtoolkit.ui.theme.VoidPalette
import io.github.void_eth.voidtoolkit.ui.theme.VoidThemePalette

@Composable
fun AppRow(
    info: AppInfo,
    inScope: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = VoidThemePalette.current
    val shape = remember { RoundedRectangle(24.dp) }
    val tint = if (inScope) palette.scopeOn.copy(alpha = 0.14f) else palette.rowTint

    LiquidGlass(
        backdrop = null,
        shape = shape,
        modifier = modifier
            .semantics {
                stateDescription = if (inScope) "In module scope" else "Not in module scope"
            }
            .fillMaxWidth()
            .heightIn(min = 76.dp),
        tint = tint,
        onClick = onClick,
        onClickLabel = "Open tools",
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(info.packageName, Modifier.size(48.dp))
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = info.label,
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Start,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = info.packageName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 1.dp),
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            ScopeBadge(
                inScope = inScope,
                palette = palette,
            )
        }
    }
}

@Composable
private fun ScopeBadge(
    inScope: Boolean,
    palette: VoidPalette,
) {
    Row(
        Modifier
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .background(
                if (inScope) palette.scopeOn
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (inScope) {
            CheckIcon(Modifier.size(13.dp), Color(0xFF06130D))
            Text(
                text = "Scoped",
                color = Color(0xFF06130D),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        } else {
            Text(
                text = "Add",
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun AppIcon(packageName: String, modifier: Modifier = Modifier) {
    val pm = LocalContext.current.packageManager
    val sizePx = with(LocalDensity.current) { 48.dp.roundToPx() }
    val bitmap by produceState(IconCache.peek(packageName, sizePx), packageName, sizePx) {
        value = IconCache.load(pm, packageName, sizePx)
    }
    val iconShape = RoundedCornerShape(13.dp)
    val icon = bitmap
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = null,
            modifier = modifier.clip(iconShape),
        )
    } else {
        Box(
            modifier
                .clip(iconShape)
                .background(VoidThemePalette.current.divider),
        )
    }
}