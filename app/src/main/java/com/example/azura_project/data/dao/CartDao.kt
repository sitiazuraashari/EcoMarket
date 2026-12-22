package com.example.azura_project.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.azura_project.data.entity.CartEntity

@Dao
abstract class CartDao {

    @Query("SELECT * FROM cart_items ORDER BY createdAt DESC")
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
    abstract suspend fun isInCart(
        productId: Long?,
        productName: String
    ): Boolean

    // INSERT DATA INTERNAL

    @Insert
    protected abstract suspend fun insertCartItemInternal(
        item: CartEntity
    ): Long

    // TAMBAH BARANG TANPA DUPLIKAT

    @Transaction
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
    abstract suspend fun deleteCartItem(
        item: CartEntity
    )

    // KOSONGKAN KERANJANG

    @Query("DELETE FROM cart_items")
    abstract suspend fun clearCart()

    // HAPUS BERDASARKAN ID PRODUK

    @Query("DELETE FROM cart_items WHERE productId = :productId")
    abstract suspend fun deleteByProductId(
        productId: Long
    )
}