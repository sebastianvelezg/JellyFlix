package app.jellyflix.tv.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.Pick
import app.jellyflix.tv.R
import coil3.compose.AsyncImage

/**
 * "Discover something new": a random movie, a series you have never started and an album. A pick is shown (not opened
 * blindly) so you can play it, look at it, or ask for another.
 */
@Composable
fun Discover(vm: AppViewModel) {
    val libs = vm.libs ?: return
    val hasMovies = libs.movies.isNotEmpty()
    val hasShows = libs.shows.isNotEmpty()
    val hasMusic = libs.music.isNotEmpty()
    val count = listOf(hasMovies, hasShows, hasMusic).count { it }
    if (count == 0) return
    val compact = count > 2
    // A single pick has the whole width: its buttons sit side by side instead of stretching across the screen.
    val wide = count == 1
    // Coming to it from above or below shows the whole cards, not only the button that took the focus; they stop where every row's
    // cards stop, with the title above them.
    Column(verticalArrangement = Arrangement.spacedBy(Space.M)) {
        SectionTitle(stringResource(R.string.discover_title))
        Row(Modifier.revealWholeOnFocus().padding(horizontal = 48.dp), horizontalArrangement = Arrangement.spacedBy(Space.L)) {
            if (hasMovies) {
                val pick = vm.home.pickMovie
                val movie = (pick as? Pick.Ready)?.value
                PickTile(
                    label = stringResource(R.string.pick_movie),
                    pick = pick,
                    empty = stringResource(R.string.pick_empty_movies),
                    modifier = Modifier.weight(1f),
                    onAnother = vm::pickMovie,
                    title = movie?.title,
                    meta = movie?.let { m ->
                        listOfNotNull(m.year?.toString(), stringResource(if (m.played) R.string.pick_watched else R.string.pick_not_watched))
                            .joinToString(" · ")
                    },
                    image = movie?.posterUrl,
                    backdrop = movie?.backdropUrl ?: movie?.landscapeUrl,
                    primary = movie?.let { stringResource(if (it.resumeMs > 0) R.string.resume else R.string.play) to { vm.play(it) } },
                    secondary = movie?.let { stringResource(R.string.pick_details) to { vm.open(it) } },
                    compact = compact,
                    wide = wide,
                )
            }
            if (hasShows) {
                val pick = vm.home.pickSeries
                val ready = (pick as? Pick.Ready)?.value
                PickTile(
                    label = stringResource(R.string.pick_series),
                    pick = pick,
                    empty = stringResource(R.string.pick_empty_series),
                    modifier = Modifier.weight(1f),
                    onAnother = vm::pickSeries,
                    title = ready?.show?.title,
                    meta = ready?.let {
                        val code = "S${it.episode.seasonNumber ?: 1} E${it.episode.episodeNumber ?: 1}"
                        listOfNotNull(it.show.year?.toString(), stringResource(R.string.pick_never_watched, code)).joinToString(" · ")
                    },
                    image = ready?.show?.posterUrl,
                    backdrop = ready?.show?.backdropUrl ?: ready?.show?.landscapeUrl,
                    primary = ready?.let {
                        stringResource(if (compact) R.string.pick_from_start else R.string.pick_start_beginning) to { vm.play(it.episode) }
                    },
                    secondary = ready?.let { stringResource(R.string.pick_details) to { vm.open(it.show) } },
                    compact = compact,
                    wide = wide,
                )
            }
            if (hasMusic) {
                val pick = vm.musicHome.pick
                val album = (pick as? Pick.Ready)?.value
                PickTile(
                    label = stringResource(R.string.pick_music),
                    pick = pick,
                    empty = stringResource(R.string.library_empty),
                    modifier = Modifier.weight(1f),
                    onAnother = vm::pickAlbum,
                    title = album?.name,
                    meta = album?.let { listOfNotNull(it.artist, it.year?.toString()).joinToString(" · ") },
                    image = album?.coverUrl,
                    square = true,
                    primary = album?.let { stringResource(R.string.music_play_album) to { vm.playAlbum(it) } },
                    secondary = album?.let { stringResource(R.string.pick_details) to { vm.openAlbum(it) } },
                    compact = compact,
                    wide = wide,
                )
            }
        }
    }
}

