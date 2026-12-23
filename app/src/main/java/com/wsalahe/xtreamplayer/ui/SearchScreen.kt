package com.wsalahe.xtreamplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wsalahe.xtreamplayer.AppVm
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.MediaItem
import com.wsalahe.xtreamplayer.data.Tab

@Composable
fun SearchScreen(
    vm: AppVm,
    onBack: () -> Unit,
    onPlay: (MediaItem, List<MediaItem>, Int) -> Unit,
    onOpenSeries: (MediaItem) -> Unit
) {
    var q = vm.query
    LaunchedEffect(q) { vm.searchAll(q) }
    Aurora(accent = Kasb.Amber) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(androidx.compose.ui.graphics.Color(0xFF15151F))
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) { Text("›", style = MaterialTheme.typography.titleLarge, color = Kasb.Txt) }
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.search_all), style = MaterialTheme.typography.displayLarge, fontSize = Kasb.Type.section)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = q,
                onValueChange = { q = it; vm.updateQuery(it) },
                placeholder = { Text(stringResource(R.string.search_all), style = MaterialTheme.typography.labelSmall) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Kasb.Mut, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Kasb.Amber,
                    unfocusedBorderColor = Kasb.Line,
                    focusedContainerColor = androidx.compose.ui.graphics.Color(0xFF15151F),
                    unfocusedContainerColor = androidx.compose.ui.graphics.Color(0xFF15151F),
                    focusedTextColor = Kasb.Txt,
                    unfocusedTextColor = Kasb.Txt,
                    cursorColor = Kasb.Amber
                ),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.weight(1f)) {
            when {
                vm.searching -> LoadingBox()
                vm.searchResults.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_results), style = MaterialTheme.typography.bodyMedium)
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(vm.searchResults, key = { it.tab.name + it.id }) { item ->
                        PosterCard(
                            item = item,
                            accent = when (item.tab) {
                                Tab.LIVE -> Kasb.Amber
                                Tab.MOVIES -> Kasb.Blue
                                else -> Kasb.Vio
                            },
                            modifier = Modifier.fillMaxWidth(),
                            showNumber = item.tab == Tab.LIVE,
                            isFav = vm.isFav(item),
                            onFavToggle = { vm.toggleFav(item) },
                            onClick = {
                                if (item.tab == Tab.SERIES) onOpenSeries(item)
                                else onPlay(item, vm.searchResults.filter { r -> r.tab == item.tab }, 0)
                            }
                        )
                    }
                }
            }
        }
    }
    }
}
