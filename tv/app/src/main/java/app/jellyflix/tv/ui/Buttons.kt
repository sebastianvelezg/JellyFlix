package app.jellyflix.tv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text

// The app's one button. Every button on the TV is drawn here so they all share the same shape, colours and focus: Home's banner,
// a title's page, music, settings and the player. What changes between them is only the [ButtonStyle] and the [ButtonSize].

/** What a button is for, which sets its colours. */
enum class ButtonStyle {
    /** The one main action of a screen (Play, Listen): filled with the accent colour; focused, it keeps it and takes a white ring. */
    Primary,
    /** Every other action: a faint white fill that works over a picture as well as on the plain background. */
    Secondary,
    /** One choice of a few that is the current one (a setting's value, a version): tinted with the accent. */
    Selected,
}

/** How tall a button is: [Large] beside a title (banner, a title's page), [Medium] everywhere else. */
enum class ButtonSize(val height: Dp, val icon: Dp, val start: Dp, val end: Dp, val weight: FontWeight) {
    Large(48.dp, 24.dp, 20.dp, 26.dp, FontWeight.SemiBold),
    Medium(40.dp, 20.dp, 16.dp, 18.dp, FontWeight.Medium),
}

/** The focus every button shares: it grows a little and turns white; the main one keeps its colour and takes [CardFocus]'s ring. */
object ButtonFocus {
    val Scale get() = if (Motion.reduced) 1f else 1.05f
    val IconScale get() = if (Motion.reduced) 1f else 1.1f
    /** The fill of a button at rest: light enough to read on black, see-through enough to sit on a backdrop. */
    val Fill = Color.White.copy(alpha = 0.14f)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun buttonColors(style: ButtonStyle) = when (style) {
    ButtonStyle.Primary -> ClickableSurfaceDefaults.colors(
        containerColor = Palette.Accent,
        contentColor = Palette.AccentInk,
        focusedContainerColor = Palette.Accent,
        focusedContentColor = Palette.AccentInk,
    )
    ButtonStyle.Secondary -> ClickableSurfaceDefaults.colors(
        containerColor = ButtonFocus.Fill,
        contentColor = Color.White,
        focusedContainerColor = Color.White,
        focusedContentColor = Color.Black,
    )
    ButtonStyle.Selected -> ClickableSurfaceDefaults.colors(
        containerColor = Palette.Accent.copy(alpha = 0.28f),
        contentColor = Color.White,
        focusedContainerColor = Color.White,
        focusedContentColor = Color.Black,
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun buttonBorder(style: ButtonStyle, shape: Shape) =
    if (style == ButtonStyle.Primary) ClickableSurfaceDefaults.border(
        focusedBorder = Border(BorderStroke(CardFocus.Ring, CardFocus.RingColor), shape = shape),
    ) else ClickableSurfaceDefaults.border()

/**
 * A button with a word and, when the action has one, a picture before it. [centered] spreads the content across a button that was
 * given a width of its own.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Int? = null,
    style: ButtonStyle = ButtonStyle.Secondary,
    size: ButtonSize = ButtonSize.Medium,
    centered: Boolean = false,
) {
    val shape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = size.height),
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = buttonColors(style),
        border = buttonBorder(style, shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = ButtonFocus.Scale),
    ) {
        Row(
            (if (centered) Modifier.fillMaxWidth() else Modifier)
                .heightIn(min = size.height)
                .padding(start = if (icon != null) size.start else size.end, end = size.end),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (centered) Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(10.dp),
        ) {
            if (icon != null) Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(size.icon))
            Text(
                text,
                fontSize = TypeSize.Body,
                fontWeight = size.weight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (centered) TextAlign.Center else null,
            )
        }
    }
}

/**
 * A round button with only a picture. [description] is its name for a screen reader; [on] draws the picture in the accent colour
 * (the title is a favourite, is watched…). [primary] fills it with the accent, for the main action of a screen (the player's play and
 * pause); [diameter] sets its own size; [badge] is a small word inside the picture ("10" in a skip arrow); [mirrored] flips the
 * picture (the back arrow turned into a forward one).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvIconButton(
    icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: ButtonSize = ButtonSize.Large,
    on: Boolean = false,
    primary: Boolean = false,
    diameter: Dp = size.height,
    badge: String? = null,
    mirrored: Boolean = false,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(diameter),
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors = if (primary) buttonColors(ButtonStyle.Primary) else ClickableSurfaceDefaults.colors(
            containerColor = ButtonFocus.Fill,
            contentColor = if (on) Palette.Accent else Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        border = if (primary) buttonBorder(ButtonStyle.Primary, CircleShape) else ClickableSurfaceDefaults.border(),
        scale = ClickableSurfaceDefaults.scale(focusedScale = ButtonFocus.IconScale),
    ) {
        Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
            val iconSize = (diameter * 0.46f).coerceAtLeast(size.icon - 2.dp)
            Icon(
                painterResource(icon),
                contentDescription = description,
                modifier = Modifier.size(iconSize).graphicsLayer { if (mirrored) scaleX = -1f },
            )
            if (badge != null) {
                Text(badge, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}
