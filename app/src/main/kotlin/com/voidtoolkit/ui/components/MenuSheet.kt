package com.voidtoolkit.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.voidtoolkit.data.AppFilter
import com.voidtoolkit.data.SortOrder
import com.voidtoolkit.ui.theme.VoidColors

@Composable
fun MenuSheet(
    visible: Boolean,
    backdrop: Backdrop,
    filter: AppFilter,
    sort: SortOrder,
    onFilter: (AppFilter) -> Unit,
    onSort: (SortOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
        // Scrim — tap outside to close.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
        )
    }

    AnimatedVisibility(
        visible,
        enter = slideInHorizontally(tween(260)) { -it } + fadeIn(),
        exit = slideOutHorizontally(tween(220)) { -it } + fadeOut(),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .width(310.dp)
                .padding(end = 10.dp)
                .clip(RoundedCornerShape(topEnd = 34.dp, bottomEnd = 34.dp))
                .liquidGlass(
                    backdrop = backdrop,
                    shape = RoundedCornerShape(topEnd = 34.dp, bottomEnd = 34.dp),
                    tint = Color(0x1AFFFFFF),
                    blurRadius = 10.dp,
                )
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Text(
                    "Void",
                    color = VoidColors.OnSurface,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Toolkit",
                    color = VoidColors.Accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )

                SectionLabel("Show")
                OptionRow("User apps", filter == AppFilter.USER_APPS) { onFilter(AppFilter.USER_APPS) }
                OptionRow("System apps", filter == AppFilter.SYSTEM_APPS) { onFilter(AppFilter.SYSTEM_APPS) }
                OptionRow("All apps", filter == AppFilter.ALL_APPS) { onFilter(AppFilter.ALL_APPS) }

                SectionLabel("Sort by")
                OptionRow("Recently installed", sort == SortOrder.INSTALL_DESC) { onSort(SortOrder.INSTALL_DESC) }
                OptionRow("Oldest installed", sort == SortOrder.INSTALL_ASC) { onSort(SortOrder.INSTALL_ASC) }
                OptionRow("Name (A–Z)", sort == SortOrder.NAME) { onSort(SortOrder.NAME) }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        color = VoidColors.OnSurfaceMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 26.dp, bottom = 6.dp),
    )
}

@Composable
private fun OptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Color(0x2E7C8CFF) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Text(
            label,
            color = if (selected) VoidColors.OnSurface else VoidColors.OnSurfaceMuted,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        if (selected) {
            CheckIcon(
                Modifier
                    .align(Alignment.CenterEnd)
                    .height(18.dp)
                    .width(18.dp),
                VoidColors.Accent,
            )
        }
    }
}
