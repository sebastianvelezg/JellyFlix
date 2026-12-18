package app.jellyflix.tv.ui

import androidx.compose.foundation.background
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Alignment
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.jellyflix.tv.data.HomeLayout
import app.jellyflix.tv.data.seasonProgress
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.DetailState
import app.jellyflix.tv.R
import coil3.compose.AsyncImage
import org.jellyfin.sdk.model.api.BaseItemKind

/** Artwork behind a title page, dark on the left where the text sits and at the bottom where the rows start. */
@Composable
private fun Backdrop(url: String?) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().alpha(0.5f),
    )
    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Palette.Black, Palette.Black.copy(alpha = 0.85f), Palette.Black.copy(alpha = 0.2f)))))
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Palette.Black))))
}

/** A title's own page: movies, series and episodes get the full page, books and audiobooks their cover page, music videos the simpler one. */
@Composable
fun DetailScreen(vm: AppViewModel, state: DetailState) {
    val kind = state.full.kind
    when {
        kind == BaseItemKind.MOVIE || kind == BaseItemKind.SERIES || kind == BaseItemKind.EPISODE -> VideoDetail(vm, state)
        state.full.isBook || state.full.isAudiobook -> BookDetail(vm, state)
        else -> ClassicDetail(vm, state)
    }
}

/** Any other title (a music video, a channel…): artwork, facts and the actions. Books and audiobooks have [BookDetail]. */
@Composable
private fun ClassicDetail(vm: AppViewModel, state: DetailState) {
    val item = state.full
    val playButton = remember { FocusRequester() }
    LaunchedEffect(state) { playButton.requestFocusSoon() }
    val isSeries = item.kind == BaseItemKind.SERIES
    val list = rememberLazyListState()

    Box(Modifier.fillMaxSize()) {
        Backdrop(item.backdropUrl ?: item.landscapeUrl)
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 56.dp, bottom = Space.XXXL),
            verticalArrangement = Arrangement.spacedBy(Space.XL),
        ) {
            item {
                Column(
                    // Back up on the buttons the whole header shows again: title, facts and description, not only the button row.
                    modifier = Modifier.scrollOnFocusEnter { list.animateScrollToItem(0) }.width(720.dp).padding(start = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(Space.M),
                ) {
                    Text(item.title, fontSize = TypeSize.Display, letterSpacing = TightTracking, lineHeight = 42.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    if (item.kind == BaseItemKind.EPISODE) {
                        Text(item.subtitle.orEmpty(), fontSize = TypeSize.Lead, color = Palette.TextSoft)
                    }
                    item.artist?.let { Text(it, fontSize = TypeSize.Title, fontWeight = FontWeight.Medium, color = Palette.TextSoft) }
                    factsLine(item)?.let { Text(it, fontSize = TypeSize.Body, color = Palette.TextDim) }
                    app.jellyflix.tv.data.ratingsLine(state.ratings)?.let { Text(it, fontSize = TypeSize.Body, color = Palette.Accent) }
                    item.overview?.takeIf { it.isNotBlank() }?.let {
                        Text(it, fontSize = TypeSize.Body, color = Palette.TextSoft, maxLines = 5, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                    }
                    Actions(vm, state, playButton)
                    state.collection?.let { collection ->
                        Pill(
                            stringResource(R.string.detail_collection, collection.title),
                            onClick = { vm.open(collection) },
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
            if (isSeries) {
                if (state.seasons.size > 1) {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 48.dp),
                            horizontalArrangement = Arrangement.spacedBy(Space.M),
                        ) {
                            items(state.seasons.size) { index ->
                                val season = state.seasons[index]
                                val number = season.episodeNumber ?: (index + 1)
                                Pill(
                                    text = season.name.ifBlank { stringResource(R.string.season_number, number) },
                                    onClick = { vm.selectSeason(state, season) },
                                    selected = state.selectedSeason?.id == season.id,
                                )
                            }
                        }
                    }
                }
                state.selectedSeason?.let { season ->
                    seasonProgress(season.childCount, season.unplayedCount)?.let { progress ->
                        item {
                            Text(
                                stringResource(R.string.season_progress, progress.watched, progress.total),
                                fontSize = TypeSize.Body,
                                color = Palette.TextDim,
                                modifier = Modifier.padding(horizontal = 48.dp),
                            )
                        }
                    }
                }
                item { Episodes(vm, state) }
            }
            if (item.cast.isNotEmpty()) item { CastRow(vm, item.cast) }
        }
    }
}

/** The people credited on a title; choosing one lists what else they are in. */
@Composable
private fun CastRow(vm: AppViewModel, cast: List<app.jellyflix.tv.data.CastMember>) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.M)) {
        SectionTitle(stringResource(R.string.cast_title))
        LazyRow(contentPadding = PaddingValues(horizontal = 48.dp), horizontalArrangement = Arrangement.spacedBy(Space.L)) {
            items(cast.size, key = { "${cast[it].id}-$it" }) { index ->
                val person = cast[index]
                CoverCard(person.id, person.name, person.role, person.imageUrl, onClick = { vm.openPerson(person) }, round = true, size = 120.dp)
            }
        }
    }
}

