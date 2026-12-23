package app.jellyflix.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.R
import app.jellyflix.tv.data.CouchDeck
import app.jellyflix.tv.data.MatchCard
import app.jellyflix.tv.data.MatchFilters
import app.jellyflix.tv.data.MatchMember
import app.jellyflix.tv.data.MatchRoom
import app.jellyflix.tv.data.matchJoinLink
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest

// Match: choosing together what to watch. This screen is where everybody looks: it holds the game on the sofa (one remote, passed
// around), or shows the way in and the result when each person votes on their own phone.

private val DECADES = listOf(2020, 2010, 2000, 1990, 1980, 1970, 1960, 1950)

/** The most people that can share one remote. */
private const val MAX_SOFA = 6

@Composable
fun MatchPage(vm: AppViewModel) {
    val match = vm.modules.match
    val room = match.room
    when {
        room != null -> {
            LaunchedEffect(room.id) { vm.modules.followRoom(room.id) }
            when {
                room.phase == "lobby" -> MatchLobby(vm, room)
                room.isDone -> if (room.winnerBy == "none") MatchNoAgreement(vm, room) else MatchWinner(vm, room)
                room.mode == "local" && room.members.size >= 2 -> MatchCouch(vm, room)
                else -> MatchRound(vm, room)
            }
        }
        match.setup -> MatchSetup(vm)
        else -> MatchStart(vm)
    }
}

/** The room every page of Match leaves around itself. */
@Composable
private fun Modifier.matchPage(): Modifier = fillMaxSize().padding(start = Space.Inset, end = Space.Inset, top = ContentTop, bottom = Space.XXL)

@Composable
private fun PageTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = modifier)
}

// ---- Before the game ------------------------------------------------------------------------------------------------------

/** How the votes are cast is the first thing to choose; a game that was left half-way waits under it. */
@Composable
private fun MatchStart(vm: AppViewModel) {
    val match = vm.modules.match
    fun start(people: Int) {
        match.couch = people
        match.setup = true
    }
    Box(Modifier.fillMaxSize()) {
        PageBackdrop(listOfNotNull(vm.home.lineup?.firstOrNull()?.backdropUrl))
        Column(Modifier.matchPage().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Space.S)) {
            Text(stringResource(R.string.match_title), fontSize = TypeSize.Display, letterSpacing = TightTracking, lineHeight = 42.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(stringResource(R.string.match_intro), fontSize = TypeSize.Lead, color = Palette.TextSoft, modifier = Modifier.width(640.dp))
            Row(Modifier.padding(top = Space.XL), horizontalArrangement = Arrangement.spacedBy(Space.L)) {
                WayCard(
                    R.drawable.ic_group, stringResource(R.string.match_start_sofa), stringResource(R.string.match_start_sofa_text),
                    onClick = { start(match.couch.coerceAtLeast(2)) }, modifier = Modifier.focusRequester(vm.contentEntry),
                )
                WayCard(
                    R.drawable.ic_phone, stringResource(R.string.match_start_phones), stringResource(R.string.match_start_phones_text),
                    onClick = { start(0) },
                )
            }
            if (match.rooms.isNotEmpty()) {
                Text(stringResource(R.string.match_waiting_title), fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.padding(top = Space.XL, bottom = Space.XS))
                Row(horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                    match.rooms.forEach { room ->
                        TvButton(
                            if (room.onSofa) stringResource(R.string.match_resume_sofa, room.members.size) else stringResource(R.string.match_resume, room.code),
                            onClick = { vm.modules.resumeMatch(room.id) },
                            icon = R.drawable.ic_play,
                        )
                    }
                }
            }
            ProblemText(match.error, Modifier.padding(top = Space.S))
        }
    }
}

/** One of the two ways to play, big enough to read what it means before choosing it. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun WayCard(icon: Int, title: String, text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.width(340.dp),
        shape = ClickableSurfaceDefaults.shape(Corners.Panel),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = ButtonFocus.Fill,
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = CardFocus.WideScale),
    ) {
        Column(Modifier.height(176.dp).padding(Space.XL), verticalArrangement = Arrangement.spacedBy(Space.S)) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(32.dp))
            Text(title, fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = Space.XS))
            Text(text, fontSize = TypeSize.Body, color = LocalContentColor.current.copy(alpha = 0.78f), maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** What to choose from: every question on a line, its answers beside it, and the button that starts always in sight. */
