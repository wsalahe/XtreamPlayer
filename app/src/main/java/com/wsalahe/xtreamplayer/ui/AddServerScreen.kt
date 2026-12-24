package com.wsalahe.xtreamplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wsalahe.xtreamplayer.AppVm
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.Server
import com.wsalahe.xtreamplayer.data.ServerKind

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Field(
    label: String,
    value: String,
    hint: String = "",
    password: Boolean = false,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        placeholder = { if (hint.isNotEmpty()) Text(hint, style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.meta) },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Kasb.Amber,
            unfocusedBorderColor = Kasb.Line,
            focusedLabelColor = Kasb.Amber,
            unfocusedLabelColor = Kasb.Mut,
            focusedTextColor = Kasb.Txt,
            unfocusedTextColor = Kasb.Txt,
            cursorColor = Kasb.Amber,
            focusedContainerColor = Kasb.Card,
            unfocusedContainerColor = Kasb.Card
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun AddServerScreen(
    vm: AppVm,
    existing: Server?,
    onBack: () -> Unit,
    onSaved: (Server) -> Unit
) {
    var kind by remember { mutableStateOf(existing?.kind ?: ServerKind.XTREAM) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    val existingHost = existing?.host ?: ""
    var host by remember {
        mutableStateOf(existingHost.substringBeforeLast(":", existingHost).let { if (it.contains("/")) it else it })
    }
    var port by remember {
        mutableStateOf(
            if (existingHost.contains(":")) existingHost.substringAfterLast(":") else ""
        )
    }
    var user by remember { mutableStateOf(existing?.username ?: "") }
    var pass by remember { mutableStateOf(existing?.password ?: "") }
    var link by remember { mutableStateOf(existing?.m3uUrl ?: "") }
    var format by remember { mutableStateOf(existing?.liveFormat ?: vm.liveFormat) }

    Column(Modifier.fillMaxSize().background(Kasb.Ink).imePadding()) {
        TopBar(
            title = stringResource(if (existing == null) R.string.add_server else R.string.edit_server),
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(stringResource(R.string.type_xtream), kind == ServerKind.XTREAM) { kind = ServerKind.XTREAM }
                Chip(stringResource(R.string.type_m3u), kind == ServerKind.M3U) { kind = ServerKind.M3U }
            }
            Spacer(Modifier.height(2.dp))
            Field(stringResource(R.string.server_name), name, stringResource(R.string.server_name_hint)) { name = it }
            if (kind == ServerKind.XTREAM) {
                Field(stringResource(R.string.host), host, stringResource(R.string.host_only_hint)) { value ->
                    // accept "host:port" pasted into the host field
                    if (value.count { it == ':' } == 1 && value.substringAfter(":").toIntOrNull() != null) {
                        host = value.substringBefore(":")
                        port = value.substringAfter(":")
                    } else {
                        host = value
                    }
                }
                Field(stringResource(R.string.port), port, "8880") { port = it.filter { c -> c.isDigit() }.take(5) }
                Field(stringResource(R.string.username), user) { user = it }
                Field(stringResource(R.string.password), pass, password = true) { pass = it }
            } else {
                Field(stringResource(R.string.m3u_link), link, stringResource(R.string.m3u_hint)) { link = it }
            }
            if (kind == ServerKind.XTREAM) {
                Text(stringResource(R.string.live_format), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(stringResource(R.string.format_auto), format == "auto") { format = "auto" }
                    Chip(stringResource(R.string.format_hls), format == "m3u8") { format = "m3u8" }
                    Chip(stringResource(R.string.format_ts), format == "ts") { format = "ts" }
                }
            }
        }
        // the save action lives outside the scroll area so the keyboard can never hide it
        Column(
            Modifier
                .fillMaxWidth()
                .background(Kasb.Ink)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GradientButton(
                text = stringResource(R.string.save),
                modifier = Modifier.fillMaxWidth(),
                enabled = when (kind) {
                    ServerKind.XTREAM -> host.isNotBlank()
                    ServerKind.M3U -> link.isNotBlank()
                },
                onClick = {
                    val cleanHost = host.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
                    val withPort = if (port.isNotBlank() && !cleanHost.contains(":")) "$cleanHost:$port" else cleanHost
                    val server = Server(
                        id = existing?.id ?: vm.newId(),
                        name = name.ifBlank { if (kind == ServerKind.M3U) "M3U" else "السيرفر" },
                        kind = kind,
                        host = withPort,
                        username = user.trim(),
                        password = pass.trimEnd { it == '\n' || it == '\r' || it == ' ' },
                        m3uUrl = link.trim(),
                        liveFormat = format
                    )
                    vm.addServer(server)
                    onSaved(server)
                }
            )
            if (existing != null) {
                GhostButton(
                    text = stringResource(R.string.delete),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        vm.deleteServer(existing.id)
                        onBack()
                    }
                )
            }
        }
    }
}