/** The card all picks share: the picture, what it is, and its actions. */
@Composable
fun PickTile(
    label: String,
    pick: Pick<Any>,
    empty: String,
    modifier: Modifier,
    onAnother: () -> Unit,
    title: String?,
    meta: String?,
    image: String?,
    backdrop: String? = null,
    square: Boolean = false,
    primary: Pair<String, () -> Unit>?,
    secondary: Pair<String, () -> Unit>?,
    compact: Boolean = false,
    wide: Boolean = false,
) {
    // The card lights up while the remote is on any of its buttons, so it reads which pick they belong to.
    var active by remember { mutableStateOf(false) }
    val ground by animateColorAsState(if (active) Palette.Surface4 else Palette.Surface2, motion(Motion.Base), label = "pickGround")
    Box(
        modifier
            .height(if (compact) 232.dp else if (wide) 236.dp else 200.dp)
            .onFocusChanged { active = it.hasFocus }
            .clip(Corners.Card)
            .background(ground),
    ) {
        if (title != null && (backdrop ?: image) != null) {
            AsyncImage(
                model = backdrop ?: image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                // Alone on its row the card is a spotlight: the picture at full strength on the right, dark only behind the text.
                modifier = Modifier.fillMaxSize().alpha(if (wide) 1f else 0.3f),
            )
            Box(
                Modifier.fillMaxSize().background(
                    if (wide) Brush.horizontalGradient(0f to ground, 0.35f to ground.copy(alpha = 0.92f), 0.75f to Color.Transparent)
                    else Brush.horizontalGradient(listOf(ground, ground.copy(alpha = 0.9f), ground.copy(alpha = 0.4f))),
                ),
            )
        }
        Row(Modifier.fillMaxSize().padding(if (wide) 18.dp else 14.dp), horizontalArrangement = Arrangement.spacedBy(if (wide) 22.dp else 14.dp)) {
            if (title != null) {
                // The picture at its own shape: a poster stands, an album cover is square; neither is cropped to fill the card.
                val coverModifier = when {
                    square -> Modifier.width(if (compact) 84.dp else 110.dp).aspectRatio(1f)
                    compact -> Modifier.width(84.dp).aspectRatio(2f / 3f)
                    else -> Modifier.width(96.dp).fillMaxSize()
                }
                AsyncImage(
                    model = image,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = coverModifier.clip(Corners.Small).background(Palette.Surface),
                )
            }
            Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Space.XS)) {
                when {
                    title != null -> {
                        Text(title, fontSize = if (wide) TypeSize.Title else TypeSize.Lead, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        // What kind of pick it is leads the facts, which tells several picks apart without a label above the title.
                        // In a narrow card only the first fact follows the kind, on a line of its own.
                        val facts = if (compact) listOfNotNull(label, meta?.substringBefore(" · ")) else listOfNotNull(label, meta)
                        Text(facts.joinToString(if (compact) "\n" else " · "), fontSize = TypeSize.Small, color = Palette.TextDim, maxLines = if (compact) 2 else 1, overflow = TextOverflow.Ellipsis)
                    }
                    pick is Pick.Loading -> Text(stringResource(R.string.loading), fontSize = TypeSize.Small, color = Palette.TextDim)
                    else -> Text(empty, fontSize = TypeSize.Small, color = Palette.TextDim, maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.weight(1f))
                if (title != null && primary != null && wide) {
                    // Alone on the row the card is wide: Play, Details and "another one" on one line, each its own size.
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.M), verticalAlignment = Alignment.CenterVertically) {
                        IconTextButton(R.drawable.ic_play, primary.first, onClick = primary.second, primary = true)
                        secondary?.let { IconTextButton(R.drawable.ic_info, it.first, onClick = it.second) }
                        TvIconButton(R.drawable.ic_refresh, stringResource(R.string.pick_another), onClick = onAnother)
                    }
                } else if (title != null && primary != null) {
                    // Narrow: Play across the card's text, then Details and "another one" as round buttons under it.
                    Pill(primary.first, onClick = primary.second, accent = true, centered = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.S), verticalAlignment = Alignment.CenterVertically) {
                        secondary?.let { IconPill(R.drawable.ic_info, it.first, onClick = it.second) }
                        IconPill(R.drawable.ic_refresh, stringResource(R.string.pick_another), onClick = onAnother)
                    }
                } else if (pick !is Pick.Loading) {
                    Pill(stringResource(R.string.pick_another), onClick = onAnother, modifier = Modifier.align(Alignment.Start))
                }
            }
        }
    }
}