@Composable
private fun MatchSetup(vm: AppViewModel) {
    val match = vm.modules.match
    val f = match.filters
    val sofa = match.couch > 0
    Column(Modifier.matchPage(), verticalArrangement = Arrangement.spacedBy(Space.L)) {
        PageTitle(stringResource(R.string.match_feel))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Space.M)) {
            if (sofa) SetupRow(stringResource(R.string.match_people)) {
                items((2..MAX_SOFA).toList()) { n -> ChoiceTab(n.toString(), match.couch == n, { match.couch = n }, if (match.couch == n) Modifier.focusRequester(vm.contentEntry) else Modifier) }
            }
            SetupRow(stringResource(R.string.match_genre)) {
                item { ChoiceTab(stringResource(R.string.match_any_genre), f.genre == null, { match.filters = f.copy(genre = null) }, if (sofa) Modifier else Modifier.focusRequester(vm.contentEntry)) }
                items(match.genres) { g -> ChoiceTab(g, f.genre == g, { match.filters = f.copy(genre = g) }) }
            }
            SetupRow(stringResource(R.string.match_decade)) {
                item { ChoiceTab(stringResource(R.string.match_any_decade), f.decade == null, { match.filters = f.copy(decade = null) }) }
                items(DECADES) { d -> ChoiceTab(stringResource(R.string.match_decade_fmt, d), f.decade == d, { match.filters = f.copy(decade = d) }) }
            }
            SetupRow(stringResource(R.string.match_length)) {
                items(listOf(null to R.string.match_any_length, "short" to R.string.match_short, "medium" to R.string.match_medium, "long" to R.string.match_long)) { (length, label) ->
                    ChoiceTab(stringResource(label), f.length == length, { match.filters = f.copy(length = length) })
                }
            }
            SetupRow(stringResource(R.string.match_include)) {
                items(listOf(false to R.string.match_films_only, true to R.string.match_films_series)) { (series, label) ->
                    ChoiceTab(stringResource(label), f.series == series, { match.filters = f.copy(series = series) })
                }
            }
            SetupRow(stringResource(R.string.match_size)) {
                items(listOf(6, 10, 16)) { n -> ChoiceTab(n.toString(), match.deckSize == n, { match.deckSize = n }) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.L), verticalAlignment = Alignment.CenterVertically) {
            TvButton(
                stringResource(if (match.working) R.string.modules_working else if (sofa) R.string.match_couch_begin else R.string.match_open_lobby),
                onClick = vm.modules::createMatch,
                icon = if (match.working) null else R.drawable.ic_play,
                style = ButtonStyle.Primary,
                size = ButtonSize.Large,
            )
            ProblemText(match.error, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SetupRow(label: String, content: LazyListScope.() -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
        Text(label, fontSize = TypeSize.Body, color = Palette.TextDim, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(150.dp))
        SidewaysRow(contentPadding = PaddingValues(horizontal = Space.XS, vertical = Space.Hair), horizontalArrangement = Arrangement.spacedBy(Space.XS), modifier = Modifier.weight(1f), content = content)
    }
}

/** With phones: the code to come in with on one side, who is already in on the other. */
@Composable
private fun MatchLobby(vm: AppViewModel, room: MatchRoom) {
    val modules = vm.modules
    val web = modules.webAddress
    val link = if (web.isNotEmpty()) matchJoinLink(web, modules.address, room.code) else null
    Row(Modifier.matchPage(), horizontalArrangement = Arrangement.spacedBy(Space.XXXL), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(320.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.M)) {
            if (link != null) {
                QrImage(link, stringResource(R.string.match_qr), size = 260.dp)
                Text(stringResource(R.string.match_scan), fontSize = TypeSize.Lead, fontWeight = FontWeight.SemiBold, color = Color.White, textAlign = TextAlign.Center)
            } else {
                Text(stringResource(R.string.match_need_web), fontSize = TypeSize.Body, color = Palette.TextDim, textAlign = TextAlign.Center)
            }
            Text(stringResource(R.string.match_or_code), fontSize = TypeSize.Small, color = Palette.TextDim, textAlign = TextAlign.Center)
            Text(room.code, fontSize = TypeSize.Big, fontWeight = FontWeight.Bold, letterSpacing = 8.sp, color = Color.White)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.L)) {
            PageTitle(stringResource(R.string.match_who_in))
            if (room.members.isEmpty()) Text(stringResource(R.string.match_nobody), fontSize = TypeSize.Lead, color = Palette.TextDim)
            else MemberChips(room.members)
            filterWords(room.filters).takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = TypeSize.Body, color = Palette.TextDim) }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.M), modifier = Modifier.padding(top = Space.S)) {
                TvButton(
                    if (room.members.isEmpty()) stringResource(R.string.match_waiting_people) else stringResource(R.string.match_start, room.members.size),
                    onClick = { if (room.members.isNotEmpty()) modules.startSwiping() },
                    style = if (room.members.isEmpty()) ButtonStyle.Secondary else ButtonStyle.Primary,
                    size = ButtonSize.Large,
                    modifier = Modifier.focusRequester(vm.contentEntry),
                )
                TvButton(stringResource(R.string.match_close), onClick = modules::closeMatch, size = ButtonSize.Large)
            }
            ProblemText(modules.match.error)
        }
    }
}

