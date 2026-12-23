package com.wsalahe.xtreamplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wsalahe.xtreamplayer.AppVm
import com.wsalahe.xtreamplayer.BuildConfig
import com.wsalahe.xtreamplayer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(vm: AppVm, onOpenServers: () -> Unit, onAddServer: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Kasb.Ink)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium, fontSize = Kasb.Type.screen)

        // profile
        KasbCard(accent = Kasb.Vio, contentPadding = PaddingValues(14.dp)) {
            SettingHead(Glyph.FAV, Kasb.Vio, stringResource(R.string.profile_name))
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = vm.profileName,
                onValueChange = { vm.applyProfileName(it) },
                singleLine = true,
                placeholder = { Text("Waleed", style = MaterialTheme.typography.labelSmall) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Kasb.Amber,
                    unfocusedBorderColor = Kasb.Line,
                    focusedContainerColor = Color(0xFF101017),
                    unfocusedContainerColor = Color(0xFF101017),
                    focusedTextColor = Kasb.Txt,
                    unfocusedTextColor = Kasb.Txt,
                    cursorColor = Kasb.Amber
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // language
        KasbCard(accent = Kasb.Amber, contentPadding = PaddingValues(14.dp)) {
            SettingHead(Glyph.SEARCH, Kasb.Amber, stringResource(R.string.language))
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(stringResource(R.string.arabic), vm.language == "ar") { vm.applyLanguage("ar") }
                Chip(stringResource(R.string.english), vm.language == "en") { vm.applyLanguage("en") }
            }
        }

        // live stream format
        KasbCard(accent = Kasb.Blue, contentPadding = PaddingValues(14.dp)) {
            SettingHead(Glyph.LIVE, Kasb.Blue, stringResource(R.string.live_format))
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(stringResource(R.string.format_auto), vm.liveFormat == "auto") { vm.applyLiveFormat("auto") }
                Chip(stringResource(R.string.format_hls), vm.liveFormat == "m3u8") { vm.applyLiveFormat("m3u8") }
                Chip(stringResource(R.string.format_ts), vm.liveFormat == "ts") { vm.applyLiveFormat("ts") }
            }
        }

        // servers
        KasbCard(accent = Kasb.Gold, contentPadding = PaddingValues(14.dp)) {
            SettingHead(Glyph.SERVERS, Kasb.Gold, stringResource(R.string.servers))
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GhostButton(text = stringResource(R.string.servers), modifier = Modifier.weight(1f).height(44.dp), onClick = onOpenServers)
                GhostButton(text = stringResource(R.string.add_server), modifier = Modifier.weight(1f).height(44.dp), onClick = onAddServer)
            }
        }

        // about
        KasbCard(accent = null, contentPadding = PaddingValues(14.dp)) {
            SettingHead(Glyph.MOST, Kasb.Mut, stringResource(R.string.about))
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF101017))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("v" + BuildConfig.VERSION_NAME, style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.micro, color = Kasb.Mut)
                }
            }
        }

        Spacer(Modifier.height(Kasb.Space.bottomBar))
    }
}

@Composable
private fun SettingHead(glyph: Glyph, accent: Color, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            SectionGlyph(glyph, accent, Modifier.size(16.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontSize = Kasb.Type.card)
    }
}