@Composable
private fun Actions(vm: AppViewModel, state: DetailState, playButton: FocusRequester) {
    val item = state.full
    val isSeries = item.kind == BaseItemKind.SERIES
    val next = state.nextEpisode
    val playLabel = when {
        isSeries && next != null -> stringResource(R.string.play_next, "S${next.seasonNumber ?: 1} E${next.episodeNumber ?: 1}")
        !isSeries && item.resumeMs > 0 -> stringResource(R.string.resume_from, formatTime(item.resumeMs))
        else -> stringResource(R.string.play)
    }
    // A title with several files (1080p and 4K): the one chosen below is the one that plays.
    val versions = item.versions
    val version = state.version ?: versions.firstOrNull()?.id
    // The buttons wrap onto a second line when there are too many for the width (a trailer adds one).
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(Space.M),
        verticalArrangement = Arrangement.spacedBy(Space.M),
    ) {
        Pill(playLabel, onClick = { vm.play(item, mediaSourceId = version) }, accent = true, icon = R.drawable.ic_play, modifier = Modifier.focusRequester(playButton))
        if (!isSeries && item.resumeMs > 0) {
            Pill(stringResource(R.string.start_over), onClick = { vm.play(item, startMs = 0, mediaSourceId = version) })
        }
        if (!isSeries && item.kind != BaseItemKind.MUSIC_VIDEO && !item.isChannel) {
            Pill(stringResource(R.string.together_button), onClick = { vm.openTogether(item) })
        }
        Pill(
            stringResource(if (item.played) R.string.mark_unwatched else R.string.mark_watched),
            onClick = { vm.toggleWatched(state) },
        )
        Pill(
            stringResource(if (item.favorite) R.string.remove_favorite else R.string.add_favorite),
            onClick = { vm.toggleFavorite(state) },
        )
        if (item.localTrailers > 0 || item.youtubeTrailer != null) Pill(stringResource(R.string.trailer), onClick = { vm.playTrailer(item) })
        Pill(stringResource(R.string.rate_like), onClick = { vm.rate(state, true) }, selected = item.likes == true)
        Pill(stringResource(R.string.rate_dislike), onClick = { vm.rate(state, false) }, selected = item.likes == false)
    }
    if (versions.size > 1) {
        Row(
            modifier = Modifier.padding(top = 4.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.M),
        ) {
            Text(stringResource(R.string.version_title), fontSize = TypeSize.Body, color = Palette.TextDim)
            versions.forEach { option ->
                Pill(option.label, onClick = { state.version = option.id }, selected = option.id == version)
            }
        }
    }
    PlaysAsLine(item, version)
}

