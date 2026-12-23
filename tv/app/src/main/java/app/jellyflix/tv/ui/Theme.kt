package app.jellyflix.tv.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import app.jellyflix.tv.R
import app.jellyflix.tv.data.PosterSize
import app.jellyflix.tv.data.ThemeChoice
import app.jellyflix.tv.data.ThemeColors
import app.jellyflix.tv.data.resolveTheme

private fun String.toColor(): Color = Color((0xFF000000 or substring(1).toLong(16)).toInt())

/**
 * Every colour the screens draw with, from the background and accent chosen in Settings (the default is the TV's original look: pure
 * black, one blue accent). The values are state, so a screen that reads them redraws when the choice changes.
 */
object Palette {
    private var current by mutableStateOf(resolveTheme(ThemeChoice()))

    fun apply(colors: ThemeColors) {
        current = colors
    }

    /** Text, icons, the focus ring and filled things. */
    val Accent get() = current.accent.toColor()
    /** Text and icons drawn on a filled [Accent]. */
    val AccentInk get() = current.ink.toColor()
    /** The canvas behind everything. */
    val Black get() = current.bg.toColor()
    val Surface get() = current.surface.toColor()
    val Surface2 get() = current.surface2.toColor()
    /** Buttons, rows and panels. */
    val Surface3 get() = current.surface3.toColor()
    /** A surface that has the focus or is lifted. */
    val Surface4 get() = current.surface4.toColor()
    val TextDim get() = current.muted.toColor()

    // The colours that do not follow the theme.
    /** Secondary text that sits on a picture (a description over a backdrop), where [TextDim] would be too faint. */
    val TextSoft = Color(0xFFDDDDDD)
    /** Text and icons that report a failure. */
    val Error = Color(0xFFFFB4B4)
    /** What [Error] text sits on when it has a panel of its own. */
    val ErrorFill = Color(0xFF2A1215)
    /** "LIVE", under white letters. */
    val Live = Color(0xFFDC2626)
    /** A thin line or a faint fill on a dark surface. */
    val Line = Color(0x33FFFFFF)
    /** Darkens a picture under text (a badge, a progress track) or the screen under a dialog. */
    val Scrim = Color(0x99000000)
    val ScrimStrong = Color(0xCC000000)
}

/**
 * The font of the whole app: Inter, as on the web client. One variable file holds every weight; each weight the screens use is
 * named here so Android draws it from that file.
 */
@OptIn(ExperimentalTextApi::class)
val Inter = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(R.font.inter, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    },
)

/**
 * The text sizes, smallest to largest. Every text picks one of these; the steps are far enough apart to read as different
 * levels from the sofa.
 */
object TypeSize {
    /** Badges and chart labels only: anything that has to be read from the sofa is [Small] or larger. */
    val Tiny = 13.sp
    /** Secondary facts: a year under a poster, a note under a setting. */
    val Small = 14.sp
    /** Buttons, card titles, most text. */
    val Body = 16.sp
    /** A description, a row of settings. */
    val Lead = 18.sp
    /** Section titles. */
    val Title = 22.sp
    /** A page's title. */
    val Headline = 28.sp
    /** A film's or show's title on its own page and in the banner. */
    val Display = 36.sp
    val Big = 44.sp
    /** The sign-in screen's code. */
    val Hero = 64.sp
}

/** Large titles are drawn a little tighter, as display type usually is. */
val TightTracking = (-0.3).sp

/** Corner sizes: small things (badges, small pictures), cards and rows, panels and dialogs. Buttons are fully round. */
object Corners {
    val Small = RoundedCornerShape(8.dp)
    val Card = RoundedCornerShape(12.dp)
    val Panel = RoundedCornerShape(20.dp)
}

/**
 * How long things take to move. Every animation picks one of these, with [EaseOut]: [Fast] for focus and hints, [Base] for a
 * header or background changing, [Slow] for the banner's pictures. When the TV is set to remove animations ([reduced]) focus
 * no longer grows things and titles do not scroll; only colours change.
 */
object Motion {
    const val Fast = 150
    const val Base = 200
    const val Slow = 300
    val EaseOut = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)
    /** The system's "remove animations" (animator duration scale 0), read when the app starts. */
    var reduced = false
}

/** A tween with the house curve. */
fun <T> motion(durationMs: Int) = androidx.compose.animation.core.tween<T>(durationMs, easing = Motion.EaseOut)

/**
 * The gaps between things. Every gap picks one of these; the steps are far enough apart that a gap reads as "together" or
 * "apart" at a glance. [Inset] is the distance from the screen's edge.
 */
