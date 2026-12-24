package io.github.void_eth.voidtoolkit.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import io.github.void_eth.voidtoolkit.CreditsActivity
import io.github.void_eth.voidtoolkit.ToolsActivity
import io.github.void_eth.voidtoolkit.data.AppFilter
import io.github.void_eth.voidtoolkit.data.AppInfo
import io.github.void_eth.voidtoolkit.data.SortOrder
import io.github.void_eth.voidtoolkit.scope.ModuleStatus
import io.github.void_eth.voidtoolkit.scope.ScopeManager
import io.github.void_eth.voidtoolkit.ui.components.AppRow
import io.github.void_eth.voidtoolkit.ui.components.CheckIcon
import io.github.void_eth.voidtoolkit.ui.components.CloseIcon
import io.github.void_eth.voidtoolkit.ui.components.GlassAlert
import io.github.void_eth.voidtoolkit.ui.components.LiquidGlass
import io.github.void_eth.voidtoolkit.ui.components.MenuIcon
import io.github.void_eth.voidtoolkit.ui.components.MenuSheet
import io.github.void_eth.voidtoolkit.ui.components.SearchIcon
import io.github.void_eth.voidtoolkit.ui.components.appearAfterSearch
import io.github.void_eth.voidtoolkit.ui.components.bouncyClick
import io.github.void_eth.voidtoolkit.ui.theme.InterFontFamily
import io.github.void_eth.voidtoolkit.ui.theme.VoidThemePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

// Distance from the bottom inset to the top edge of the search bar glass
// (56dp bar plus its 10dp bottom padding).
private val SearchBarTop = 66.dp

// Gap between app rows, shared by the full list and short search results.
private val RowGap = 12.dp