/** One line under the buttons that says what Play will give: the picture, the audio it starts with and how many subtitle tracks there are. */
@Composable
private fun PlaysAsLine(item: app.jellyflix.tv.data.MediaItem, version: String?) {
    val facts = item.playsAs[version] ?: item.playsAs.values.firstOrNull() ?: return
    val subtitles = when (facts.subtitles) {
        0 -> null
        1 -> stringResource(R.string.subtitle_tracks_one)
        else -> stringResource(R.string.subtitle_tracks, facts.subtitles)
    }
    // Each fact stays on one line; the line breaks between them.
    val parts = listOfNotNull(facts.video, facts.audio, subtitles).map { it.replace(' ', ' ') }
    if (parts.isEmpty()) return
    Text(
        "${stringResource(R.string.plays_as)}  ${parts.joinToString("  ·  ")}",
        fontSize = TypeSize.Small,
        color = Palette.TextDim,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun Episodes(vm: AppViewModel, state: DetailState) {
    val episodes = state.episodes
    when {
        episodes == null -> Hint(stringResource(R.string.loading))
        episodes.isEmpty() -> Hint(stringResource(R.string.library_empty))
        else -> LazyRow(
            contentPadding = PaddingValues(horizontal = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(Space.L),
        ) {
            items(episodes.size, key = { episodes[it].id }) { index ->
                val episode = episodes[index]
                MediaCard(
                    item = episode,
                    landscape = true,
                    onClick = { vm.play(episode) },
                    title = "${episode.episodeNumber ?: index + 1}. ${episode.name}",
                    subtitle = episode.runtimeMinutes?.let { stringResource(R.string.minutes, it) },
                )
            }
        }
    }
}

/** A collection (a saga, a box set): its description and the titles inside, in release order. */
@Composable
fun CollectionScreen(vm: AppViewModel, state: DetailState) {
    val item = state.full
    val members = state.members
    val playButton = remember { FocusRequester() }
    // Play starts what you left half-way, else the first you have not watched, else the first.
    val target = members?.filter { it.isPlayable }?.let { list -> list.firstOrNull { it.resumeMs > 0 } ?: list.firstOrNull { !it.played } ?: list.firstOrNull() }
    LaunchedEffect(state) { playButton.requestFocusSoon() }
    val list = rememberLazyListState()

    Box(Modifier.fillMaxSize()) {
        Backdrop(item.backdropUrl ?: item.landscapeUrl)
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 56.dp, bottom = Space.XXXL),
            verticalArrangement = Arrangement.spacedBy(Space.XL),
        ) {
            item {
                Column(
                    modifier = Modifier.scrollOnFocusEnter { list.animateScrollToItem(0) }.width(720.dp).padding(start = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(Space.M),
                ) {
                    Text(item.title, fontSize = TypeSize.Display, letterSpacing = TightTracking, lineHeight = 42.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    (members?.size ?: item.childCount)?.let {
                        Text(titlesLabel(it), fontSize = TypeSize.Body, color = Palette.TextDim)
                    }
                    item.overview?.takeIf { it.isNotBlank() }?.let {
                        Text(it, fontSize = TypeSize.Body, color = Palette.TextSoft, maxLines = 5, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                    }
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                        Pill(
                            stringResource(R.string.collection_play),
                            // It goes on to the next title of the collection when one ends, like a playlist.
                            onClick = { target?.let { vm.playThrough(members.orEmpty(), it) } },
                            accent = true,
                            modifier = Modifier.focusRequester(playButton),
                        )
                        val pinned = vm.appearance.home.isPinned(HomeLayout.pinKey(item.id))
                        val full = !pinned && vm.appearance.home.pinned.size >= HomeLayout.MAX_PINNED
                        Pill(
                            stringResource(if (pinned) R.string.collection_pinned else if (full) R.string.collection_pin_full else R.string.collection_pin),
                            onClick = { if (!full) vm.togglePin(item) },
                        )
                    }
                }
            }
            item {
                when {
                    members == null -> Hint(stringResource(R.string.loading))
                    members.isEmpty() -> Hint(stringResource(R.string.library_empty))
                    else -> LazyRow(
                        contentPadding = PaddingValues(horizontal = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(Space.L),
                    ) {
                        items(members.size, key = { members[it].id }) { index ->
                            val member = members[index]
                            MediaCard(item = member, landscape = false, onClick = { vm.open(member) })
                        }
                    }
                }
            }
        }
    }
}

fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

// ---- Movies, series and episodes ------------------------------------------------------------------------------------------

/** The backdrop at full strength on the right, darkened only where the text sits (the left) and where the rows start (the bottom). */
@Composable
private fun CinematicBackdrop(url: String?) {
    Box(Modifier.fillMaxSize()) {
        AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(0f to Palette.Black, 0.36f to Palette.Black.copy(alpha = 0.88f), 0.66f to Palette.Black.copy(alpha = 0.2f), 1f to Color.Transparent),
            ),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Palette.Black)))
    }
}

