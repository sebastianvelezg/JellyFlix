package app.jellyflix.tv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.launch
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.R
import app.jellyflix.tv.data.MediaItem
import app.jellyflix.tv.data.NavStyle
import coil3.compose.AsyncImage
import org.jellyfin.sdk.model.api.BaseItemKind
import java.util.UUID

/**
 * Asks for focus, trying again for a moment: right after a screen appears the target may not be laid out yet, and on a
 * fast TV a single request made too early is lost (the remote then ends up on the top bar).
 */
suspend fun FocusRequester.requestFocusSoon(): Boolean {
    repeat(20) {
        if (runCatching { requestFocus() }.getOrDefault(false)) return true
        kotlinx.coroutines.delay(50)
    }
    return false
}

/**
 * Puts the remote back on this button or card when a page closes, and makes sure it got there ([focused]). Asked from outside, the
 * section's own memory (MainScreen's focusRestorer) can send the remote to the section's first control instead; asked once more, now
 * from inside the section, it goes where it should.
 */
suspend fun FocusRequester.takeFocusBack(focused: () -> Boolean) {
    repeat(3) {
        if (!requestFocusSoon()) return
        androidx.compose.runtime.withFrameNanos { }
        if (focused()) return
    }
}

/**
 * When the remote enters this part of a page, [scroll] runs (for a page's header: back to the very top of its list). Focus alone only
 * scrolls far enough to show the button that took it, which leaves the title and picture above it cut off.
 */
@Composable
fun Modifier.scrollOnFocusEnter(scroll: suspend () -> Unit): Modifier {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    return this.onFocusChanged {
        // A frame later, so this wins over the list's own scroll to the focused button.
        if (it.hasFocus) scope.launch { kotlinx.coroutines.delay(16); runCatching { scroll() } }
    }
}

/**
 * Shows this block whole (title, picture and buttons) when the remote enters it, not just the button that took the focus.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.revealWholeOnFocus(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    return this
        .bringIntoViewRequester(requester)
        .onFocusChanged { if (it.hasFocus) scope.launch { kotlinx.coroutines.delay(16); runCatching { requester.bringIntoView() } } }
}

/** A section title above a row or a group of settings. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, inset: Boolean = true) {
    // Plain text: the size and weight make it a title, so it needs no bar or other mark in front.
    Text(
        text,
        fontSize = TypeSize.Title,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        modifier = modifier.padding(horizontal = if (inset) 48.dp else 0.dp),
    )
}

/** A short status beside a name (a plugin's version and state): quiet text, so it never competes with the name. */
@Composable
fun Chip(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = TypeSize.Small, fontWeight = FontWeight.Medium, color = Palette.TextDim, modifier = modifier)
}

@Composable
private fun defaultSubtitle(item: MediaItem): String? =
    if (item.kind == BaseItemKind.BOX_SET) item.childCount?.let { titlesLabel(it) } else item.subtitle

/** "1 title" or "5 titles". */
@Composable
fun titlesLabel(count: Int): String =
    androidx.compose.ui.res.pluralStringResource(R.plurals.titles_count, count, count)

/** What long-pressing OK on a title does; the main activity sets it to open the card menu. */
val LocalCardMenu = androidx.compose.runtime.staticCompositionLocalOf<(MediaItem) -> Unit> { {} }

