package app.jellyflix.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.R
import app.jellyflix.tv.StatsState
import app.jellyflix.tv.data.MonthCount
import app.jellyflix.tv.data.PlayHistory
import app.jellyflix.tv.data.WatchedStats
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * What the viewer has watched: time, movies and episodes, the months watched most, favourite genres and what was watched more than
 * once. It is worked out on the TV from what the server already knows; nothing is sent anywhere, and the page says so. The remote goes
 * from card to card, which is what scrolls the page; Back leaves it.
 */
@Composable
fun StatsScreen(vm: AppViewModel, state: StatsState) {
    val first = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    val result = state.stats
    val filled = result != null && !result.stats.isEmpty
    // The page that was left may hand the focus on by itself, and a card that got it that way is not drawn as focused: start again.
    LaunchedEffect(filled) {
        focus.clearFocus()
        if (filled) first.requestFocusSoon()
    }
    val list = rememberScrollState()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(list).padding(horizontal = Space.Inset, vertical = 40.dp),
        verticalArrangement = Arrangement.spacedBy(Space.XL),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.XS)) {
            Text(stringResource(R.string.stats_title), fontSize = TypeSize.Display, letterSpacing = TightTracking, fontWeight = FontWeight.Bold, color = Color.White)
            Text(stringResource(R.string.stats_note), color = Palette.TextDim, fontSize = TypeSize.Small)
        }
        when {
            state.failed -> ProblemText(stringResource(R.string.stats_failed))
            result == null -> StatsSkeleton()
            result.stats.isEmpty -> Text(stringResource(R.string.stats_empty), color = Palette.TextSoft, fontSize = TypeSize.Lead)
            else -> StatsBody(vm, result, first, toTop = Modifier.scrollOnFocusEnter { list.animateScrollTo(0) })
        }
        state.history?.let { RecordedCard(it) }
    }
}

/** The page's outline while the server is asked: three figures and two cards. */
@Composable
private fun StatsSkeleton() {
    Column(Modifier.breathing(), verticalArrangement = Arrangement.spacedBy(Space.XL)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.XXXL)) { repeat(3) { SkeletonBlock(Modifier.size(150.dp, 76.dp), Corners.Small) } }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.L)) {
            SkeletonBlock(Modifier.weight(1.3f).height(220.dp), Corners.Card)
            SkeletonBlock(Modifier.weight(1f).height(220.dp), Corners.Card)
        }
    }
}

/** A figure of the page: the number large, what it counts under it. [text] holds both ("214 movies"), as each language writes them. */
@Composable
private fun Figure(text: String) {
    val number = Regex("[0-9][0-9.,]*").find(text)?.value
    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = text }) {
        if (number != null) Text(number, fontSize = TypeSize.Hero, lineHeight = TypeSize.Hero, letterSpacing = TightTracking, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.clearAndSetSemantics { })
        Text(
            if (number == null) text else text.replaceFirst(number, "").trim(),
            fontSize = TypeSize.Lead,
            color = Palette.TextSoft,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

/** A card the remote can stop on only to read it: it lights up a little, without the look of something to press. */
@Composable
private fun ReadCard(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Column(
        modifier
            .onFocusChanged { focused = it.isFocused }
            .border(2.dp, if (focused) Color.White else Color.Transparent, Corners.Card)
            .background(if (focused) Palette.Surface3 else Palette.Surface2, Corners.Card)
            .focusable()
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = Space.XL, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(Space.M),
    ) {
        Text(title, fontSize = TypeSize.Lead, fontWeight = FontWeight.SemiBold, color = Color.White)
        content()
    }
}

@Composable
private fun StatsBody(vm: AppViewModel, result: WatchedStats, first: FocusRequester, toTop: Modifier) {
    val stats = result.stats
    Row(horizontalArrangement = Arrangement.spacedBy(Space.XXXL)) {
        Figure(stringResource(R.string.stats_hours, stats.hours))
        if (stats.movies > 0) Figure(if (stats.movies == 1) stringResource(R.string.stats_movie_one) else stringResource(R.string.stats_movies, stats.movies))
        if (stats.episodes > 0) Figure(if (stats.episodes == 1) stringResource(R.string.stats_episode_one) else stringResource(R.string.stats_episodes, stats.episodes))
    }
    // As tall as each other, whichever has more to say. With the remote on them the page is at its top, title and figures in sight.
    Row(toTop.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Space.L)) {
        ReadCard(stringResource(R.string.stats_months), Modifier.weight(1.3f).fillMaxHeight().focusRequester(first)) { Months(stats.months) }
        if (stats.topGenres.isNotEmpty()) {
            ReadCard(stringResource(R.string.stats_genres), Modifier.weight(1f).fillMaxHeight()) {
                val most = stats.topGenres.maxOf { it.count }
                stats.topGenres.forEach { genre ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                        Text(genre.name, fontSize = TypeSize.Body, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(120.dp))
                        Box(Modifier.weight(1f)) {
                            Box(Modifier.fillMaxWidth(genre.count.toFloat() / most).height(8.dp).background(Palette.Accent, CircleShape))
                        }
                        Text("${genre.count}", fontSize = TypeSize.Small, color = Palette.TextSoft, textAlign = TextAlign.End, modifier = Modifier.width(32.dp))
                    }
                }
            }
        }
    }
    if (stats.rewatched.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.S)) {
            Text(stringResource(R.string.stats_rewatched), fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.padding(bottom = Space.XS))
            stats.rewatched.forEach { title -> PanelRow(title.name, onClick = { vm.openById(title.id) }, tag = stringResource(R.string.stats_plays, title.plays)) }
        }
    }
    if (result.capped) Text(stringResource(R.string.stats_capped, stats.movies + stats.episodes), color = Palette.TextDim, fontSize = TypeSize.Small)
}

