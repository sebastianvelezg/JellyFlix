package app.jellyflix.tv.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalContext
import app.jellyflix.tv.data.settingsMatches
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.PinTask
import app.jellyflix.tv.R
import app.jellyflix.tv.data.ACCENTS
import app.jellyflix.tv.data.CANVASES
import app.jellyflix.tv.data.AudioFormat
import app.jellyflix.tv.data.EqPreset
import app.jellyflix.tv.data.FrameRateMode
import app.jellyflix.tv.data.SkipAction
import app.jellyflix.tv.data.HomeRow
import app.jellyflix.tv.data.MenuItem
import app.jellyflix.tv.data.MenuLayout
import app.jellyflix.tv.data.NavStyle
import app.jellyflix.tv.data.PosterSize
import app.jellyflix.tv.data.accentColor
import app.jellyflix.tv.data.PluginCard
import app.jellyflix.tv.data.QualityLimit
import app.jellyflix.tv.data.NextUpWindow
import app.jellyflix.tv.data.StillWatching
import app.jellyflix.tv.data.ScreenMargin
import app.jellyflix.tv.data.ScreensaverDelay
import app.jellyflix.tv.data.ScreensaverRating
import app.jellyflix.tv.data.ScreensaverSource
import app.jellyflix.tv.data.ServerTask
import app.jellyflix.tv.data.SubtitleBackground
import app.jellyflix.tv.data.SubtitleColor
import app.jellyflix.tv.data.SubtitlePosition
import app.jellyflix.tv.data.SubtitleSize
import app.jellyflix.tv.data.TextSize
import app.jellyflix.tv.data.TvSettings
import coil3.SingletonImageLoader
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

/**
 * The open section's place in the list: where Left from a setting as wide as the page goes. Left alone, the remote would go to a choice
 * of the setting above or below that happens to start a little further left.
 */
private val LocalSectionEntry = compositionLocalOf<FocusRequester?> { null }

private enum class SettingsTab(val label: Int, val icon: Int) {
    Playback(R.string.settings_tab_playback, R.drawable.ic_play),
    Subtitles(R.string.settings_tab_subtitles, R.drawable.ic_subtitles),
    Display(R.string.settings_tab_display, R.drawable.ic_display),
    Appearance(R.string.settings_tab_appearance, R.drawable.ic_palette),
    Plugins(R.string.settings_tab_plugins, R.drawable.ic_extension),
    Modules(R.string.settings_tab_modules, R.drawable.ic_nav_modules),
    Account(R.string.settings_tab_account, R.drawable.ic_group),
}

/**
 * Settings as on the TV's own settings: the sections in a list on the left, the open one on the right. Moving along the list
 * shows each section; Right goes into it, and Back from inside comes out to the list again.
 */
@Composable
fun SettingsScreen(vm: AppViewModel) {
    var tab by remember { mutableStateOf(SettingsTab.Playback) }
    // The first control of the open section: where Right from the list goes.
    val firstControl = remember { FocusRequester() }
    var finding by remember { mutableStateOf(false) }
    val sections = remember { SettingsTab.entries.associateWith { FocusRequester() } }
    val findEntry = remember { FocusRequester() }
    var inside by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Back from a setting returns to the section it is in (or to Search), not straight out of Settings.
    BackHandler(enabled = inside) { runCatching { (if (finding) findEntry else sections.getValue(tab)).requestFocus() } }

    Row(
        modifier = Modifier.fillMaxSize().padding(start = 48.dp, end = 48.dp, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(Space.XXL),
    ) {
        Column(Modifier.width(220.dp).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Space.XS)) {
            SettingsTab.entries.forEach { entry ->
                SectionItem(
                    stringResource(entry.label),
                    entry.icon,
                    selected = !finding && tab == entry,
                    // Moving onto a section shows it; OK goes into it.
                    onFocus = { finding = false; tab = entry },
                    onClick = { scope.launch { firstControl.requestFocusSoon() } },
                    modifier = Modifier
                        .focusRequester(sections.getValue(entry))
                        .focusProperties { right = firstControl }
                        .then(if (tab == entry) Modifier.focusRequester(vm.contentEntry) else Modifier),
                )
            }
            // Search opens only on OK: it puts the remote in its own box, which must not happen while just passing by.
            SectionItem(
                stringResource(R.string.settings_search),
                R.drawable.ic_nav_search,
                selected = finding,
                onClick = { finding = true },
                modifier = Modifier.padding(top = 12.dp).focusRequester(findEntry),
            )
        }
        Box(Modifier.weight(1f).fillMaxHeight().onFocusChanged { inside = it.hasFocus }) {
            if (finding) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.L)) {
                    SettingsFinder(onPick = { picked -> tab = picked; finding = false; scope.launch { firstControl.requestFocusSoon() } })
                }
            } else CompositionLocalProvider(LocalSectionEntry provides sections.getValue(tab)) { when (tab) {
                SettingsTab.Playback -> PlaybackTab(vm, firstControl)
                SettingsTab.Subtitles -> SubtitlesTab(vm, firstControl)
                SettingsTab.Display -> DisplayTab(vm, firstControl)
                SettingsTab.Appearance -> AppearanceTab(vm, firstControl)
                SettingsTab.Plugins -> PluginsTab(vm, firstControl)
                SettingsTab.Modules -> ModulesTab(vm, firstControl)
                SettingsTab.Account -> AccountTab(vm, firstControl)
            } }
        }
    }
}

