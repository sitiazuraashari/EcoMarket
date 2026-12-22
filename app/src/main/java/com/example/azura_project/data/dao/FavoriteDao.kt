package com.example.azura_project.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.azura_project.data.entity.FavoriteEntity

@Dao
abstract class FavoriteDao {

    // Ambil favorit berdasarkan akun login
    @Query("""
        SELECT * FROM favorites
        WHERE ownerId = :ownerId
        AND ownerId != ''
        ORDER BY createdAt DESC
    """)
    abstract suspend fun getAllFavorites(
        ownerId: String
    ): List<FavoriteEntity>

    // Cek status favorit berdasarkan akun dan produk
    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM favorites
            WHERE ownerId = :ownerId
            AND ownerId != ''
            AND productKey = :productKey
        )
    """)
    abstract suspend fun isFavorite(
        ownerId: String,
        productKey: String
    ): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertFavorite(
        favorite: FavoriteEntity
    ): Long

    // Hapus favorit berdasarkan ID pemilik
    @Query("""
        DELETE FROM favorites
        WHERE ownerId = :ownerId
        AND ownerId != ''
        AND id = :favoriteId
    """)
    abstract suspend fun deleteFavorite(
        ownerId: String,
        favoriteId: Int
    ): Int

    @Query("""
        DELETE FROM favorites
        WHERE ownerId = :ownerId
        AND ownerId != ''
        AND productKey = :productKey
    """)
    abstract suspend fun deleteFavoriteByKey(
        ownerId: String,
        productKey: String
    ): Int

    // Tambah atau hapus favorit secara atomik
    @Transaction
    open suspend fun toggleFavorite(
        favorite: FavoriteEntity
    ): Boolean {

        require(favorite.ownerId.isNotBlank()) {
            "Silakan login terlebih dahulu"
        }

        val removed = deleteFavoriteByKey(
            favorite.ownerId,
            favorite.productKey
        )

        if (removed > 0) {
            return false
        }

        insertFavorite(
            favorite.copy(id = 0)
        )

        return isFavorite(
            favorite.ownerId,
            favorite.productKey
        )
    }
}