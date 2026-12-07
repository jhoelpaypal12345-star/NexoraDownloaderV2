package com.nexora.downloader.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "favorites",
    indices = [Index(value = ["target"], unique = true)]
)
data class FavoriteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val target: String, // Either numeric AFTVnews code or direct URL
    val isCode: Boolean,
    val createdAt: Long = System.currentTimeMillis()
)