/** What the cards are limited to, in words. */
@Composable
private fun filterWords(filters: MatchFilters): String = listOfNotNull(
    filters.genre,
    filters.decade?.let { stringResource(R.string.match_decade_fmt, it) },
    filters.length?.let { stringResource(when (it) { "short" -> R.string.match_short; "medium" -> R.string.match_medium; else -> R.string.match_long }) },
    if (filters.series) stringResource(R.string.match_films_series) else null,
).joinToString(" · ")

// ---- The game on the sofa ---------------------------------------------------------------------------------------------------

/**
 * Couch mode: everybody is on the sofa with one remote. Each person has a turn on the same screen; between turns the TV asks for the
 * remote to be handed over, so nobody sees another's votes. When every seat has finished, the room goes on like any other.
 */
@Composable
private fun MatchCouch(vm: AppViewModel, room: MatchRoom) {
    val modules = vm.modules
    val match = modules.match
    val seat = room.members.firstOrNull { !it.done }
    LaunchedEffect(seat?.id, room.round, room.phase) { if (seat != null) modules.loadSeat(room, seat.id) }
    // The remote goes to each new page of the turn at once: the hand-over, the cards, the favourites.
    val ready = seat != null && match.seatReady == seat.id
    val deck = match.deck?.takeIf { it.seat == seat?.id && it.round == room.round }
    LaunchedEffect(seat?.id, ready, deck == null) { if (!ready || deck != null) vm.contentEntry.requestFocusSoon() }
    when {
        seat == null || (ready && deck?.card == null) -> TurnWaiting(vm, room)
        !ready -> HandOver(vm, room, seat)
        room.phase == "pick" -> CouchPick(vm, room, seat, deck!!)
        else -> CouchVoting(vm, room, seat, deck!!)
    }
}

/** Between one page and the next, while the container is asked. A way out stays, in case it does not answer. */
@Composable
private fun TurnWaiting(vm: AppViewModel, room: MatchRoom) {
    Column(Modifier.matchPage(), verticalArrangement = Arrangement.spacedBy(Space.L, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.modules_working), fontSize = TypeSize.Lead, color = Palette.TextDim)
        ProblemText(vm.modules.match.error)
        if (vm.modules.match.error != null) {
            TvButton(stringResource(R.string.match_try_again), onClick = { vm.modules.resumeMatch(room.id) }, icon = R.drawable.ic_refresh, modifier = Modifier.focusRequester(vm.contentEntry))
        }
    }
}

