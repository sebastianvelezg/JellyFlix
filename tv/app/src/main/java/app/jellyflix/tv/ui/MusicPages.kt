package app.jellyflix.tv.ui

import androidx.compose.foundation.layout.size
import androidx.tv.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.AlbumPageState
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.ArtistPageState
import app.jellyflix.tv.PlaylistPageState
import app.jellyflix.tv.R
import app.jellyflix.tv.data.Song
import coil3.compose.AsyncImage
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.shadow

/** One song in a list: its number (or a note when it is the one playing), title, artist and length. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SongRow(
    number: Int,
    song: Song,
    current: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showAlbum: Boolean = false,
    /** Picked up to be moved (the queue's reorder mode). */
    lifted: Boolean = false,
    /** Leave out the artist line: on an album by one artist it would repeat the album's own artist on every row. */
    hideArtist: Boolean = false,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = ClickableSurfaceDefaults.shape(Corners.Small),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (lifted) Palette.Accent.copy(alpha = 0.3f) else Color.Transparent,
            contentColor = Color.White,
            focusedContainerColor = if (lifted) Palette.Accent.copy(alpha = 0.45f) else Palette.Surface4,
            focusedContentColor = Color.White,
        ),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, CardFocus.RingColor), shape = Corners.Small)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
            Box(Modifier.width(28.dp)) {
                if (current) {
                    Icon(painterResource(R.drawable.ic_nav_music), contentDescription = stringResource(R.string.music_playing_now), tint = Palette.Accent, modifier = Modifier.size(20.dp))
                } else {
                    Text(number.toString(), fontSize = TypeSize.Body, color = Palette.TextDim)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(song.name, fontSize = TypeSize.Body, color = if (current) Palette.Accent else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!hideArtist) Text(
                    if (showAlbum && song.album.isNotBlank()) "${song.artist} · ${song.album}" else song.artist,
                    fontSize = TypeSize.Small,
                    color = Palette.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            song.durationMs?.let { Text(formatTime(it), fontSize = TypeSize.Small, color = Palette.TextDim) }
        }
    }
}

@Composable
private fun SongList(vm: AppViewModel, songs: List<Song>?, firstFocus: FocusRequester? = null, showAlbum: Boolean = false, albumArtist: String? = null) {
    val music = vm.music
    val sameArtist = albumArtist != null && songs?.all { it.artist == albumArtist } == true
    when {
        songs == null -> SongsSkeleton()
        songs.isEmpty() -> Hint(stringResource(R.string.library_empty))
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 56.dp, bottom = Space.XXXL, end = 48.dp),
            verticalArrangement = Arrangement.spacedBy(Space.Hair),
        ) {
            items(songs.size, key = { songs[it].id }) { index ->
                val song = songs[index]
                SongRow(
                    number = song.trackNumber ?: (index + 1),
                    song = song,
                    current = music?.current?.id == song.id && music.playing,
                    onClick = { vm.playSongs(songs, index) },
                    showAlbum = showAlbum,
                    hideArtist = sameArtist,
                )
            }
        }
    }
}

