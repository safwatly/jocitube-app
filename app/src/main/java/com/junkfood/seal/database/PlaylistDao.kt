package com.junkfood.seal.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.junkfood.seal.database.objects.DownloadedVideoInfo
import com.junkfood.seal.database.objects.Playlist
import com.junkfood.seal.database.objects.PlaylistItem
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {

    @Query("SELECT * FROM Playlist ORDER BY sortOrder, id")
    fun getPlaylistsFlow(): Flow<List<Playlist>>

    @Query("SELECT * FROM Playlist WHERE id = :id")
    fun getPlaylistFlow(id: Int): Flow<Playlist?>

    @Query("SELECT * FROM Playlist WHERE id = :id")
    suspend fun getPlaylist(id: Int): Playlist?

    @Insert
    suspend fun insertPlaylist(playlist: Playlist): Long

    @Update
    suspend fun updatePlaylist(playlist: Playlist)

    @Delete
    suspend fun deletePlaylist(playlist: Playlist)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM Playlist")
    suspend fun nextPlaylistSortOrder(): Int

    @Query("SELECT * FROM PlaylistItem WHERE playlistId = :playlistId ORDER BY sortOrder, id")
    fun getItemsFlow(playlistId: Int): Flow<List<PlaylistItem>>

    @Query("SELECT * FROM PlaylistItem WHERE playlistId = :playlistId ORDER BY sortOrder, id")
    suspend fun getItems(playlistId: Int): List<PlaylistItem>

    @Query(
        """
        SELECT d.* FROM DownloadedVideoInfo d
        INNER JOIN PlaylistItem i ON i.downloadId = d.id
        WHERE i.playlistId = :playlistId
        ORDER BY i.sortOrder, i.id
        """
    )
    fun getDownloadsInPlaylistFlow(playlistId: Int): Flow<List<DownloadedVideoInfo>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertItem(item: PlaylistItem): Long

    @Update
    suspend fun updateItem(item: PlaylistItem)

    @Delete
    suspend fun deleteItem(item: PlaylistItem)

    @Query("DELETE FROM PlaylistItem WHERE playlistId = :playlistId AND downloadId = :downloadId")
    suspend fun deleteItem(playlistId: Int, downloadId: Int)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM PlaylistItem WHERE playlistId = :playlistId")
    suspend fun nextItemSortOrder(playlistId: Int): Int

    @Query("SELECT EXISTS(SELECT 1 FROM PlaylistItem WHERE playlistId = :playlistId AND downloadId = :downloadId)")
    suspend fun contains(playlistId: Int, downloadId: Int): Boolean

    @Transaction
    suspend fun addDownload(playlistId: Int, downloadId: Int) {
        if (contains(playlistId, downloadId)) return
        insertItem(
            PlaylistItem(
                playlistId = playlistId,
                downloadId = downloadId,
                sortOrder = nextItemSortOrder(playlistId),
            )
        )
    }
}
