package app.jellyflix.tv.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.R
import app.jellyflix.tv.BannerButton
import app.jellyflix.tv.data.MediaItem
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jellyfin.sdk.model.api.BaseItemKind

private const val ROTATE_MS = 10_000L

/**
 * The banner at the top of Home: the newest titles and some random picks, one at a time with their backdrop. It turns
 * to the next one every ten seconds, unless the remote is on one of its buttons.
 */
@Composable
fun Hero(vm: AppViewModel, items: List<MediaItem>, modifier: Modifier = Modifier) {
    val state = vm.home
    HeroBanner(
        vm = vm,
        items = items,
        index = state.heroIndex.coerceIn(0, items.lastIndex),
        onIndex = { state.heroIndex = it },
        height = 420.dp,
        scrollToTop = { state.list.animateScrollToItem(0) },
        takesFirstFocus = true,
        modifier = modifier,
        faded = !state.list.isAtTop(),
    )
}

/**
 * One banner: a title at a time with its backdrop, turning every ten seconds unless the remote is on one of its buttons. Home uses it
 * at 400 dp; Movies, Series and Anime use a lower one with the newest titles of their own. Its Play button is where the top bar's
 * Down goes. [takesFirstFocus]: the remote starts on it when the app opens (Home only).
 */
@Composable
fun HeroBanner(
    vm: AppViewModel,
    items: List<MediaItem>,
    index: Int,
    onIndex: (Int) -> Unit,
    height: Dp,
    scrollToTop: suspend () -> Unit,
    takesFirstFocus: Boolean,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 44.dp,
    /** The page has moved past the banner: its words and buttons fade out, so no half of them is left at the top edge. */
    faded: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val playFocus = vm.contentEntry
    val infoFocus = remember { FocusRequester() }
    var onButton by remember { mutableStateOf<BannerButton?>(null) }
    // A title opened from here is also a card further down; Back must return to the button that opened it. While a page closes the
    // remote passes over Play before it gets where it was: that is not noted (restoreTarget is still set then).
    fun note(button: BannerButton, item: MediaItem) {
        vm.lastFocused = item.id
        vm.home.bannerButton = button
    }
    fun focusChanged(button: BannerButton, item: MediaItem, isFocused: Boolean) {
        if (isFocused) onButton = button else if (onButton == button) onButton = null
        if (isFocused && vm.restoreTarget == null) note(button, item)
    }
    val scope = rememberCoroutineScope()

    // The remote starts on the banner's Play button (or where it was before a title page was opened from here).
    LaunchedEffect(items.size) {
        if (takesFirstFocus && !vm.initialFocusDone && vm.restoreTarget == null) {
            if (playFocus.requestFocusSoon()) vm.initialFocusDone = true
        }
    }
    LaunchedEffect(vm.restoreTarget, index) {
        val target = vm.restoreTarget
        val button = vm.home.bannerButton
        if (target != null && button != null) {
            val at = items.indexOfFirst { it.id == target }
            when {
                // It has left the banner meanwhile: its card takes the remote.
                at < 0 -> vm.home.bannerButton = null
                at != index -> onIndex(at)
                else -> {
                    (if (button == BannerButton.Info) infoFocus else playFocus).takeFocusBack { onButton == button }
                    vm.restoreTarget = null
                }
            }
        }
    }
    // Load the next banner picture ahead of time so the slide changes without a blank moment.
    val context = LocalContext.current
    LaunchedEffect(index, items) {
        val next = items.getOrNull((index + 1) % items.size)?.backdropUrl ?: return@LaunchedEffect
        SingletonImageLoader.get(context).enqueue(ImageRequest.Builder(context).data(next).build())
    }
    LaunchedEffect(index, focused, items.size) {
        if (!focused && items.size > 1) {
            delay(ROTATE_MS)
            onIndex((index + 1) % items.size)
        }
    }

    Box(modifier.fillMaxWidth().height(height)) {
        Crossfade(targetState = index, animationSpec = motion(Motion.Slow), label = "hero") { i ->
            val item = items[i]
            Box(Modifier.fillMaxSize()) {
                AsyncImage(
                    model = item.backdropUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopEnd,
                    modifier = Modifier.fillMaxSize(),
                )
                // Dark where the text sits on the left, clear on the right; a long fade at the bottom into the rows.
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(
                            0f to Palette.Black.copy(alpha = 0.92f),
                            0.32f to Palette.Black.copy(alpha = 0.7f),
                            0.62f to Color.Transparent,
                        ),
                    ),
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Palette.Black)))
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        // The banner reaches under the menu; its text starts where the rows below start.
                        .padding(start = ContentStart + 48.dp, top = ContentTop, bottom = bottomPadding)
                        .width(540.dp)
                        .fadeOutWhen(faded)
                        .onFocusChanged {
                            focused = it.hasFocus
                            // The banner is always shown whole when the remote is on it (the list would otherwise scroll it away).
                            if (it.hasFocus) scope.launch { delay(16); scrollToTop() }
                        },
                    verticalArrangement = Arrangement.spacedBy(Space.M),
                ) {
                    TitleArt(item, maxWidth = 380.dp, maxHeight = 96.dp)
                    TitleMeta(item, genres = 2)
                    item.overview?.takeIf { it.isNotBlank() }?.let {
                        Text(it, fontSize = TypeSize.Body, lineHeight = 23.sp, color = Palette.TextSoft, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                        IconTextButton(
                            R.drawable.ic_play,
                            stringResource(if (item.resumeMs > 0) R.string.resume else R.string.play),
                            onClick = { note(BannerButton.Play, item); vm.play(item) },
                            primary = true,
                            modifier = Modifier.focusRequester(playFocus).onFocusChanged { focusChanged(BannerButton.Play, item, it.isFocused) },
                        )
                        IconTextButton(
                            R.drawable.ic_info,
                            stringResource(R.string.hero_more_info),
                            onClick = { note(BannerButton.Info, item); vm.open(item) },
                            modifier = Modifier.focusRequester(infoFocus).onFocusChanged { focusChanged(BannerButton.Info, item, it.isFocused) },
                        )
                    }
                    // Which of the titles is showing, right under the buttons.
                    if (items.size > 1) {
                        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(Space.S)) {
                            // The dot of the title now showing stretches out (and the last one shrinks back) instead of jumping.
                            items.indices.forEach { dot ->
                                val width by androidx.compose.animation.core.animateDpAsState(
                                    if (dot == index) 20.dp else 6.dp, motion(Motion.Slow), label = "heroDot",
                                )
                                Box(
                                    Modifier
                                        .size(width = width, height = 6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (dot == index) Color.White else Color.White.copy(alpha = 0.35f)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The card that should take the remote when a page closes; none while the page was opened from a banner's button. */
val AppViewModel.cardToRestore: java.util.UUID? get() = restoreTarget.takeIf { home.bannerButton == null }

/** The remote is on this card of Home or of a section. */
fun AppViewModel.onCard(id: java.util.UUID) {
    lastFocused = id
    home.bannerButton = null
}

/** "2019 · 1 h 45 min · NC-17 · ★ 8.2 · Animation, Adventure" from whatever the server knows. */
@Composable
fun factsLine(item: MediaItem): String? {
    val parts = buildList {
        if (item.kind != BaseItemKind.EPISODE) item.year?.let { add(it.toString()) }
        item.runtimeMinutes?.let { minutes ->
            add(
                if (minutes >= 60) stringResource(R.string.hours_minutes, minutes / 60, minutes % 60)
                else stringResource(R.string.minutes, minutes),
            )
        }
        item.officialRating?.let { add(it) }
        item.rating?.let { add("★ " + "%.1f".format(it)) }
        if (item.genres.isNotEmpty()) add(item.genres.take(3).joinToString(", "))
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}