/** Whose turn it is, for the whole room to read; the cards only come when that person says they have the remote. */
@Composable
private fun HandOver(vm: AppViewModel, room: MatchRoom, seat: MatchMember) {
    val turn = room.members.indexOfFirst { it.id == seat.id } + 1
    Column(Modifier.matchPage(), verticalArrangement = Arrangement.spacedBy(Space.L, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(88.dp).clip(CircleShape).background(Palette.Accent), contentAlignment = Alignment.Center) {
            Text(turn.toString(), fontSize = TypeSize.Big, fontWeight = FontWeight.Bold, color = Palette.AccentInk)
        }
        Text(stringResource(R.string.match_couch_pass, seat.name), fontSize = TypeSize.Display, letterSpacing = TightTracking, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
        Text(
            listOf(stringResource(if (room.phase == "pick") R.string.match_choosing_title else R.string.match_round, room.round), stringResource(R.string.match_couch_turn, turn, room.members.size)).joinToString(" · "),
            fontSize = TypeSize.Lead, color = Palette.TextDim, textAlign = TextAlign.Center,
        )
        TvButton(
            stringResource(R.string.match_couch_ready), onClick = { vm.modules.match.seatReady = seat.id }, style = ButtonStyle.Primary, size = ButtonSize.Large,
            modifier = Modifier.padding(top = Space.S).focusRequester(vm.contentEntry),
        )
    }
}

/** "Series · 2019 · 105 min" */
@Composable
private fun cardFacts(card: MatchCard): String = listOfNotNull(
    if (card.isSeries) stringResource(R.string.match_series) else null,
    card.year?.toString(),
    card.runtimeMinutes?.let { stringResource(R.string.modules_minutes, it) },
    card.genres.take(2).joinToString(", ").ifEmpty { null },
).joinToString(" · ")

/** One person's cards: left lets a film go, right (or OK) keeps it. The film's own picture fills the screen behind it. */
@Composable
private fun CouchVoting(vm: AppViewModel, room: MatchRoom, seat: MatchMember, deck: CouchDeck) {
    val modules = vm.modules
    val card = deck.card ?: return
    val below = remember { FocusRequester() }
    var onDeck by remember { mutableStateOf(true) }
    // The next film's wide picture is fetched ahead, so it is there when its card comes up.
    val context = LocalContext.current
    LaunchedEffect(deck.cards.getOrNull(1)?.id) {
        val next = deck.cards.getOrNull(1)?.let { modules.backdropUrl(it.id) } ?: return@LaunchedEffect
        SingletonImageLoader.get(context).enqueue(ImageRequest.Builder(context).data(next).build())
    }
    Box(Modifier.fillMaxSize()) {
        PageBackdrop(listOfNotNull(modules.backdropUrl(card.id)))
        Row(Modifier.matchPage(), horizontalArrangement = Arrangement.spacedBy(Space.XXXL), verticalAlignment = Alignment.CenterVertically) {
            CardDeck(
                vm, deck,
                onVote = { like -> modules.couchVote(room, like) },
                modifier = Modifier.focusRequester(vm.contentEntry).focusProperties { down = below }.onFocusChanged { onDeck = it.isFocused },
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.M)) {
                Text(stringResource(R.string.match_couch_place, seat.name, deck.place, deck.total), fontSize = TypeSize.Body, fontWeight = FontWeight.SemiBold, color = Palette.TextSoft)
                Steps(deck.place, deck.total)
                Text(card.name, fontSize = TypeSize.Display, letterSpacing = TightTracking, lineHeight = 42.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Space.S))
                Text(cardFacts(card), fontSize = TypeSize.Body, color = Palette.TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                card.overview?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = TypeSize.Body, lineHeight = 23.sp, color = Palette.TextSoft, maxLines = 4, overflow = TextOverflow.Ellipsis) }
                // The words are for the eyes: a screen reader has them as actions of the card itself. They dim while the remote is elsewhere.
                Row(
                    Modifier.padding(top = Space.S).clearAndSetSemantics { }.graphicsLayer { alpha = if (onDeck) 1f else 0.4f },
                    horizontalArrangement = Arrangement.spacedBy(Space.XL),
                ) {
                    WayHint(R.drawable.ic_chevron_left, stringResource(R.string.match_couch_pass_card))
                    WayHint(R.drawable.ic_chevron_right, stringResource(R.string.match_couch_like))
                }
                ProblemText(modules.match.error)
                Row(
                    Modifier.padding(top = Space.S).focusProperties { up = vm.contentEntry },
                    horizontalArrangement = Arrangement.spacedBy(Space.M),
                ) {
                    val toDeck = Modifier.focusProperties { left = vm.contentEntry }
                    if (deck.last != null) {
                        TvButton(
                            stringResource(R.string.match_undo), icon = R.drawable.ic_undo,
                            onClick = {
                                modules.couchUndo()
                                runCatching { vm.contentEntry.requestFocus() }
                            },
                            modifier = toDeck.focusRequester(below),
                        )
                    }
                    TvButton(stringResource(R.string.match_cannot_agree_short), onClick = modules::endWithoutAgreement, modifier = if (deck.last == null) toDeck.focusRequester(below) else Modifier)
                }
            }
        }
    }
}

