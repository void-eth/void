package com.voidtoolkit.ui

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import com.voidtoolkit.ui.components.BackIcon
import com.voidtoolkit.ui.components.LiquidGlass
import com.voidtoolkit.ui.components.LinkIcon
import com.voidtoolkit.ui.theme.VoidThemePalette

private data class Credit(val name: String, val note: String, val url: String?)

private data class CreditGroup(val title: String, val credits: List<Credit>)

private val CreditGroups = listOf(
    CreditGroup(
        "Flutter TLS bypass patterns",
        listOf(
            Credit(
                "NVISOsecurity (Jeroen Beckers)",
                "disable-flutter-tls-verification",
                "https://github.com/NVISOsecurity/disable-flutter-tls-verification",
            ),
        ),
    ),
    CreditGroup(
        "SSL unpinning hook techniques",
        listOf(
            Credit(
                "HTTP Toolkit (Tim Perry)",
                "frida-interception-and-unpinning",
                "https://github.com/httptoolkit/frida-interception-and-unpinning",
            ),
            Credit(
                "akabe1 (Maurizio Siddu)",
                "my-FRIDA-scripts",
                "https://github.com/akabe1/my-FRIDA-scripts",
            ),
        ),
    ),
    CreditGroup(
        "Hide developer options",
        listOf(
            Credit(
                "xfqwdsj",
                "IAmNotADeveloper",
                "https://github.com/xfqwdsj/IAmNotADeveloper",
            ),
        ),
    ),
    CreditGroup(
        "VPN detection references",
        listOf(
            Credit(
                "RMS / m0bilesecurity",
                "RMS-Runtime-Mobile-Security",
                "https://github.com/m0bilesecurity/RMS-Runtime-Mobile-Security",
            ),
            Credit(
                "NoVPNDetect / me.hoshino",
                "VPN detection reference",
                null,
            ),
        ),
    ),
    CreditGroup(
        "Xposed API",
        listOf(
            Credit(
                "libxposed",
                "api",
                "https://github.com/libxposed/api",
            ),
        ),
    ),
)

@Composable
fun CreditsScreen(onBack: () -> Unit, onOpenUrl: (String) -> Unit) {
    val palette = VoidThemePalette.current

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

            Text(
                text = "Credits",
                color = palette.textPrimary,
                fontSize = 34.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, top = 24.dp),
            )

            CreditRow(
                name = "void-eth",
                note = "Main developer",
                url = "https://github.com/void-eth",
                primary = true,
                onOpenUrl = onOpenUrl,
                modifier = Modifier.padding(top = 16.dp),
            )

            Text(
                text = "INSPIRED BY",
                color = palette.textSecondary,
                fontSize = 12.sp,
                letterSpacing = 1.1.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, top = 32.dp, bottom = 10.dp),
            )

            CreditGroups.forEachIndexed { index, group ->
                if (index > 0) Spacer(Modifier.height(20.dp))
                Text(
                    text = group.title,
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.credits.forEach { credit ->
                        CreditRow(
                            name = credit.name,
                            note = credit.note,
                            url = credit.url,
                            primary = false,
                            onOpenUrl = onOpenUrl,
                        )
                    }
                }
            }

            Text(
                text = "Thanks to everyone whose work made Void possible.",
                color = palette.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 28.dp),
            )
        }
    }
}

@Composable
private fun CreditRow(
    name: String,
    note: String,
    url: String?,
    primary: Boolean,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = VoidThemePalette.current
    val shape = remember { RoundedRectangle(20.dp) }
    val tint = if (primary) palette.selectedTint else palette.rowTint

    LiquidGlass(
        backdrop = null,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp),
        tint = tint,
        onClick = url?.let { { onOpenUrl(it) } },
        onClickLabel = url?.let { "Open $name on GitHub" },
        isInteractive = url != null,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = name,
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = note,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (url != null) {
                Spacer(Modifier.width(12.dp))
                LinkIcon(Modifier.size(18.dp), MaterialTheme.colorScheme.primary)
            }
        }
    }
}
