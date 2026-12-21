package com.voidtoolkit.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.RoundedRectangle
import com.voidtoolkit.data.AppInfo
import com.voidtoolkit.ui.theme.VoidColors

private val textShadow = Shadow(Color(0x99000000), Offset(0f, 1f), 3f)

@Composable
fun AppRow(
    info: AppInfo,
    inScope: Boolean,
    backdrop: Backdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint by animateColorAsState(
        if (inScope) Color(0x2634E0A1) else Color(0x14FFFFFF),
        label = "rowTint",
    )
    val shape = remember { RoundedRectangle(26.dp) }

    Row(
        modifier
            .fillMaxWidth()
            .height(74.dp)
            .liquidGlass(backdrop, shape, tint = tint, blurRadius = 6.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AppIcon(info.icon, Modifier.size(46.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = info.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    shadow = textShadow,
                ),
            )
            Text(
                text = info.packageName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    color = Color(0xFFE6E8F2),
                    fontSize = 12.sp,
                    shadow = textShadow,
                ),
            )
        }
        ScopeBadge(inScope)
    }
}

@Composable
private fun ScopeBadge(inScope: Boolean) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (inScope) VoidColors.ScopeOn.copy(alpha = 0.9f) else Color(0x33FFFFFF))
            .size(30.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (inScope) {
            CheckIcon(Modifier.size(16.dp), Color(0xFF07130D))
        } else {
            Text("+", color = Color.White, fontSize = 19.sp)
        }
    }
}

@Composable
fun AppIcon(drawable: Drawable?, modifier: Modifier = Modifier) {
    val bitmap = remember(drawable) {
        runCatching { drawable?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = modifier.clip(RoundedCornerShape(12.dp)))
    } else {
        Box(
            modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF3A3F6B), Color(0xFF1C2140))))
        )
    }
}