/** How far into the cards this person is: a short bar for each. */
@Composable
private fun Steps(place: Int, total: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.XS)) {
        repeat(total) { i ->
            Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (i < place) Color.White else Color.White.copy(alpha = 0.25f)))
        }
    }
}

private val DeckWidth = 236.dp
private val DeckHeight = 354.dp

/**
 * The stack of films. The one on top leaves to the side it was voted to while the next one comes forward; the whole stack is one
 * control, so the remote stays on it from the first film to the last.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CardDeck(vm: AppViewModel, deck: CouchDeck, onVote: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val card = deck.card ?: return
    var liked by remember { mutableStateOf(true) }
    fun vote(like: Boolean) {
        liked = like
        onVote(like)
    }
    val likeWord = stringResource(R.string.match_couch_like)
    val passWord = stringResource(R.string.match_couch_pass_card)
    val spoken = "${card.name}, ${cardFacts(card)}"
    val place = stringResource(R.string.match_place, deck.place, deck.total)
    Box(Modifier.size(DeckWidth + 44.dp, DeckHeight)) {
        deck.cards.getOrNull(1)?.let { next ->
            Poster(
                vm, next,
                Modifier.align(Alignment.CenterStart).offset(x = 44.dp).size(DeckWidth, DeckHeight).graphicsLayer {
                    scaleX = 0.9f
                    scaleY = 0.9f
                    alpha = 0.55f
                },
            )
        }
        Surface(
            onClick = { vote(true) },
            modifier = modifier
                .size(DeckWidth, DeckHeight)
                .semantics {
                    contentDescription = spoken
                    stateDescription = place
                    customActions = listOf(
                        CustomAccessibilityAction(likeWord) { vote(true); true },
                        CustomAccessibilityAction(passWord) { vote(false); true },
                    )
                }
                .onPreviewKeyEvent { event ->
                    val like = when (event.key) {
                        Key.DirectionRight -> true
                        Key.DirectionLeft -> false
                        else -> return@onPreviewKeyEvent false
                    }
                    // One press, one vote: a key held down does not go through the whole stack.
                    if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) vote(like)
                    true
                },
            shape = ClickableSurfaceDefaults.shape(Corners.Panel),
            colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color.Transparent),
            border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(CardFocus.Ring, CardFocus.RingColor), shape = Corners.Panel)),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        ) { }
        AnimatedContent(
            card,
            transitionSpec = {
                // A card that is still in the stack was not voted on: the one before it came back over it.
                val undone = deck.cards.any { it.id == initialState.id }
                val out = if (undone || Motion.reduced) fadeOut(motion(Motion.Base))
                else slideOutHorizontally(motion(Motion.Slow)) { if (liked) it else -it } + fadeOut(motion(Motion.Slow))
                ContentTransform(
                    fadeIn(motion(Motion.Base)) + scaleIn(motion(Motion.Base), initialScale = if (Motion.reduced) 1f else 0.92f),
                    out,
                    // The card that leaves passes over the one that comes forward.
                    targetContentZIndex = -deck.place.toFloat(),
                    sizeTransform = SizeTransform(clip = false),
                )
            },
            contentKey = { it.id },
            label = "card",
        ) { shown ->
            val tilt by transition.animateFloat({ motion(Motion.Slow) }, label = "tilt") { if (it == EnterExitState.PostExit && !Motion.reduced) (if (liked) 10f else -10f) else 0f }
            Poster(vm, shown, Modifier.size(DeckWidth, DeckHeight).padding(CardFocus.Ring + 2.dp).graphicsLayer { rotationZ = tilt })
        }
    }
}

/** Which way is which: the arrow of the remote, drawn as its key, and what it says about the film. */
@Composable
private fun WayHint(icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S)) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(ButtonFocus.Fill), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Text(text, fontSize = TypeSize.Body, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
    }
}

