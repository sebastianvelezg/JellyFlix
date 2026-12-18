package app.jellyflix.tv.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.DetailState
import app.jellyflix.tv.R
import app.jellyflix.tv.data.MediaItem
import coil3.compose.AsyncImage
import coil3.request.ImageRequest

/**
 * A book or an audiobook: its cover on the left over a blurred, darkened copy of itself, and beside it the title, the author, the
 * facts, the description and the actions, the same way a film's page sets them.
 */
@Composable
fun BookDetail(vm: AppViewModel, state: DetailState) {
    val item = state.full
    val first = remember { FocusRequester() }
    LaunchedEffect(state) { first.requestFocusSoon() }
    val cover = item.posterUrl ?: item.landscapeUrl

    Box(Modifier.fillMaxSize().background(Palette.Black)) {
        CoverBackdrop(cover)
        Row(
            Modifier.fillMaxSize().padding(start = 48.dp, end = 48.dp, top = ContentTop, bottom = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.Inset),
        ) {
            BookCover(cover, item.title, square = item.isAudiobook)
            Column(Modifier.width(560.dp), verticalArrangement = Arrangement.spacedBy(Space.M)) {
                Text(
                    item.title,
                    fontSize = TypeSize.Display,
                    letterSpacing = TightTracking,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                item.artist?.let { Text(it, fontSize = TypeSize.Lead, fontWeight = FontWeight.Medium, color = Palette.TextSoft, maxLines = 1) }
                bookFacts(item)?.let { Text(it, fontSize = TypeSize.Body, color = Palette.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                item.overview?.takeIf { it.isNotBlank() }?.let {
                    Text(it, fontSize = TypeSize.Body, lineHeight = 24.sp, color = Palette.TextSoft, maxLines = 5, overflow = TextOverflow.Ellipsis)
                }
                BookButtons(vm, state, first)
            }
        }
    }
}

/**
 * The cover itself, enlarged to the whole screen without its detail: asked for at a few dozen pixels (so it is blurred however the
 * screen draws it, and softened further where the system can), then darkened, more on the left where the words sit.
 */
@Composable
internal fun CoverBackdrop(url: String?) {
    val context = LocalContext.current
    val request = remember(url) { ImageRequest.Builder(context).data(url).size(48, 48).build() }
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(48.dp) else Modifier),
    )
    Box(Modifier.fillMaxSize().background(Palette.Black.copy(alpha = 0.55f)))
    Box(
        Modifier.fillMaxSize().background(
            Brush.horizontalGradient(0f to Palette.Black.copy(alpha = 0.6f), 0.55f to Palette.Black.copy(alpha = 0.85f), 1f to Palette.Black.copy(alpha = 0.6f)),
        ),
    )
}

/** The cover lifted off the background: at book shape, or square for an audiobook, whose covers are square like an album's. */
@Composable
private fun BookCover(url: String?, title: String, square: Boolean) {
    Box(
        Modifier
            .then(if (square) Modifier.size(320.dp) else Modifier.size(width = 240.dp, height = 360.dp))
            .shadow(24.dp, Corners.Card)
            .clip(Corners.Card)
            .background(Palette.Surface3),
    ) {
        AsyncImage(model = url, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

/** "1865 · 2 h 52 min · Fantasy, Juvenile fiction": the year, the length of an audiobook and at most two tidied genres. */
@Composable
private fun bookFacts(item: MediaItem): String? {
    val parts = buildList {
        item.year?.let { add(it.toString()) }
        item.runtimeMinutes?.let { minutes ->
            add(if (minutes >= 60) stringResource(R.string.hours_minutes, minutes / 60, minutes % 60) else stringResource(R.string.minutes, minutes))
        }
        tidyGenres(item.genres).takeIf { it.isNotEmpty() }?.let { add(it.joinToString(", ")) }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

/**
 * Library subjects come as long catalogue headings ("Imaginary places -- Juvenile fiction"): each part is kept once, and only the
 * first two, so the line stays short.
 */
private fun tidyGenres(genres: List<String>): List<String> =
    genres.asSequence()
        .flatMap { it.split("--", ",", ";").asSequence() }
        .map { it.trim().trimEnd('.') }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
        .take(2)
        .toList()

/**
 * An audiobook is listened to: Listen first, then the round buttons (start over, listened, favourite) whose name shows under the row.
 * A book is read on the web or a phone: marking it read and the favourite, and a line that says where to read it.
 */
@Composable
private fun BookButtons(vm: AppViewModel, state: DetailState, first: FocusRequester) {
    val item = state.full
    var hint by remember { mutableStateOf<String?>(null) }
    val focus: (String?) -> Unit = { hint = it }
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(Space.M)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
            if (item.isAudiobook) {
                IconTextButton(
                    R.drawable.ic_play,
                    if (item.resumeMs > 0) stringResource(R.string.resume_from, formatTime(item.resumeMs)) else stringResource(R.string.listen),
                    onClick = { vm.listen(item) },
                    primary = true,
                    modifier = Modifier.focusRequester(first).onFocusChanged { if (it.isFocused) hint = null },
                )
                if (item.resumeMs > 0) ActionIcon(R.drawable.ic_replay, stringResource(R.string.start_over), { vm.listen(item, 0) }, focus)
                ActionIcon(
                    if (item.played) R.drawable.ic_check_circle else R.drawable.ic_check,
                    stringResource(if (item.played) R.string.mark_not_listened else R.string.mark_listened),
                    { vm.toggleWatched(state) },
                    focus,
                    on = item.played,
                )
            } else {
                IconTextButton(
                    if (item.played) R.drawable.ic_check_circle else R.drawable.ic_check,
                    stringResource(if (item.played) R.string.mark_book_unread else R.string.mark_book_read),
                    onClick = { vm.toggleWatched(state) },
                    modifier = Modifier.focusRequester(first).onFocusChanged { if (it.isFocused) hint = null },
                )
            }
            ActionIcon(
                if (item.favorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border,
                stringResource(if (item.favorite) R.string.remove_favorite else R.string.add_favorite),
                { vm.toggleFavorite(state) },
                focus,
                on = item.favorite,
            )
        }
        if (item.resumeMs > 0) item.progress?.let { WatchedBar(it, Modifier.width(220.dp)) }
        // The name of the round button the remote is on; the line keeps its height so the page does not jump.
        Text(hint.orEmpty(), fontSize = TypeSize.Small, color = Palette.TextSoft, modifier = Modifier.height(20.dp))
        if (item.isBook) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                Icon(painterResource(R.drawable.ic_info), contentDescription = null, tint = Palette.TextDim, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(R.string.book_hint, item.format?.uppercase() ?: stringResource(R.string.book_kind)),
                    fontSize = TypeSize.Small,
                    color = Palette.TextDim,
                )
            }
        }
    }
}