/** The cover and facts on the left, the songs on the right. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoverAndSongs(
    cover: String?,
    round: Boolean,
    title: String,
    lines: List<String>,
    actions: @Composable () -> Unit,
    songs: @Composable () -> Unit,
) {
    // The page takes the colour of the record: its cover, blurred and darkened, behind everything.
    Box(Modifier.fillMaxSize()) {
        CoverBackdrop(cover)
        Row(Modifier.fillMaxSize().padding(start = 48.dp), horizontalArrangement = Arrangement.spacedBy(Space.XXL)) {
            Column(Modifier.width(320.dp).padding(top = 56.dp), verticalArrangement = Arrangement.spacedBy(Space.S)) {
                Box(
                    Modifier
                        .width(260.dp)
                        .aspectRatio(1f)
                        .shadow(24.dp, if (round) CircleShape else Corners.Card)
                        .clip(if (round) CircleShape else Corners.Card)
                        .background(Palette.Surface),
                ) {
                    AsyncImage(model = cover, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Text(title, fontSize = TypeSize.Headline, letterSpacing = TightTracking, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                // The facts on one line: artist, year, number of songs.
                if (lines.isNotEmpty()) Text(lines.joinToString(" · "), fontSize = TypeSize.Small, color = Palette.TextSoft, maxLines = 2, overflow = TextOverflow.Ellipsis)
                // The actions side by side; one that does not fit goes to a second line instead of off the screen.
                FlowRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(Space.M),
                    verticalArrangement = Arrangement.spacedBy(Space.M),
                ) { actions() }
            }
            Box(Modifier.weight(1f)) { songs() }
        }
    }
}

private fun Modifier.background(color: Color) = this.then(Modifier.background(color))

@Composable
fun AlbumScreen(vm: AppViewModel, state: AlbumPageState) {
    val album = state.full
    val tracks = state.tracks
    val play = remember { FocusRequester() }
    LaunchedEffect(state) { play.requestFocusSoon() }
    CoverAndSongs(
        cover = album.coverUrl,
        round = false,
        title = album.name,
        lines = listOfNotNull(album.artist, album.year?.toString(), tracks?.size?.let { stringResource(R.string.music_songs, it) }),
        actions = {
            Pill(stringResource(R.string.music_play_album), onClick = { tracks?.let { vm.playSongs(it) } }, accent = true, icon = R.drawable.ic_play, modifier = Modifier.focusRequester(play))
            Pill(stringResource(R.string.music_shuffle), onClick = { tracks?.let { vm.playSongs(it, shuffle = true) } }, icon = R.drawable.ic_shuffle)
            Pill(stringResource(R.string.music_radio), onClick = { vm.playRadio(album.id) })
        },
        songs = { SongList(vm, tracks, albumArtist = album.artist) },
    )
}

@Composable
fun PlaylistScreen(vm: AppViewModel, state: PlaylistPageState) {
    val playlist = state.playlist
    val tracks = state.tracks
    val play = remember { FocusRequester() }
    LaunchedEffect(state) { play.requestFocusSoon() }
    CoverAndSongs(
        cover = playlist.coverUrl,
        round = false,
        title = playlist.name,
        lines = listOfNotNull((tracks?.size ?: playlist.trackCount)?.let { stringResource(R.string.music_songs, it) }),
        actions = {
            Pill(stringResource(R.string.play), onClick = { tracks?.let { vm.playSongs(it) } }, accent = true, icon = R.drawable.ic_play, modifier = Modifier.focusRequester(play))
            Pill(stringResource(R.string.music_shuffle), onClick = { tracks?.let { vm.playSongs(it, shuffle = true) } }, icon = R.drawable.ic_shuffle)
        },
        songs = { SongList(vm, tracks, showAlbum = true) },
    )
}

@Composable
fun ArtistScreen(vm: AppViewModel, state: ArtistPageState) {
    val artist = state.full
    val popular = state.popular
    val albums = state.albums
    val play = remember { FocusRequester() }
    LaunchedEffect(state) { play.requestFocusSoon() }
    Row(Modifier.fillMaxSize().padding(start = 48.dp), horizontalArrangement = Arrangement.spacedBy(Space.XXL)) {
        Column(Modifier.width(300.dp).padding(top = 56.dp), verticalArrangement = Arrangement.spacedBy(Space.M)) {
            Box(Modifier.width(220.dp).aspectRatio(1f).clip(CircleShape).background(Palette.Surface)) {
                AsyncImage(model = artist.imageUrl, contentDescription = artist.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Text(artist.name, fontSize = TypeSize.Headline, letterSpacing = TightTracking, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
            artist.overview?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = TypeSize.Small, color = Palette.TextDim, maxLines = 6, overflow = TextOverflow.Ellipsis) }
            Pill(
                stringResource(R.string.music_shuffle),
                onClick = { popular?.let { vm.playSongs(it, shuffle = true) } },
                accent = true,
                modifier = Modifier.padding(top = 8.dp).focusRequester(play),
            )
            Pill(stringResource(R.string.music_radio), onClick = { vm.playRadio(artist.id) })
        }
        LazyColumn(Modifier.weight(1f).fillMaxSize(), contentPadding = PaddingValues(top = 56.dp, bottom = Space.XXXL), verticalArrangement = Arrangement.spacedBy(Space.L)) {
            if (!popular.isNullOrEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.S)) {
                        Text(stringResource(R.string.music_popular), fontSize = TypeSize.Lead, fontWeight = FontWeight.SemiBold, color = Color.White)
                        popular.take(5).forEachIndexed { index, song ->
                            SongRow(index + 1, song, current = vm.music?.current?.id == song.id && vm.music?.playing == true, onClick = { vm.playSongs(popular, index) }, showAlbum = true)
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Space.M)) {
                    Text(stringResource(R.string.music_albums_of), fontSize = TypeSize.Lead, fontWeight = FontWeight.SemiBold, color = Color.White)
                    when {
                        albums == null -> Hint(stringResource(R.string.loading))
                        albums.isEmpty() -> Hint(stringResource(R.string.library_empty))
                        else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.L), contentPadding = PaddingValues(end = 48.dp)) {
                            items(albums, key = { it.id }) { album ->
                                CoverCard(album.id, album.name, album.year?.toString(), album.coverUrl, onClick = { vm.openAlbum(album) })
                            }
                        }
                    }
                }
            }
        }
    }
}