/** The last step: one favourite out of the few that everybody liked. */
@Composable
private fun CouchPick(vm: AppViewModel, room: MatchRoom, seat: MatchMember, deck: CouchDeck) {
    var over by remember { mutableStateOf(deck.cards.firstOrNull()) }
    Box(Modifier.fillMaxSize()) {
        PageBackdrop(listOfNotNull(over?.let { vm.modules.backdropUrl(it.id) }))
        Column(Modifier.fillMaxSize().padding(top = ContentTop, bottom = Space.XXL), verticalArrangement = Arrangement.spacedBy(Space.S)) {
            PageTitle(stringResource(R.string.match_choosing_title), Modifier.padding(horizontal = Space.Inset))
            Text(stringResource(R.string.match_couch_pick_text, seat.name), fontSize = TypeSize.Lead, color = Palette.TextSoft, modifier = Modifier.padding(horizontal = Space.Inset))
            PosterRow(vm, deck.cards, onFocus = { over = it }, onClick = { vm.modules.couchPick(room, it) }, modifier = Modifier.padding(top = Space.M))
            ProblemText(vm.modules.match.error, Modifier.padding(horizontal = Space.Inset))
        }
    }
}

// ---- The game on phones -------------------------------------------------------------------------------------------------------

/** Everybody votes on their own phone: this screen shows the films in play and who has finished. */
@Composable
private fun MatchRound(vm: AppViewModel, room: MatchRoom) {
    val modules = vm.modules
    Column(Modifier.fillMaxSize().padding(top = ContentTop, bottom = Space.XXL), verticalArrangement = Arrangement.spacedBy(Space.L)) {
        Column(Modifier.padding(horizontal = Space.Inset), verticalArrangement = Arrangement.spacedBy(Space.XS)) {
            PageTitle(stringResource(if (room.phase == "pick") R.string.match_choosing_title else R.string.match_round, room.round))
            Text(
                listOf(stringResource(if (room.phase == "pick") R.string.match_choosing else R.string.match_everybody_swipes), filterWords(room.filters)).filter { it.isNotEmpty() }.joinToString("  ·  "),
                fontSize = TypeSize.Lead, color = Palette.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.M), contentPadding = PaddingValues(horizontal = Space.Inset)) {
            items(room.deck, key = { it.id }) { card -> Poster(vm, card, Modifier.size(136.dp, 204.dp)) }
        }
        MemberChips(room.members, Modifier.padding(horizontal = Space.Inset), marks = true)
        Row(Modifier.padding(horizontal = Space.Inset), horizontalArrangement = Arrangement.spacedBy(Space.M)) {
            val host = room.hostId == room.me || room.mode == "local"
            if (host) TvButton(stringResource(R.string.match_cannot_agree), onClick = modules::endWithoutAgreement, modifier = Modifier.focusRequester(vm.contentEntry))
            TvButton(stringResource(R.string.match_close), onClick = modules::closeMatch, modifier = if (host) Modifier else Modifier.focusRequester(vm.contentEntry))
        }
        ProblemText(modules.match.error, Modifier.padding(horizontal = Space.Inset))
    }
}

/** The people in the game; with [marks], a tick on those who have finished. */
@Composable
private fun MemberChips(members: List<MatchMember>, modifier: Modifier = Modifier, marks: Boolean = false) {
    LazyRow(modifier, horizontalArrangement = Arrangement.spacedBy(Space.S)) {
        items(members, key = { it.id }) { m ->
            val done = marks && m.done
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(if (done) Palette.Accent else Palette.Surface3).padding(horizontal = Space.L, vertical = Space.S),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S),
            ) {
                if (done) Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Palette.AccentInk, modifier = Modifier.size(18.dp))
                Text(m.name, fontSize = TypeSize.Lead, color = if (done) Palette.AccentInk else Color.White, maxLines = 1)
            }
        }
    }
}

