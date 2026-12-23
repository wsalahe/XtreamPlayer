package com.wsalahe.xtreamplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wsalahe.xtreamplayer.AppVm
import com.wsalahe.xtreamplayer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(vm: AppVm, onOpenServers: () -> Unit, onAddServer: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Kasb.Ink)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium, fontSize = 22.sp)
        Spacer(Modifier.height(2.dp))
        Text(stringResource(R.string.profile_name), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = vm.profileName,
            onValueChange = { vm.applyProfileName(it) },
            singleLine = true,
            placeholder = { Text("Waleed", style = MaterialTheme.typography.labelSmall) },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Kasb.Teal,
                unfocusedBorderColor = Kasb.Line,
                focusedContainerColor = Kasb.Card,
                unfocusedContainerColor = Kasb.Card,
                focusedTextColor = Kasb.Txt,
                unfocusedTextColor = Kasb.Txt,
                cursorColor = Kasb.Teal
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(stringResource(R.string.arabic), vm.language == "ar") { vm.applyLanguage("ar") }
            Chip(stringResource(R.string.english), vm.language == "en") { vm.applyLanguage("en") }
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.live_format), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(stringResource(R.string.format_auto), vm.liveFormat == "auto") { vm.applyLiveFormat("auto") }
            Chip(stringResource(R.string.format_hls), vm.liveFormat == "m3u8") { vm.applyLiveFormat("m3u8") }
            Chip(stringResource(R.string.format_ts), vm.liveFormat == "ts") { vm.applyLiveFormat("ts") }
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.servers), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton(text = stringResource(R.string.servers), onClick = onOpenServers)
            GhostButton(text = stringResource(R.string.add_server), onClick = onAddServer)
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.about), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(6.dp))
        Text("v" + com.wsalahe.xtreamplayer.BuildConfig.VERSION_NAME, style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(30.dp))
    }
}