/** One section in the list: its picture and name, the open one marked with a soft fill while the remote is elsewhere. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SectionItem(label: String, icon: Int, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, onFocus: () -> Unit = {}) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(48.dp).onFocusChanged { if (it.isFocused) onFocus() },
        shape = ClickableSurfaceDefaults.shape(Corners.Small),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Palette.Surface3 else Color.Transparent,
            contentColor = if (selected) Color.White else Palette.TextSoft,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
            androidx.tv.material3.Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(22.dp))
            Text(label, fontSize = TypeSize.Body, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A setting the search can find: the tab it is in, its label, and other words people look for it by (null: its name says it all). */
private class Findable(val tab: SettingsTab, val label: Int, val words: Int? = null)

/** What the search of Settings can find. */
private val SETTINGS_INDEX: List<Findable> = listOf(
    Findable(SettingsTab.Playback, R.string.settings_autoplay_next, R.string.settings_words_series),
    Findable(SettingsTab.Playback, R.string.settings_still, R.string.settings_words_series),
    Findable(SettingsTab.Playback, R.string.settings_skip_intro),
    Findable(SettingsTab.Playback, R.string.settings_skip_recap),
    Findable(SettingsTab.Playback, R.string.settings_skip_credits),
    Findable(SettingsTab.Playback, R.string.settings_skip_preview),
    Findable(SettingsTab.Playback, R.string.settings_next_up, R.string.settings_words_series),
    Findable(SettingsTab.Playback, R.string.settings_quality, R.string.settings_words_picture),
    Findable(SettingsTab.Playback, R.string.settings_direct_only, R.string.settings_words_picture),
    Findable(SettingsTab.Playback, R.string.settings_eq, R.string.settings_words_sound),
    Findable(SettingsTab.Playback, R.string.settings_leveling, R.string.settings_words_sound),
    Findable(SettingsTab.Playback, R.string.settings_convert_audio, R.string.settings_words_sound),
    Findable(SettingsTab.Playback, R.string.settings_frame_rate, R.string.settings_words_picture),
    Findable(SettingsTab.Subtitles, R.string.settings_sub_size, R.string.settings_words_size),
    Findable(SettingsTab.Subtitles, R.string.settings_sub_color),
    Findable(SettingsTab.Subtitles, R.string.settings_sub_background),
    Findable(SettingsTab.Subtitles, R.string.settings_sub_position),
    Findable(SettingsTab.Subtitles, R.string.settings_sub_styled),
    Findable(SettingsTab.Display, R.string.settings_text_size, R.string.settings_words_size),
    Findable(SettingsTab.Display, R.string.settings_margin, R.string.settings_words_edge),
    Findable(SettingsTab.Display, R.string.settings_screensaver),
    Findable(SettingsTab.Display, R.string.settings_screensaver_source),
    Findable(SettingsTab.Display, R.string.settings_screensaver_rating),
    Findable(SettingsTab.Appearance, R.string.appearance_card_titles),
    Findable(SettingsTab.Appearance, R.string.appearance_top_menu, R.string.settings_words_menu),
    Findable(SettingsTab.Appearance, R.string.appearance_home),
    Findable(SettingsTab.Appearance, R.string.sync_title),
    Findable(SettingsTab.Appearance, R.string.backup_title),
    Findable(SettingsTab.Account, R.string.settings_profiles),
    Findable(SettingsTab.Account, R.string.settings_set_pin, R.string.settings_words_lock),
    Findable(SettingsTab.Account, R.string.kids_title, R.string.settings_words_lock),
    Findable(SettingsTab.Account, R.string.settings_ask_who),
    Findable(SettingsTab.Account, R.string.settings_hidden_open),
    Findable(SettingsTab.Account, R.string.stats_open),
    Findable(SettingsTab.Account, R.string.settings_storage),
)