// ---- After the game ------------------------------------------------------------------------------------------------------------

/** The film everybody chose, shown like a title's own page, with Play under the remote. */
@Composable
private fun MatchWinner(vm: AppViewModel, room: MatchRoom) {
    val modules = vm.modules
    val winner = room.winner
    Box(Modifier.fillMaxSize()) {
        PageBackdrop(listOfNotNull(winner?.let { modules.backdropUrl(it.id, 1920) }))
        Row(Modifier.matchPage(), horizontalArrangement = Arrangement.spacedBy(Space.XXXL), verticalAlignment = Alignment.CenterVertically) {
            if (winner != null) Poster(vm, winner, Modifier.size(DeckWidth, DeckHeight))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.M)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S)) {
                    val coin = room.winnerBy == "coin"
                    Icon(painterResource(if (coin) R.drawable.ic_shuffle else R.drawable.ic_favorite), contentDescription = null, tint = Palette.Accent, modifier = Modifier.size(24.dp))
                    Text(stringResource(if (coin) R.string.match_chance else R.string.match_it_is), fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, color = Palette.Accent)
                }
                if (winner != null) {
                    Text(winner.name, fontSize = TypeSize.Big, letterSpacing = TightTracking, lineHeight = 50.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(cardFacts(winner), fontSize = TypeSize.Body, color = Palette.TextSoft)
                }
                SummaryLines(room)
                Row(horizontalArrangement = Arrangement.spacedBy(Space.M), modifier = Modifier.padding(top = Space.S)) {
                    TvButton(
                        stringResource(if (winner?.isSeries == true) R.string.match_open_series else R.string.match_play),
                        onClick = { modules.playWinner(room) },
                        icon = if (winner?.isSeries == true) R.drawable.ic_info else R.drawable.ic_play,
                        style = ButtonStyle.Primary, size = ButtonSize.Large,
                        modifier = Modifier.focusRequester(vm.contentEntry),
                    )
                    TvButton(stringResource(R.string.match_another), onClick = modules::anotherRound, icon = R.drawable.ic_refresh, size = ButtonSize.Large)
                    TvIconButton(R.drawable.ic_close, stringResource(R.string.match_close), onClick = modules::closeMatch)
                }
                ProblemText(modules.match.error)
            }
        }
    }
}