object Space {
    val Hair = 2.dp
    val XS = 4.dp
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val XL = 24.dp
    val XXL = 36.dp
    val XXXL = 56.dp
    val Inset = 48.dp
}

/** How a focused card looks, the same in every row and grid: a little larger (not when animations are off), with a white ring. */
object CardFocus {
    val Scale get() = if (Motion.reduced) 1f else 1.08f
    /** The same growth in points for a card several times wider than a poster, which at [Scale] would run into its neighbours. */
    val WideScale get() = if (Motion.reduced) 1f else 1.03f
    val Ring = 3.dp
    val RingColor = Color.White
}

private val BaseText = TextStyle(fontFamily = Inter, letterSpacing = 0.sp)

/** TV Material's text styles, all in [Inter] and without the wide letter spacing Material adds by default. */
private val AppTypography = Typography().run {
    Typography(
        displayLarge = displayLarge.merge(BaseText), displayMedium = displayMedium.merge(BaseText), displaySmall = displaySmall.merge(BaseText),
        headlineLarge = headlineLarge.merge(BaseText), headlineMedium = headlineMedium.merge(BaseText), headlineSmall = headlineSmall.merge(BaseText),
        titleLarge = titleLarge.merge(BaseText), titleMedium = titleMedium.merge(BaseText), titleSmall = titleSmall.merge(BaseText),
        bodyLarge = bodyLarge.merge(BaseText), bodyMedium = bodyMedium.merge(BaseText), bodySmall = bodySmall.merge(BaseText),
        labelLarge = labelLarge.merge(BaseText), labelMedium = labelMedium.merge(BaseText), labelSmall = labelSmall.merge(BaseText),
    )
}

/** The same for Material 3, which draws the text fields. */
private val AppM3Typography = androidx.compose.material3.Typography().run {
    androidx.compose.material3.Typography(
        displayLarge = displayLarge.merge(BaseText), displayMedium = displayMedium.merge(BaseText), displaySmall = displaySmall.merge(BaseText),
        headlineLarge = headlineLarge.merge(BaseText), headlineMedium = headlineMedium.merge(BaseText), headlineSmall = headlineSmall.merge(BaseText),
        titleLarge = titleLarge.merge(BaseText), titleMedium = titleMedium.merge(BaseText), titleSmall = titleSmall.merge(BaseText),
        bodyLarge = bodyLarge.merge(BaseText), bodyMedium = bodyMedium.merge(BaseText), bodySmall = bodySmall.merge(BaseText),
        labelLarge = labelLarge.merge(BaseText), labelMedium = labelMedium.merge(BaseText), labelSmall = labelSmall.merge(BaseText),
    )
}

/** How big the posters are (Settings, Appearance); the grids fit the columns that leaves room for. */
object Posters {
    var size by mutableStateOf(PosterSize.Comfortable)
    val scale: Float get() = size.scale

    /** Whether the cards carry their titles (Settings, Appearance). */
    var titles by mutableStateOf(true)

    /** [base] columns at the comfortable size, one more at the compact size, one fewer at the large one. */
    fun columns(base: Int): Int = (base + size.columnsOffset).coerceAtLeast(2)
}

/** How much the texts were scaled by Settings, so a bar with a fixed height can undo it for itself. */
val LocalTextScale = staticCompositionLocalOf { 1f }

/** Draws [content] with the texts at their normal size even when Settings made them bigger (the top bar has a fixed height). */
@Composable
fun NormalTextSize(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val scale = LocalTextScale.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale / scale), content = content)
}

/** [textScale] makes every text bigger or smaller (Settings, Display) without touching the layout sizes. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AppTheme(textScale: Float = 1f, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * textScale),
        LocalTextScale provides textScale,
    ) {
        ThemeBody(content)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ThemeBody(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Accent,
            onPrimary = Color.Black,
            background = Palette.Black,
            surface = Palette.Surface,
            onSurface = Color.White,
            onBackground = Color.White,
        ),
        typography = AppTypography,
        content = {
            // Material 3 supplies the text fields, which TV Material does not have.
            androidx.compose.material3.MaterialTheme(
                colorScheme = androidx.compose.material3.darkColorScheme(
                    // A focused text field is outlined in white, as every other focused control is.
                    primary = Color.White,
                    background = Palette.Black,
                    surface = Palette.Surface,
                ),
                typography = AppM3Typography,
                content = content,
            )
        },
    )
}
