package app.jellyflix.tv.ui

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.ModulesPage
import app.jellyflix.tv.R
import coil3.compose.AsyncImage
import java.util.Date

/** "9:30 PM" or "21:30": a moment (seconds since the epoch) as the TV's own clock would show it. */
@Composable
internal fun clockOf(seconds: Long): String = DateFormat.getTimeFormat(LocalContext.current).format(Date(seconds * 1000))

/** What the container refused, or that it cannot be reached; said by a screen reader when it appears. */
@Composable
internal fun ProblemText(text: String?, modifier: Modifier = Modifier) {
    if (text != null) Text(text, fontSize = TypeSize.Body, color = Palette.Error, modifier = modifier.semantics { liveRegion = LiveRegionMode.Assertive })
}

/**
 * The Modules section: the extras that run on the optional modules container. Only there when a container answers. It is a page of its
 * own, so it does not touch Home, Movies or any other section.
 */
@Composable
fun ModulesScreen(vm: AppViewModel) {
    // Going from one page of the section to the next replaces what was focused: the focus goes at once to the page's first control
    // (left alone, it would fall on the menu). The first time, the focus is the menu's: the person is still choosing the section.
    val match = vm.modules.match
    val where = listOf(vm.modules.page, match.setup, match.room?.id, match.room?.phase, match.room?.round, vm.modules.seerr.view)
    var opened by remember { mutableStateOf(false) }
    LaunchedEffect(where) {
        if (opened) vm.contentEntry.requestFocusSoon() else opened = true
    }
    when (vm.modules.page) {
        ModulesPage.Home -> ModulesHome(vm)
        ModulesPage.Channels -> RetroTvPage(vm)
        ModulesPage.Match -> MatchPage(vm)
        ModulesPage.Seerr -> SeerrPage(vm)
    }
}

/** The way into each module: a card with a picture of what is behind it now, not only its name. */
@Composable
private fun ModulesHome(vm: AppViewModel) {
    val modules = vm.modules
    LaunchedEffect(Unit) {
        modules.loadChannels()
        modules.loadRooms()
    }
    val posters = remember(vm.home.newMovies, vm.home.newSeries) {
        (vm.home.newMovies + vm.home.newSeries).mapNotNull { it.posterUrl }.distinct()
    }
    Column(
        Modifier.fillMaxSize().padding(start = Space.Inset, end = Space.Inset, top = ContentTop),
        verticalArrangement = Arrangement.spacedBy(Space.S),
    ) {
        Text(stringResource(R.string.nav_modules), fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White)
        Text(stringResource(R.string.modules_subtitle), fontSize = TypeSize.Body, color = Palette.TextDim)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.XL), modifier = Modifier.padding(top = Space.L)) {
            val live = modules.channels.filter { it.now != null && !it.now.unavailable }
            val on = live.firstOrNull { it.id == modules.lastChannelId } ?: live.firstOrNull()
            ModuleCard(
                title = stringResource(R.string.modules_retro_title),
                icon = R.drawable.ic_nav_live_tv,
                text = stringResource(R.string.modules_retro_text),
                state = if (modules.channels.isEmpty()) null else pluralStringResource(R.plurals.modules_channels_count, modules.channels.size, modules.channels.size),
                onClick = { modules.openChannels() },
                modifier = Modifier.weight(1f).focusRequester(vm.contentEntry),
            ) {
                FirstPicture(on?.now?.let { modules.artOf(it, 960) }.orEmpty(), Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(on?.let { Color(it.color) } ?: Palette.Surface4, Palette.Surface2))))
                }
            }
            ModuleCard(
                title = stringResource(R.string.modules_match_title),
                icon = R.drawable.ic_group,
                text = stringResource(R.string.modules_match_text),
                state = waitingMatch(vm),
                onClick = { modules.openMatch() },
                modifier = Modifier.weight(1f),
            ) { PosterFan(posters.take(3)) }
            if (modules.seerrReady) {
                ModuleCard(
                    title = stringResource(R.string.modules_seerr_title),
                    icon = R.drawable.ic_nav_search,
                    text = stringResource(R.string.modules_seerr_text),
                    state = null,
                    onClick = { modules.openSeerr() },
                    modifier = Modifier.weight(1f),
                ) { PosterFan(posters.drop(3).take(3)) }
            }
        }
    }
}

/** What the Match card says under its text: that a game is waiting to be gone on with. */
@Composable
private fun waitingMatch(vm: AppViewModel): String? = if (vm.modules.match.rooms.isEmpty()) null else stringResource(R.string.modules_match_waiting)

/** Three posters held like cards in a hand, over a dark ground. */
@Composable
private fun BoxScope.PosterFan(posters: List<String>) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Palette.Surface4, Palette.Surface2))))
    // The outer two first, so the one in the middle lies on top.
    listOf(0 to -1, 2 to 1, 1 to 0).forEach { (at, side) ->
        val url = posters.getOrNull(at) ?: return@forEach
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(x = 78.dp * side, y = if (side == 0) 22.dp else 34.dp)
                .rotate(9f * side)
                .size(width = 104.dp, height = 156.dp)
                .clip(Corners.Small),
        )
    }
}

/** A module's card: its [picture] on top, melting into the name, what it does and how it stands now. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ModuleCard(
    title: String,
    icon: Int,
    text: String,
    state: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    picture: @Composable BoxScope.() -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.widthIn(max = 420.dp).height(340.dp),
        shape = ClickableSurfaceDefaults.shape(Corners.Panel),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Palette.Surface2,
            contentColor = Color.White,
            focusedContainerColor = Palette.Surface2,
            focusedContentColor = Color.White,
        ),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(CardFocus.Ring, CardFocus.RingColor), shape = Corners.Panel)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = CardFocus.WideScale),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(210.dp), content = picture)
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0.18f to Color.Transparent, 0.56f to Palette.Surface2, 1f to Palette.Surface2),
                ),
            )
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(Space.XL), verticalArrangement = Arrangement.spacedBy(Space.S)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                    Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(26.dp))
                    Text(title, fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(text, fontSize = TypeSize.Body, color = Palette.TextSoft, maxLines = 3, minLines = 3, overflow = TextOverflow.Ellipsis)
                // The line keeps its place when there is nothing to say, so the cards' words stay level with each other.
                Text(state.orEmpty(), fontSize = TypeSize.Small, fontWeight = FontWeight.SemiBold, color = Palette.Accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
