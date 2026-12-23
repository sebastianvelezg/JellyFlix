package app.jellyflix.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel

/**
 * The list of choices over the screen: the card menu (long-press OK on a title) and the filters. It is a window of its own, so the remote
 * cannot wander to what is behind it; Back goes up one level or closes it.
 */
@Composable
fun DialogHost(vm: AppViewModel) {
    val spec = vm.dialog ?: return
    Dialog(onDismissRequest = vm::closeDialog, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val first = remember(spec.title) { FocusRequester() }
        val start = spec.choices.indexOfFirst { it.selected }.coerceAtLeast(0)
        val state = rememberLazyListState()
        LaunchedEffect(spec.title) {
            state.scrollToItem((start - 2).coerceAtLeast(0))
            first.requestFocusSoon()
        }
        Box(Modifier.fillMaxSize().background(Palette.ScrimStrong), contentAlignment = Alignment.Center) {
            Column(
                Modifier.width(480.dp).clip(Corners.Panel).background(Palette.Surface2).padding(top = Space.XL),
                verticalArrangement = Arrangement.spacedBy(Space.M),
            ) {
                Text(spec.title, fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 26.dp))
                // The rows line their words up with the title, and scroll under the panel's own edge.
                LazyColumn(
                    state = state,
                    modifier = Modifier.heightIn(max = 408.dp),
                    contentPadding = PaddingValues(start = Space.M, end = Space.M, bottom = Space.M),
                    verticalArrangement = Arrangement.spacedBy(Space.Hair),
                ) {
                    items(spec.choices.size, key = { it }) { index ->
                        val choice = spec.choices[index]
                        PanelRow(
                            choice.label,
                            selected = choice.selected,
                            modifier = if (index == start) Modifier.focusRequester(first) else Modifier,
                            onClick = {
                                if (choice.closes) vm.showDialog(null)
                                choice.onPick()
                            },
                        )
                    }
                }
            }
        }
    }
}
