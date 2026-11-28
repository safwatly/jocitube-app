package com.junkfood.seal.ui.page.sdcard

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.junkfood.seal.R
import com.junkfood.seal.database.objects.DownloadedVideoInfo
import com.junkfood.seal.database.objects.Playlist
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.ui.component.LargeTopAppBar
import com.junkfood.seal.util.DatabaseUtil
import com.junkfood.seal.util.LowEndPlayerCheck
import com.junkfood.seal.util.PlayerCheckResult
import com.junkfood.seal.util.PlayerFlag
import com.junkfood.seal.util.PlaylistPrefixing
import com.junkfood.seal.util.PrefixMode
import com.junkfood.seal.util.SdCardManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SdCardPage(
    playlistId: Int? = null,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scope = rememberCoroutineScope()
    val playlists by DatabaseUtil.getPlaylistsFlow()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var treeUri by remember { mutableStateOf(SdCardManager.savedTreeUri()) }
    var space by remember { mutableStateOf<SdCardManager.Space?>(null) }
    var selectedId by remember { mutableStateOf(playlistId) }
    var checkResult by remember { mutableStateOf<PlayerCheckResult?>(null) }
    var neededBytes by remember { mutableStateOf(0L) }
    var copyItems by remember { mutableStateOf<List<SdCardManager.CopyItem>>(emptyList()) }
    var copying by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var progressName by remember { mutableStateOf("") }
    var copyResult by remember { mutableStateOf<SdCardManager.CopyResult?>(null) }

    val selected = playlists.firstOrNull { it.id == selectedId }

    val picker = rememberLauncherForActivityResult(
        object : ActivityResultContracts.OpenDocumentTree() {
            override fun createIntent(context: Context, input: Uri?): Intent {
                return super.createIntent(context, input).apply {
                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                }
            }
        }
    ) { uri ->
        uri?.let {
            runCatching { SdCardManager.persistTreePermission(context, it) }
            treeUri = it
            space = SdCardManager.querySpace(context, it)
        }
    }

    LaunchedEffect(treeUri) {
        treeUri?.let { space = SdCardManager.querySpace(context, it) }
    }

    LaunchedEffect(selectedId, playlists) {
        val playlist = playlists.firstOrNull { it.id == selectedId }
        if (playlist == null) {
            checkResult = null
            copyItems = emptyList()
            neededBytes = 0L
            return@LaunchedEffect
        }
        val prepared = withContext(Dispatchers.IO) {
            val tracks = DatabaseUtil.getDownloadsInPlaylistFlow(playlist.id).first()
            prepareCopy(context, playlist, tracks)
        }
        copyItems = prepared.items
        neededBytes = prepared.neededBytes
        checkResult = prepared.check
    }

    val enough = SdCardManager.hasEnoughSpace(space, neededBytes)
    val canCopy = treeUri != null && selected != null && copyItems.isNotEmpty() &&
        !copying && enough != false

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.jocitube_sd_card)) },
                navigationIcon = { BackButton(onNavigateBack) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.jocitube_sd_unverified),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            item {
                Text(
                    text = stringResource(R.string.jocitube_sd_pick),
                    style = MaterialTheme.typography.titleMedium,
                )
                TextButton(onClick = { picker.launch(null) }) {
                    Text(
                        if (treeUri == null) stringResource(R.string.jocitube_sd_choose)
                        else stringResource(R.string.jocitube_sd_change)
                    )
                }
                if (treeUri != null) {
                    val spaceText = space?.let {
                        stringResource(
                            R.string.jocitube_sd_space,
                            formatBytes(it.freeBytes),
                            formatBytes(it.totalBytes),
                        )
                    } ?: stringResource(R.string.jocitube_sd_space_unknown)
                    Text(spaceText, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (playlistId == null) {
                item {
                    Text(
                        text = stringResource(R.string.jocitube_sd_choose_playlist),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                if (playlists.isEmpty()) {
                    item { Text(stringResource(R.string.jocitube_playlist_empty)) }
                } else {
                    items(playlists, key = { it.id }) { playlist ->
                        val selectedRow = playlist.id == selectedId
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selectedRow) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { selectedId = playlist.id }
                                .padding(vertical = 8.dp),
                        )
                    }
                }
            } else if (selected != null) {
                item {
                    Text(selected.name, style = MaterialTheme.typography.titleMedium)
                }
            }
            checkResult?.let { result ->
                item {
                    Text(
                        text = stringResource(R.string.jocitube_sd_flags_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (result.flags.isEmpty()) {
                        Text(stringResource(R.string.jocitube_sd_flags_none))
                    }
                }
                items(result.flags) { flag ->
                    FlagRow(flag)
                }
            }
            if (neededBytes > 0L) {
                item {
                    Text(
                        text = when (enough) {
                            true -> stringResource(R.string.jocitube_sd_will_fit, formatBytes(neededBytes))
                            false -> stringResource(R.string.jocitube_sd_will_not_fit, formatBytes(neededBytes))
                            null -> stringResource(
                                R.string.jocitube_sd_space_unknown_copy,
                                formatBytes(neededBytes),
                            )
                        },
                        color = if (enough == false) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            item {
                Button(
                    onClick = {
                        val uri = treeUri ?: return@Button
                        val playlist = selected ?: return@Button
                        copying = true
                        copyResult = null
                        scope.launch {
                            val result = SdCardManager.copyPlaylist(
                                context = context,
                                treeUri = uri,
                                playlistName = playlist.name,
                                items = copyItems,
                                onProgress = { done, total, name ->
                                    progress = done to total
                                    progressName = name
                                },
                            )
                            copyResult = result
                            copying = false
                            progress = null
                        }
                    },
                    enabled = canCopy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(vertical = 8.dp),
                ) {
                    Text(stringResource(R.string.jocitube_sd_copy))
                }
            }
            if (copying) {
                item {
                    val p = progress
                    if (p != null && p.second > 0) {
                        LinearProgressIndicator(
                            progress = (p.first / p.second.toFloat()).coerceIn(0f, 1f),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(
                                R.string.jocitube_sd_copy_progress,
                                p.first.coerceAtMost(p.second),
                                p.second,
                                progressName,
                            )
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            copyResult?.let { result ->
                item {
                    Text(
                        text = stringResource(
                            R.string.jocitube_sd_copy_done,
                            result.copied,
                            result.folderName,
                        )
                    )
                    if (result.skippedExisting.isNotEmpty()) {
                        Text(
                            stringResource(
                                R.string.jocitube_sd_copy_skipped,
                                result.skippedExisting.size,
                            )
                        )
                    }
                    if (result.failed.isNotEmpty()) {
                        Text(
                            stringResource(R.string.jocitube_sd_copy_failed, result.failed.size),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

private fun prepareCopy(
    context: Context,
    playlist: Playlist,
    tracks: List<DownloadedVideoInfo>,
): PreparedCopy {
    val mode = PrefixMode.fromId(playlist.prefixMode)
    val destNames = PlaylistPrefixing.renumber(tracks.map { it.videoPath }, mode)
    val items = tracks.zip(destNames) { track, dest ->
        SdCardManager.CopyItem(sourcePath = track.videoPath, destName = dest)
    }
    val infos = items.map { item ->
        val (header, tail) = SdCardManager.readHeaderAndTail(context, item.sourcePath)
        LowEndPlayerCheck.inspect(item.destName, header, tail)
    }
    return PreparedCopy(
        items = items,
        neededBytes = SdCardManager.neededBytes(items.map { it.sourcePath }),
        check = LowEndPlayerCheck.check(infos),
    )
}

private data class PreparedCopy(
    val items: List<SdCardManager.CopyItem>,
    val neededBytes: Long,
    val check: PlayerCheckResult,
)

@Composable
private fun FlagRow(flag: PlayerFlag) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(flag.message, style = MaterialTheme.typography.bodyMedium)
        flag.suggestion?.let { suggestion ->
            Text(
                text = stringResource(R.string.jocitube_sd_latin_suggestion, suggestion),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble() / 1024.0
    var unit = 0
    while (value >= 1024.0 && unit < units.lastIndex) {
        value /= 1024.0
        unit++
    }
    return String.format(Locale.US, if (value >= 10) "%.0f %s" else "%.1f %s", value, units[unit])
}
