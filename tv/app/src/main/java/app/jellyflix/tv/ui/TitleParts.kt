package app.jellyflix.tv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.R
import app.jellyflix.tv.data.MediaItem
import coil3.compose.AsyncImage
import org.jellyfin.sdk.model.api.BaseItemKind
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

// The parts a title is shown with on Home's banner, the libraries' banners and a title's own page, so all three look alike.

/** A button with a picture and a word beside a title: [primary] is the main one (Play). See [TvButton]. */
@Composable
fun IconTextButton(
    icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
) {
    TvButton(
        text,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        style = if (primary) ButtonStyle.Primary else ButtonStyle.Secondary,
        size = ButtonSize.Large,
    )
}

/**
 * A round button with only a picture, for the actions beside Play (watched, favourite, trailer…). Its name shows
 * under it while the remote is on it. [on] draws it in the accent colour: the title is a favourite, is watched…
 */
@Composable
fun ActionIcon(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Where the page shows the name instead, when there is no room for it under the button; null while the remote is elsewhere. */
    onFocus: ((String?) -> Unit)? = null,
    on: Boolean = false,
    primary: Boolean = false,
    diameter: Dp = ButtonSize.Large.height,
    badge: String? = null,
    mirrored: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    // Pressed, the button changes its own name ("Add to favourites" becomes "Remove from favourites"): say the new one at once,
    // not only when the remote next comes to it.
    LaunchedEffect(label) { if (focused) onFocus?.invoke(label) }
    // A short swell when its state flips, so the change shows on the button itself and not only in its name.
    val pulse = remember { Animatable(1f) }
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(on) {
        if (!settled) {
            settled = true
        } else if (!Motion.reduced) {
            pulse.animateTo(1.18f, motion(Motion.Fast / 2))
            pulse.animateTo(1f, motion(Motion.Fast))
        }
    }
    Box {
        TvIconButton(
            icon,
            description = label,
            onClick = onClick,
            modifier = modifier
                .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
                .onFocusChanged {
                    focused = it.isFocused
                    onFocus?.invoke(if (it.isFocused) label else null)
                },
            on = on,
            primary = primary,
            diameter = diameter,
            badge = badge,
            mirrored = mirrored,
        )
        if (focused && onFocus == null) NameUnder(label, diameter)
    }
}

/**
 * A button's name right under it, centred on it, taking no room of its own: the row keeps still as the remote goes along it. Near the
 * edge of the screen it moves in as far as it has to.
 */
@Composable
private fun NameUnder(text: String, diameter: Dp) {
    val screen = LocalWindowInfo.current.containerSize.width
    Text(
        text,
        fontSize = TypeSize.Small,
        fontWeight = FontWeight.Medium,
        color = Color.White,
        maxLines = 1,
        softWrap = false,
        // The button already says its name to a screen reader.
        modifier = Modifier.clearAndSetSemantics { }.layout { words, _ ->
            val name = words.measure(Constraints())
            layout(0, 0) {
                val button = diameter.roundToPx()
                val margin = 24.dp.roundToPx()
                val at = coordinates?.positionInRoot()?.x?.roundToInt() ?: 0
                val centred = (button - name.width) / 2
                val least = margin - at
                val x = centred.coerceIn(least, (screen - margin - name.width - at).coerceAtLeast(least))
                name.place(x, button + 10.dp.roundToPx())
            }
        },
    )
}

