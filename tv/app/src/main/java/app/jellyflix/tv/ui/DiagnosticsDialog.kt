package app.jellyflix.tv.ui

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import androidx.tv.material3.ClickableSurfaceDefaults
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.R
import app.jellyflix.tv.data.ErrorLog
import app.jellyflix.tv.data.ReportInput
import app.jellyflix.tv.data.buildReport

/** The report as lines, from what is on this TV now (Settings, Account). Nothing in it is private: see `data/Diagnostics.kt`. */
private fun collectReport(context: Context, vm: AppViewModel): List<String> {
    val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    val metrics = context.resources.displayMetrics
    val refresh = runCatching { (context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager).getDisplay(Display.DEFAULT_DISPLAY).refreshRate }.getOrNull()
    val s = vm.settings
    return buildReport(
        ReportInput(
            appVersion = version.ifBlank { "?" },
            language = java.util.Locale.getDefault().toLanguageTag(),
            device = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}",
            screen = "${metrics.widthPixels}x${metrics.heightPixels} @${metrics.densityDpi} dpi" + (refresh?.let { " · ${"%.1f".format(java.util.Locale.US, it)} Hz" } ?: ""),
            settings = linkedMapOf(
                "quality" to s.quality.name,
                "directOnly" to s.directOnly.toString(),
                "frameRate" to s.frameRate.name,
                "styledSubtitles" to s.styledSubtitles.toString(),
                "eq" to s.eq.name,
                "volumeLeveling" to s.volumeLeveling.toString(),
                "stillWatching" to s.stillWatching.name,
                "autoplayNext" to vm.autoplayNext.toString(),
                "kidsMode" to vm.kids.on.toString(),
                "syncWithAccount" to vm.prefsSync.status.enabled.toString(),
            ),
            errors = ErrorLog.recent(),
            nowMs = System.currentTimeMillis(),
        ),
    )
}

/**
 * The diagnostic report on the TV's own screen, one line per row so the remote's Up and Down scroll it (a TV has no clipboard or keyboard:
 * the report is read out, or typed where help is asked). It is a window of its own; Back closes it.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DiagnosticsDialog(vm: AppViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val lines = remember { collectReport(context, vm) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val first = remember { FocusRequester() }
        val state = rememberLazyListState()
        LaunchedEffect(Unit) { first.requestFocusSoon() }
        Box(Modifier.fillMaxSize().background(Palette.ScrimStrong), contentAlignment = Alignment.Center) {
            Column(
                Modifier.width(820.dp).clip(Corners.Panel).background(Palette.Surface2).padding(Space.XL),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.settings_diagnostics), fontSize = TypeSize.Title, fontWeight = FontWeight.Bold, color = Color.White)
                LazyColumn(state = state, modifier = Modifier.heightIn(max = 350.dp)) {
                    itemsIndexed(lines) { index, line ->
                        // Each line can take the focus, so the remote scrolls the list by moving through it.
                        Surface(
                            onClick = {},
                            modifier = Modifier.fillMaxWidth().then(if (index == 0) Modifier.focusRequester(first) else Modifier),
                            shape = ClickableSurfaceDefaults.shape(Corners.Small),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = Color.Transparent,
                                contentColor = Palette.TextSoft,
                                focusedContainerColor = Palette.Line,
                                focusedContentColor = Color.White,
                            ),
                            // Not grown, as cards are: a line as wide as the list would be cut at its sides.
                            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                        ) {
                            Text(line.ifEmpty { " " }, fontSize = TypeSize.Body, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }
                }
                TvButton(stringResource(R.string.player_close), onClick = onClose)
            }
        }
    }
}
