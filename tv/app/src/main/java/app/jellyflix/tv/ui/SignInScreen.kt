package app.jellyflix.tv.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import app.jellyflix.tv.R

/**
 * The first screen. The server address comes first; then either a code approved from a phone (no typing on the remote) or the
 * user's name and password.
 */
@Composable
fun SignInScreen(
    initialServer: String,
    busy: Boolean,
    error: String?,
    quickCode: String?,
    /** What the QR holds (null: no QR) and when the code stops being waited for (SystemClock.elapsedRealtime). */
    quickLink: String? = null,
    quickExpiresAt: Long = 0L,
    onQuickConnect: (server: String) -> Unit,
    onCancelQuickConnect: () -> Unit,
    onSignIn: (server: String, user: String, password: String) -> Unit,
    /** The server is known (adding an account to this TV's server, or an account that has to sign in again): it cannot be typed over. */
    fixedServer: String? = null,
    /** An account that has to sign in again: its name is filled in. */
    accountName: String? = null,
    /** Back to the picker of accounts, when there is one. */
    onBack: (() -> Unit)? = null,
    /** Servers found on the home network (name and address): choosing one fills the address in. */
    found: List<Pair<String, String>> = emptyList(),
) {
    var server by remember { mutableStateOf(fixedServer ?: initialServer) }
    var user by remember { mutableStateOf(accountName.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var withPassword by remember { mutableStateOf(false) }
    val submit = { if (server.isNotBlank() && user.isNotBlank()) onSignIn(server, user, password) }
    val codeButton = remember { FocusRequester() }
    val firstField = remember { FocusRequester() }
    val serverField = remember { FocusRequester() }
    LaunchedEffect(withPassword) { if (withPassword) (if (fixedServer == null && server.isBlank()) serverField else firstField).requestFocusSoon() }
    // With no address yet, typing it (or choosing one that was found) comes first; the keyboard waits for OK, so it covers nothing.
    LaunchedEffect(quickCode) { if (quickCode == null && !withPassword) (if (initialServer.isNotBlank() || fixedServer != null) codeButton else serverField).requestFocusSoon() }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // With a code on screen the logo gives its room to the code and the QR.
        if (quickCode == null) {
            Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(96.dp))
            Image(painterResource(R.drawable.wordmark), contentDescription = stringResource(R.string.app_name), modifier = Modifier.height(40.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            when {
                accountName != null -> stringResource(R.string.signin_again, accountName)
                fixedServer != null -> stringResource(R.string.signin_adding, fixedServer)
                else -> stringResource(R.string.signin_tagline)
            },
            color = Palette.TextDim,
        )
        Spacer(Modifier.height(28.dp))

        val fieldModifier = Modifier.width(480.dp)
        if (quickCode != null) {
            // The code and the QR sit side by side: scan it with a phone, or type the code on any device that is signed in.
            var secondsLeft by remember(quickCode) { mutableStateOf(secondsUntil(quickExpiresAt)) }
            LaunchedEffect(quickCode, quickExpiresAt) {
                while (true) {
                    secondsLeft = secondsUntil(quickExpiresAt)
                    kotlinx.coroutines.delay(1_000)
                }
            }
            Text(stringResource(R.string.signin_code_title), fontSize = TypeSize.Lead, color = Palette.TextDim)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        quickCode.chunked(3).joinToString(" "),
                        fontSize = TypeSize.Hero,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 6.sp,
                        color = Palette.Accent,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.signin_code_steps),
                        fontSize = TypeSize.Body,
                        color = Palette.TextDim,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(460.dp),
                    )
                }
                if (quickLink != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        QrImage(quickLink, stringResource(R.string.signin_qr_description), size = 190.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.signin_qr_caption), fontSize = TypeSize.Small, color = Color.White)
                        Text(
                            quickLink.substringBefore("/#"),
                            fontSize = TypeSize.Tiny,
                            color = Palette.TextDim,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.width(260.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                if (secondsLeft > 0) stringResource(R.string.signin_expires, "%d:%02d".format(secondsLeft / 60, secondsLeft % 60)) else "",
                fontSize = TypeSize.Small,
                color = Palette.TextDim,
                modifier = Modifier.height(20.dp),
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvButton(stringResource(R.string.signin_new_code), onClick = { onQuickConnect(server) }, modifier = Modifier.focusRequester(codeButton))
                TvButton(stringResource(R.string.signin_cancel), onClick = onCancelQuickConnect)
            }
            LaunchedEffect(Unit) { codeButton.requestFocusSoon() }
        } else {
            // A server that is already settled is named in the line above: there is nothing to type for it.
            if (fixedServer == null) TvField(
                value = server,
                onValueChange = { server = it },
                label = stringResource(R.string.signin_server),
                placeholder = "192.168.1.10:8096",
                modifier = fieldModifier.focusRequester(serverField),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
            )
            if (fixedServer == null && found.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.signin_found), fontSize = TypeSize.Small, color = Palette.TextDim)
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 6.dp),
                    modifier = Modifier.width(560.dp),
                ) {
                    items(found.size) { index ->
                        val (name, address) = found[index]
                        TvButton(name, onClick = { server = address }, style = if (server.trimEnd('/') == address) ButtonStyle.Selected else ButtonStyle.Secondary)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            if (!withPassword) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvButton(
                        stringResource(R.string.signin_code),
                        onClick = { onQuickConnect(server) },
                        icon = R.drawable.ic_phone,
                        size = ButtonSize.Large,
                        style = ButtonStyle.Primary,
                        modifier = Modifier.focusRequester(codeButton),
                    )
                    TvButton(stringResource(R.string.signin_use_password), onClick = { withPassword = true }, size = ButtonSize.Large)
                }
            } else {
                TvField(
                    value = user,
                    onValueChange = { user = it },
                    label = stringResource(R.string.signin_user),
                    modifier = fieldModifier.focusRequester(firstField),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                Spacer(Modifier.height(12.dp))
                TvField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.signin_password),
                    password = true,
                    modifier = fieldModifier,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    onDone = { submit() },
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvButton(
                        stringResource(if (busy) R.string.signin_connecting else R.string.signin_connect),
                        onClick = { if (!busy) submit() },
                        size = ButtonSize.Large,
                        style = ButtonStyle.Primary,
                    )
                    TvButton(stringResource(R.string.signin_code), icon = R.drawable.ic_phone, size = ButtonSize.Large, onClick = { withPassword = false; onQuickConnect(server) })
                }
            }
        }
        if (onBack != null && quickCode == null) {
            Spacer(Modifier.height(20.dp))
            TvButton(stringResource(R.string.signin_back), onClick = onBack)
        }
        if (error != null) {
            Spacer(Modifier.height(16.dp))
            ProblemText(error, Modifier.widthIn(max = 560.dp))
        }
    }
}

/** Whole seconds from now until [expiresAt] (SystemClock.elapsedRealtime), never below zero. */
private fun secondsUntil(expiresAt: Long): Int =
    if (expiresAt <= 0L) 0 else ((expiresAt - android.os.SystemClock.elapsedRealtime() + 999) / 1000).toInt().coerceAtLeast(0)
