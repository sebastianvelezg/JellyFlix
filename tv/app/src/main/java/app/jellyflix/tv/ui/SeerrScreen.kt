package app.jellyflix.tv.ui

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.R
import app.jellyflix.tv.SeerrView
import app.jellyflix.tv.data.SeerrRequestView
import app.jellyflix.tv.data.SeerrTitle
import app.jellyflix.tv.data.seerrBackdropUrl
import app.jellyflix.tv.data.seerrPosterUrl
import coil3.compose.AsyncImage

/** The words for where a title stands (the container says one of these). */
@Composable
private fun statusText(status: String): String = stringResource(
    when (status) {
        "available" -> R.string.seerr_status_available
        "partial" -> R.string.seerr_status_partial
        "processing" -> R.string.seerr_status_processing
        "pending" -> R.string.seerr_status_pending
        "blocked" -> R.string.seerr_status_blocked
        else -> R.string.seerr_status_none
    },
)

/** The picture that goes with a title's status, or null when there is nothing to tell (it is not in the library yet). */
private fun statusIcon(status: String): Int? = when (status) {
    "available", "partial" -> R.drawable.ic_check
    "processing", "pending" -> R.drawable.ic_timer
    "blocked" -> R.drawable.ic_close
    else -> null
}

/** The words for where a request stands. */
@Composable
private fun requestText(status: String): String = stringResource(
    when (status) {
        "approved" -> R.string.seerr_req_approved
        "declined" -> R.string.seerr_req_declined
        "failed" -> R.string.seerr_req_failed
        "completed" -> R.string.seerr_req_completed
        else -> R.string.seerr_req_pending
    },
)

/** Seerr: look a movie or series up and ask for it, as this person. Only drawn when the container's Seerr module is ready. */
@Composable
fun SeerrPage(vm: AppViewModel) {
    when (vm.modules.seerr.view) {
        SeerrView.Search -> SeerrSearchView(vm)
        SeerrView.Title -> SeerrTitleView(vm)
        SeerrView.Requests -> SeerrRequestsView(vm)
    }
}

@Composable
private fun SeerrSearchView(vm: AppViewModel) {
    val seerr = vm.modules.seerr
    val focusManager = LocalFocusManager.current
    Column(Modifier.fillMaxSize().padding(top = ContentTop), verticalArrangement = Arrangement.spacedBy(Space.L)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Space.Inset), horizontalArrangement = Arrangement.spacedBy(Space.L), verticalAlignment = Alignment.CenterVertically) {
            TvField(
                value = seerr.query,
                onValueChange = { seerr.query = it },
                label = stringResource(R.string.seerr_search_hint),
                showLabel = false,
                icon = R.drawable.ic_nav_search,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onDone = {
                    seerr.search()
                    focusManager.moveFocus(FocusDirection.Down)
                },
                modifier = Modifier.weight(1f).focusRequester(vm.contentEntry),
            )
            TvButton(stringResource(R.string.seerr_my_requests), onClick = seerr::showRequests, size = ButtonSize.Large)
        }
        ProblemText(seerr.error, Modifier.padding(horizontal = Space.Inset))
        when {
            seerr.results.isEmpty() && seerr.working -> SeerrGrid { items(12) { GridCellSkeleton(landscape = false) } }
            seerr.results.isEmpty() -> Column(Modifier.fillMaxWidth().padding(top = 72.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.L)) {
                Icon(painterResource(R.drawable.ic_nav_search), contentDescription = null, tint = Palette.TextDim, modifier = Modifier.size(48.dp))
                Text(stringResource(if (seerr.searched) R.string.seerr_nothing else R.string.seerr_intro), fontSize = TypeSize.Lead, color = Palette.TextSoft)
            }
            else -> SeerrGrid {
                items(seerr.results, key = { "${it.mediaType}:${it.id}" }) { title -> SeerrCard(title, onClick = { seerr.openTitle(title) }) }
                if (seerr.page < seerr.totalPages) item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                    // The next page comes by itself when the end is reached; the words only show while it is on its way.
                    LaunchedEffect(seerr.page) { seerr.more() }
                    Text(stringResource(R.string.loading), fontSize = TypeSize.Body, color = Palette.TextDim)
                }
            }
        }
    }
}

