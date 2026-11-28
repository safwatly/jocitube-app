package com.junkfood.seal.ui.page.playlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.junkfood.seal.R
import com.junkfood.seal.database.objects.DownloadedVideoInfo
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.ui.component.DismissButton
import com.junkfood.seal.ui.component.LargeTopAppBar
import com.junkfood.seal.util.DatabaseUtil
import com.junkfood.seal.util.PlaylistPrefixing
import com.junkfood.seal.util.PrefixMode
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailPage(
    playlistId: Int,
    onNavigateBack: () -> Unit,
    onCopyToSdCard: (Int) -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val playlist by DatabaseUtil.getPlaylistFlow(playlistId)
        .collectAsStateWithLifecycle(initialValue = null)
    val tracks by DatabaseUtil.getDownloadsInPlaylistFlow(playlistId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val downloads by DatabaseUtil.getDownloadHistoryFlow()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    val mode = PrefixMode.fromId(playlist?.prefixMode)
    val exportNames = remember(tracks, mode) {
        PlaylistPrefixing.renumber(tracks.map { it.videoPath }, mode)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(playlist?.name ?: stringResource(R.string.jocitube_playlists)) },
                navigationIcon = { BackButton(onNavigateBack) },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.jocitube_playlist_add),
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            item {
                Column {
                Text(
                    text = stringResource(R.string.jocitube_prefix_mode),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    PrefixMode.entries.forEach { option ->
                        val label = when (option) {
                            PrefixMode.None -> stringResource(R.string.jocitube_prefix_none)
                            PrefixMode.TwoDigit -> stringResource(R.string.jocitube_prefix_two)
                            PrefixMode.ThreeDigit -> stringResource(R.string.jocitube_prefix_three)
                        }
                        FilterChip(
                            selected = mode == option,
                            onClick = {
                                val current = playlist ?: return@FilterChip
                                scope.launch {
                                    DatabaseUtil.updatePlaylistPrefixMode(current, option.id)
                                }
                            },
                            label = { Text(label) },
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                }
                TextButton(
                    onClick = { onCopyToSdCard(playlistId) },
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Text(stringResource(R.string.jocitube_sd_copy))
                }
                }
            }
            if (tracks.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.jocitube_playlist_no_tracks),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            } else {
                itemsIndexed(tracks, key = { _, item -> item.id }) { index, track ->
                    TrackRow(
                        title = track.videoTitle,
                        exportName = exportNames.getOrElse(index) { track.videoPath },
                        onRemove = {
                            scope.launch {
                                DatabaseUtil.removeDownloadFromPlaylist(playlistId, track.id)
                            }
                        },
                    )
                }
            }
        }
    }

    if (showAdd) {
        AddDownloadDialog(
            downloads = downloads,
            alreadyAddedIds = tracks.map { it.id }.toSet(),
            onDismiss = { showAdd = false },
            onAdd = { download ->
                scope.launch {
                    DatabaseUtil.addDownloadToPlaylist(playlistId, download.id)
                }
            },
        )
    }
}

@Composable
private fun TrackRow(
    title: String,
    exportName: String,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.jocitube_prefix_preview, exportName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.jocitube_playlist_remove_track),
            )
        }
    }
}

@Composable
private fun AddDownloadDialog(
    downloads: List<DownloadedVideoInfo>,
    alreadyAddedIds: Set<Int>,
    onDismiss: () -> Unit,
    onAdd: (DownloadedVideoInfo) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.jocitube_playlist_add_title)) },
        text = {
            if (downloads.isEmpty()) {
                Text(stringResource(R.string.jocitube_playlist_no_downloads))
            } else {
                LazyColumn {
                    itemsIndexed(downloads, key = { _, item -> item.id }) { _, download ->
                        val added = download.id in alreadyAddedIds
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(enabled = !added) {
                                    onAdd(download)
                                    onDismiss()
                                }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(
                                text = download.videoTitle.ifBlank { download.videoPath },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            if (added) {
                                Text(
                                    text = stringResource(R.string.jocitube_playlist_already_added),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { DismissButton(onClick = onDismiss) },
    )
}