/** A box to type what you look for in Settings, and the settings it matches; choosing one opens its tab. */
@Composable
private fun SettingsFinder(onPick: (SettingsTab) -> Unit) {
    val labels = SETTINGS_INDEX.map { stringResource(it.label) }
    var text by remember { mutableStateOf("") }
    val found = settingsMatches(text, labels, SETTINGS_INDEX.map { stringResource(it.tab.label) + " " + it.words?.let { words -> stringResource(words) }.orEmpty() })
    val entry = remember { FocusRequester() }
    LaunchedEffect(Unit) { entry.requestFocusSoon() }
    TvField(
        value = text,
        onValueChange = { text = it },
        label = stringResource(R.string.settings_search),
        showLabel = false,
        icon = R.drawable.ic_nav_search,
        modifier = Modifier.fillMaxWidth().focusRequester(entry),
    )
    if (found.isEmpty()) Text(stringResource(if (text.isBlank()) R.string.settings_search_hint else R.string.settings_search_none), fontSize = TypeSize.Body, color = Palette.TextDim)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(Space.Hair), contentPadding = PaddingValues(bottom = Space.XXXL)) {
        items(found.size) { i ->
            val tab = SETTINGS_INDEX[found[i]].tab
            PanelRow(labels[found[i]], note = stringResource(tab.label), icon = tab.icon, onClick = { onPick(tab) })
        }
    }
}

@Composable
private fun TabBody(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.XXXL),
        verticalArrangement = Arrangement.spacedBy(Space.M),
    ) { content() }
}

@Composable
private fun PlaybackTab(vm: AppViewModel, first: FocusRequester) {
    val s = vm.settings
    TabBody {
        Toggle(stringResource(R.string.settings_autoplay_next), vm.autoplayNext, Modifier.focusRequester(first)) { vm.updateAutoplayNext(!vm.autoplayNext) }
        Choice(
            title = stringResource(R.string.settings_still),
            options = StillWatching.entries.map { if (it.count == 0) stringResource(R.string.still_off) else stringResource(R.string.still_after, it.count) },
            selected = s.stillWatching.ordinal,
            onSelect = { i -> vm.updateSettings { it.copy(stillWatching = StillWatching.entries[i]) } },
            note = stringResource(R.string.settings_still_note),
        )
        SkipChoice(R.string.settings_skip_intro, s.skipIntro) { v -> vm.updateSettings { it.copy(skipIntro = v) } }
        SkipChoice(R.string.settings_skip_recap, s.skipRecap) { v -> vm.updateSettings { it.copy(skipRecap = v) } }
        SkipChoice(R.string.settings_skip_credits, s.skipOutro) { v -> vm.updateSettings { it.copy(skipOutro = v) } }
        SkipChoice(R.string.settings_skip_preview, s.skipPreview) { v -> vm.updateSettings { it.copy(skipPreview = v) } }
        Note(stringResource(R.string.settings_skip_note))
        Choice(
            title = stringResource(R.string.settings_next_up),
            options = NextUpWindow.entries.map { stringResource(it.label) },
            selected = s.nextUp.ordinal,
            onSelect = { i -> vm.updateSettings { it.copy(nextUp = NextUpWindow.entries[i]) } },
            note = stringResource(R.string.settings_next_up_note),
        )

        Choice(
            title = stringResource(R.string.settings_quality),
            options = QualityLimit.entries.map { it.mbps?.let { mbps -> stringResource(R.string.settings_mbps, mbps) } ?: stringResource(R.string.settings_quality_auto) },
            selected = s.quality.ordinal,
            onSelect = { i -> vm.updateSettings { it.copy(quality = QualityLimit.entries[i]) } },
            note = stringResource(R.string.settings_quality_note),
        )
        Toggle(stringResource(R.string.settings_direct_only), s.directOnly) { vm.updateSettings { it.copy(directOnly = !it.directOnly) } }
        Note(stringResource(R.string.settings_direct_only_note))

        Choice(
            title = stringResource(R.string.settings_eq),
            options = EqPreset.entries.map { stringResource(it.label) },
            selected = s.eq.ordinal,
            onSelect = { i -> vm.updateSettings { it.copy(eq = EqPreset.entries[i]) } },
            note = stringResource(R.string.settings_eq_note),
        )
        Toggle(stringResource(R.string.settings_leveling), s.volumeLeveling) { vm.updateSettings { it.copy(volumeLeveling = !it.volumeLeveling) } }
        Note(stringResource(R.string.settings_leveling_note))

        Text(stringResource(R.string.settings_convert_audio), fontSize = TypeSize.Body, color = Color.White, modifier = Modifier.padding(top = 6.dp))
        AudioFormat.entries.forEach { format ->
            Toggle(stringResource(format.label), format in s.convertAudio) {
                vm.updateSettings { it.copy(convertAudio = if (format in it.convertAudio) it.convertAudio - format else it.convertAudio + format) }
            }
        }
        Note(stringResource(R.string.settings_convert_audio_note))

        Choice(
            title = stringResource(R.string.settings_frame_rate),
            options = FrameRateMode.entries.map { stringResource(it.label) },
            selected = s.frameRate.ordinal,
            onSelect = { i -> vm.updateSettings { it.copy(frameRate = FrameRateMode.entries[i]) } },
            note = stringResource(R.string.settings_frame_rate_note),
        )
    }
}

