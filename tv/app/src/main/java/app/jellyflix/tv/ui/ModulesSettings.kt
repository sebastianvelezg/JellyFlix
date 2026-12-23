package app.jellyflix.tv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.R
import app.jellyflix.tv.data.ModulesGate
import app.jellyflix.tv.data.suggestedModulesAddress
import app.jellyflix.tv.data.suggestedWebAddress

/**
 * Settings, Modules: where the optional modules container is, and where the web app is (for the QR code of a Match). With no address the
 * app never looks for the container, and the Modules section is not in the menu.
 */
@Composable
fun ModulesTab(vm: AppViewModel, first: FocusRequester) {
    val modules = vm.modules
    var address by remember { mutableStateOf(modules.address) }
    var web by remember { mutableStateOf(modules.webAddress) }
    val gate = modules.gate
    val suggestedModules = remember(vm.serverUrl) { suggestedModulesAddress(vm.serverUrl) }
    val suggestedWeb = remember(vm.serverUrl) { suggestedWebAddress(vm.serverUrl) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(Space.L),
    ) {
        Text(stringResource(R.string.modules_set_intro), fontSize = TypeSize.Body, color = Palette.TextDim, modifier = Modifier.width(720.dp))
        AddressField(address, { address = it }, stringResource(R.string.modules_set_address), "192.168.x.x:8097", suggestedModules, Modifier.focusRequester(first))
        AddressField(web, { web = it }, stringResource(R.string.modules_set_web), "192.168.x.x:8080", suggestedWeb)
        TvButton(stringResource(R.string.modules_set_save), onClick = { modules.saveAddresses(address, web) }, style = ButtonStyle.Primary)
        val status = when {
            modules.checking -> stringResource(R.string.modules_set_checking) to Palette.TextDim
            gate is ModulesGate.Ready -> stringResource(R.string.modules_set_ready, gate.version) to Palette.TextDim
            gate is ModulesGate.Incompatible -> stringResource(R.string.modules_set_incompatible, gate.version) to Palette.Error
            modules.address.isBlank() -> stringResource(R.string.modules_set_none) to Palette.TextDim
            else -> stringResource(R.string.modules_set_absent) to Palette.Error
        }
        Text(status.first, fontSize = TypeSize.Body, color = status.second, modifier = Modifier.width(720.dp).semantics { liveRegion = LiveRegionMode.Polite })
    }
}

/**
 * An address to type, with a button beside it that writes the likely one (on the same machine as the Jellyfin server). The button stays
 * where it is once pressed, so the remote does not lose its place; it only says whether that address is the one in the field.
 */
@Composable
private fun AddressField(value: String, onValueChange: (String) -> Unit, label: String, example: String, suggested: String?, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.M), verticalAlignment = Alignment.Bottom) {
        TvField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            placeholder = example,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            modifier = modifier.width(430.dp),
        )
        if (suggested != null) TvButton(
            stringResource(R.string.modules_set_use, suggested.substringAfter("://")),
            onClick = { onValueChange(suggested) },
            icon = if (value == suggested) R.drawable.ic_check else null,
            modifier = Modifier.padding(bottom = 6.dp),
        )
    }
}