/**
 * A movie, a series or an episode. The first screen is the title: its logo (or name), its facts, the description and the actions, set
 * low over the picture so the next row peeks in under them. Below come a series' seasons and episodes, then the cast.
 */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun VideoDetail(vm: AppViewModel, state: DetailState) {
    val item = state.full
    val isSeries = item.kind == BaseItemKind.SERIES
    val playButton = remember { FocusRequester() }
    LaunchedEffect(state) { playButton.requestFocusSoon() }
    val list = rememberLazyListState()
    val atTop = list.isAtTop()
    // A row that comes into view stops with room above it for its title; the first screen is either whole or gone.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val spec = remember(density) { with(density) { KeepBelowTop(RowTop.toPx(), 72.dp.toPx()) } }
    // Below the first screen the picture stays where it is but steps back, so the rows read over it.
    val dim by androidx.compose.animation.core.animateFloatAsState(if (atTop) 0f else 0.6f, motion(HeaderFadeMs), label = "dim")

    Box(Modifier.fillMaxSize().background(Palette.Black)) {
        CinematicBackdrop(item.backdropUrl ?: item.landscapeUrl)
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = dim }.background(Palette.Black))
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides spec) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(Space.XXL),
        ) {
            item(key = "header") {
                Column(
                    // Back up on the buttons the whole first screen shows again, not only the button row.
                    modifier = Modifier
                        .fillParentMaxHeight(if (isSeries || item.cast.isNotEmpty()) 0.84f else 1f)
                        .scrollOnFocusEnter { list.animateScrollToItem(0) }
                        .padding(start = 48.dp, top = 40.dp)
                        .width(660.dp)
                        .fadeOutWhen(!atTop),
                    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.Bottom),
                ) {
                    TitleArt(item, maxWidth = 400.dp, maxHeight = 104.dp)
                    if (item.kind == BaseItemKind.EPISODE) {
                        item.subtitle?.let { Text(it, fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, color = Color.White) }
                    }
                    TitleMeta(item, endsAt = !isSeries)
                    TechTags(item, state)
                    app.jellyflix.tv.data.ratingsLine(state.ratings)?.let { Text(it, fontSize = TypeSize.Small, color = Palette.TextSoft) }
                    item.overview?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            it,
                            fontSize = TypeSize.Body,
                            lineHeight = 24.sp,
                            color = Palette.TextSoft,
                            maxLines = 3,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.width(560.dp),
                        )
                    }
                    VideoActions(vm, state, playButton)
                }
            }
            if (isSeries) item(key = "episodes") { SeasonsAndEpisodes(vm, state) }
            if (item.cast.isNotEmpty()) item(key = "cast") { VideoCast(vm, item.cast) }
            if (isSeries || item.cast.isNotEmpty()) endRoom()
        }
        }
        TopEdgeFade(visible = !atTop)
    }
}

/** The picture, the sound and the subtitles of what Play will give, each in a small frame. */
@Composable
private fun TechTags(item: app.jellyflix.tv.data.MediaItem, state: DetailState) {
    val version = state.version ?: item.versions.firstOrNull()?.id
    val facts = item.playsAs[version] ?: item.playsAs.values.firstOrNull() ?: return
    val subtitles = when (facts.subtitles) {
        0 -> null
        1 -> stringResource(R.string.subtitle_tracks_one)
        else -> stringResource(R.string.subtitle_tracks, facts.subtitles)
    }
    val tags = listOfNotNull(facts.video, facts.audio, subtitles)
    if (tags.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(Space.S)) { tags.forEach { MetaTag(it) } }
}