@Composable
private fun SeerrGrid(content: androidx.compose.foundation.lazy.grid.LazyGridScope.() -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(Posters.columns(6)),
        contentPadding = PaddingValues(start = Space.Inset, end = Space.Inset, top = Space.S, bottom = Space.XXXL),
        horizontalArrangement = Arrangement.spacedBy(Space.L),
        verticalArrangement = Arrangement.spacedBy(Space.XL),
        modifier = Modifier.fillMaxSize(),
        content = content,
    )
}

/** A title Seerr found, drawn like the library's posters, with a mark in the corner when it is already there or on its way. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SeerrCard(title: SeerrTitle, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.M)) {
        Card(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
            shape = CardDefaults.shape(Corners.Card),
            scale = CardDefaults.scale(focusedScale = CardFocus.Scale),
            border = CardDefaults.border(focusedBorder = Border(BorderStroke(CardFocus.Ring, CardFocus.RingColor), shape = Corners.Card)),
        ) {
            Box(Modifier.fillMaxSize()) {
                TmdbPoster(title.posterPath, title.title, Modifier.fillMaxSize())
                statusIcon(title.status)?.let {
                    Box(Modifier.align(Alignment.TopEnd).padding(Space.S).size(28.dp).clip(CircleShape).background(Palette.ScrimStrong), contentAlignment = Alignment.Center) {
                        Icon(painterResource(it), contentDescription = null, tint = Palette.Accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        Column {
            Text(title.title, fontSize = TypeSize.Body, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(title.year?.toString(), title.status.takeIf { it != "none" }?.let { statusText(it) }).joinToString(" · "),
                fontSize = TypeSize.Small, color = Palette.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A poster from TMDb, or the title's name on a plain card when there is none. */
@Composable
private fun TmdbPoster(path: String?, name: String, modifier: Modifier) {
    Box(modifier.background(Palette.Surface3), contentAlignment = Alignment.Center) {
        Text(name, fontSize = TypeSize.Small, color = Palette.TextSoft, textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(Space.S))
        seerrPosterUrl(path)?.let { AsyncImage(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

/** One title: like its page in the library would be, with asking for it as the main action. */
@Composable
private fun SeerrTitleView(vm: AppViewModel) {
    val seerr = vm.modules.seerr
    val detail = seerr.detail
    // The first control of the page is only there once the title was read.
    LaunchedEffect(detail == null) { if (detail != null) vm.contentEntry.requestFocusSoon() }
    if (detail == null) {
        Column(Modifier.fillMaxSize().padding(horizontal = Space.Inset), verticalArrangement = Arrangement.spacedBy(Space.L, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
            if (seerr.error == null) Text(stringResource(R.string.loading), fontSize = TypeSize.Lead, color = Palette.TextDim)
            ProblemText(seerr.error)
            // Something to stand on while it loads, and the way out if it does not.
            TvButton(stringResource(R.string.seerr_my_requests), onClick = seerr::showRequests, modifier = Modifier.focusRequester(vm.contentEntry))
        }
        return
    }
    val title = detail.title
    val me = seerr.me
    val allowed = me?.canRequest(title.mediaType) ?: true
    val quota = me?.quotaOf(title.mediaType)
    val reached = quota?.restricted == true
    val askable = title.canAskMore && allowed && !reached
    Box(Modifier.fillMaxSize()) {
        PageBackdrop(listOfNotNull(seerrBackdropUrl(detail.backdropPath)))
        Row(
            Modifier.fillMaxSize().padding(start = Space.Inset, end = Space.Inset, top = ContentTop, bottom = Space.XXL),
            horizontalArrangement = Arrangement.spacedBy(Space.XXXL), verticalAlignment = Alignment.CenterVertically,
        ) {
            TmdbPoster(title.posterPath, title.title, Modifier.size(width = 236.dp, height = 354.dp).clip(Corners.Card))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.M)) {
                Text(title.title, fontSize = TypeSize.Display, letterSpacing = TightTracking, lineHeight = 42.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val seasons = if (detail.seasons.isEmpty()) null else stringResource(R.string.seerr_seasons, detail.seasons.size, detail.seasons.count { it.status == "available" })
                listOfNotNull(title.year?.toString(), seasons).joinToString(" · ").takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = TypeSize.Body, color = Palette.TextSoft) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S)) {
                    statusIcon(title.status)?.let { Icon(painterResource(it), contentDescription = null, tint = Palette.Accent, modifier = Modifier.size(20.dp)) }
                    Text(statusText(title.status), fontSize = TypeSize.Body, fontWeight = FontWeight.SemiBold, color = if (title.status == "none") Palette.TextSoft else Palette.Accent)
                }
                (title.overview ?: detail.tagline)?.let { Text(it, fontSize = TypeSize.Body, lineHeight = 23.sp, color = Palette.TextSoft, maxLines = 5, overflow = TextOverflow.Ellipsis) }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.M), modifier = Modifier.padding(top = Space.S)) {
                    val inLibrary = title.jellyfinId != null
                    if (inLibrary) TvButton(
                        stringResource(R.string.seerr_open_library), onClick = { seerr.openInLibrary(title.jellyfinId) }, icon = R.drawable.ic_info,
                        style = ButtonStyle.Primary, size = ButtonSize.Large, modifier = Modifier.focusRequester(vm.contentEntry),
                    )
                    if (askable) TvButton(
                        stringResource(if (seerr.working) R.string.modules_working else if (title.status == "partial") R.string.seerr_request_rest else R.string.seerr_request),
                        onClick = seerr::requestOpen, style = if (inLibrary) ButtonStyle.Secondary else ButtonStyle.Primary, size = ButtonSize.Large,
                        modifier = if (inLibrary) Modifier else Modifier.focusRequester(vm.contentEntry),
                    )
                    TvButton(
                        stringResource(R.string.seerr_my_requests), onClick = seerr::showRequests, size = ButtonSize.Large,
                        modifier = if (inLibrary || askable) Modifier else Modifier.focusRequester(vm.contentEntry),
                    )
                }
                if (title.canAskMore && !allowed) Text(stringResource(R.string.seerr_cannot_request), fontSize = TypeSize.Body, color = Palette.TextSoft)
                if (title.canAskMore && allowed && reached) Text(stringResource(R.string.seerr_quota_reached), fontSize = TypeSize.Body, color = Palette.Error)
                if (askable) quota?.remaining?.let { Text(stringResource(R.string.seerr_quota_left, it), fontSize = TypeSize.Small, color = Palette.TextSoft) }
                ProblemText(seerr.error)
            }
        }
    }
}

