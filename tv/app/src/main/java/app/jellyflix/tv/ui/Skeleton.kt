package app.jellyflix.tv.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * While a page loads it shows its own shape in quiet blocks that breathe slowly, instead of a spinner or a line of text, so
 * nothing jumps when the real content arrives.
 */

/** A slow breathing of the blocks inside, 1.2 s each way; still when the TV is set to remove animations. */
@Composable
internal fun Modifier.breathing(): Modifier {
    if (Motion.reduced) return this
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    return graphicsLayer { this.alpha = alpha }
}

@Composable
fun SkeletonBlock(modifier: Modifier, shape: Shape = RoundedCornerShape(6.dp)) {
    Box(modifier.background(Palette.Surface2, shape))
}

/** The banner and the first row of Home, before anything has come from the server. */
@Composable
fun HomeSkeleton() {
    Column(Modifier.breathing().padding(start = 48.dp, top = 140.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SkeletonBlock(Modifier.size(380.dp, 96.dp), Corners.Small)
        SkeletonBlock(Modifier.size(300.dp, 16.dp))
        SkeletonBlock(Modifier.size(520.dp, 16.dp))
        SkeletonBlock(Modifier.size(460.dp, 16.dp))
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonBlock(Modifier.size(120.dp, 48.dp), RoundedCornerShape(50))
            SkeletonBlock(Modifier.size(150.dp, 48.dp), RoundedCornerShape(50))
        }
        Column(Modifier.padding(top = 96.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SkeletonBlock(Modifier.size(220.dp, 22.dp))
            CardsSkeleton(landscape = false, count = 6, inset = 0.dp)
        }
    }
}

/** A row of empty cards at the size the real ones will have. */
@Composable
fun CardsSkeleton(landscape: Boolean, count: Int = 6, inset: Dp = 48.dp, width: Dp? = null) {
    val w = width ?: ((if (landscape) 272.dp else 140.dp) * Posters.scale)
    Row(Modifier.breathing().padding(horizontal = inset), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(count) {
            SkeletonBlock(Modifier.width(w).aspectRatio(if (landscape) 16f / 9f else 2f / 3f), Corners.Card)
        }
    }
}

/** One empty cell of a library grid: the picture and the two lines under it. */
@Composable
fun GridCellSkeleton(landscape: Boolean) {
    Column(Modifier.breathing(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SkeletonBlock(Modifier.fillMaxWidth().aspectRatio(if (landscape) 16f / 9f else 2f / 3f), Corners.Card)
        SkeletonBlock(Modifier.fillMaxWidth(0.8f).height(14.dp))
        SkeletonBlock(Modifier.fillMaxWidth(0.4f).height(12.dp))
    }
}

/** Empty song rows, for an album whose list is still on its way. */
@Composable
fun SongsSkeleton(count: Int = 6) {
    Column(Modifier.breathing().padding(top = 56.dp, end = 48.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(count) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                SkeletonBlock(Modifier.padding(top = 20.dp).size(18.dp, 16.dp))
                SkeletonBlock(Modifier.padding(top = 20.dp).size(220.dp, 16.dp))
            }
        }
    }
}