/**
 * Play first and largest; the other actions as round buttons beside it, whose name shows under the row while the remote is on one.
 * A title with several versions (1080p and 4K) gets its choice under them.
 */
@Composable
private fun VideoActions(vm: AppViewModel, state: DetailState, playButton: FocusRequester) {
    val item = state.full
    val isSeries = item.kind == BaseItemKind.SERIES
    val next = state.nextEpisode
    val resumable = !isSeries && item.resumeMs > 0
    val versions = item.versions
    val version = state.version ?: versions.firstOrNull()?.id
    var hint by remember { mutableStateOf<String?>(null) }
    val focus: (String?) -> Unit = { hint = it }

    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(Space.M)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
            IconTextButton(
                R.drawable.ic_play,
                when {
                    isSeries && next != null -> stringResource(R.string.play_next, "S${next.seasonNumber ?: 1} E${next.episodeNumber ?: 1}")
                    resumable -> stringResource(R.string.resume_from, formatTime(item.resumeMs))
                    else -> stringResource(R.string.play)
                },
                onClick = { vm.play(item, mediaSourceId = version) },
                primary = true,
                modifier = Modifier.focusRequester(playButton).onFocusChanged { if (it.isFocused) hint = null },
            )
            if (resumable) {
                ActionIcon(R.drawable.ic_replay, stringResource(R.string.start_over), { vm.play(item, startMs = 0, mediaSourceId = version) }, focus)
            }
            if (!isSeries) {
                ActionIcon(R.drawable.ic_group, stringResource(R.string.together_button), { vm.openTogether(item) }, focus)
            }
            if (item.localTrailers > 0 || item.youtubeTrailer != null) {
                ActionIcon(R.drawable.ic_trailer, stringResource(R.string.trailer), { vm.playTrailer(item) }, focus)
            }
            ActionIcon(
                if (item.played) R.drawable.ic_check_circle else R.drawable.ic_check,
                stringResource(if (item.played) R.string.mark_unwatched else R.string.mark_watched),
                { vm.toggleWatched(state) },
                focus,
                on = item.played,
            )
            ActionIcon(
                if (item.favorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border,
                stringResource(if (item.favorite) R.string.remove_favorite else R.string.add_favorite),
                { vm.toggleFavorite(state) },
                focus,
                on = item.favorite,
            )
            ActionIcon(R.drawable.ic_thumb_up, stringResource(R.string.rate_like), { vm.rate(state, true) }, focus, on = item.likes == true)
            ActionIcon(R.drawable.ic_thumb_down, stringResource(R.string.rate_dislike), { vm.rate(state, false) }, focus, on = item.likes == false)
            state.collection?.let { collection ->
                ActionIcon(R.drawable.ic_collection, stringResource(R.string.detail_collection, collection.title), { vm.open(collection) }, focus)
            }
        }
        if (resumable) item.progress?.let { WatchedBar(it, Modifier.width(220.dp)) }
        // The name of the round button the remote is on; the line keeps its height so the page does not jump.
        Text(hint.orEmpty(), fontSize = TypeSize.Small, color = Palette.TextSoft, modifier = Modifier.height(20.dp))
        if (versions.size > 1) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S)) {
                Text(stringResource(R.string.version_title), fontSize = TypeSize.Small, color = Palette.TextDim, modifier = Modifier.padding(end = 4.dp))
                versions.forEach { option -> ChoiceTab(option.label, selected = option.id == version, onClick = { state.version = option.id }) }
            }
        }
    }
}

