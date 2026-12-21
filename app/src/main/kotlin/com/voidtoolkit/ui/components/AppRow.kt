package com.voidtoolkit.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.voidtoolkit.data.AppInfo
import com.voidtoolkit.ui.theme.VoidColors

private val RowShape = RoundedCornerShape(22.dp)

@Composable
fun AppRow(
    info: AppInfo,
    inScope: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        if (inScope) Color(0x1A34E0A1) else Color(0x0DFFFFFF),
        label = "rowBg",
    )
    val border by animateColorAsState(
        if (inScope) VoidColors.ScopeOn.copy(alpha = 0.45f) else Color(0x12FFFFFF),
        label = "rowBorder",
    )

    Row(
        modifier
            .fillMaxWidth()
            .height(72.dp)
            .bouncyClick(onClick)
            .clip(RowShape)
            .background(bg)
            .border(1.dp, border, RowShape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AppIcon(info.icon, Modifier.size(48.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = info.label,
                color = Color(0xFFF4F5FA),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = info.packageName,
                color = Color(0xFF8A90A6),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
            .background(if (inScope) VoidColors.ScopeOn else Color(0x1FFFFFFF))
            .size(30.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (inScope) {
            CheckIcon(Modifier.size(16.dp), Color(0xFF06130D))
        } else {
            Text("+", color = Color(0xFFB8BECF), fontSize = 19.sp)
        }
    }
}

@Composable
fun AppIcon(drawable: Drawable?, modifier: Modifier = Modifier) {
    val bitmap = remember(drawable) {
        runCatching { drawable?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = modifier.clip(RoundedCornerShape(13.dp)))
    } else {
        Box(
            modifier
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF2A2F55), Color(0xFF14182E))))
        )
    }
}
