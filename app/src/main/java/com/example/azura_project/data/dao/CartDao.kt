package com.example.azura_project.data.dao

// Menyediakan operasi Room untuk membaca, menambah tanpa duplikat, dan menghapus keranjang lokal.

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.azura_project.data.entity.CartEntity

@Dao
abstract class CartDao {

    @Query("SELECT * FROM cart_items ORDER BY createdAt DESC")
    // Membaca semua barang keranjang lokal dengan urutan penambahan terbaru.
    abstract suspend fun getAllCartItems(): List<CartEntity>

    // CEK APAKAH BARANG SUDAH ADA DI KERANJANG

    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM cart_items
            WHERE 
                (:productId IS NOT NULL AND productId = :productId)
                OR (
                    productName = :productName
                    AND (productId IS NULL OR :productId IS NULL)
                )
        )
    """)
    // Memeriksa keberadaan produk di keranjang; memakai ID produk atau kecocokan nama untuk data lama.
    abstract suspend fun isInCart(
        productId: Long?,
        productName: String
    ): Boolean

    // INSERT DATA INTERNAL

    @Insert
    // Menyisipkan satu baris keranjang melalui Room dan mengembalikan ID hasil penyimpanan.
    protected abstract suspend fun insertCartItemInternal(
        item: CartEntity
    ): Long

    // TAMBAH BARANG TANPA DUPLIKAT

    @Transaction
    // Memeriksa duplikasi lalu menambah produk ke keranjang dalam satu transaksi Room.
    open suspend fun insertCartItem(
        item: CartEntity
    ): Boolean {

        val productId = item.productId
            ?.takeIf { it > 0 }

        val sudahAda = isInCart(
            productId = productId,
            productName = item.productName
        )

        if (sudahAda) {
            return false
        }

        insertCartItemInternal(
            item.copy(productId = productId)
        )

        return true
    }

    // HAPUS SATU BARANG

    @Delete
    // Menghapus barang yang dipilih dari keranjang lokal.
    abstract suspend fun deleteCartItem(
        item: CartEntity
    )

    // KOSONGKAN KERANJANG

    @Query("DELETE FROM cart_items")
    // Menghapus seluruh isi keranjang lokal.
    abstract suspend fun clearCart()

    // HAPUS BERDASARKAN ID PRODUK

    @Query("DELETE FROM cart_items WHERE productId = :productId")
    // Menghapus baris keranjang yang terhubung dengan ID produk tertentu.
    abstract suspend fun deleteByProductId(
        productId: Long
    )
}