@Composable
private fun SeerrRequestsView(vm: AppViewModel) {
    val seerr = vm.modules.seerr
    LaunchedEffect(seerr.requests.isEmpty()) { if (seerr.requests.isNotEmpty()) vm.contentEntry.requestFocusSoon() }
    Column(Modifier.fillMaxSize().padding(start = Space.Inset, end = Space.Inset, top = ContentTop), verticalArrangement = Arrangement.spacedBy(Space.L)) {
        Text(stringResource(R.string.seerr_my_requests), fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White)
        ProblemText(seerr.error)
        when {
            !seerr.requestsLoaded && seerr.working -> repeat(4) { SkeletonBlock(Modifier.fillMaxWidth().height(88.dp), Corners.Card) }
            seerr.requests.isEmpty() -> Text(stringResource(R.string.seerr_requests_empty), fontSize = TypeSize.Lead, color = Palette.TextDim)
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(Space.S), contentPadding = PaddingValues(bottom = Space.XXXL)) {
                itemsIndexed(seerr.requests, key = { _, r -> r.id }) { index, r ->
                    SeerrRequestRow(r, onClick = { openRequest(vm, r) }, modifier = if (index == 0) Modifier.focusRequester(vm.contentEntry) else Modifier)
                }
            }
        }
    }
}

private fun openRequest(vm: AppViewModel, r: SeerrRequestView) {
    vm.modules.seerr.openTitle(SeerrTitle(r.mediaType, r.mediaId, r.title, null, null, r.posterPath, r.mediaStatus, r.jellyfinId))
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SeerrRequestRow(r: SeerrRequestView, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(Corners.Card),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Palette.Surface2,
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        Row(Modifier.padding(Space.M), horizontalArrangement = Arrangement.spacedBy(Space.L), verticalAlignment = Alignment.CenterVertically) {
            TmdbPoster(r.posterPath, "", Modifier.size(width = 44.dp, height = 66.dp).clip(Corners.Small))
            Column(Modifier.weight(1f)) {
                Text(r.title, fontSize = TypeSize.Lead, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(statusText(r.mediaStatus), fontSize = TypeSize.Small, color = LocalContentColor.current.copy(alpha = 0.66f), maxLines = 1)
            }
            Text(requestText(r.status), fontSize = TypeSize.Body, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(end = Space.S))
        }
    }
}
