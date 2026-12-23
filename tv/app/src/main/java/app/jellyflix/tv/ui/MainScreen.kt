package app.jellyflix.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.R
import app.jellyflix.tv.Tab
import app.jellyflix.tv.data.MenuPlace
import app.jellyflix.tv.data.NAV_GAP
import app.jellyflix.tv.data.NavStyle
import app.jellyflix.tv.data.navStyleFor
import kotlinx.coroutines.launch

/** Where the menu is (Settings, Appearance). The page layout reads it, so every screen leaves the right room for the menu. */
object Chrome {
    var menuAtTop by mutableStateOf(false)
}

/** The width of the side menu while the remote is elsewhere: just the pictures of the sections. */
val RailCollapsed = 72.dp

/** The width of the side menu while the remote is on it: pictures and names. */
private val RailExpanded = 240.dp

/** The room between the side menu's buttons and its edges. */
private val RailInset = 12.dp

/** The height the top bar takes, when the menu is at the top. */
val TopBarHeight = 76.dp

/**
 * How far the sections start from the left edge. Their own 48 dp margin comes on top, so their text lines up 72 dp in: clear of the
 * closed side menu by the same distance as its icons are from the screen's edge. Banners reach back under the menu to the edge.
 */
val ContentStart: Dp get() = if (Chrome.menuAtTop) 0.dp else 24.dp

/** Where a screen's own content starts when no banner reaches the top of the screen. */
val ContentTop: Dp get() = if (Chrome.menuAtTop) TopBarHeight + 8.dp else 32.dp

/** Draws a full-width picture (a banner) out to the left edge of the screen, under the side menu, instead of stopping beside it. */
fun Modifier.bleedUnderMenu(extra: Dp = 0.dp) = layout { measurable, constraints ->
    val back = (ContentStart + extra).roundToPx()
    val right = extra.roundToPx()
    val wide = constraints.maxWidth + back + right
    val placeable = measurable.measure(constraints.copy(minWidth = wide, maxWidth = wide))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-back, 0) }
}

/** The sections that draw from the top edge themselves (a banner at the top, or their own spacing). */
private val OwnTop = setOf(Tab.Home, Tab.Movies, Tab.Series, Tab.Anime, Tab.MusicVideos, Tab.Books, Tab.Collections, Tab.Modules)

/** The section, with the menu beside it (it opens over the section while the remote is on it) or above it. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MainScreen(vm: AppViewModel) {
    val scope = rememberCoroutineScope()
    val atTop = vm.appearance.place == MenuPlace.Top
    SideEffect { Chrome.menuAtTop = atTop }
    // The section that is chosen in the menu: the remote lands on it whenever it goes back to the menu.
    val menuEntry = remember { FocusRequester() }

    // Back from inside a section first goes to its top and to the menu; from the menu it goes Home (and from Home's menu it leaves the app).
    BackHandler(enabled = !vm.topBarFocused) {
        // Inside Modules, Back first goes to the page before (Match to the Modules home).
        if (vm.tab == Tab.Modules && vm.modules.back()) return@BackHandler
        scope.launch {
            scrollToTop(vm)
            runCatching { menuEntry.requestFocus() }
        }
    }

    // Coming back from a page, the card or button it was opened from takes the remote (restoreTarget). When it is no longer there (a
    // title watched to the end leaves "Continue watching") or the section does not restore by title (Search), the remote goes back into
    // the section all the same: without this nothing would have it, and the next press would go anywhere.
    var inSection by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(700)
        vm.restoreTarget = null
        if (inSection || vm.topBarFocused || vm.contentEntry.requestFocusSoon()) return@LaunchedEffect
        scrollToTop(vm)
        vm.contentEntry.requestFocusSoon()
    }

    Box(Modifier.fillMaxSize()) {
        val top = if (vm.tab in OwnTop) Modifier else Modifier.padding(top = ContentTop)
        // While music is queued a bar sits at the bottom; the lists stop above it.
        val bar = if (vm.music?.hasQueue == true) Modifier.padding(bottom = 72.dp) else Modifier
        Box(
            Modifier
                .fillMaxSize()
                .padding(start = ContentStart)
                .then(top)
                .then(bar)
                .onFocusChanged { inSection = it.hasFocus }
                // Coming back from the menu lands where the remote was in the section (the first control the first time).
                .focusRestorer(vm.contentEntry),
        ) {
            when (vm.tab) {
                Tab.Home -> HomeScreen(vm)
                Tab.Movies, Tab.Series, Tab.Anime, Tab.MusicVideos, Tab.Books, Tab.Collections -> vm.libraryOf(vm.tab)?.let { LibraryScreen(vm, it) }
                Tab.LiveTv -> LiveTvScreen(vm)
                Tab.Modules -> ModulesScreen(vm)
                Tab.Music -> MusicScreen(vm)
                Tab.Search -> SearchScreen(vm)
                Tab.Settings -> SettingsScreen(vm)
            }
        }
        NormalTextSize { if (atTop) TopBar(vm, menuEntry) else SideRail(vm, menuEntry) }
        if (vm.music?.hasQueue == true) NowPlayingBar(vm, Modifier.align(Alignment.BottomCenter).padding(start = ContentStart + Space.Inset))
    }
}

/** Shows the top of the section in use (its banner or first row), so Back never leaves it scrolled half-way. */
private suspend fun scrollToTop(vm: AppViewModel) {
    runCatching {
        when (vm.tab) {
            Tab.Home -> vm.home.list.animateScrollToItem(0)
            Tab.Music -> vm.musicHome.list.animateScrollToItem(0)
            else -> vm.libraryOf(vm.tab)?.grid?.animateScrollToItem(0)
        }
    }
}