/** The titles watched in each month as bars, the busiest in full colour. */
@Composable
private fun Months(months: List<MonthCount>) {
    val busiest = months.maxOf { it.count }.coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().height(170.dp), horizontalArrangement = Arrangement.spacedBy(Space.XS), verticalAlignment = Alignment.Bottom) {
        months.forEach { month ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                if (month.count > 0) Text("${month.count}", fontSize = TypeSize.Tiny, color = if (month.count == busiest) Color.White else Palette.TextDim)
                Box(
                    Modifier
                        .padding(top = Space.Hair)
                        .width(24.dp)
                        .height((110.dp * month.count / busiest).coerceAtLeast(3.dp))
                        .background(if (month.count == busiest) Palette.Accent else Palette.Accent.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                )
                Text(monthName(month.key), fontSize = TypeSize.Tiny, color = Palette.TextDim, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

/** "45 min" below an hour, "3.5 h" above. */
@Composable
private fun playedText(seconds: Long): String =
    if (seconds < 3600) stringResource(R.string.stats_rec_min, (seconds / 60).toInt()) else stringResource(R.string.stats_rec_h, seconds / 3600.0)

/**
 * What the Playback Reporting plugin of the server recorded: real time played, the hours of the day and the devices. A card the remote
 * can stop on, so the page scrolls down to it.
 */
@Composable
private fun RecordedCard(history: PlayHistory) {
    ReadCard(stringResource(R.string.stats_rec_title), Modifier.fillMaxWidth()) {
        if (history.isEmpty) {
            Text(stringResource(R.string.stats_rec_empty), fontSize = TypeSize.Body, color = Palette.TextDim)
            return@ReadCard
        }
        history.since?.let { day ->
            val shown = runCatching { java.time.LocalDate.parse(day).format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)) }.getOrDefault(day)
            Text(stringResource(R.string.stats_rec_since, shown), fontSize = TypeSize.Small, color = Palette.TextDim)
        }
        Text(
            stringResource(R.string.stats_rec_figures, playedText(history.seconds), history.plays, history.directPercent),
            fontSize = TypeSize.Title,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.stats_rec_when), fontSize = TypeSize.Body, color = Palette.TextDim)
                val peak = history.hours.maxOrNull()?.coerceAtLeast(1L) ?: 1L
                Row(Modifier.height(78.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                    history.hours.forEachIndexed { hour, seconds ->
                        Column(Modifier.width(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            Box(
                                Modifier
                                    .width(12.dp)
                                    .height((56.dp * (seconds.toFloat() / peak.toFloat())).coerceAtLeast(2.dp))
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Palette.Accent.copy(alpha = if (seconds > 0) 1f else 0.25f)),
                            )
                            Text(if (hour % 6 == 0) "%02d".format(hour) else "", fontSize = TypeSize.Tiny, color = Palette.TextDim, maxLines = 1, modifier = Modifier.height(14.dp))
                        }
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.stats_rec_devices), fontSize = TypeSize.Body, color = Palette.TextDim)
                history.devices.take(4).forEach { device ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(device.name.ifEmpty { device.client }, fontSize = TypeSize.Body, color = Color.White, maxLines = 1, modifier = Modifier.weight(1f))
                        Text(playedText(device.seconds), fontSize = TypeSize.Small, color = Palette.TextDim)
                    }
                }
            }
        }
    }
}

/** "Oct" for "2026-10". */
private fun monthName(key: String): String =
    runCatching { YearMonth.parse(key).month.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3) }.getOrDefault(key)