/** How it was decided: on how many you agreed, how many each one liked, and who chose what at the end. */
@Composable
private fun SummaryLines(room: MatchRoom) {
    val summary = room.summary ?: return
    val figures = TextStyle(fontFeatureSettings = "tnum")
    if (summary.total != null && summary.both != null) {
        Text(stringResource(R.string.match_agreed, summary.both, summary.total, summary.percent ?: 0), fontSize = TypeSize.Body, color = Color.White, style = figures)
        val liked = summary.liked.map { (name, count) -> stringResource(R.string.match_liked, name, count) }
        Text(liked.joinToString(" · "), fontSize = TypeSize.Small, color = Palette.TextSoft, maxLines = 2, overflow = TextOverflow.Ellipsis, style = figures)
    }
    if (summary.picks.isNotEmpty()) {
        Text(summary.picks.joinToString(" · ") { (name, card) -> "$name: $card" }, fontSize = TypeSize.Small, color = Palette.TextSoft, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (room.winnerBy == "coin") Text(stringResource(R.string.match_chance_note), fontSize = TypeSize.Small, color = Palette.TextSoft)
    }
}

/** The Match ended without a film everybody liked: the ones that came closest, each one a card that plays it. */
@Composable
private fun MatchNoAgreement(vm: AppViewModel, room: MatchRoom) {
    val modules = vm.modules
    var over by remember { mutableStateOf(room.finalists.firstOrNull()) }
    val none = room.finalists.isEmpty()
    Box(Modifier.fillMaxSize()) {
        PageBackdrop(listOfNotNull(over?.let { modules.backdropUrl(it.id) }))
        Column(
            Modifier.fillMaxSize().padding(top = ContentTop, bottom = Space.XXL),
            verticalArrangement = if (none) Arrangement.spacedBy(Space.L, Alignment.CenterVertically) else Arrangement.spacedBy(Space.S),
        ) {
            PageTitle(stringResource(R.string.match_no_agreement), Modifier.padding(horizontal = Space.Inset))
            Text(stringResource(if (none) R.string.match_no_finalists else R.string.match_finalists), fontSize = TypeSize.Lead, color = Palette.TextSoft, modifier = Modifier.padding(horizontal = Space.Inset))
            if (!none) PosterRow(vm, room.finalists, onFocus = { over = it }, onClick = { modules.playFinalist(it) }, modifier = Modifier.padding(vertical = Space.M))
            Row(Modifier.padding(horizontal = Space.Inset), horizontalArrangement = Arrangement.spacedBy(Space.M), verticalAlignment = Alignment.CenterVertically) {
                TvButton(stringResource(R.string.match_another), onClick = modules::anotherRound, icon = R.drawable.ic_refresh, modifier = if (none) Modifier.focusRequester(vm.contentEntry) else Modifier)
                if (!none && room.savedAs == null) TvButton(stringResource(R.string.match_save_finalists), onClick = modules::saveFinalists, icon = R.drawable.ic_timer)
                TvButton(stringResource(R.string.match_close), onClick = modules::closeMatch)
                room.savedAs?.let { Text(stringResource(R.string.match_saved, it), fontSize = TypeSize.Small, color = Palette.TextSoft, maxLines = 2, modifier = Modifier.widthIn(max = 320.dp)) }
            }
            ProblemText(modules.match.error, Modifier.padding(horizontal = Space.Inset))
        }
    }
}

// ---- The films' pictures ---------------------------------------------------------------------------------------------------------

/** A few films side by side to choose one of; the remote enters on the first. */
@Composable
private fun PosterRow(vm: AppViewModel, cards: List<MatchCard>, onFocus: (MatchCard) -> Unit, onClick: (MatchCard) -> Unit, modifier: Modifier = Modifier) {
    SidewaysRow(contentPadding = PaddingValues(horizontal = Space.Inset, vertical = Space.L), horizontalArrangement = Arrangement.spacedBy(Space.L), modifier = modifier) {
        itemsIndexed(cards, key = { _, c -> c.id }) { index, card ->
            PosterCard(vm, card, 160.dp, onFocus = { onFocus(card) }, onClick = { onClick(card) }, modifier = if (index == 0) Modifier.focusRequester(vm.contentEntry) else Modifier)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PosterCard(vm: AppViewModel, card: MatchCard, width: Dp, onFocus: () -> Unit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(Modifier.width(width), verticalArrangement = Arrangement.spacedBy(Space.M)) {
        Card(
            onClick = onClick,
            modifier = modifier.size(width, width * 1.5f).onFocusChanged { if (it.isFocused) onFocus() },
            shape = CardDefaults.shape(Corners.Card),
            scale = CardDefaults.scale(focusedScale = CardFocus.Scale),
            border = CardDefaults.border(focusedBorder = Border(BorderStroke(CardFocus.Ring, CardFocus.RingColor), shape = Corners.Card)),
        ) { Poster(vm, card, Modifier.fillMaxSize()) }
        Column {
            Text(card.name, fontSize = TypeSize.Body, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOfNotNull(card.year?.toString(), card.runtimeMinutes?.let { stringResource(R.string.modules_minutes, it) }).joinToString(" · "), fontSize = TypeSize.Small, color = Palette.TextDim, maxLines = 1)
        }
    }
}

@Composable
private fun Poster(vm: AppViewModel, card: MatchCard, modifier: Modifier) {
    Box(modifier.clip(Corners.Card).background(Brush.verticalGradient(listOf(Palette.Surface4, Palette.Surface2))), contentAlignment = Alignment.Center) {
        // The title is under the picture: it is what shows while the picture loads, and when a film has none.
        Text(card.name, fontSize = TypeSize.Body, fontWeight = FontWeight.Medium, color = Palette.TextSoft, textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(Space.M))
        val url = vm.modules.posterUrl(card.id)
        if (url != null) AsyncImage(url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}
