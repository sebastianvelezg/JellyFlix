package app.jellyflix.tv.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage

/** The first of [urls] that has a picture: when the server has none for one, the next is asked for, and in the end [empty] stays. */
@Composable
fun FirstPicture(
    urls: List<String>,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    empty: @Composable BoxScope.() -> Unit = {},
) {
    var at by remember(urls) { mutableIntStateOf(0) }
    Box(modifier) {
        empty()
        urls.getOrNull(at)?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = contentScale,
                alignment = alignment,
                onError = { at += 1 },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * A wide picture behind a whole page, out to the screen's edges (under the side menu), dark where the page's text sits on the left and
 * towards the bottom: the same shades as Home's banner. When [urls] change, one picture melts into the next.
 */
@Composable
fun PageBackdrop(urls: List<String>, modifier: Modifier = Modifier) {
    Box(modifier.bleedUnderMenu().fillMaxSize()) {
        Crossfade(urls, animationSpec = motion(Motion.Slow), label = "backdrop") { shown ->
            FirstPicture(shown, Modifier.fillMaxSize(), alignment = Alignment.TopEnd)
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(0f to Palette.Black.copy(alpha = 0.94f), 0.45f to Palette.Black.copy(alpha = 0.78f), 1f to Palette.Black.copy(alpha = 0.3f)),
            ),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Palette.Black)))
    }
}
