package com.nexora.downloader.data.repository

import com.nexora.downloader.data.db.FavoriteDao
import com.nexora.downloader.data.db.FavoriteEntity
import kotlinx.coroutines.flow.Flow

class FavoriteRepository(private val favoriteDao: FavoriteDao) {

    fun observeAll(): Flow<List<FavoriteEntity>> = favoriteDao.observeAll()

    suspend fun addFavorite(title: String, target: String, isCode: Boolean): Long {
        val cleanTitle = title.trim().ifBlank { if (isCode) "Código $target" else target }
        return favoriteDao.upsert(
            FavoriteEntity(
                title = cleanTitle,
                target = target.trim(),
                isCode = isCode
            )
        )
    }

    suspend fun deleteById(id: Long) = favoriteDao.deleteById(id)

    suspend fun existsByTarget(target: String): Boolean = favoriteDao.existsByTarget(target.trim())
}
