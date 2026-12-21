package com.voidtoolkit.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.voidtoolkit.data.AppFilter
import com.voidtoolkit.data.SortOrder
import com.voidtoolkit.ui.theme.VoidColors

private val PanelShape = RoundedCornerShape(34.dp)
private val SegmentShape = RoundedCornerShape(15.dp)
private val CardShape = RoundedCornerShape(20.dp)

@Composable
fun MenuSheet(
    visible: Boolean,
    backdrop: Backdrop,
    filter: AppFilter,
    sort: SortOrder,
    visibleApps: Int,
    shownLabel: String,
    scopeCount: Int,
    onFilter: (AppFilter) -> Unit,
    onSort: (SortOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = 500f)),
        exit = fadeOut(spring(stiffness = 700f)),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x80000000))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Close controls",
                    onClick = onDismiss,
                ),
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = 420f)) + scaleIn(
            initialScale = 0.92f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        ),
        exit = fadeOut(spring(stiffness = 700f)) + scaleOut(
            targetScale = 0.96f,
            animationSpec = spring(dampingRatio = 1f, stiffness = 700f),
        ),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(12.dp)
                .liquidGlass(
                    backdrop = backdrop,
                    shape = PanelShape,
                    tint = Color(0x66030408),
                    blurRadius = 24.dp,
                    refractionHeight = 18.dp,
                    refractionAmount = 36.dp,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Header(onDismiss)

                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 18.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatCard(
                            value = visibleApps.toString(),
                            label = shownLabel,
                            modifier = Modifier.weight(1f),
                        )
                        StatCard(
                            value = scopeCount.toString(),
                            label = "LSPosed targets",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    ScopeHint()

                    SectionLabel("Show apps")
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectableGroup()
                            .clip(SegmentShape)
                            .background(Color(0x19000000))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FilterSegment(
                            label = "User apps",
                            selected = filter == AppFilter.USER_APPS,
                            modifier = Modifier.weight(1f),
                        ) { onFilter(AppFilter.USER_APPS) }
                        FilterSegment(
                            label = "System",
                            selected = filter == AppFilter.SYSTEM_APPS,
                            modifier = Modifier.weight(1f),
                        ) { onFilter(AppFilter.SYSTEM_APPS) }
                        FilterSegment(
                            label = "All apps",
                            selected = filter == AppFilter.ALL_APPS,
                            modifier = Modifier.weight(1f),
                        ) { onFilter(AppFilter.ALL_APPS) }
                    }

                    SectionLabel("Sort order")
                    Column(Modifier.selectableGroup()) {
                        SortCard(
                            title = "Recently installed",
                            subtitle = "Newest apps first",
                            selected = sort == SortOrder.INSTALL_DESC,
                        ) { onSort(SortOrder.INSTALL_DESC) }
                        SortCard(
                            title = "Oldest installed",
                            subtitle = "First installed apps first",
                            selected = sort == SortOrder.INSTALL_ASC,
                        ) { onSort(SortOrder.INSTALL_ASC) }
                        SortCard(
                            title = "Name",
                            subtitle = "Alphabetical, A to Z",
                            selected = sort == SortOrder.NAME,
                        ) { onSort(SortOrder.NAME) }
                    }
                }

                Text(
                    text = "Saved automatically",
                    color = Color(0xFFA9AEBE),
                    fontSize = 12.sp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun Header(onDismiss: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "Void controls",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Filter and sort installed apps",
                color = Color(0xFFABB0C0),
                fontSize = 13.sp,
            )
        }
        Box(
            Modifier
                .size(44.dp)
                .semantics { contentDescription = "Close controls" }
                .bouncyClick(onDismiss, pressedScale = 0.9f)
                .clip(CircleShape)
                .background(Color(0x18FFFFFF)),
            contentAlignment = Alignment.Center,
        ) {
            CloseIcon(Modifier.size(18.dp), Color(0xFFDDE0EA))
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(CardShape)
            .background(Color(0x12FFFFFF))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = value,
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(text = label, color = Color(0xFFB3B7C5), fontSize = 12.sp)
    }
}

@Composable
private fun ScopeHint() {
    Text(
        text = "Tap Add to request LSPosed scope. Tap Scoped to remove it.",
        color = Color(0xFFB6BAC8),
        fontSize = 13.sp,
        lineHeight = 18.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x0FFFFFFF))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = Color(0xFFA5AABA),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 22.dp, bottom = 9.dp, start = 3.dp),
    )
}

@Composable
private fun FilterSegment(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .heightIn(min = 46.dp)
            .semantics {
                this.selected = selected
            }
            .bouncyClick(onClick, role = Role.RadioButton, pressedScale = 0.94f)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0x2EFFFFFF) else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xFFADB1C0),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun SortCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .semantics {
                this.selected = selected
            }
            .bouncyClick(onClick, role = Role.RadioButton, pressedScale = 0.97f)
            .clip(CardShape)
            .background(if (selected) Color(0x267C8CFF) else Color(0x0DFFFFFF))
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (selected) Color.White else Color(0xFFE1E3EB),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(text = subtitle, color = Color(0xFFA1A5B4), fontSize = 12.sp)
        }
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selected) VoidColors.Accent else Color(0x1FFFFFFF)),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                CheckIcon(Modifier.size(13.dp), Color(0xFF080A14))
            }
        }
    }
}