/**
 * A poster or a landscape still with its title below. When [restoreFocusTo] is this card's title it takes the
 * remote's focus once, so coming back from a title page lands where you left.
 */
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MediaCard(
    item: MediaItem,
    landscape: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    restoreFocusTo: UUID? = null,
    onFocused: (UUID) -> Unit = {},
    onRestored: () -> Unit = {},
    /** Fill the width of the grid cell instead of a fixed size. */
    fillWidth: Boolean = false,
    title: String = item.title,
    subtitle: String? = defaultSubtitle(item),
    /** Long-press OK: by default the card menu (open, watched, favorite, Watch later, playlists). */
    onLongClick: (() -> Unit)? = null,
    /** Show the whole picture on a plain background instead of filling the card (a channel's logo, which must not be cut). */
    contain: Boolean = false,
    /** How far it is, along the bottom: watched so far, or how much of what is on a channel has gone by. */
    progress: Float? = item.progress,
) {
    val cardMenu = LocalCardMenu.current
    val width = (if (landscape) 272.dp else 140.dp) * Posters.scale
    val height = (if (landscape) 153.dp else 210.dp) * Posters.scale
    val requester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(restoreFocusTo, item.id) {
        if (restoreFocusTo != null && restoreFocusTo == item.id) {
            requester.takeFocusBack { focused }
            onRestored()
        }
    }
    Column(
        modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(width),
        // Room for the focused card to grow without touching its title.
        verticalArrangement = Arrangement.spacedBy(Space.M),
    ) {
        Card(
            onClick = onClick,
            onLongClick = onLongClick ?: { cardMenu(item) },
            modifier = modifier
                .then(
                    if (fillWidth) Modifier.fillMaxWidth().aspectRatio(if (landscape) 16f / 9f else 2f / 3f)
                    else Modifier.size(width, height),
                )
                .focusRequester(requester)
                .onFocusChanged {
                    focused = it.hasFocus
                    if (it.hasFocus) onFocused(item.id)
                },
            shape = CardDefaults.shape(Corners.Card),
            scale = CardDefaults.scale(focusedScale = CardFocus.Scale),
            border = CardDefaults.border(
                focusedBorder = Border(BorderStroke(CardFocus.Ring, CardFocus.RingColor), shape = Corners.Card),
            ),
        ) {
            Box(Modifier.fillMaxSize().background(if (contain) Palette.Surface3 else Palette.Surface)) {
                val image = if (landscape) item.landscapeUrl else item.posterUrl
                if (image == null) {
                    Text(
                        item.title,
                        color = Palette.TextDim,
                        fontSize = TypeSize.Small,
                        modifier = Modifier.align(Alignment.Center).padding(12.dp),
                    )
                }
                AsyncImage(
                    model = image,
                    contentDescription = item.title,
                    contentScale = if (contain) ContentScale.Fit else ContentScale.Crop,
                    modifier = if (contain) Modifier.fillMaxSize().padding(14.dp) else Modifier.fillMaxSize(),
                )
                if (item.played) {
                    // A tick in the corner says it without a word to fit on a small poster.
                    Box(Modifier.align(Alignment.TopEnd).padding(Space.S).size(24.dp).background(Palette.ScrimStrong, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = stringResource(R.string.watched_badge), tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                if (progress != null && progress > 0f && progress < 1f) {
                    // Inside the picture's corners, over a shade that keeps it clear on a bright one.
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(40.dp).background(Brush.verticalGradient(listOf(Color.Transparent, Palette.ScrimStrong))))
                    WatchedBar(progress, Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(if (landscape) Space.M else Space.S))
                }
            }
        }
        // (A channel is only known by its name: its card keeps it whatever is chosen.)
        if (Posters.titles || contain) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.Hair)) {
                // A long title is cut with an ellipsis, but scrolls by itself while the card has the remote so it can be read whole.
                // Only a title that is actually cut scrolls; one that fits stays still.
                var cut by remember(title) { mutableStateOf(false) }
                Text(
                    title,
                    color = Color.White,
                    maxLines = 1,
                    overflow = if (focused && cut) TextOverflow.Clip else TextOverflow.Ellipsis,
                    fontSize = TypeSize.Small,
                    fontWeight = FontWeight.Medium,
                    onTextLayout = { if (!focused) cut = it.hasVisualOverflow && !Motion.reduced },
                    modifier = if (focused && cut) Modifier.gentleMarquee() else Modifier,
                )
                subtitle?.let {
                    Text(it, color = Palette.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = TypeSize.Small)
                }
            }
        }
    }
}

/** The everyday button, drawn by [TvButton]: [accent] is the main action of the screen, [selected] the current choice of a few. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun Pill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accent: Boolean = false,
    /** The text fills the button and sits in the middle: for a button that is given a width of its own. */
    centered: Boolean = false,
    /** A picture before the word, for an action that has a natural one (play, shuffle). */
    icon: Int? = null,
) {
    TvButton(
        text,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        style = when {
            accent -> ButtonStyle.Primary
            selected -> ButtonStyle.Selected
            else -> ButtonStyle.Secondary
        },
        centered = centered,
    )
}

