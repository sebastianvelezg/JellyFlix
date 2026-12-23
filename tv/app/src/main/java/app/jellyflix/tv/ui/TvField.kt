package app.jellyflix.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text

/**
 * The app's text field. Passing over it with the remote only rings it, like any other control; OK opens the keyboard. (A plain text field
 * opens the keyboard as soon as it takes the focus, which covers half of the page on the way to something else.) While it is being typed
 * in, up and down still lead out of it, and the keyboard's own button ends the typing and runs [onDone].
 */
@Composable
fun TvField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    /** Shown in the empty field: an example, or what to type when there is no label over it. */
    placeholder: String = "",
    showLabel: Boolean = true,
    icon: Int? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    password: Boolean = false,
    onDone: (() -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    // OK has to go down and up on this field: the end of the press that brought the focus here does not count.
    var pressed by remember { mutableStateOf(false) }
    // The caret waits at the end of what is already there, where one goes on typing.
    var text by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    if (text.text != value) text = TextFieldValue(value, TextRange(value.length))
    LaunchedEffect(editing) { if (editing) keyboard?.show() }

    fun leave(direction: FocusDirection): Boolean {
        editing = false
        keyboard?.hide()
        return focusManager.moveFocus(direction)
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (showLabel) Text(label, fontSize = TypeSize.Small, color = Palette.TextDim)
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(Corners.Card)
                .background(if (focused) Palette.Surface4 else Palette.Surface3)
                .border(2.dp, if (focused) Color.White else Color.Transparent, Corners.Card)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(Space.M),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(painterResource(icon), contentDescription = null, tint = Palette.TextSoft, modifier = Modifier.size(22.dp))
            BasicTextField(
                value = text,
                onValueChange = {
                    text = it
                    if (it.text != value) onValueChange(it.text)
                },
                readOnly = !editing,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = TypeSize.Body, fontFamily = Inter),
                cursorBrush = SolidColor(Palette.Accent),
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = keyboardOptions,
                keyboardActions = KeyboardActions {
                    editing = false
                    keyboard?.hide()
                    if (onDone != null) onDone() else focusManager.moveFocus(FocusDirection.Down)
                },
                decorationBox = { field ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(placeholder.ifEmpty { if (showLabel) "" else label }, fontSize = TypeSize.Body, color = Palette.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        field()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = if (value.isEmpty() || password) label else "$label, $value" }
                    .onFocusChanged {
                        focused = it.isFocused
                        if (!it.isFocused) {
                            editing = false
                            pressed = false
                        }
                    }
                    .onPreviewKeyEvent { event ->
                        val down = event.type == KeyEventType.KeyDown
                        when (event.key) {
                            Key.DirectionDown -> down && leave(FocusDirection.Down)
                            Key.DirectionUp -> down && leave(FocusDirection.Up)
                            // Sideways the keys move the caret only while typing; before that they lead out, as from a button.
                            Key.DirectionLeft, Key.DirectionRight -> if (editing) false else {
                                if (down) leave(if (event.key == Key.DirectionLeft) FocusDirection.Left else FocusDirection.Right)
                                true
                            }
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> when {
                                editing -> false
                                down -> {
                                    pressed = true
                                    true
                                }
                                pressed -> {
                                    pressed = false
                                    editing = true
                                    true
                                }
                                else -> true
                            }
                            else -> false
                        }
                    },
            )
        }
    }
}
