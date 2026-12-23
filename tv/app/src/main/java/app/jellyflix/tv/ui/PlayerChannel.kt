package app.jellyflix.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.jellyflix.tv.ChannelUi
import app.jellyflix.tv.R
import app.jellyflix.tv.data.ModuleProgram
import app.jellyflix.tv.data.isLive

/** "LIVE", in the red every television uses for it. */
@Composable
internal fun LiveTag(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.player_live),
        fontSize = TypeSize.Small,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        maxLines = 1,
        modifier = modifier.background(Palette.Live, RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** "5 min", "1 h 05 min": a distance in time, from a number of seconds. */
@Composable
private fun spanText(seconds: Long): String {
    val minutes = (kotlin.math.abs(seconds) / 60).coerceAtLeast(1)
    return if (minutes < 60) stringResource(R.string.modules_minutes, minutes.toInt()) else "${minutes / 60} h ${"%02d".format(minutes % 60)} min"
}

/** What a retro TV channel puts over the seek bar: its number and name, whether the viewer is live, what is on and what comes next. */
@Composable
internal fun ChannelInfo(channel: ChannelUi, positionMs: Long) {
    val view = channel.view
    val behind = channel.behindSeconds(positionMs)
    Column(verticalArrangement = Arrangement.spacedBy(Space.S)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
            ChannelBadge(view.number, view.color, size = 32.dp)
            Text(view.name, fontSize = TypeSize.Lead, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
            if (isLive(behind)) LiveTag() else MetaTag(stringResource(if (behind > 0) R.string.modules_behind else R.string.modules_ahead, spanText(behind)))
            Spacer(Modifier.weight(1f))
            view.upNext?.let {
                Text(
                    stringResource(R.string.modules_next_at, clockOf(it.start), it.shownTitle()),
                    fontSize = TypeSize.Small, color = Palette.TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End, modifier = Modifier.widthIn(max = 380.dp),
                )
            }
        }
        view.current?.let { ProgramTitle(it) }
    }
}

/** What is on, in big letters, with its episode and its hours under it. */
@Composable
private fun ProgramTitle(program: ModuleProgram) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.Hair)) {
        Text(
            program.title.ifEmpty { program.shownTitle() },
            fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(
            listOfNotNull(program.subtitle, "${clockOf(program.start)} – ${clockOf(program.end)}").joinToString(" · "),
            fontSize = TypeSize.Body, color = Palette.TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * What a television shows for a moment when the channel or the programme changes, along the top so it never covers the subtitles: the
 * channel, what is on and what comes next and, when the viewer joined late, an offer to start over. While the channel is still being
 * tuned to it already says which one, so every press of the remote is answered at once.
 */
@Composable
internal fun ChannelBanner(
    number: Int,
    name: String,
    color: Int,
    now: ModuleProgram?,
    next: ModuleProgram?,
    joinedMinute: Int?,
    onStartOver: () -> Unit,
    joinFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.86f), 0.6f to Color.Black.copy(alpha = 0.6f), 1f to Color.Transparent))) {
        Row(
            Modifier.fillMaxWidth().padding(start = 64.dp, end = 64.dp, top = 32.dp, bottom = 64.dp),
            horizontalArrangement = Arrangement.spacedBy(Space.XL),
        ) {
            ChannelBadge(number, color, size = 64.dp)
            Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(Space.Hair)) {
                Text(name, fontSize = TypeSize.Lead, fontWeight = FontWeight.SemiBold, color = Palette.TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (now != null) ProgramTitle(now)
                if (joinedMinute != null) {
                    Row(Modifier.padding(top = Space.M), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
                        TvButton(stringResource(R.string.modules_start_beginning), onClick = onStartOver, icon = R.drawable.ic_replay, modifier = Modifier.focusRequester(joinFocus))
                        Text(stringResource(R.string.modules_joined_minute, joinedMinute), fontSize = TypeSize.Body, color = Palette.TextSoft, maxLines = 1)
                    }
                }
            }
            if (next != null) Column(Modifier.width(230.dp).padding(top = Space.Hair), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Space.Hair)) {
                Text("${stringResource(R.string.modules_osd_next)} · ${clockOf(next.start)}", fontSize = TypeSize.Small, color = Palette.TextSoft, maxLines = 1)
                Text(next.shownTitle(), fontSize = TypeSize.Body, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
            }
        }
    }
}