/**
 * A button of the top bar: its picture, its name, or both ([style]). A screen reader always gets the name, so the picture alone is
 * still a labelled button.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun NavPill(
    label: String,
    icon: Int,
    style: NavStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = label },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Palette.Accent.copy(alpha = 0.28f) else ButtonFocus.Fill,
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = ButtonFocus.Scale),
    ) {
        Row(
            Modifier.heightIn(min = ButtonSize.Medium.height).padding(horizontal = if (style == NavStyle.Icons) 10.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.S),
        ) {
            if (style != NavStyle.Text) Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(22.dp))
            if (style != NavStyle.Icons) Text(label, fontSize = TypeSize.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A round button with just a picture (like "another one"); [description] is what a screen reader says. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun IconPill(icon: Int, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TvIconButton(icon, description, onClick = onClick, modifier = modifier, size = ButtonSize.Medium)
}

/**
 * A square cover (album, playlist) or a round picture (artist) with its name below, like [MediaCard] but for music.
 * Focus restoring works the same way: the card whose id is [restoreFocusTo] takes the remote's focus once.
 */
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CoverCard(
    id: UUID,
    title: String,
    subtitle: String?,
    imageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    round: Boolean = false,
    fillWidth: Boolean = false,
    size: androidx.compose.ui.unit.Dp = 150.dp * Posters.scale,
    restoreFocusTo: UUID? = null,
    onFocused: (UUID) -> Unit = {},
    onRestored: () -> Unit = {},
) {
    val shape = if (round) androidx.compose.foundation.shape.CircleShape else Corners.Card
    val requester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(restoreFocusTo, id) {
        if (restoreFocusTo != null && restoreFocusTo == id) {
            requester.takeFocusBack { focused }
            onRestored()
        }
    }
    Column(
        modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(size),
        verticalArrangement = Arrangement.spacedBy(Space.M),
    ) {
        Card(
            onClick = onClick,
            modifier = modifier
                .then(if (fillWidth) Modifier.fillMaxWidth().aspectRatio(1f) else Modifier.size(size))
                .focusRequester(requester)
                .onFocusChanged {
                    focused = it.hasFocus
                    if (it.hasFocus) onFocused(id)
                },
            shape = CardDefaults.shape(shape),
            scale = CardDefaults.scale(focusedScale = CardFocus.Scale),
            border = CardDefaults.border(focusedBorder = Border(BorderStroke(CardFocus.Ring, CardFocus.RingColor), shape = shape)),
        ) {
            Box(Modifier.fillMaxSize().background(Palette.Surface)) {
                if (imageUrl == null) {
                    Text(title.take(2).uppercase(), color = Palette.TextDim, fontSize = TypeSize.Title, modifier = Modifier.align(Alignment.Center))
                }
                AsyncImage(model = imageUrl, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        var cut by remember(title) { mutableStateOf(false) }
        val scrolls = focused && cut && !round
        Text(
            title,
            color = Color.White,
            // A person's name wraps onto a second line, centred, rather than scrolling under a round picture.
            maxLines = if (round) 2 else 1,
            overflow = if (scrolls) TextOverflow.Clip else TextOverflow.Ellipsis,
            fontSize = TypeSize.Body,
            textAlign = if (round) androidx.compose.ui.text.style.TextAlign.Center else null,
            onTextLayout = { if (!focused) cut = it.hasVisualOverflow && !Motion.reduced },
            modifier = Modifier.fillMaxWidth().then(if (scrolls) Modifier.gentleMarquee() else Modifier),
        )
        subtitle?.let {
            Text(
                it,
                color = Palette.TextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = TypeSize.Small,
                textAlign = if (round) androidx.compose.ui.text.style.TextAlign.Center else null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * A long title scrolling slowly by itself, after a pause long enough to read its start, with a third of the width between
 * one pass and the next. Its right end fades out instead of being cut by the card's edge, and once it starts moving so does
 * its left end.
 */
@Composable
fun Modifier.gentleMarquee(): Modifier {
    if (Motion.reduced) return this
    val start = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(MarqueePauseMs.toLong())
        start.animateTo(1f, motion(Motion.Base))
    }
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val edge = 12.dp.toPx() / size.width
            val left = edge * start.value
            drawRect(
                Brush.horizontalGradient(
                    0f to (if (left > 0f) Color.Transparent else Color.Black), maxOf(left, 0.0001f) to Color.Black,
                    1f - edge to Color.Black, 1f to Color.Transparent,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
        .basicMarquee(
            iterations = Int.MAX_VALUE,
            initialDelayMillis = MarqueePauseMs,
            repeatDelayMillis = MarqueePauseMs,
            spacing = MarqueeSpacing.fractionOfContainer(1f / 3f),
            velocity = 40.dp,
        )
}

private const val MarqueePauseMs = 1200
