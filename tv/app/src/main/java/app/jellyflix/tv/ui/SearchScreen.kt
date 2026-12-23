package app.jellyflix.tv.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.tv.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.R
import app.jellyflix.tv.data.MediaItem
import org.jellyfin.sdk.model.api.BaseItemKind

/** One search box and the results in rows: movies and series, collections, albums and artists. */
@Composable
fun SearchScreen(vm: AppViewModel) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    val voiceIntent = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    }
    val voiceAvailable = remember { voiceIntent.resolveActivity(context.packageManager) != null }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
        if (result.resultCode == Activity.RESULT_OK && heard.isNotEmpty()) vm.search(heard)
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Space.L)) {
        // The box: a quiet field with the search mark in front and, on a TV that can listen, the microphone inside it on the right.
        var editing by remember { mutableStateOf(false) }
        // From the box to the first thing found, and not to the one that happens to be under the middle of the box.
        val found = remember { FocusRequester() }
        fun toResults(): Boolean {
            keyboard?.hide()
            return runCatching { found.requestFocus() }.getOrDefault(false) || focusManager.moveFocus(FocusDirection.Down)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 48.dp)
                .height(64.dp)
                .clip(Corners.Panel)
                .background(if (editing) Palette.Surface4 else Palette.Surface3)
                .border(2.dp, if (editing) Color.White else Color.Transparent, Corners.Panel)
                .padding(start = 22.dp, end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(Space.L),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_nav_search), contentDescription = null, tint = Palette.TextSoft, modifier = Modifier.size(24.dp))
            BasicTextField(
                value = vm.query,
                onValueChange = vm::search,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = TypeSize.Lead),
                cursorBrush = SolidColor(Palette.Accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                // The keyboard's Search key closes it (it covers half of the results) and moves on to the results.
                keyboardActions = KeyboardActions(onSearch = {
                    toResults()
                }),
                decorationBox = { field ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (vm.query.isEmpty()) Text(stringResource(R.string.search_hint), fontSize = TypeSize.Lead, color = Palette.TextDim, maxLines = 1)
                        field()
                    }
                },
                modifier = Modifier.weight(1f).focusRequester(vm.contentEntry)
                    // While a page closes, the result it was opened from takes the remote back; passing over the field would open the keyboard.
                    .focusProperties { canFocus = vm.cardToRestore == null }
                    .onFocusChanged { editing = it.isFocused }
                    // Down on the remote goes to the results even while the text field is active (it would otherwise keep the key).
                    .onPreviewKeyEvent { event ->
                        if (event.key == Key.DirectionDown && event.type == KeyEventType.KeyDown) {
                            toResults()
                        } else {
                            false
                        }
                    },
            )
            // Say the search: the TV's own speech recognizer listens and the words are typed into the box. Not shown on a TV without one.
            if (voiceAvailable) TvIconButton(R.drawable.ic_mic, stringResource(R.string.search_voice), onClick = { voice.launch(voiceIntent) }, size = ButtonSize.Medium)
        }
        val results = vm.results
        val (albums, artists) = vm.musicResults
        val titles = results?.filter { it.kind != BaseItemKind.BOX_SET && it.kind != BaseItemKind.MUSIC_VIDEO && !it.isBook && !it.isAudiobook }.orEmpty()
        val books = results?.filter { it.isBook || it.isAudiobook }.orEmpty()
        val collections = results?.filter { it.kind == BaseItemKind.BOX_SET }.orEmpty()
        val videos = results?.filter { it.kind == BaseItemKind.MUSIC_VIDEO }.orEmpty()
        when {
            results == null -> EmptySearch(stringResource(R.string.search_prompt))
            titles.isEmpty() && collections.isEmpty() && videos.isEmpty() && books.isEmpty() && albums.isEmpty() && artists.isEmpty() ->
                Hint(stringResource(R.string.search_none, vm.query.trim()))
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().focusRequester(found),
                contentPadding = PaddingValues(bottom = Space.XXXL),
                verticalArrangement = Arrangement.spacedBy(Space.XL),
            ) {
                if (titles.isNotEmpty()) item {
                    Section(stringResource(R.string.search_titles), titles.size) {
                        items(titles.size, key = { titles[it].id }) { i -> FoundTitle(vm, titles[i], landscape = false) }
                    }
                }
                if (collections.isNotEmpty()) item {
                    Section(stringResource(R.string.search_collections), collections.size) {
                        items(collections.size, key = { collections[it].id }) { i -> FoundTitle(vm, collections[i], landscape = false) }
                    }
                }
                if (videos.isNotEmpty()) item {
                    Section(stringResource(R.string.search_music_videos), videos.size) {
                        items(videos.size, key = { videos[it].id }) { i -> FoundTitle(vm, videos[i], landscape = true) }
                    }
                }
                if (books.isNotEmpty()) item {
                    Section(stringResource(R.string.search_books), books.size) {
                        items(books.size, key = { books[it].id }) { i -> FoundTitle(vm, books[i], landscape = false) }
                    }
                }
                if (albums.isNotEmpty()) item {
                    Section(stringResource(R.string.search_albums), albums.size) {
                        items(albums.size, key = { albums[it].id }) { i ->
                            val a = albums[i]
                            CoverCard(a.id, a.name, a.artist, a.coverUrl, onClick = { vm.openAlbum(a) }, restoreFocusTo = vm.cardToRestore, onRestored = { vm.restoreTarget = null }, onFocused = vm::onCard)
                        }
                    }
                }
                if (artists.isNotEmpty()) item {
                    Section(stringResource(R.string.search_artists), artists.size) {
                        items(artists.size, key = { artists[it].id }) { i ->
                            val a = artists[i]
                            CoverCard(a.id, a.name, null, a.imageUrl, onClick = { vm.openArtist(a) }, round = true, restoreFocusTo = vm.cardToRestore, onRestored = { vm.restoreTarget = null }, onFocused = vm::onCard)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoundTitle(vm: AppViewModel, item: MediaItem, landscape: Boolean) {
    MediaCard(
        item = item,
        landscape = landscape,
        onClick = { vm.open(item) },
        restoreFocusTo = vm.cardToRestore,
        onRestored = { vm.restoreTarget = null },
        onFocused = vm::onCard,
    )
}

@Composable
private fun Section(title: String, count: Int, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.M)) {
        // The title and, quieter after it, how many were found.
        Row(Modifier.padding(horizontal = 48.dp), verticalAlignment = Alignment.Bottom) {
            SectionTitle(title, inset = false)
            Text(" · $count", fontSize = TypeSize.Title, color = Palette.TextDim)
        }
        SidewaysRow(contentPadding = PaddingValues(horizontal = 48.dp), horizontalArrangement = Arrangement.spacedBy(Space.L), content = content)
    }
}

/** Before anything is typed: the search mark and one line, in the middle of where the results will be. */
@Composable
private fun EmptySearch(text: String) {
    Column(
        Modifier.fillMaxWidth().padding(top = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.L),
    ) {
        Icon(painterResource(R.drawable.ic_nav_search), contentDescription = null, tint = Palette.TextDim, modifier = Modifier.size(48.dp))
        Text(text, fontSize = TypeSize.Lead, color = Palette.TextSoft)
    }
}