/** What to do in one kind of skippable stretch: show a button, skip by itself, or do nothing. */
@Composable
private fun SkipChoice(@androidx.annotation.StringRes title: Int, current: SkipAction, onSelect: (SkipAction) -> Unit) {
    Choice(
        title = stringResource(title),
        options = SkipAction.entries.map { stringResource(it.label) },
        selected = current.ordinal,
        onSelect = { i -> onSelect(SkipAction.entries[i]) },
    )
}

@Composable
private fun SubtitlesTab(vm: AppViewModel, first: FocusRequester) {
    val s = vm.settings
    TabBody {
        SubtitleSample(s)
        Choice(
            title = stringResource(R.string.settings_sub_size),
            options = SubtitleSize.entries.map { stringResource(it.label) },
            selected = s.subtitleSize.ordinal,
            onSelect = { i -> vm.updateSettings { it.copy(subtitleSize = SubtitleSize.entries[i]) } },
            entry = first,
        )
        Choice(
            title = stringResource(R.string.settings_sub_color),
            options = SubtitleColor.entries.map { stringResource(it.label) },
            selected = s.subtitleColor.ordinal,
            onSelect = { i -> vm.updateSettings { it.copy(subtitleColor = SubtitleColor.entries[i]) } },
        )
        Choice(
            title = stringResource(R.string.settings_sub_background),
            options = SubtitleBackground.entries.map { stringResource(it.label) },
            selected = s.subtitleBackground.ordinal,
            onSelect = { i -> vm.updateSettings { it.copy(subtitleBackground = SubtitleBackground.entries[i]) } },
        )
        Choice(
            title = stringResource(R.string.settings_sub_position),
            options = SubtitlePosition.entries.map { stringResource(it.label) },
            selected = s.subtitlePosition.ordinal,
            onSelect = { i -> vm.updateSettings { it.copy(subtitlePosition = SubtitlePosition.entries[i]) } },
            note = stringResource(R.string.settings_sub_note),
        )
        Toggle(stringResource(R.string.settings_sub_styled), s.styledSubtitles) { vm.updateSettings { it.copy(styledSubtitles = !it.styledSubtitles) } }
        Note(stringResource(R.string.settings_sub_styled_note))
    }
}