/** Opens [tab] and moves the remote into it, like opening a page. */
private fun AppViewModel.choose(tab: Tab, scope: kotlinx.coroutines.CoroutineScope) {
    val changed = this.tab != tab
    select(tab)
    scope.launch {
        // Wait until the new section is drawn: asked at once, the remote would land on the old section's button, which is then removed.
        if (changed) repeat(2) { androidx.compose.runtime.withFrameNanos { } }
        contentEntry.requestFocusSoon()
    }
}

// ---- The side menu --------------------------------------------------------------------------------------------------------

/**
 * The menu of sections down the left side. Closed it shows only their pictures; when the remote moves onto it, it opens over the
 * section with their names. Search sits first and Settings last; the sections in between scroll when there are many.
 */
@Composable
private fun SideRail(vm: AppViewModel, entry: FocusRequester) {
    var here by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    // The menu waits a moment before it opens: when a page replaces what the remote was on, the focus may touch the menu on its way.
    LaunchedEffect(here) {
        if (here) kotlinx.coroutines.delay(60)
        open = here
    }
    val width by animateDpAsState(if (open) RailExpanded else RailCollapsed, motion(Motion.Base), label = "rail")
    val scope = rememberCoroutineScope()
    val (pinned, sections) = vm.tabs.partition { it == Tab.Search || it == Tab.Settings }
    val first = pinned.filter { it == Tab.Search } + sections
    val last = pinned.filter { it == Tab.Settings }

    Box(Modifier.fillMaxHeight()) {
        // Behind the menu: while closed, a shade as wide as the menu that is gone by the time the sections' text starts (banners and
        // rows pass under it). It stays dark as far as the pictures of the menu reach: a bright cover under them would hide them.
        // While open, a wide shade so the names read over any picture.
        Box(
            Modifier
                .fillMaxHeight()
                .width(if (open) RailExpanded + 220.dp else RailCollapsed)
                .background(
                    if (open) Brush.horizontalGradient(0f to Palette.Black, 0.5f to Palette.Black.copy(alpha = 0.97f), 1f to Color.Transparent)
                    else Brush.horizontalGradient(0f to Palette.Black.copy(alpha = 0.96f), 0.64f to Palette.Black.copy(alpha = 0.88f), 1f to Color.Transparent),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(width)
                .onFocusChanged {
                    here = it.hasFocus
                    vm.topBarFocused = it.hasFocus
                }
                // Moving onto the menu always lands on the section in use, not on the item the remote last left.
                .focusProperties { onEnter = { runCatching { entry.requestFocus() } } }
                .focusGroup()
                .padding(horizontal = RailInset, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.height(40.dp).padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(32.dp))
                AnimatedVisibility(open, enter = fadeIn(motion(Motion.Fast)), exit = fadeOut(motion(Motion.Fast))) {
                    // The name in plain white: the colour stays with the jellyfish beside it.
                    Image(
                        painterResource(R.drawable.wordmark),
                        contentDescription = stringResource(R.string.app_name),
                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White),
                        modifier = Modifier.height(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                first.forEach { tab -> RailItem(vm, tab, open, width - RailInset * 2, entry) { vm.choose(tab, scope) } }
            }
            last.forEach { tab -> RailItem(vm, tab, open, width - RailInset * 2, entry) { vm.choose(tab, scope) } }
        }
    }
}

/**
 * One section of the side menu: its picture, and its name while the menu is open. The section in use is drawn in the accent colour;
 * the one the remote is on turns white, as every focused button does.
 *
 * What takes the remote is only as wide as the closed menu, and the name is drawn out over the section. Right looks for something
 * whose edge lies further right than what it leaves: measured from the open menu, a small cover under it would not count, and the
 * remote would jump to a button far from where it was.
 */
@Composable
private fun RailItem(vm: AppViewModel, tab: Tab, open: Boolean, width: Dp, entry: FocusRequester, onClick: () -> Unit) {
    val label = stringResource(tab.label)
    val here = vm.tab == tab
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val ink = when {
        focused -> Color.Black
        here -> Palette.Accent
        else -> Color.White.copy(alpha = 0.7f)
    }
    Box(
        Modifier
            .width(RailCollapsed - RailInset * 2)
            .height(44.dp)
            .semantics { contentDescription = label; selected = here }
            .then(if (here) Modifier.focusRequester(entry) else Modifier)
            .clickable(interaction, indication = null, role = Role.Tab, onClick = onClick),
    ) {
        Row(
            // The picture sits in the middle of the closed menu and does not move when it opens.
            modifier = Modifier
                .wrapContentWidth(Alignment.Start, unbounded = true)
                .width(width)
                .fillMaxHeight()
                .background(if (focused) Color.White else Color.Transparent, RoundedCornerShape(50))
                .padding(start = 13.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(painterResource(tab.icon), contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
            if (open) {
                Text(
                    label,
                    color = ink,
                    fontSize = TypeSize.Body,
                    fontWeight = if (here) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---- The bar at the top ---------------------------------------------------------------------------------------------------

/** The sections as a row of buttons at the top, with the logo on the left and Search and Settings at the right end (the app's first look). */
@Composable
private fun TopBar(vm: AppViewModel, entry: FocusRequester) {
    val scope = rememberCoroutineScope()
    // Over a banner the bar only shades the picture; over scrolling rows it must hide them.
    // Read through derivedStateOf so scrolling recomposes the bar only when this answer changes, not on every frame.
    val tab = vm.tab
    val overBanner by remember(tab) {
        derivedStateOf {
            when (tab) {
                Tab.Home -> vm.home.list.firstVisibleItemIndex == 0 && vm.home.list.firstVisibleItemScrollOffset < 80
                Tab.Movies, Tab.Series, Tab.Anime -> vm.libraryOf(tab)?.let {
                    vm.sectionBanner(it).isNotEmpty() && it.grid.firstVisibleItemIndex == 0 && it.grid.firstVisibleItemScrollOffset < 80
                } == true
                else -> false
            }
        }
    }
    val shade = if (overBanner) Brush.verticalGradient(listOf(Palette.ScrimStrong, Color.Transparent))
    else Brush.verticalGradient(0f to Palette.Black, 0.78f to Palette.Black, 1f to Color.Transparent)
    val names = vm.tabs.map { stringResource(it.label) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { vm.topBarFocused = it.hasFocus }
            .focusProperties { onEnter = { runCatching { entry.requestFocus() } } }
            .focusGroup()
            .height(TopBarHeight + 20.dp)
            .background(shade),
    ) {
        // The buttons show their names only if they all fit beside the logo; otherwise just their pictures (or, with only names chosen,
        // the sections scroll). Search and Settings stay at the right end, so they are always there.
        val style = navStyleFor(vm.appearance.nav, names, maxWidth.value - BAR_MARGINS_DP - LOGO_DP)
        val (pinned, sections) = vm.tabs.partition { it == Tab.Search || it == Tab.Settings }
        Row(
            modifier = Modifier.fillMaxSize().padding(start = 48.dp, end = 48.dp, top = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.padding(top = 4.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(40.dp))
                Image(painterResource(R.drawable.wordmark), contentDescription = stringResource(R.string.app_name), modifier = Modifier.height(22.dp))
            }
            val sectionList = rememberLazyListState()
            LazyRow(
                state = sectionList,
                modifier = Modifier.weight(1f).fadeEnds(sectionList),
                horizontalArrangement = Arrangement.spacedBy(NAV_GAP.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
            ) {
                items(sections, key = { it.name }) { tab -> TopButton(vm, tab, style, entry) { vm.choose(tab, scope) } }
            }
            Row(modifier = Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(NAV_GAP.dp)) {
                pinned.forEach { tab -> TopButton(vm, tab, style, entry) { vm.choose(tab, scope) } }
            }
        }
    }
}

/** The room the top bar leaves outside its buttons: its margins, and the logo with its name (dp). */
private const val BAR_MARGINS_DP = 96f + 20f
private const val LOGO_DP = 40f + 130f + 10f

@Composable
private fun TopButton(vm: AppViewModel, tab: Tab, style: NavStyle, entry: FocusRequester, onClick: () -> Unit) {
    val selected = vm.tab == tab
    NavPill(
        stringResource(tab.label),
        tab.icon,
        style,
        onClick = onClick,
        selected = selected,
        // Down always lands on the section's first control (the default search skips it from some pills).
        modifier = Modifier
            .focusProperties { down = vm.contentEntry }
            .then(if (selected) Modifier.focusRequester(entry) else Modifier),
    )
}

/** Fades the end of a row that goes on beyond the edge (on each side where there is more), so a cut button does not look like a mistake. */
private fun Modifier.fadeEnds(state: LazyListState): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val fade = 36.dp.toPx()
        if (state.canScrollForward) {
            drawRect(
                Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - fade, endX = size.width),
                blendMode = BlendMode.DstIn,
            )
        }
        if (state.canScrollBackward) {
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = fade), blendMode = BlendMode.DstIn)
        }
    }
