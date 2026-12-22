package com.example.azura_project.data.dao

// Menyediakan operasi Room untuk favorit berdasarkan akun pemilik dan kunci produk.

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
    // Membaca favorit milik akun yang diminta dengan urutan terbaru.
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
    // Memeriksa apakah produk sudah menjadi favorit akun tersebut.
    abstract suspend fun isFavorite(
        ownerId: String,
        productKey: String
    ): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    // Menyimpan favorit baru dan mengabaikan penyisipan yang melanggar kunci unik.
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
    // Menghapus favorit berdasarkan ID dan akun pemiliknya.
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
    // Menghapus favorit berdasarkan pasangan akun pemilik dan kunci produk.
    abstract suspend fun deleteFavoriteByKey(
        ownerId: String,
        productKey: String
    ): Int

    // Tambah atau hapus favorit secara atomik
    @Transaction
    // Menghapus favorit jika sudah ada atau menambahkannya jika belum ada, dalam satu transaksi lokal.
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