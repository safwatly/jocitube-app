package com.junkfood.seal.database.objects

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.junkfood.seal.util.PrefixMode

@Entity
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val sortOrder: Int,
    val prefixMode: String = PrefixMode.None.id,
)
