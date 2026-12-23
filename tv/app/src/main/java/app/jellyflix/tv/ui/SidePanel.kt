package app.jellyflix.tv.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.R

/**
 * A panel down the right side, over the picture: the player's audio and subtitles, chapters, episodes, guide and sleep timer. It slides
 * in and holds a title, whatever [header] adds under it, and a list of [PanelRow]s. Back closes it, so it needs no button for that.
 */
@Composable
fun SidePanel(
    title: String,
    state: LazyListState = rememberLazyListState(),
    width: Dp = 420.dp,
    header: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val shown = remember { MutableTransitionState(Motion.reduced).apply { targetState = true } }
    // The picture darkens only towards the panel, so what is playing can still be followed beside it.
    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0.2f to Color.Transparent, 0.7f to Palette.ScrimStrong))) {
        AnimatedVisibility(
            shown,
            enter = slideInHorizontally(motion(Motion.Base)) { it / 3 } + fadeIn(motion(Motion.Base)),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Column(
                Modifier.width(width).fillMaxHeight().background(Palette.Surface.copy(alpha = 0.97f)).padding(top = 32.dp),
                verticalArrangement = Arrangement.spacedBy(Space.M),
            ) {
                Text(title, fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 30.dp))
                header?.invoke()
                LazyColumn(
                    state = state,
                    contentPadding = PaddingValues(start = Space.L, end = Space.L, top = Space.XS, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(Space.XS),
                    modifier = Modifier.fillMaxSize(),
                    content = content,
                )
            }
        }
    }
}

/** A heading between two groups of rows of a [SidePanel]. */
@Composable
fun PanelHeading(text: String) {
    Text(text, fontSize = TypeSize.Small, fontWeight = FontWeight.SemiBold, color = Palette.TextDim, modifier = Modifier.padding(start = 14.dp, top = Space.L, bottom = Space.XS))
}

/**
 * One choice in a list (a side panel, a dialog): it takes the whole width, turns white under the remote, and carries a tick when it is
 * the one in use. [lead] is a short fact before it that lines up down the list (a time), [note] a quieter second line.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PanelRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    lead: String? = null,
    note: String? = null,
    icon: Int? = null,
    /** A word at the end of the row ("Live", "Watching"). */
    tag: String? = null,
    /** A small picture before the words (an episode's frame): its address, or "" to keep the room for one that is missing. */
    picture: String? = null,
    /** How far it was watched, over the picture. */
    progress: Float? = null,
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.semantics { this.selected = selected },
        shape = ClickableSurfaceDefaults.shape(Corners.Card),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Color.White.copy(alpha = 0.08f) else Color.Transparent,
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = Space.S),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.M),
        ) {
            val quiet = LocalContentColor.current.copy(alpha = 0.66f)
            if (icon != null) Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
            if (picture != null) Box(Modifier.size(width = 104.dp, height = 58.dp).clip(Corners.Small)) {
                FirstPicture(listOf(picture).filter { it.isNotEmpty() }, Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize().background(Palette.Surface4)) }
                progress?.takeIf { it > 0f }?.let { WatchedBar(it, Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(6.dp)) }
            }
            if (lead != null) Text(lead, fontSize = TypeSize.Small, color = quiet, style = TextStyle(fontFeatureSettings = "tnum"), maxLines = 1, modifier = Modifier.widthIn(min = 44.dp))
            Column(Modifier.weight(1f)) {
                Text(text, fontSize = TypeSize.Body, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (note != null) Text(note, fontSize = TypeSize.Small, color = quiet, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (tag != null) Text(tag, fontSize = TypeSize.Small, fontWeight = FontWeight.SemiBold, color = if (focused) Color.Black else Palette.Accent, maxLines = 1)
            if (selected) Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = if (focused) Color.Black else Palette.Accent, modifier = Modifier.size(20.dp))
        }
    }
}