/** A series' seasons as tabs, how much of the chosen one was watched, and its episodes. */
@Composable
private fun SeasonsAndEpisodes(vm: AppViewModel, state: DetailState) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.L)) {
        Row(Modifier.padding(horizontal = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
            Text(stringResource(R.string.episodes_title), fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, color = Color.White)
            state.selectedSeason?.let { season ->
                seasonProgress(season.childCount, season.unplayedCount)?.let { progress ->
                    Text(stringResource(R.string.season_progress, progress.watched, progress.total), fontSize = TypeSize.Small, color = Palette.TextDim)
                }
            }
        }
        if (state.seasons.size > 1) {
            SidewaysRow(contentPadding = PaddingValues(horizontal = 48.dp), horizontalArrangement = Arrangement.spacedBy(Space.S)) {
                items(state.seasons.size) { index ->
                    val season = state.seasons[index]
                    val number = season.episodeNumber ?: (index + 1)
                    ChoiceTab(
                        season.name.ifBlank { stringResource(R.string.season_number, number) },
                        selected = state.selectedSeason?.id == season.id,
                        onClick = { vm.selectSeason(state, season) },
                    )
                }
            }
        }
        val episodes = state.episodes
        when {
            episodes == null -> Box(Modifier.padding(vertical = 12.dp)) { CardsSkeleton(landscape = true, count = 4, width = 288.dp) }
            episodes.isEmpty() -> Hint(stringResource(R.string.library_empty))
            else -> SidewaysRow(contentPadding = PaddingValues(horizontal = 48.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(Space.XL)) {
                items(episodes.size, key = { episodes[it].id }) { index ->
                    EpisodeCard(episodes[index], index, next = episodes[index].id == state.nextEpisode?.id) { vm.play(episodes[index]) }
                }
            }
        }
    }
}

/** An episode: its picture (with how much was watched), its number and name, its length, and the start of its description. */
@OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)
@Composable
private fun EpisodeCard(episode: app.jellyflix.tv.data.MediaItem, index: Int, next: Boolean, onClick: () -> Unit) {
    val width = 288.dp
    Column(Modifier.width(width), verticalArrangement = Arrangement.spacedBy(Space.S)) {
        androidx.tv.material3.Card(
            onClick = onClick,
            modifier = Modifier.width(width).aspectRatio(16f / 9f),
            shape = androidx.tv.material3.CardDefaults.shape(Corners.Card),
            scale = androidx.tv.material3.CardDefaults.scale(focusedScale = CardFocus.Scale),
            border = androidx.tv.material3.CardDefaults.border(
                focusedBorder = androidx.tv.material3.Border(androidx.compose.foundation.BorderStroke(CardFocus.Ring, CardFocus.RingColor), shape = Corners.Card),
            ),
        ) {
            Box(Modifier.fillMaxSize().background(Palette.Surface)) {
                AsyncImage(model = episode.landscapeUrl, contentDescription = episode.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                if (episode.played) {
                    androidx.tv.material3.Icon(
                        androidx.compose.ui.res.painterResource(R.drawable.ic_check_circle),
                        contentDescription = stringResource(R.string.watched_badge),
                        tint = Color.White,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp),
                    )
                }
                val progress = episode.progress
                if (progress != null && progress > 0f && progress < 1f) {
                    WatchedBar(progress, Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(10.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "${episode.episodeNumber ?: index + 1}. ${episode.name}",
            fontSize = TypeSize.Body,
            fontWeight = FontWeight.SemiBold,
            color = if (next) Palette.Accent else Color.White,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        episode.runtimeMinutes?.let { Text(stringResource(R.string.minutes, it), fontSize = TypeSize.Small, color = Palette.TextDim) }
        episode.overview?.takeIf { it.isNotBlank() }?.let {
            Text(it, fontSize = TypeSize.Small, lineHeight = 19.sp, color = Palette.TextDim, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}

/** The people credited, as smaller round pictures with their name and part. */
@Composable
private fun VideoCast(vm: AppViewModel, cast: List<app.jellyflix.tv.data.CastMember>) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.L)) {
        SectionTitle(stringResource(R.string.cast_title))
        SidewaysRow(contentPadding = PaddingValues(horizontal = 48.dp), horizontalArrangement = Arrangement.spacedBy(Space.XL)) {
            items(cast.size, key = { "${cast[it].id}-$it" }) { index ->
                val person = cast[index]
                CoverCard(person.id, person.name, person.role, person.imageUrl, onClick = { vm.openPerson(person) }, round = true, size = 104.dp)
            }
        }
    }
}
