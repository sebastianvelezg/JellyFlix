package app.jellyflix.tv.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.ModulesPage
import app.jellyflix.tv.R
import app.jellyflix.tv.data.MatchCard
import app.jellyflix.tv.data.MatchFilters
import app.jellyflix.tv.data.MatchRoom
import app.jellyflix.tv.data.ModuleChannel
import app.jellyflix.tv.data.ModuleProgram
import app.jellyflix.tv.data.matchJoinLink
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import java.util.Date

/** "9:30 PM" or "21:30": a moment (seconds since the epoch) as the TV's own clock would show it. */
@Composable
internal fun clockOf(seconds: Long): String = DateFormat.getTimeFormat(LocalContext.current).format(Date(seconds * 1000))

/**
 * The Modules section: the extras that run on the optional modules container. Only there when a container answers. It is a page of its
 * own, so it does not touch Home, Movies or any other section.
 */
@Composable
fun ModulesScreen(vm: AppViewModel) {
    // Going from one page of the section to the next replaces what was focused: the focus goes back to the page's first control
    // (not to the top bar). The first time, the focus is the top bar's: the person is still choosing the section.
    val match = vm.modules.match
    val where = listOf(vm.modules.page, match.setup, match.room?.phase, match.room?.round, vm.modules.seerr.view)
    var opened by remember { mutableStateOf(false) }
    LaunchedEffect(where) {
        if (!opened) {
            opened = true
            return@LaunchedEffect
        }
        delay(200)
        runCatching { vm.contentEntry.requestFocus() }
    }
    when (vm.modules.page) {
        ModulesPage.Home -> ModulesHome(vm)
        ModulesPage.Channels -> ChannelsPage(vm)
        ModulesPage.Match -> MatchPage(vm)
        ModulesPage.Seerr -> SeerrPage(vm)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ModulesHome(vm: AppViewModel) {
    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(stringResource(R.string.nav_modules), fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White)
        Text(stringResource(R.string.modules_subtitle), fontSize = TypeSize.Body, color = Palette.TextDim)
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.padding(top = 8.dp)) {
            ModuleCard(
                title = stringResource(R.string.modules_retro_title),
                text = stringResource(R.string.modules_retro_text),
                action = stringResource(R.string.modules_retro_action),
                onClick = { vm.modules.openChannels() },
                modifier = Modifier.focusRequester(vm.contentEntry),
            )
            ModuleCard(
                title = stringResource(R.string.modules_match_title),
                text = stringResource(R.string.modules_match_text),
                action = stringResource(R.string.modules_match_action),
                onClick = { vm.modules.openMatch() },
            )
            if (vm.modules.seerrReady) {
                ModuleCard(
                    title = stringResource(R.string.modules_seerr_title),
                    text = stringResource(R.string.modules_seerr_text),
                    action = stringResource(R.string.modules_seerr_action),
                    onClick = { vm.modules.openSeerr() },
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ModuleCard(title: String, text: String, action: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.width(480.dp),
        shape = ClickableSurfaceDefaults.shape(Corners.Panel),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Palette.Surface3,
            contentColor = Color.White,
            focusedContainerColor = Palette.Surface4,
            focusedContentColor = Color.White,
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = androidx.tv.material3.Border(androidx.compose.foundation.BorderStroke(3.dp, Color.White), shape = Corners.Panel),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
    ) {
        Column(Modifier.padding(26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold)
            Text(text, fontSize = TypeSize.Body, color = Palette.TextDim, maxLines = 4, overflow = TextOverflow.Ellipsis)
            Text(action, fontSize = TypeSize.Lead, color = Palette.Accent, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

// ---- Retro TV ---------------------------------------------------------------------------------------------------------

@Composable
private fun ChannelsPage(vm: AppViewModel) {
    val modules = vm.modules
    // What is "on now" is worked out from the clock, and the list is asked for again every minute while the page is open.
    var now by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = System.currentTimeMillis() / 1000
            modules.loadChannels()
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 48.dp, end = 48.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Pill(stringResource(R.string.modules_on_now), onClick = { modules.guide = false }, selected = !modules.guide, modifier = Modifier.focusRequester(vm.contentEntry))
            Pill(stringResource(R.string.live_guide), onClick = { modules.guide = true }, selected = modules.guide)
            modules.channels.firstOrNull { it.id == modules.lastChannelId }?.let { last ->
                Pill(stringResource(R.string.live_last, last.name), onClick = { modules.tune(last) })
            }
            Pill(
                stringResource(if (modules.autoTune) R.string.modules_auto_tune_on else R.string.modules_auto_tune_off),
                onClick = { modules.chooseAutoTune(!modules.autoTune) },
                selected = modules.autoTune,
            )
        }
        when {
            !modules.channelsLoaded -> Hint(stringResource(R.string.loading))
            modules.channelsError != null -> Hint(modules.channelsError.orEmpty())
            modules.channels.isEmpty() -> Hint(stringResource(R.string.modules_channels_empty))
            modules.guide -> ChannelGuide(vm, now)
            else -> ChannelGrid(vm, now)
        }
    }
}

@Composable
private fun ChannelGrid(vm: AppViewModel, now: Long) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(Posters.columns(3)),
        contentPadding = PaddingValues(start = 48.dp, end = 48.dp, bottom = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(vm.modules.channels, key = { it.id }) { channel -> ChannelCard(channel, now, onClick = { vm.modules.tune(channel) }) }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ChannelCard(channel: ModuleChannel, now: Long, onClick: () -> Unit) {
    val on = channel.now
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(Corners.Panel),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Palette.Surface3,
            contentColor = Color.White,
            focusedContainerColor = Palette.Surface4,
            focusedContentColor = Color.White,
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = androidx.tv.material3.Border(androidx.compose.foundation.BorderStroke(3.dp, Color.White), shape = Corners.Panel),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
    ) {
        Column(Modifier.padding(18.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChannelBadge(channel.number, channel.color)
                Text(channel.name, fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (on != null) {
                Text(on.shownTitle(), fontSize = TypeSize.Lead, maxLines = 1, overflow = TextOverflow.Ellipsis)
                on.subtitle?.let { Text(it, fontSize = TypeSize.Small, color = Palette.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                val progress = ((now - on.start).toFloat() / (on.end - on.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Palette.Line)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(Palette.Accent))
                }
                Text("${clockOf(on.start)} – ${clockOf(on.end)}", fontSize = TypeSize.Small, color = Palette.TextDim)
            } else {
                Text(stringResource(R.string.modules_nothing_on), fontSize = TypeSize.Body, color = Palette.TextDim)
            }
            channel.next?.let { Text(stringResource(R.string.modules_next_at, clockOf(it.start), it.shownTitle()), fontSize = TypeSize.Small, color = Palette.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
internal fun ChannelBadge(number: Int, color: Int, size: androidx.compose.ui.unit.Dp = 44.dp) {
    Box(Modifier.size(size).clip(Corners.Small).background(Color(color)), contentAlignment = Alignment.Center) {
        Text(number.toString(), fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.Black, color = Color.White)
    }
}

@Composable
private fun ChannelGuide(vm: AppViewModel, now: Long) {
    LazyColumn(
        contentPadding = PaddingValues(start = 48.dp, end = 48.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(vm.modules.channels, key = { it.id }) { channel ->
            Pill(
                text = guideLine(channel),
                onClick = { vm.modules.tune(channel) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** What a program is called on screen: its title, or a plain note when this account may not see the title (the container sends no name then). */
@Composable
fun ModuleProgram.shownTitle(): String = if (unavailable) stringResource(R.string.modules_program_unavailable) else title

@Composable
private fun guideLine(channel: ModuleChannel): String {
    val now = channel.now?.let { "${clockOf(it.start)} ${it.shownTitle()}" } ?: stringResource(R.string.modules_nothing_on)
    val next = channel.next?.let { "   ›   ${clockOf(it.start)} ${it.shownTitle()}" }.orEmpty()
    return "${channel.number}  ${channel.name}   —   $now$next"
}

// ---- Match: the TV is the screen -------------------------------------------------------------------------------------

private val DECADES = listOf(2020, 2010, 2000, 1990, 1980, 1970, 1960, 1950)

@Composable
private fun MatchPage(vm: AppViewModel) {
    val room = vm.modules.match.room
    when {
        room != null -> {
            LaunchedEffect(room.id) { vm.modules.followRoom(room.id) }
            MatchRoomScreen(vm, room)
        }
        vm.modules.match.setup -> MatchSetup(vm)
        else -> MatchStart(vm)
    }
}

@Composable
private fun MatchStart(vm: AppViewModel) {
    val match = vm.modules.match
    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.match_title), fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White)
        Text(stringResource(R.string.match_intro), fontSize = TypeSize.Body, color = Palette.TextDim, modifier = Modifier.width(900.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
            Pill(stringResource(R.string.match_choose), onClick = { match.setup = true }, accent = true, modifier = Modifier.focusRequester(vm.contentEntry))
            match.rooms.forEach { room ->
                Pill(stringResource(R.string.match_resume, room.code), onClick = { vm.modules.resumeMatch(room.id) })
            }
        }
        match.error?.let { Text(it, fontSize = TypeSize.Body, color = Palette.Error) }
    }
}

@Composable
private fun MatchSetup(vm: AppViewModel) {
    val match = vm.modules.match
    val f = match.filters
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 48.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.match_feel), fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White)
        ChoiceRow(stringResource(R.string.match_genre)) {
            item { Pill(stringResource(R.string.match_any_genre), { match.filters = f.copy(genre = null) }, selected = f.genre == null, modifier = Modifier.focusRequester(vm.contentEntry)) }
            items(match.genres) { g -> Pill(g, { match.filters = f.copy(genre = g) }, selected = f.genre == g) }
        }
        ChoiceRow(stringResource(R.string.match_decade)) {
            item { Pill(stringResource(R.string.match_any_decade), { match.filters = f.copy(decade = null) }, selected = f.decade == null) }
            items(DECADES) { d -> Pill(stringResource(R.string.match_decade_fmt, d), { match.filters = f.copy(decade = d) }, selected = f.decade == d) }
        }
        ChoiceRow(stringResource(R.string.match_length)) {
            item { Pill(stringResource(R.string.match_any_length), { match.filters = f.copy(length = null) }, selected = f.length == null) }
            item { Pill(stringResource(R.string.match_short), { match.filters = f.copy(length = "short") }, selected = f.length == "short") }
            item { Pill(stringResource(R.string.match_medium), { match.filters = f.copy(length = "medium") }, selected = f.length == "medium") }
            item { Pill(stringResource(R.string.match_long), { match.filters = f.copy(length = "long") }, selected = f.length == "long") }
        }
        ChoiceRow(stringResource(R.string.match_include)) {
            item { Pill(stringResource(R.string.match_films_only), { match.filters = f.copy(series = false) }, selected = !f.series) }
            item { Pill(stringResource(R.string.match_films_series), { match.filters = f.copy(series = true) }, selected = f.series) }
        }
        ChoiceRow(stringResource(R.string.match_who)) {
            item { Pill(stringResource(R.string.match_who_phones), { match.couch = 0 }, selected = match.couch == 0) }
            items(listOf(2, 3, 4, 5, 6)) { n -> Pill(stringResource(R.string.match_who_couch, n), { match.couch = n }, selected = match.couch == n) }
        }
        ChoiceRow(stringResource(R.string.match_size)) {
            items(listOf(6, 10, 16)) { n -> Pill(n.toString(), { match.deckSize = n }, selected = match.deckSize == n) }
        }
        match.error?.let { Text(it, fontSize = TypeSize.Body, color = Palette.Error) }
        Pill(
            stringResource(if (match.working) R.string.modules_working else R.string.match_open_lobby),
            onClick = vm.modules::createMatch,
            accent = true,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun ChoiceRow(label: String, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = TypeSize.Body, color = Palette.TextDim)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) { content() }
    }
}

@Composable
private fun MatchRoomScreen(vm: AppViewModel, room: MatchRoom) {
    val couch = room.mode == "local" && room.members.size >= 2
    when {
        room.phase == "lobby" -> MatchLobby(vm, room)
        room.phase == "done" -> MatchDone(vm, room)
        couch -> MatchCouch(vm, room)
        else -> MatchRound(vm, room)
    }
}

/**
 * Couch mode: everybody is on the sofa with one remote. Each person has a turn on the same screen; between turns the TV asks for the
 * remote to be handed over, so nobody sees another's votes. When every seat has finished, the room goes on like any other.
 */
@Composable
private fun MatchCouch(vm: AppViewModel, room: MatchRoom) {
    val modules = vm.modules
    val match = modules.match
    val seat = room.members.firstOrNull { !it.done }
    val seatNumber = room.members.indexOfFirst { it.id == seat?.id } + 1
    LaunchedEffect(seat?.id, room.round, room.phase) {
        if (seat != null) modules.loadSeat(room, seat.id)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            stringResource(if (room.phase == "pick") R.string.match_choosing_title else R.string.match_round, room.round),
            fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White,
        )
        when {
            seat == null -> Text(stringResource(R.string.modules_working), fontSize = TypeSize.Lead, color = Palette.TextDim)
            match.seatReady != seat.id -> {
                // Hand the remote over.
                Text(stringResource(R.string.match_couch_pass, seat.name), fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White)
                Text(stringResource(R.string.match_couch_turn, seatNumber, room.members.size), fontSize = TypeSize.Lead, color = Palette.TextDim)
                Pill(stringResource(R.string.match_couch_ready), onClick = { match.seatReady = seat.id }, accent = true, modifier = Modifier.focusRequester(vm.contentEntry))
            }
            else -> {
                val view = match.seatView
                val mine = view?.takeIf { it.me == seat.id }
                val card = mine?.remaining?.firstOrNull()
                Text(stringResource(R.string.match_couch_turn_of, seat.name, seatNumber, room.members.size), fontSize = TypeSize.Lead, color = Palette.TextDim)
                if (card == null) {
                    Text(stringResource(R.string.modules_working), fontSize = TypeSize.Lead, color = Palette.TextDim)
                } else if (room.phase == "pick") {
                    Text(stringResource(R.string.match_choosing), fontSize = TypeSize.Lead, color = Palette.TextDim)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                        itemsIndexed(mine.remaining, key = { _, c -> c.id }) { index, c ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Poster(vm, c, Modifier.width(150.dp).height(225.dp))
                                Pill(
                                    stringResource(R.string.match_couch_choose),
                                    onClick = { modules.couchPick(room, seat.id, c) },
                                    accent = index == 0,
                                    modifier = if (index == 0) Modifier.focusRequester(vm.contentEntry) else Modifier,
                                )
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
                        Poster(vm, card, Modifier.width(240.dp).height(360.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(card.name, fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOfNotNull(if (card.isSeries) stringResource(R.string.match_series) else null, card.year?.toString(), card.runtimeMinutes?.let { "$it min" }).joinToString(" · "),
                                fontSize = TypeSize.Body, color = Palette.TextDim,
                            )
                            card.overview?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = TypeSize.Body, color = Palette.TextDim, maxLines = 5, overflow = TextOverflow.Ellipsis) }
                            Text(
                                stringResource(R.string.match_couch_left, mine.remaining.size),
                                fontSize = TypeSize.Small, color = Palette.TextDim,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
                                Pill(stringResource(R.string.match_couch_like), onClick = { modules.couchVote(room, seat.id, card, true) }, accent = true, modifier = Modifier.focusRequester(vm.contentEntry))
                                Pill(stringResource(R.string.match_couch_pass_card), onClick = { modules.couchVote(room, seat.id, card, false) })
                            }
                        }
                    }
                }
            }
        }
        match.error?.let { Text(it, fontSize = TypeSize.Body, color = Palette.Error) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Pill(stringResource(R.string.match_close), onClick = modules::closeMatch)
            Pill(stringResource(R.string.match_cannot_agree), onClick = modules::endWithoutAgreement)
        }
    }
}

/** What the cards are limited to, in words. */
@Composable
private fun filterWords(filters: MatchFilters): String {
    val parts = listOfNotNull(
        filters.genre,
        filters.decade?.let { stringResource(R.string.match_decade_fmt, it) },
        filters.length?.let { stringResource(when (it) { "short" -> R.string.match_short; "medium" -> R.string.match_medium; else -> R.string.match_long }) },
        if (filters.series) stringResource(R.string.match_films_series) else null,
    )
    return parts.joinToString(" · ")
}

@Composable
private fun MatchLobby(vm: AppViewModel, room: MatchRoom) {
    val modules = vm.modules
    val web = modules.webAddress
    val link = if (web.isNotEmpty()) matchJoinLink(web, modules.address, room.code) else null
    Row(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (link != null) {
                QrImage(link, stringResource(R.string.match_qr), size = 300.dp)
                Text(stringResource(R.string.match_scan), fontSize = TypeSize.Lead, color = Color.White)
            } else {
                Text(stringResource(R.string.match_need_web), fontSize = TypeSize.Body, color = Palette.TextDim, textAlign = TextAlign.Center, modifier = Modifier.width(360.dp))
            }
            Text(stringResource(R.string.match_or_code), fontSize = TypeSize.Small, color = Palette.TextDim, textAlign = TextAlign.Center, modifier = Modifier.width(380.dp))
            Text(room.code, fontSize = TypeSize.Display, fontWeight = FontWeight.Bold, letterSpacing = 8.sp, color = Color.White)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.match_who_in), fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, color = Color.White)
            if (room.members.isEmpty()) Text(stringResource(R.string.match_nobody), fontSize = TypeSize.Body, color = Palette.TextDim)
            else MemberChips(room)
            val words = filterWords(room.filters)
            if (words.isNotEmpty()) Text(words, fontSize = TypeSize.Small, color = Palette.TextDim)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
                Pill(
                    stringResource(if (room.members.isEmpty()) R.string.match_waiting_people else R.string.match_start, room.members.size),
                    onClick = { if (room.members.isNotEmpty()) modules.startSwiping() },
                    accent = room.members.isNotEmpty(),
                    modifier = Modifier.focusRequester(vm.contentEntry),
                )
                Pill(stringResource(R.string.match_close), onClick = modules::closeMatch)
            }
            modules.match.error?.let { Text(it, fontSize = TypeSize.Body, color = Palette.Error) }
        }
    }
}

@Composable
private fun MemberChips(room: MatchRoom, marks: Boolean = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        room.members.forEach { m ->
            val done = marks && m.done
            Text(
                (if (done) "✓ " else "") + m.name,
                fontSize = TypeSize.Lead,
                color = if (done) Palette.AccentInk else Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (done) Palette.Accent else Palette.Surface3)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun MatchRound(vm: AppViewModel, room: MatchRoom) {
    val modules = vm.modules
    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            stringResource(if (room.phase == "pick") R.string.match_choosing_title else R.string.match_round, room.round),
            fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White,
        )
        Text(stringResource(if (room.phase == "pick") R.string.match_choosing else R.string.match_everybody_swipes), fontSize = TypeSize.Lead, color = Palette.TextDim)
        val words = filterWords(room.filters)
        if (words.isNotEmpty()) Text(words, fontSize = TypeSize.Small, color = Palette.TextDim)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            items(room.deck, key = { it.id }) { card -> Poster(vm, card, Modifier.width(150.dp).height(225.dp)) }
        }
        MemberChips(room, marks = true)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Pill(stringResource(R.string.match_close), onClick = modules::closeMatch, modifier = Modifier.focusRequester(vm.contentEntry))
            if (room.hostId == room.me || room.mode == "local") Pill(stringResource(R.string.match_cannot_agree), onClick = modules::endWithoutAgreement)
        }
    }
}

@Composable
private fun Poster(vm: AppViewModel, card: MatchCard, modifier: Modifier) {
    Box(modifier.clip(Corners.Card).background(Palette.Surface3), contentAlignment = Alignment.Center) {
        // The title is under the picture: it is what shows while the picture loads, and when a film has none.
        Text(card.name, fontSize = TypeSize.Small, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(8.dp))
        val url = vm.modules.posterUrl(card.id)
        if (url != null) AsyncImage(url, contentDescription = card.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

/** The Match ended without a film everybody liked: the ones that came closest, each one a button that plays it. */
@Composable
private fun MatchNoAgreement(vm: AppViewModel, room: MatchRoom) {
    val modules = vm.modules
    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.match_no_agreement), fontSize = TypeSize.Body, fontWeight = FontWeight.Bold, letterSpacing = 4.sp, color = Palette.Accent)
        Text(
            stringResource(if (room.finalists.isEmpty()) R.string.match_no_finalists else R.string.match_finalists),
            fontSize = TypeSize.Title, color = Color.White,
        )
        if (room.finalists.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                itemsIndexed(room.finalists, key = { _, card -> card.id }) { index, card ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Poster(vm, card, Modifier.width(170.dp).height(255.dp))
                        Pill(
                            stringResource(if (card.isSeries) R.string.match_open_series else R.string.match_play),
                            onClick = { modules.playFinalist(card) },
                            accent = index == 0,
                            modifier = if (index == 0) Modifier.focusRequester(vm.contentEntry) else Modifier,
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 6.dp)) {
            Pill(
                stringResource(R.string.match_another),
                onClick = modules::anotherRound,
                modifier = if (room.finalists.isEmpty()) Modifier.focusRequester(vm.contentEntry) else Modifier,
            )
            Pill(stringResource(R.string.match_close), onClick = modules::closeMatch)
        }
        if (room.finalists.isNotEmpty()) {
            if (room.savedAs == null) Pill(stringResource(R.string.match_save_finalists), onClick = modules::saveFinalists)
            else Text(stringResource(R.string.match_saved, room.savedAs), fontSize = TypeSize.Body, color = Palette.TextDim)
        }
        modules.match.error?.let { Text(it, fontSize = TypeSize.Body, color = Palette.Error) }
    }
}

@Composable
private fun MatchDone(vm: AppViewModel, room: MatchRoom) {
    if (room.winnerBy == "none") {
        MatchNoAgreement(vm, room)
        return
    }
    val modules = vm.modules
    val winner = room.winner
    Row(
        Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (winner != null) Poster(vm, winner, Modifier.width(280.dp).height(420.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(if (room.winnerBy == "coin") R.string.match_chance else R.string.match_it_is),
                fontSize = TypeSize.Body, fontWeight = FontWeight.Bold, letterSpacing = 4.sp, color = Palette.Accent,
            )
            if (winner != null) {
                Text(winner.name, fontSize = TypeSize.Display, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(if (winner.isSeries) stringResource(R.string.match_series) else null, winner.year?.toString(), winner.runtimeMinutes?.let { "$it min" }).joinToString(" · "),
                    fontSize = TypeSize.Body, color = Palette.TextDim,
                )
            }
            room.summary?.let { summary ->
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (summary.total != null && summary.both != null) {
                        Text(stringResource(R.string.match_agreed, summary.both, summary.total, summary.percent ?: 0), fontSize = TypeSize.Body, color = Color.White)
                        val resources = LocalResources.current
                        Text(summary.liked.joinToString("   ") { (name, count) -> resources.getString(R.string.match_liked, name, count) }, fontSize = TypeSize.Small, color = Palette.TextDim)
                    }
                    if (summary.picks.isNotEmpty()) {
                        Text(summary.picks.joinToString("   ") { (name, card) -> "$name: $card" }, fontSize = TypeSize.Small, color = Palette.TextDim)
                        if (room.winnerBy == "coin") Text(stringResource(R.string.match_chance_note), fontSize = TypeSize.Small, color = Palette.TextDim)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 14.dp)) {
                Pill(
                    stringResource(if (winner?.isSeries == true) R.string.match_open_series else R.string.match_play),
                    onClick = { modules.playWinner(room) },
                    accent = true,
                    modifier = Modifier.focusRequester(vm.contentEntry),
                )
                Pill(stringResource(R.string.match_another), onClick = modules::anotherRound)
                Pill(stringResource(R.string.match_close), onClick = modules::closeMatch)
            }
            modules.match.error?.let { Text(it, fontSize = TypeSize.Body, color = Palette.Error) }
        }
    }
}
