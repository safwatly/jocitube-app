package com.junkfood.seal.ui.page.playlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.junkfood.seal.database.objects.Playlist
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.ui.component.ConfirmButton
import com.junkfood.seal.ui.component.DismissButton
import com.junkfood.seal.ui.component.LargeTopAppBar
import com.junkfood.seal.util.DatabaseUtil
import com.junkfood.seal.util.PrefixMode
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsPage(
    onNavigateBack: () -> Unit,
    onOpenPlaylist: (Int) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val playlists by DatabaseUtil.getPlaylistsFlow()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var showCreate by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf<Playlist?>(null) }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.jocitube_playlists)) },
                navigationIcon = { BackButton(onNavigateBack) },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.jocitube_playlist_create),
                )
            }
        },
    ) { padding ->
        if (playlists.isEmpty()) {
            Text(
                text = stringResource(R.string.jocitube_playlist_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(padding)
                    .padding(24.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
            ) {
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistRow(
                        playlist = playlist,
                        onOpen = { onOpenPlaylist(playlist.id) },
                        onRename = { playlistToRename = playlist },
                        onDelete = { playlistToDelete = playlist },
                    )
                }
            }
        }
    }

    if (showCreate) {
        PlaylistEditorDialog(
            title = stringResource(R.string.jocitube_playlist_create),
            initialName = "",
            initialMode = PrefixMode.None,
            onDismiss = { showCreate = false },
            onConfirm = { name, mode ->
                scope.launch { DatabaseUtil.createPlaylist(name, mode.id) }
                showCreate = false
            },
        )
    }
    playlistToRename?.let { playlist ->
        PlaylistEditorDialog(
            title = stringResource(R.string.jocitube_playlist_rename),
            initialName = playlist.name,
            initialMode = PrefixMode.fromId(playlist.prefixMode),
            onDismiss = { playlistToRename = null },
            onConfirm = { name, mode ->
                scope.launch {
                    DatabaseUtil.renamePlaylist(playlist, name)
                    DatabaseUtil.updatePlaylistPrefixMode(playlist.copy(name = name.trim()), mode.id)
                }
                playlistToRename = null
            },
        )
    }
    playlistToDelete?.let { playlist ->
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            title = { Text(stringResource(R.string.jocitube_playlist_delete)) },
            text = { Text(stringResource(R.string.jocitube_playlist_delete_confirm)) },
            confirmButton = {
                ConfirmButton {
                    scope.launch { DatabaseUtil.deletePlaylist(playlist) }
                    playlistToDelete = null
                }
            },
            dismissButton = { DismissButton { playlistToDelete = null } },
        )
    }
}

@Composable
private fun PlaylistRow(
    playlist: Playlist,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val mode = PrefixMode.fromId(playlist.prefixMode)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onOpen)
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(playlist.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = when (mode) {
                    PrefixMode.None -> stringResource(R.string.jocitube_prefix_none)
                    PrefixMode.TwoDigit -> stringResource(R.string.jocitube_prefix_two)
                    PrefixMode.ThreeDigit -> stringResource(R.string.jocitube_prefix_three)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Outlined.MoreVert, contentDescription = null)
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.jocitube_playlist_rename)) },
                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onRename()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.jocitube_playlist_delete)) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
internal fun PlaylistEditorDialog(
    title: String,
    initialName: String,
    initialMode: PrefixMode,
    onDismiss: () -> Unit,
    onConfirm: (String, PrefixMode) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var mode by remember { mutableStateOf(initialMode) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.jocitube_playlist_name)) },
                )
                Text(
                    text = stringResource(R.string.jocitube_prefix_mode),
                    style = MaterialTheme.typography.titleSmall,
                )
                PrefixMode.entries.forEach { option ->
                    val label = when (option) {
                        PrefixMode.None -> stringResource(R.string.jocitube_prefix_none)
                        PrefixMode.TwoDigit -> stringResource(R.string.jocitube_prefix_two)
                        PrefixMode.ThreeDigit -> stringResource(R.string.jocitube_prefix_three)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { mode = option },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = mode == option, onClick = { mode = option })
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            ConfirmButton(enabled = name.isNotBlank()) { onConfirm(name.trim(), mode) }
        },
        dismissButton = { DismissButton(onClick = onDismiss) },
    )
}
