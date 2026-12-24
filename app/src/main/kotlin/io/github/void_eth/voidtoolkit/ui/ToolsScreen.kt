package io.github.void_eth.voidtoolkit.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import io.github.void_eth.voidtoolkit.scope.ModuleStatus
import io.github.void_eth.voidtoolkit.scope.ScopeManager
import io.github.void_eth.voidtoolkit.tools.VoidTool
import io.github.void_eth.voidtoolkit.ui.components.AppIcon
import io.github.void_eth.voidtoolkit.ui.components.BackIcon
import io.github.void_eth.voidtoolkit.ui.components.LiquidGlass
import io.github.void_eth.voidtoolkit.ui.components.LiquidToggle
import io.github.void_eth.voidtoolkit.ui.theme.VoidThemePalette

@Composable
fun ToolsScreen(
    packageName: String,
    label: String,
    onBack: () -> Unit,
) {
    val palette = VoidThemePalette.current
    val service by ScopeManager.service.collectAsState()
    val scope by ScopeManager.scope.collectAsState()
    val tools by ScopeManager.tools.collectAsState()
    val waiting by ScopeManager.waiting.collectAsState()
    val enabledIds = tools[packageName].orEmpty()
    val waitingTools = waiting[packageName].orEmpty()
    val status by ScopeManager.status.collectAsState()
    val framework by ScopeManager.framework.collectAsState()
    val frameworkName = ScopeManager.frameworkLabel(framework)
    val connected = service != null
    // Only call it missing once the binder had time to arrive.
    val showOffline = status == ModuleStatus.INACTIVE

    // Rows sit on the flat page, so the toggle thumb refracts that one color.
    val rowColor = palette.rowTint.compositeOver(palette.background)
    val rowBackdrop = rememberCanvasBackdrop { drawRect(rowColor) }

    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        ) {
            LiquidGlass(
                backdrop = null,
                shape = Capsule(),
                modifier = Modifier.size(44.dp),
                tint = palette.rowTint,
                onClick = onBack,
                onClickLabel = "Back",
            ) {
                BackIcon(Modifier.size(18.dp), palette.textPrimary)
            }

            Row(
                Modifier.padding(start = 4.dp, top = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(packageName, Modifier.size(64.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = label,
                        color = palette.textPrimary,
                        fontSize = 26.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = packageName,
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            ScopeStatus(
                inScope = packageName in scope,
                connected = connected || !showOffline,
                frameworkName = frameworkName,
                modifier = Modifier.padding(start = 4.dp, top = 16.dp),
            )

            Text(
                text = "TOOLS",
                color = palette.textSecondary,
                fontSize = 12.sp,
                letterSpacing = 1.1.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, top = 32.dp, bottom = 10.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VoidTool.entries.forEach { tool ->
                    val isWaiting = tool in waitingTools
                    ToolRow(
                        tool = tool,
                        on = tool.id in enabledIds || isWaiting,
                        waiting = isWaiting,
                        enabled = connected,
                        frameworkName = frameworkName,
                        backdrop = rowBackdrop,
                        onChange = { on -> ScopeManager.setToolEnabled(packageName, tool, on) },
                    )
                }
            }

            Text(
                text = if (showOffline) {
                    "Void is not active in $frameworkName. Enable it there, then reopen Void."
                } else {
                    "Tools run when $label starts. After a change, close it fully and open it again."
                },
                color = palette.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 16.dp),
            )
        }
    }
}

@Composable
private fun ScopeStatus(
    inScope: Boolean,
    connected: Boolean,
    frameworkName: String,
    modifier: Modifier = Modifier,
) {
    val palette = VoidThemePalette.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (inScope && connected) palette.scopeOn else palette.textSecondary),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = when {
                !connected -> "Void is not active in $frameworkName"
                inScope -> "In $frameworkName scope"
                else -> "Not in $frameworkName scope"
            },
            color = palette.textSecondary,
            fontSize = 13.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun ToolRow(
    tool: VoidTool,
    on: Boolean,
    waiting: Boolean,
    enabled: Boolean,
    frameworkName: String,
    backdrop: Backdrop,
    onChange: (Boolean) -> Unit,
) {
    val palette = VoidThemePalette.current
    val shape = remember { RoundedRectangle(24.dp) }

    LiquidGlass(
        backdrop = null,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp),
        tint = palette.rowTint,
        isInteractive = false,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .padding(start = 18.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = tool.title,
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = if (waiting) {
                        "Approve the $frameworkName notification"
                    } else {
                        tool.description
                    },
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            LiquidToggle(
                selected = { on },
                onSelect = onChange,
                backdrop = backdrop,
                label = tool.title,
                enabled = enabled,
            )
        }
    }
}
