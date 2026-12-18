package app.jellyflix.tv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.R
import app.jellyflix.tv.SeerrView
import app.jellyflix.tv.data.SeerrRequestView
import app.jellyflix.tv.data.SeerrTitle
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
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 48.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = seerr.query,
                onValueChange = { seerr.query = it },
                label = { androidx.compose.material3.Text(stringResource(R.string.seerr_search_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    keyboard?.hide()
                    seerr.search()
                    focusManager.moveFocus(FocusDirection.Down)
                }),
                modifier = Modifier.weight(1f).focusRequester(vm.contentEntry)
                    .onPreviewKeyEvent { event ->
                        if (event.key == Key.DirectionDown && event.type == KeyEventType.KeyDown) {
                            keyboard?.hide()
                            focusManager.moveFocus(FocusDirection.Down)
                        } else {
                            false
                        }
                    },
            )
            Pill(stringResource(R.string.seerr_my_requests), onClick = seerr::showRequests)
        }
        seerr.error?.let { Text(it, fontSize = TypeSize.Body, color = Palette.Error, modifier = Modifier.padding(horizontal = 48.dp)) }
        when {
            seerr.results.isEmpty() && seerr.working -> Hint(stringResource(R.string.loading))
            seerr.results.isEmpty() && seerr.searched -> Hint(stringResource(R.string.seerr_nothing))
            seerr.results.isEmpty() -> Hint(stringResource(R.string.seerr_intro))
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(Posters.columns(5)),
                contentPadding = PaddingValues(start = 48.dp, end = 48.dp, bottom = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(seerr.results, key = { "${it.mediaType}:${it.id}" }) { title -> SeerrCard(title, onClick = { seerr.openTitle(title) }) }
                if (seerr.page < seerr.totalPages) {
                    item(key = "more") { Pill(stringResource(R.string.seerr_more), onClick = seerr::more) }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SeerrCard(title: SeerrTitle, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(Corners.Card),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Palette.Surface3,
            contentColor = Color.White,
            focusedContainerColor = Palette.Surface4,
            focusedContentColor = Color.White,
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = androidx.tv.material3.Border(androidx.compose.foundation.BorderStroke(3.dp, Color.White), shape = Corners.Card),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
    ) {
        Column {
            val url = seerrPosterUrl(title.posterPath)
            if (url != null) AsyncImage(url, contentDescription = title.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(250.dp))
            else Text(title.title, fontSize = TypeSize.Body, modifier = Modifier.fillMaxWidth().height(250.dp).padding(12.dp))
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    listOfNotNull(title.title, title.year?.toString()).joinToString(" · "),
                    fontSize = TypeSize.Small, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(statusText(title.status), fontSize = TypeSize.Tiny, color = if (title.status == "available") Palette.Accent else Palette.TextDim, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SeerrTitleView(vm: AppViewModel) {
    val seerr = vm.modules.seerr
    val detail = seerr.detail
    if (detail == null) {
        if (seerr.error != null) Hint(seerr.error.orEmpty()) else Hint(stringResource(R.string.loading))
        return
    }
    val title = detail.title
    val me = seerr.me
    val allowed = me?.canRequest(title.mediaType) ?: true
    val quota = me?.quotaOf(title.mediaType)
    val reached = quota?.restricted == true
    Row(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(36.dp)) {
        val url = seerrPosterUrl(title.posterPath)
        if (url != null) AsyncImage(url, contentDescription = title.title, contentScale = ContentScale.Crop, modifier = Modifier.width(260.dp).height(390.dp).clip(Corners.Card))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(listOfNotNull(title.title, title.year?.toString()).joinToString(" · "), fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(statusText(title.status), fontSize = TypeSize.Lead, color = Palette.Accent, fontWeight = FontWeight.Medium)
            detail.tagline?.let { Text(it, fontSize = TypeSize.Body, color = Palette.TextDim) }
            title.overview?.let { Text(it, fontSize = TypeSize.Body, color = Color.White, maxLines = 8, overflow = TextOverflow.Ellipsis) }
            if (detail.seasons.isNotEmpty()) {
                val inLibrary = detail.seasons.count { it.status == "available" }
                Text(stringResource(R.string.seerr_seasons, detail.seasons.size, inLibrary), fontSize = TypeSize.Body, color = Palette.TextDim)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
                if (title.jellyfinId != null) {
                    Pill(stringResource(R.string.seerr_open_library), onClick = { seerr.openInLibrary(title.jellyfinId) }, accent = true, modifier = Modifier.focusRequester(vm.contentEntry))
                }
                if (title.canAskMore && allowed && !reached) {
                    Pill(
                        stringResource(if (title.status == "partial") R.string.seerr_request_rest else R.string.seerr_request),
                        onClick = seerr::requestOpen,
                        accent = title.jellyfinId == null,
                        modifier = if (title.jellyfinId == null) Modifier.focusRequester(vm.contentEntry) else Modifier,
                    )
                }
                Pill(stringResource(R.string.seerr_my_requests), onClick = seerr::showRequests)
            }
            if (title.canAskMore && !allowed) Text(stringResource(R.string.seerr_cannot_request), fontSize = TypeSize.Body, color = Palette.TextDim)
            if (title.canAskMore && allowed && reached) Text(stringResource(R.string.seerr_quota_reached), fontSize = TypeSize.Body, color = Palette.Error)
            quota?.remaining?.takeIf { title.canAskMore && allowed && !reached }?.let { Text(stringResource(R.string.seerr_quota_left, it), fontSize = TypeSize.Small, color = Palette.TextDim) }
            seerr.error?.let { Text(it, fontSize = TypeSize.Body, color = Palette.Error) }
        }
    }
}

@Composable
private fun SeerrRequestsView(vm: AppViewModel) {
    val seerr = vm.modules.seerr
    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.seerr_my_requests), fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White)
        seerr.error?.let { Text(it, fontSize = TypeSize.Body, color = Palette.Error) }
        when {
            !seerr.requestsLoaded && seerr.working -> Hint(stringResource(R.string.loading))
            seerr.requests.isEmpty() -> Hint(stringResource(R.string.seerr_requests_empty))
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 40.dp)) {
                items(seerr.requests, key = { it.id }) { r -> SeerrRequestRow(r, onClick = { openRequest(vm, r) }) }
            }
        }
    }
}

private fun openRequest(vm: AppViewModel, r: SeerrRequestView) {
    vm.modules.seerr.openTitle(SeerrTitle(r.mediaType, r.mediaId, r.title, null, null, r.posterPath, r.mediaStatus, r.jellyfinId))
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SeerrRequestRow(r: SeerrRequestView, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(Corners.Card),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Palette.Surface3,
            contentColor = Color.White,
            focusedContainerColor = Palette.Surface4,
            focusedContentColor = Color.White,
        ),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(r.title, fontSize = TypeSize.Lead, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(requestText(r.status), fontSize = TypeSize.Body, color = Palette.Accent)
        }
    }
}