private val RowMoveSpec = spring(
    stiffness = Spring.StiffnessMediumLow,
    visibilityThreshold = IntOffset.VisibilityThreshold,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoidScreen(vm: VoidViewModel = viewModel()) {
    val palette = VoidThemePalette.current
    val contentBackdrop = rememberLayerBackdrop()
    val scope by vm.scope.collectAsState()
    var previousScope by remember { mutableStateOf(scope) }
    var newestScopedPackage by remember { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val pullState = rememberPullToRefreshState()
    val refreshShape = remember { Capsule() }
    val searchState = rememberTextFieldState(initialText = vm.query)
    var searchChangedAt by remember { mutableLongStateOf(0L) }

    LaunchedEffect(searchState, vm) {
        snapshotFlow { searchState.text.toString() }
            .distinctUntilChanged()
            .collectLatest {
                if (it != vm.query) searchChangedAt = SystemClock.uptimeMillis()
                vm.onQuery(it)
            }
    }

    LaunchedEffect(vm.query, vm.filter, vm.sortOrder, vm.visibleApps.size) {
        listState.requestScrollToItem(0)
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // The list already sits above the keyboard (imePadding), and the keyboard
    // covers the nav bar, so only count the nav bar while the keyboard is hidden.
    // Read during layout only: reading it here recomposed the whole screen on
    // every frame of the keyboard animation.
    val bottomInsets = WindowInsets.navigationBars.exclude(WindowInsets.ime)
    val density = LocalDensity.current
    val listPadding = remember(topInset, bottomInsets, density) {
        ListPadding(topInset + 8.dp, bottomInsets, density)
    }
    val filterLabel = when (vm.filter) {
        AppFilter.USER_APPS -> "User apps"
        AppFilter.SYSTEM_APPS -> "System apps"
        AppFilter.ALL_APPS -> "All apps"
    }
    val sortLabel = when (vm.sortOrder) {
        SortOrder.INSTALL_DESC -> "recently installed"
        SortOrder.INSTALL_ASC -> "oldest installed"
        SortOrder.NAME -> "name"
    }
    val searchHint = "Search ${filterLabel.lowercase()}"
    val controlsDescription = "Open app controls. Showing $filterLabel, sorted by $sortLabel"
    val orderedApps = remember(vm.visibleApps, scope, newestScopedPackage) {
        vm.visibleApps.sortedBy { app ->
            when {
                app.packageName == newestScopedPackage && app.packageName in scope -> 0
                app.packageName in scope -> 1
                else -> 2
            }
        }
    }
    // Slide rows only when scoping reorders the same set of apps. Typing or
    // switching filters swaps the set, and animating that made old and new
    // rows fade over each other on every keystroke.
    // Search changes slide the rows that stay, too; new rows fade in on
    // their own (appearAfterSearch) and removed rows leave at once.
    val lastAppSet = remember { arrayOfNulls<Set<String>>(1) }
    val lastQuery = remember { arrayOf(vm.query) }
    val animateReorder = remember(orderedApps) {
        val keys = orderedApps.mapTo(HashSet()) { it.packageName }
        val queryChanged = vm.query != lastQuery[0]
        lastQuery[0] = vm.query
        (keys == lastAppSet[0] || queryChanged).also { lastAppSet[0] = keys }
    }
    val compactSearch = vm.query.isNotBlank() && orderedApps.size <= 3

    LaunchedEffect(scope) {
        val added = scope - previousScope
        if (added.isNotEmpty()) {
            newestScopedPackage = added.first()
            if (!compactSearch) {
                delay(80)
                listState.animateScrollToItem(0)
            }
        } else if (newestScopedPackage != null && newestScopedPackage !in scope) {
            newestScopedPackage = null
        }
        previousScope = scope
    }

    BackHandler(enabled = menuOpen) { menuOpen = false }

    // Shown once per launch when the framework has not enabled Void, and
    // again whenever the status circle is tapped while inactive.
    val moduleStatus by ScopeManager.status.collectAsState()
    val framework by ScopeManager.framework.collectAsState()
    var alertDismissed by rememberSaveable { mutableStateOf(false) }
    var alertRequested by remember { mutableStateOf(false) }
    val alertVisible = moduleStatus == ModuleStatus.INACTIVE && (!alertDismissed || alertRequested)
    val onStatusClick = {
        if (moduleStatus == ModuleStatus.INACTIVE) {
            focusManager.clearFocus()
            alertRequested = true
        }
    }
    val blocked = menuOpen || alertVisible

    Box(Modifier.fillMaxSize()) {

        // The bottom chrome and the menu sample this capture of the page.
        // Surfaces inside it sit on the flat background and draw no backdrop.
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(contentBackdrop)
                .then(if (blocked) Modifier.clearAndSetSemantics { } else Modifier),
        ) {
            VoidBackground()

            PullToRefreshBox(
                isRefreshing = vm.isRefreshing,
                onRefresh = vm::refresh,
                state = pullState,
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                indicator = {
                    PullToRefreshDefaults.IndicatorBox(
                        state = pullState,
                        isRefreshing = vm.isRefreshing,
                        modifier = Modifier.align(Alignment.TopCenter),
                        containerColor = Color.Transparent,
                        elevation = 0.dp,
                    ) {
                        LiquidGlass(
                            backdrop = null,
                            shape = refreshShape,
                            modifier = Modifier.fillMaxSize(),
                            tint = palette.itemTint,
                            isInteractive = false,
                        ) {
                            if (vm.isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    strokeWidth = 2.dp,
                                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                )
                            } else {
                                CircularProgressIndicator(
                                    progress = { pullState.distanceFraction.coerceIn(0f, 1f) },
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    strokeWidth = 2.dp,
                                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                )
                            }
                        }
                    }
                },
            ) {
                if (compactSearch) {
                    SearchResultsLayout(
                        modifier = Modifier.fillMaxSize(),
                        topInset = topInset,
                        bottomInsets = bottomInsets,
                        appCount = vm.filterAppCount,
                        appLabel = filterLabel,
                        scopeCount = scope.size,
                        apps = orderedApps,
                        scope = scope,
                        query = vm.query,
                        searchChangedAt = searchChangedAt,
                        moduleStatus = moduleStatus,
                        onStatusClick = onStatusClick,
                        onAppClick = { info ->
                            focusManager.clearFocus()
                            ToolsActivity.open(context, info)
                        },
                        onClearSearch = {
                            searchState.setTextAndPlaceCursorAtEnd("")
                        },
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = listPadding,
                        verticalArrangement = Arrangement.spacedBy(RowGap),
                    ) {
                        item(key = "header") {
                            AppListHeader(
                                appCount = vm.filterAppCount,
                                appLabel = filterLabel,
                                scopeCount = scope.size,
                                moduleStatus = moduleStatus,
                                onStatusClick = onStatusClick,
                            )
                        }
                        items(orderedApps, key = { it.packageName }) { info ->
                            AppRow(
                                info = info,
                                inScope = scope.contains(info.packageName),
                                modifier = Modifier
                                    .animateItem(
                                        fadeInSpec = null,
                                        placementSpec = if (animateReorder) RowMoveSpec else null,
                                        fadeOutSpec = null,
                                    )
                                    .appearAfterSearch(searchChangedAt),
                                onClick = {
                                    focusManager.clearFocus()
                                    ToolsActivity.open(context, info)
                                },
                            )
                        }
                        if (!vm.isLoading && orderedApps.isEmpty()) {
                            item(key = "empty") {
                                EmptyApps(
                                    query = vm.query,
                                    actionLabel = "Show all apps",
                                    onAction = { vm.updateFilter(AppFilter.ALL_APPS) },
                                )
                            }
                        }
                    }
                }
            }
        }

        SearchChrome(
            searchState = searchState,
            onMenu = {
                focusManager.clearFocus()
                menuOpen = true
            },
            searchHint = searchHint,
            controlsDescription = controlsDescription,
            controlsActive = vm.filter != AppFilter.USER_APPS || vm.sortOrder != SortOrder.INSTALL_DESC,
            backdrop = contentBackdrop,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(if (blocked) Modifier.clearAndSetSemantics { } else Modifier),
        )

        MenuSheet(
            visible = menuOpen,
            backdrop = contentBackdrop,
            filter = vm.filter,
            sort = vm.sortOrder,
            themeMode = vm.themeMode,
            onTheme = vm::updateTheme,
            onFilter = vm::updateFilter,
            onSort = vm::updateSort,
            onCredits = {
                menuOpen = false
                CreditsActivity.open(context)
            },
            onDismiss = { menuOpen = false },
        )

        if (vm.isLoading) {
            CircularProgressIndicator(
                color = palette.textPrimary,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        val frameworkName = ScopeManager.frameworkLabel(framework)
        GlassAlert(
            visible = alertVisible,
            backdrop = contentBackdrop,
            title = "Activate Void",
            message = "Turn on Void as a module in $frameworkName, then reopen Void " +
                "so its tools can work.",
            buttonLabel = "OK",
            onDismiss = {
                alertDismissed = true
                alertRequested = false
            },
        )
    }
}

/** List padding whose bottom inset is read during layout, not composition. */
private class ListPadding(
    private val top: Dp,
    private val bottomInsets: WindowInsets,
    private val density: Density,
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 16.dp
    override fun calculateRightPadding(layoutDirection: LayoutDirection) = 16.dp
    override fun calculateTopPadding() = top
    override fun calculateBottomPadding() =
        with(density) { bottomInsets.getBottom(this).toDp() } + 92.dp
}

@Composable
private fun SearchResultsLayout(
    modifier: Modifier,
    topInset: Dp,
    bottomInsets: WindowInsets,
    appCount: Int,
    appLabel: String,
    scopeCount: Int,
    apps: List<AppInfo>,
    scope: Set<String>,
    query: String,
    searchChangedAt: Long,
    moduleStatus: ModuleStatus,
    onStatusClick: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onClearSearch: () -> Unit,
) {
    // Header pinned to the top, results pinned just above the search bar,
    // with the same gaps as the full list. When the keyboard leaves too
    // little room, the gap above the search bar shrinks first. If it still
    // does not fit, the page lays out like the full list and scrolls.
    // The caller fills the screen, and verticalScroll passes that height on
    // as minHeight, so the viewport is known here without a subcomposition
    // that would rerun on every frame of the keyboard animation.
    Layout(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = topInset + 8.dp),
        content = {
            AppListHeader(
                appCount = appCount,
                appLabel = appLabel,
                scopeCount = scopeCount,
                moduleStatus = moduleStatus,
                onStatusClick = onStatusClick,
            )
            SearchResults(apps, scope, query, searchChangedAt, onAppClick, onClearSearch)
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val header = measurables[0].measure(loose)
        val results = measurables[1].measure(loose)
        // Room between the top padding and the search bar glass.
        val bottomInset = bottomInsets.getBottom(this)
        val room = constraints.minHeight - bottomInset - SearchBarTop.roundToPx()
        val spareAboveBar = (92.dp - SearchBarTop).roundToPx()
        val needed = header.height + RowGap.roundToPx() + results.height
        val fits = needed <= room
        val contentBottom = if (fits) needed.coerceAtLeast(room - spareAboveBar) else needed
        val height = if (fits) room else needed + bottomInset + 92.dp.roundToPx()
        layout(constraints.maxWidth, height.coerceAtLeast(constraints.minHeight)) {
            header.placeRelative(0, 0)
            results.placeRelative(0, contentBottom - results.height)
        }
    }
}

@Composable
private fun SearchResults(
    apps: List<AppInfo>,
    scope: Set<String>,
    query: String,
    searchChangedAt: Long,
    onAppClick: (AppInfo) -> Unit,
    onClearSearch: () -> Unit,
) {
    if (apps.isEmpty()) {
        EmptyApps(
            query = query,
            actionLabel = "Clear search",
            onAction = onClearSearch,
        )
    } else {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(RowGap),
        ) {
            // Rows rise from the search bar, nearest one first.
            apps.forEachIndexed { index, info ->
                key(info.packageName) {
                    AppRow(
                        info = info,
                        inScope = scope.contains(info.packageName),
                        modifier = Modifier.appearAfterSearch(
                            changedAt = searchChangedAt,
                            delayMillis = (apps.size - 1 - index) * 30,
                            rise = 16.dp,
                        ),
                        onClick = { onAppClick(info) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchChrome(
    searchState: TextFieldState,
    onMenu: () -> Unit,
    searchHint: String,
    controlsDescription: String,
    controlsActive: Boolean,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val palette = VoidThemePalette.current
    val capsule = remember { Capsule() }
    val searchFocus = remember { FocusRequester() }
    // While editing, the bar keeps its press glow but does not squish or
    // follow the finger. Android places the cursor and selection handles at
    // the exact bottom edge of the text, and the fractional scale from the
    // squish flipped them in and out of view every frame.
    var editing by remember { mutableStateOf(false) }

    Row(
        modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiquidGlass(
            backdrop = backdrop,
            shape = capsule,
            modifier = Modifier
                .weight(1f)
                .height(56.dp),
            tint = palette.chromeTint,
            blurRadius = 18.dp,
            refractionHeight = 9.dp,
            refractionAmount = 14.dp,
            isInteractive = true,
            motionScale = if (editing) 0f else 1f,
        ) {
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(start = 18.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .bouncyClick(
                            onClick = { searchFocus.requestFocus() },
                            pressedScale = 0.98f,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    SearchIcon(Modifier.size(19.dp), palette.textSecondary)
                }
                Box(
                    Modifier
                        .weight(1f)
                        .padding(start = 12.dp),
                ) {
                    if (searchState.text.isEmpty()) {
                        Text(
                            text = searchHint,
                            color = palette.textSecondary,
                            fontSize = 16.sp,
                            maxLines = 1,
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    }
                    // Android shows a drop handle under the cursor when you tap
                    // a field that has text. It is a popup that chases the bar
                    // while the keyboard slides in, so it flickered on and off
                    // for about half a second. Hide it while the cursor is just a
                    // caret (like iOS); handles still show for a real selection.
                    val selectionColors = LocalTextSelectionColors.current
                    val caretOnly = searchState.selection.collapsed
                    val fieldSelectionColors = remember(selectionColors, caretOnly) {
                        if (caretOnly) {
                            TextSelectionColors(Color.Transparent, selectionColors.backgroundColor)
                        } else {
                            selectionColors
                        }
                    }
                    CompositionLocalProvider(LocalTextSelectionColors provides fieldSelectionColors) {
                        BasicTextField(
                            state = searchState,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            textStyle = TextStyle(
                                color = palette.textPrimary,
                                fontSize = 16.sp,
                                fontFamily = InterFontFamily,
                                letterSpacing = 0.sp,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocus)
                                .onFocusChanged { editing = it.isFocused }
                                .semantics { contentDescription = searchHint },
                        )
                    }
                }
                if (searchState.text.isNotEmpty()) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .semantics { contentDescription = "Clear search" }
                            .bouncyClick(
                                onClick = { searchState.setTextAndPlaceCursorAtEnd("") },
                                pressedScale = 0.97f,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseIcon(Modifier.size(15.dp), palette.textSecondary)
                    }
                }
            }
        }

        LiquidGlass(
            backdrop = backdrop,
            shape = capsule,
            modifier = Modifier
                .size(56.dp)
                .semantics { contentDescription = controlsDescription },
            tint = palette.chromeTint,
            blurRadius = 18.dp,
            refractionHeight = 9.dp,
            refractionAmount = 14.dp,
            onClick = onMenu,
            onClickLabel = "Open app controls",
        ) {
            MenuIcon(Modifier.align(Alignment.Center).size(20.dp), palette.textPrimary)
            if (controlsActive) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 10.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun AppListHeader(
    appCount: Int,
    appLabel: String,
    scopeCount: Int,
    moduleStatus: ModuleStatus,
    onStatusClick: () -> Unit,
) {
    val palette = VoidThemePalette.current
    val cardShape = remember { RoundedRectangle(18.dp) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Text(
            text = "Apps",
            color = palette.textPrimary,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier.padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HomeStatCard(
                shape = cardShape,
                value = appCount,
                label = appLabel,
            )
            HomeStatCard(
                shape = cardShape,
                value = scopeCount,
                label = "Scoped",
            )
            ModuleStatusBadge(
                status = moduleStatus,
                onClick = onStatusClick,
                modifier = Modifier
                    .weight(1f)
                    .height(88.dp),
            )
        }
    }
}

/** Glass circle with a green tick or a red cross: is Void enabled in the framework? */
@Composable
private fun ModuleStatusBadge(
    status: ModuleStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = VoidThemePalette.current
    val circle = remember { Capsule() }
    val label = when (status) {
        ModuleStatus.CHECKING -> "Checking"
        ModuleStatus.ACTIVE -> "Active"
        ModuleStatus.INACTIVE -> "Inactive"
    }

    Column(
        modifier.semantics(mergeDescendants = true) {
            contentDescription = "Module status: $label"
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        LiquidGlass(
            backdrop = null,
            shape = circle,
            modifier = Modifier.size(56.dp),
            tint = palette.rowTint,
            onClick = onClick,
            onClickLabel = if (status == ModuleStatus.INACTIVE) "How to activate" else null,
        ) {
            // A spinner while checking, then a tick or a cross fades in.
            Crossfade(
                targetState = status,
                animationSpec = tween(durationMillis = 300),
                label = "moduleStatusIcon",
            ) { shown ->
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    when (shown) {
                        ModuleStatus.CHECKING -> CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = palette.textSecondary,
                            strokeWidth = 2.dp,
                            trackColor = palette.textSecondary.copy(alpha = 0.14f),
                        )
                        ModuleStatus.ACTIVE -> CheckIcon(Modifier.size(24.dp), palette.statusOn)
                        ModuleStatus.INACTIVE -> CloseIcon(Modifier.size(20.dp), palette.statusOff)
                    }
                }
            }
        }
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            maxLines = 1,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun HomeStatCard(
    shape: Shape,
    value: Int,
    label: String,
) {
    val palette = VoidThemePalette.current
    LiquidGlass(
        backdrop = null,
        shape = shape,
        modifier = Modifier
            .width(118.dp)
            .height(88.dp),
        tint = palette.rowTint,
        isInteractive = true,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 15.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = value.toString(),
                color = palette.textPrimary,
                fontSize = 27.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = label,
                color = palette.textSecondary,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EmptyApps(
    query: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val palette = VoidThemePalette.current
    val actionShape = remember { Capsule() }

    Column(
        Modifier
            .fillMaxWidth()
            .height(220.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = if (query.isBlank()) "No apps in this view" else "No apps found",
            color = palette.textPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = if (query.isBlank()) "This filter has no matching apps" else "Try a different name or package",
            color = palette.textSecondary,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 5.dp),
        )
        LiquidGlass(
            backdrop = null,
            shape = actionShape,
            modifier = Modifier
                .padding(top = 14.dp)
                .widthIn(min = 124.dp)
                .height(44.dp),
            tint = palette.rowTint,
            onClick = onAction,
            onClickLabel = actionLabel,
        ) {
            Text(
                text = actionLabel,
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
        }
    }
}

@Composable
private fun VoidBackground() {
    val palette = VoidThemePalette.current
    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    )
}