/** A small framed fact: the age rating, the picture quality, the sound. */
@Composable
fun MetaTag(text: String) {
    Text(
        text,
        fontSize = TypeSize.Small,
        fontWeight = FontWeight.SemiBold,
        color = Palette.TextSoft,
        maxLines = 1,
        modifier = Modifier
            .border(1.dp, Palette.Line, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/**
 * The title as its own artwork (the logo the server has for it) or, without one, as large text. The logo keeps its shape inside
 * [maxWidth] by [maxHeight] and sits on the left, where the text it stands for would start.
 */
@Composable
fun TitleArt(item: MediaItem, maxWidth: Dp = 460.dp, maxHeight: Dp = 120.dp, textLines: Int = 2) {
    var failed by remember(item.logoUrl) { mutableStateOf(false) }
    val logo = item.logoUrl
    if (logo != null && !failed) {
        AsyncImage(
            model = logo,
            contentDescription = item.title,
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomStart,
            onError = { failed = true },
            modifier = Modifier.width(maxWidth).height(maxHeight),
        )
    } else {
        Text(
            item.title,
            fontSize = TypeSize.Display,
            letterSpacing = TightTracking,
            lineHeight = 42.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = textLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The facts of a title on one line: year, length, the age rating in a frame, the score, for a movie the time it would end if started
 * now, and the genres. "2024 · 1 h 48 min · [R] · ★ 6.8 · Ends at 23:41 · Thriller, Drama". What does not fit (long genres, large
 * text) is left out whole, from the end: half a word or half a time says nothing.
 */
@Composable
fun TitleMeta(item: MediaItem, modifier: Modifier = Modifier, genres: Int = 3, endsAt: Boolean = false) {
    val parts = buildList<@Composable () -> Unit> {
        if (item.kind != BaseItemKind.EPISODE) item.year?.let { add { MetaText(it.toString()) } }
        item.runtimeMinutes?.let { minutes ->
            val text = if (minutes >= 60) stringResource(R.string.hours_minutes, minutes / 60, minutes % 60) else stringResource(R.string.minutes, minutes)
            add { MetaText(text) }
        }
        item.officialRating?.let { add { MetaTag(it) } }
        item.rating?.let { add { MetaText("★ " + "%.1f".format(it)) } }
        if (endsAt && item.kind != BaseItemKind.SERIES) endsAtLabel(item)?.let { add { MetaText(it) } }
    }
    val kinds = item.genres.take(genres)
    if (parts.isEmpty() && kinds.isEmpty()) return
    FlowRow(modifier, maxLines = 1, itemVerticalAlignment = Alignment.CenterVertically) {
        parts.forEachIndexed { i, part -> MetaPart(dot = i > 0, part) }
        kinds.forEachIndexed { i, genre ->
            if (i == 0) MetaPart(dot = parts.isNotEmpty()) { MetaText(genre) } else MetaText(", $genre")
        }
    }
}

/** One fact, with the dot that parts it from the one before, so the two come and go together. */
@Composable
private fun MetaPart(dot: Boolean, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (dot) Text("·", fontSize = TypeSize.Body, color = Palette.TextDim, modifier = Modifier.padding(horizontal = Space.S))
        content()
    }
}

@Composable
private fun MetaText(text: String) {
    Text(text, fontSize = TypeSize.Body, color = Palette.TextSoft, maxLines = 1)
}

/** "Ends at 23:41": when the title would end if it started (or went on) now. */
@Composable
private fun endsAtLabel(item: MediaItem): String? {
    val total = item.runtimeMs ?: item.runtimeMinutes?.let { it * 60_000L } ?: return null
    val left = (total - item.resumeMs).coerceAtLeast(0)
    if (left <= 0) return null
    val locale = LocalConfiguration.current.locales[0]
    val end = LocalTime.now().plusSeconds(left / 1000)
    return stringResource(R.string.ends_at, end.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)))
}

/**
 * One of a few choices in a row (the sort order, a season). The chosen one is white and bold with a short accent line under it, the
 * others are dim; the one the remote is on turns into a white pill, as every focused button does.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ChoiceTab(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp).onFocusChanged { focused = it.isFocused },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = if (selected) Color.White else Palette.TextDim,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = ButtonFocus.Scale),
    ) {
        Box(Modifier.height(40.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
            Text(text, fontSize = TypeSize.Body, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
            if (selected && !focused) Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
                    .size(width = 18.dp, height = 3.dp)
                    .background(Palette.Accent, RoundedCornerShape(2.dp)),
            )
        }
    }
}

/** A thin bar of how much of a title was watched, as on the cards. */
@Composable
fun WatchedBar(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier.height(4.dp).background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(2.dp))) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(4.dp).background(Palette.Accent, RoundedCornerShape(2.dp)))
    }
}