/** A line of sample text over a dim picture, drawn the way the player draws subtitles, so a choice can be judged before playing. */
@Composable
private fun SubtitleSample(s: TvSettings) {
    val density = LocalDensity.current
    val screenHeight = LocalConfiguration.current.screenHeightDp
    // The player sizes subtitles as a share of the picture's height; the sample is a strip, so it uses the screen's height.
    val size = with(density) { (s.subtitleSize.fraction * screenHeight).dp.toSp() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(Corners.Card)
            .background(Brush.verticalGradient(listOf(Color(0xFF3A4A66), Color(0xFF1B2433)))),
        contentAlignment = if (s.subtitlePosition == SubtitlePosition.High) Alignment.Center else Alignment.BottomCenter,
    ) {
        Text(
            stringResource(R.string.settings_sub_sample),
            modifier = Modifier
                .padding(bottom = if (s.subtitlePosition == SubtitlePosition.High) 0.dp else 10.dp)
                .then(if (s.subtitleBackground == SubtitleBackground.Box) Modifier.background(Palette.ScrimStrong).padding(horizontal = 8.dp, vertical = 2.dp) else Modifier),
            style = TextStyle(
                color = Color(s.subtitleColor.argb),
                fontSize = size,
                shadow = if (s.subtitleBackground == SubtitleBackground.Shadow) Shadow(Color.Black, Offset(3f, 3f), 6f) else null,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DisplayTab(vm: AppViewModel, first: FocusRequester) {
    val s = vm.settings
    TabBody {
        Choice(
            title = stringResource(R.string.settings_text_size),
            options = TextSize.entries.map { stringResource(it.label) },
            selected = s.textSize.ordinal,
            onSelect = { i -> vm.updateSettings { it.copy(textSize = TextSize.entries[i]) } },
            entry = first,
        )
        Choice(
            title = stringResource(R.string.settings_margin),
            options = ScreenMargin.entries.map { stringResource(it.label) },
            selected = s.margin.ordinal,
            onSelect = { i -> vm.updateSettings { it.copy(margin = ScreenMargin.entries[i]) } },
            note = stringResource(R.string.settings_margin_note),
        )
        Choice(
            title = stringResource(R.string.settings_screensaver),
            options = ScreensaverDelay.entries.map { stringResource(it.label) },
            selected = s.screensaver.ordinal,
            onSelect = { i -> vm.updateSettings { it.copy(screensaver = ScreensaverDelay.entries[i]) } },
            note = stringResource(R.string.settings_screensaver_note),
        )
        if (s.screensaver != ScreensaverDelay.Off) {
            Choice(
                title = stringResource(R.string.settings_screensaver_source),
                options = ScreensaverSource.entries.map { stringResource(it.label) },
                selected = s.screensaverSource.ordinal,
                onSelect = { i -> vm.updateSettings { it.copy(screensaverSource = ScreensaverSource.entries[i]) } },
            )
            Choice(
                title = stringResource(R.string.settings_screensaver_rating),
                options = ScreensaverRating.entries.map { stringResource(it.label) },
                selected = s.screensaverRating.ordinal,
                onSelect = { i -> vm.updateSettings { it.copy(screensaverRating = ScreensaverRating.entries[i]) } },
                note = stringResource(R.string.settings_screensaver_rating_note),
            )
        }
        if (vm.capabilities.isNotEmpty()) {
            SectionTitle(stringResource(R.string.settings_this_tv), Modifier.padding(top = 12.dp), inset = false)
            vm.capabilities.forEach { Text(it, fontSize = TypeSize.Small, color = Palette.TextDim) }
        }
    }
}

private fun hexColor(hex: String): Color = Color((0xFF000000 or hex.substring(1).toLong(16)).toInt())

/**
 * The look: background, accent, poster size, and the Home (banner, rows on or off and in what order). Every choice is used and saved
 * at once; the last part keeps the look on the server, only when a button is pressed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceTab(vm: AppViewModel, first: FocusRequester) {
    val look = vm.appearance
    TabBody {
        Text(stringResource(R.string.appearance_background), fontSize = TypeSize.Body, color = Color.White)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.M), verticalArrangement = Arrangement.spacedBy(Space.M)) {
            CANVASES.forEach { canvas ->
                val on = look.theme.canvas == canvas.id
                SwatchPill(
                    stringResource(canvas.label),
                    hexColor(canvas.surface3),
                    selected = on,
                    onClick = { vm.chooseCanvas(canvas.id) },
                    modifier = if (on) Modifier.focusRequester(first) else Modifier,
                )
            }
        }
        Text(stringResource(R.string.appearance_accent), fontSize = TypeSize.Body, color = Color.White, modifier = Modifier.padding(top = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.M), verticalArrangement = Arrangement.spacedBy(Space.M)) {
            ACCENTS.forEach { accent ->
                SwatchPill(
                    stringResource(accent.label),
                    hexColor(accent.color),
                    selected = accentColor(look.theme.accent) == accent.color,
                    onClick = { vm.chooseAccent(accent.id) },
                )
            }
        }
        Choice(
            stringResource(R.string.appearance_posters),
            PosterSize.entries.map { stringResource(it.label) },
            look.posters.ordinal,
            { vm.choosePosters(PosterSize.entries[it]) },
            note = stringResource(R.string.appearance_posters_note),
        )
        Toggle(stringResource(R.string.appearance_card_titles), look.cardTitles) { vm.chooseCardTitles(!look.cardTitles) }
        Note(stringResource(R.string.appearance_card_titles_note))
        Choice(
            stringResource(R.string.appearance_menu_place),
            app.jellyflix.tv.data.MenuPlace.entries.map { stringResource(it.label) },
            look.place.ordinal,
            { vm.chooseMenuPlace(app.jellyflix.tv.data.MenuPlace.entries[it]) },
            note = stringResource(R.string.appearance_menu_place_note),
        )
        // What the buttons show only matters for the bar at the top; the side menu always has icons, and names while it is open.
        if (look.place == app.jellyflix.tv.data.MenuPlace.Top) Choice(
            stringResource(R.string.appearance_menu),
            NavStyle.entries.map { stringResource(it.label) },
            look.nav.ordinal,
            { vm.chooseNav(NavStyle.entries[it]) },
            note = stringResource(R.string.appearance_menu_note),
        )

        SectionTitle(stringResource(R.string.appearance_top_menu), Modifier.padding(top = 12.dp), inset = false)
        Note(stringResource(R.string.appearance_top_menu_note))
        look.menu.order.forEach { item ->
            key(item) {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.M), verticalAlignment = Alignment.CenterVertically) {
                    if (item == MenuItem.Home) {
                        Text(stringResource(item.label), fontSize = TypeSize.Body, color = Palette.TextDim, modifier = Modifier.weight(1f).padding(horizontal = 20.dp))
                    } else {
                        Toggle(stringResource(item.label), item !in look.menu.hidden, Modifier.weight(1f)) { vm.updateMenu { it.toggled(item) } }
                    }
                    TvIconButton(R.drawable.ic_chevron_up, stringResource(R.string.appearance_up), onClick = { vm.updateMenu { it.moved(item, -1) } })
                    TvIconButton(R.drawable.ic_chevron_down, stringResource(R.string.appearance_down), onClick = { vm.updateMenu { it.moved(item, 1) } })
                }
            }
        }
        TvButton(stringResource(R.string.appearance_restore_menu), onClick = { vm.updateMenu { MenuLayout() } })

        SectionTitle(stringResource(R.string.appearance_home), Modifier.padding(top = 12.dp), inset = false)
        Toggle(stringResource(R.string.appearance_banner), look.home.banner) { vm.updateHome { it.copy(banner = !it.banner) } }
        Toggle(stringResource(R.string.appearance_merge_continue), look.home.mergeContinue) { vm.updateHome { it.copy(mergeContinue = !it.mergeContinue) } }
        Note(stringResource(R.string.appearance_rows_note))
        look.home.order.forEach { row ->
            key(row) {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.M), verticalAlignment = Alignment.CenterVertically) {
                    Toggle(stringResource(row.label), row !in look.home.hidden, Modifier.weight(1f)) { vm.updateHome { it.toggled(row) } }
                    TvIconButton(R.drawable.ic_chevron_up, stringResource(R.string.appearance_up), onClick = { vm.updateHome { it.moved(row, -1) } })
                    TvIconButton(R.drawable.ic_chevron_down, stringResource(R.string.appearance_down), onClick = { vm.updateHome { it.moved(row, 1) } })
                }
            }
        }
        TvButton(stringResource(R.string.appearance_restore_order), onClick = { vm.updateHome { it.copy(order = HomeRow.entries) } })
        if (look.home.pinned.isNotEmpty()) {
            TvButton(stringResource(R.string.appearance_unpin_all, look.home.pinned.size), onClick = { vm.updateHome { it.copy(pinned = emptyList()) } })
        }

        SectionTitle(stringResource(R.string.sync_title), Modifier.padding(top = 12.dp), inset = false)
        Note(stringResource(R.string.sync_note))
        val sync = vm.prefsSync.status
        Toggle(stringResource(R.string.sync_toggle), sync.enabled) { if (sync.enabled) vm.prefsSync.stop() else vm.prefsSync.start() }
        if (sync.enabled) {
            val report = sync.report
            Note(
                when {
                    sync.busy -> stringResource(R.string.sync_busy)
                    report?.error != null -> stringResource(R.string.sync_error)
                    report != null -> stringResource(R.string.sync_last, java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(report.at)))
                    else -> stringResource(R.string.sync_never)
                },
            )
            TvButton(stringResource(R.string.sync_now), onClick = vm.prefsSync::now)
        }

        SectionTitle(stringResource(R.string.backup_title), Modifier.padding(top = 12.dp), inset = false)
        Note(stringResource(R.string.backup_note))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.M)) {
            TvButton(stringResource(R.string.backup_save), onClick = vm::saveLookOnServer)
            TvButton(stringResource(R.string.backup_load), onClick = vm::loadLookFromServer)
        }
    }
}

/** A choice of colour: a dot of it and its name, the chosen one marked. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SwatchPill(label: String, color: Color, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Palette.Accent.copy(alpha = 0.28f) else Palette.Surface3,
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(color).border(1.dp, Color(0x66FFFFFF), CircleShape))
            Text(label, fontSize = TypeSize.Body)
        }
    }
}

@Composable
private fun PluginsTab(vm: AppViewModel, first: FocusRequester) {
    val report = vm.plugins
    // Look when the tab opens, and keep looking every few seconds while a task of a plugin is running.
    LaunchedEffect(Unit) {
        vm.refreshPlugins()
        while (true) {
            delay(5_000)
            if (vm.plugins?.anyRunning == true) vm.refreshPlugins()
        }
    }
    TabBody {
        Surface(
            onClick = { vm.refreshPlugins() },
            modifier = Modifier.fillMaxWidth().focusRequester(first),
            shape = ClickableSurfaceDefaults.shape(Corners.Card),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Palette.Surface2,
                contentColor = Palette.TextDim,
                focusedContainerColor = Palette.Surface4,
                focusedContentColor = Color.White,
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
        ) {
            Text(
                stringResource(R.string.plugins_intro) + "   ·   " + stringResource(R.string.plugins_refresh),
                fontSize = TypeSize.Small,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
        when {
            report == null && vm.pluginsFailed -> Note(stringResource(R.string.plugins_failed))
            report == null -> Note(stringResource(R.string.plugins_loading))
            !report.admin -> Note(stringResource(R.string.plugins_admin_only))
            else -> {
                report.cards.forEach { PluginCardView(it) }
                if (report.others.isNotEmpty()) {
                    SectionTitle(stringResource(R.string.plugins_other), Modifier.padding(top = 8.dp), inset = false)
                    Text(report.others.joinToString("  ·  "), fontSize = TypeSize.Small, color = Palette.TextDim, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PluginCardView(card: PluginCard) {
    // Focusable only so the remote can scroll down the list; there is nothing to press.
    Surface(
        onClick = {},
        modifier = Modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(Corners.Card),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Palette.Surface2,
            contentColor = Color.White,
            focusedContainerColor = Palette.Surface4,
            focusedContentColor = Color.White,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(Space.XS)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                Text(card.kind.title, fontSize = TypeSize.Lead, fontWeight = FontWeight.SemiBold)
                val plugin = card.plugin
                Chip(
                    if (plugin == null) stringResource(R.string.plugins_not_installed)
                    else "${plugin.version} · " + if (plugin.status == "Active") stringResource(R.string.plugins_active) else plugin.status,
                )
            }
            Text(stringResource(card.kind.gives), fontSize = TypeSize.Small, color = Palette.TextDim)
            if (card.plugin != null) {
                if (card.tasks.isEmpty()) Text(stringResource(R.string.plugins_no_tasks), fontSize = TypeSize.Small, color = Palette.TextDim)
                card.tasks.forEach { TaskLine(it) }
            }
        }
    }
}

@Composable
private fun TaskLine(task: ServerTask) {
    val state = when {
        task.running -> stringResource(R.string.plugins_running, (task.progress ?: 0.0).toInt())
        task.lastResult != null && task.lastEndMs != null -> stringResource(
            R.string.plugins_last,
            when (task.lastResult) {
                "Completed" -> stringResource(R.string.result_completed)
                "Failed" -> stringResource(R.string.result_failed)
                "Cancelled" -> stringResource(R.string.result_cancelled)
                else -> task.lastResult.lowercase()
            },
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(task.lastEndMs)),
        )
        else -> stringResource(R.string.plugins_never)
    }
    Column(Modifier.padding(top = 6.dp)) {
        Text(task.name, fontSize = TypeSize.Body, color = Palette.TextSoft)
        Text(state, fontSize = TypeSize.Small, color = if (task.running) Palette.Accent else Palette.TextDim)
        if (task.running) {
            Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(4.dp).background(Palette.Line)) {
                Box(Modifier.fillMaxWidth(((task.progress ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)).height(4.dp).background(Palette.Accent))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountTab(vm: AppViewModel, first: FocusRequester) {
    val context = LocalContext.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
    var confirmSignOut by remember { mutableStateOf(false) }
    TabBody {
        Text(stringResource(R.string.settings_account, vm.userName), fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, color = Color.White)
        Text(stringResource(R.string.settings_server, vm.serverUrl), fontSize = TypeSize.Body, color = Palette.TextDim)

        // Accounts of this TV: switch, add, a PIN for this one, and forgetting it (twice: the remote's OK is easy to press by accident).
        SectionTitle(stringResource(R.string.settings_profiles), Modifier.padding(top = 14.dp), inset = false)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.M)) {
            TvButton(stringResource(R.string.settings_switch_profile), onClick = vm::requestSwitchProfile, modifier = Modifier.focusRequester(first))
            if (vm.profiles.canAdd) TvButton(stringResource(R.string.settings_add_account), onClick = vm::addAccount)
        }
        val mine = vm.profiles.active
        Row(horizontalArrangement = Arrangement.spacedBy(Space.M), modifier = Modifier.padding(top = 8.dp)) {
            if (mine?.hasPin == true) {
                TvButton(stringResource(R.string.settings_change_pin), onClick = { vm.startPinTask(PinTask.Change) })
                if (!vm.kids.on) TvButton(stringResource(R.string.settings_remove_pin), onClick = { vm.startPinTask(PinTask.Remove) })
            } else {
                TvButton(stringResource(R.string.settings_set_pin), onClick = { vm.startPinTask(PinTask.Create) })
            }
        }
        Note(stringResource(R.string.pin_note))

        // Kids mode: this account shows nothing above a chosen age rating, and a PIN is needed to turn it off.
        SectionTitle(stringResource(R.string.kids_title), Modifier.padding(top = 14.dp), inset = false)
        LaunchedEffect(Unit) { vm.kids.loadChoices() }
        val kidsOn = vm.kids.rating
        if (kidsOn == null) {
            if (vm.kids.choices.isNotEmpty()) {
                Text(stringResource(R.string.kids_pick), fontSize = TypeSize.Small, color = Palette.TextDim)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.M), verticalArrangement = Arrangement.spacedBy(Space.S)) {
                    vm.kids.choices.forEach { rating -> TvButton(rating, onClick = { vm.kids.turnOn(rating) }) }
                }
            }
        } else {
            Text(stringResource(R.string.kids_on, kidsOn), fontSize = TypeSize.Body, color = Color.White)
            TvButton(stringResource(R.string.kids_turn_off), onClick = { vm.startPinTask(PinTask.KidsOff) })
        }
        vm.kids.error?.let { Text(stringResource(it), fontSize = TypeSize.Small, color = Palette.TextDim) }
        Note(stringResource(R.string.kids_note))
        if (vm.profiles.profiles.size >= 2) {
            Toggle(stringResource(R.string.settings_ask_who), vm.askWhoAtStart, Modifier) { vm.updateAskWhoAtStart(!vm.askWhoAtStart) }
        }
        TvButton(stringResource(R.string.stats_open), onClick = vm::openStats, modifier = Modifier.padding(top = 18.dp))
        Text(stringResource(R.string.stats_open_note), fontSize = TypeSize.Small, color = Palette.TextDim)

        TvButton(stringResource(R.string.settings_hidden_open), onClick = vm::openHiddenList, modifier = Modifier.padding(top = 18.dp))
        Text(stringResource(R.string.settings_hidden_note), fontSize = TypeSize.Small, color = Palette.TextDim)

        SectionTitle(stringResource(R.string.settings_storage), Modifier.padding(top = 18.dp), inset = false)
        val cleared = stringResource(R.string.settings_cache_cleared)
        TvButton(
            stringResource(R.string.settings_clear_cache),
            onClick = {
                val loader = SingletonImageLoader.get(context)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
                Toast.makeText(context, cleared, Toast.LENGTH_SHORT).show()
            },
        )

        var showReport by remember { mutableStateOf(false) }
        TvButton(stringResource(R.string.settings_diagnostics), onClick = { showReport = true }, modifier = Modifier.padding(top = 18.dp))
        Text(stringResource(R.string.settings_diagnostics_note), fontSize = TypeSize.Small, color = Palette.TextDim)
        if (showReport) DiagnosticsDialog(vm) { showReport = false }

        // Last, away from the rest: it is the one button here that takes something away.
        TvButton(
            stringResource(if (confirmSignOut) R.string.settings_sign_out_confirm else R.string.settings_sign_out),
            onClick = { if (confirmSignOut) vm.signOut() else confirmSignOut = true },
            modifier = Modifier.padding(top = 18.dp).onFocusChanged { if (!it.hasFocus) confirmSignOut = false },
            style = if (confirmSignOut) ButtonStyle.Primary else ButtonStyle.Secondary,
        )

        Text(
            stringResource(R.string.settings_about, version),
            color = Palette.TextDim,
            fontSize = TypeSize.Small,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

/**
 * A title, the choices as a row of buttons (the current one marked), and an optional explanation underneath.
 * Left and right stop at the ends of the row (they would jump to a tab); [entry] marks the choice that is on as where the tab's Down goes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choice(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit, note: String? = null, entry: FocusRequester? = null) {
    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(Space.XS)) {
        Text(title, fontSize = TypeSize.Body, fontWeight = FontWeight.Medium, color = Color.White)
        FlowRow(Modifier.offset(x = (-18).dp), horizontalArrangement = Arrangement.spacedBy(Space.Hair), verticalArrangement = Arrangement.spacedBy(Space.Hair)) {
            options.forEachIndexed { i, label ->
                ChoiceTab(
                    label,
                    onClick = { onSelect(i) },
                    selected = i == selected,
                    modifier = Modifier
                        .focusProperties { if (i == options.lastIndex) right = FocusRequester.Cancel }
                        .then(if (entry != null && i == selected) Modifier.focusRequester(entry) else Modifier),
                )
            }
        }
        note?.let { Note(it) }
    }
}

@Composable
private fun Note(text: String) {
    Text(text, fontSize = TypeSize.Small, color = Palette.TextDim, modifier = Modifier.widthIn(max = 720.dp))
}

/** A switch the remote's OK flips: the label on the left, its state on the right. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun Toggle(label: String, on: Boolean, modifier: Modifier = Modifier, onToggle: () -> Unit) {
    val section = LocalSectionEntry.current
    Surface(
        onClick = onToggle,
        modifier = modifier.focusProperties { section?.let { left = it } }.fillMaxWidth().heightIn(min = 64.dp),
        shape = ClickableSurfaceDefaults.shape(Corners.Card),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Palette.Surface2,
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        Row(
            Modifier.heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.L),
        ) {
            Text(label, fontSize = TypeSize.Body, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(if (on) R.string.settings_on else R.string.settings_off),
                fontSize = TypeSize.Small,
                fontWeight = FontWeight.SemiBold,
                color = if (on) Palette.AccentInk else Palette.TextDim,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (on) Palette.Accent else Palette.Surface4)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }
    }
}
