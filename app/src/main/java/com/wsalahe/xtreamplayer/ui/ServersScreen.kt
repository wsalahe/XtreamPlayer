package com.wsalahe.xtreamplayer.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.wsalahe.xtreamplayer.AppVm
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.Server
import com.wsalahe.xtreamplayer.data.ServerKind
import com.wsalahe.xtreamplayer.data.UserInfo

private fun serverLine(server: Server): String =
    if (server.kind == ServerKind.M3U) server.m3uUrl
    else "${server.host}\n${server.username}\n${server.password}"

@Composable
fun ServersManagerScreen(
    vm: AppVm,
    onOpen: (Server) -> Unit,
    onAdd: () -> Unit,
    onEdit: (Server) -> Unit,
    onBack: (() -> Unit)?
) {
    var filter by remember { mutableStateOf("") }
    var qrServer by remember { mutableStateOf<Server?>(null) }
    val context = LocalContext.current
    val shown = vm.servers.filter {
        filter.isBlank() || it.name.contains(filter, true) || it.host.contains(filter, true)
    }
    val online = vm.servers.count { (vm.statuses[it.id])?.active == true }
    val activeName = vm.current?.name ?: "—"

    Column(Modifier.fillMaxSize().background(Kasb.Ink)) {
        TopBar(
            title = stringResource(R.string.servers),
            subtitle = null,
            onBack = onBack
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatTile(stringResource(R.string.servers_count), vm.servers.size.toString(), Modifier.weight(1f))
            StatTile(stringResource(R.string.active), activeName, Modifier.weight(1f))
            StatTile(stringResource(R.string.online), online.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = filter,
            onValueChange = { filter = it },
            placeholder = { Text(stringResource(R.string.search), style = MaterialTheme.typography.labelSmall) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Kasb.Amber,
                unfocusedBorderColor = Kasb.Line,
                focusedContainerColor = Kasb.Card,
                unfocusedContainerColor = Kasb.Card,
                focusedTextColor = Kasb.Txt,
                unfocusedTextColor = Kasb.Txt,
                cursorColor = Kasb.Amber
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(shown, key = { it.id }) { server ->
                ServerCard(
                    server = server,
                    info = vm.statuses[server.id],
                    ping = vm.pings[server.id],
                    isActive = vm.current?.id == server.id,
                    isFav = vm.favServers.contains(server.id),
                    onClick = { onOpen(server) },
                    onTest = { vm.refreshStatus(server) },
                    onFav = { vm.toggleFavouriteServer(server.id) },
                    onEdit = { onEdit(server) },
                    onCopy = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("server", serverLine(server)))
                    },
                    onShare = {
                        val i = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, serverLine(server))
                        }
                        context.startActivity(Intent.createChooser(i, server.name))
                    },
                    onQr = { qrServer = server },
                    onDelete = { vm.deleteServer(server.id) }
                )
            }
        }
        GradientButton(
            text = stringResource(R.string.add_server),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            onClick = onAdd
        )
    }

    val qr = qrServer
    if (qr != null) {
        AlertDialog(
            onDismissRequest = { qrServer = null },
            containerColor = Kasb.Card,
            title = { Text(qr.name, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val bmp = remember(qr.id) { qrBitmap(serverLine(qr)) }
                    if (bmp != null) {
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.size(220.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(serverLine(qr), style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { qrServer = null }) {
                    Text(stringResource(R.string.close), color = Kasb.Amber)
                }
            }
        )
    }
}

private fun qrBitmap(text: String): Bitmap? = runCatching {
    val size = 512
    val matrix = MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    for (x in 0 until size) for (y in 0 until size) {
        bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
    }
    bmp
}.getOrNull()

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Kasb.Card)
            .border(1.dp, Kasb.Line, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 10.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontSize = Kasb.Type.card, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.micro)
    }
}

@Composable
private fun ServerCard(
    server: Server,
    info: UserInfo?,
    ping: Long?,
    isActive: Boolean,
    isFav: Boolean,
    onClick: () -> Unit,
    onTest: () -> Unit,
    onFav: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onQr: () -> Unit,
    onDelete: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Kasb.Card)
            .border(if (focused) 2.dp else 1.dp, if (focused) Kasb.Amber else if (isActive) Kasb.Blue else Kasb.Line, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Kasb.Vio, Kasb.Blue))),
                contentAlignment = Alignment.Center
            ) {
                Text(server.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(server.name, style = MaterialTheme.typography.titleMedium, fontSize = Kasb.Type.card, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (server.kind == ServerKind.M3U) server.m3uUrl else server.host,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = Kasb.Type.micro,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (info != null && info.expDate > 0) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (info.daysLeft > 7) Color(0x225EEAD4) else Color(0x22FBBF24))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.days_left_fmt, info.daysLeft),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = Kasb.Type.micro,
                        color = if (info.daysLeft > 7) Kasb.Amber else Kasb.Gold
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (info?.active == true) stringResource(R.string.active) else stringResource(R.string.status_unknown),
                style = MaterialTheme.typography.labelSmall,
                fontSize = Kasb.Type.micro,
                color = if (info?.active == true) Kasb.Amber else Kasb.Red
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (info != null && info.expDate > 0) expiryText(info.expDate) else "—",
                style = MaterialTheme.typography.labelSmall,
                fontSize = Kasb.Type.micro
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (ping != null && ping >= 0) "$ping ${stringResource(R.string.ms)}" else "—",
                style = MaterialTheme.typography.labelSmall,
                fontSize = Kasb.Type.micro,
                color = Kasb.Mut
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = server.username.ifEmpty { "—" },
                style = MaterialTheme.typography.labelSmall,
                fontSize = Kasb.Type.micro
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = (info?.activeCons ?: 0).toString() + "/" + (info?.maxConnections ?: 0) + " " + stringResource(R.string.connections),
                style = MaterialTheme.typography.labelSmall,
                fontSize = Kasb.Type.micro,
                color = if (info?.limitReached == true) Kasb.Gold else Kasb.Mut
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SmallAction(stringResource(R.string.test), onTest)
            SmallAction(if (isFav) "★" else "☆", onFav)
            SmallAction(stringResource(R.string.edit), onEdit)
            SmallAction(stringResource(R.string.copy), onCopy)
            SmallAction(stringResource(R.string.share), onShare)
            SmallAction("QR", onQr)
            SmallAction(stringResource(R.string.delete), onDelete, danger = true)
        }
    }
}

@Composable
private fun SmallAction(label: String, onClick: () -> Unit, danger: Boolean = false) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Kasb.Card2)
            .border(1.dp, Kasb.Line, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = Kasb.Type.micro,
            color = if (danger) Kasb.Red else Kasb.Txt
        )
    }
}
