package com.example.azura_project.data.dao

// Menyediakan operasi Room untuk riwayat checkout lokal lama, terpisah dari pesanan Supabase.

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.azura_project.data.entity.CheckoutEntity

@Dao
interface CheckoutDao {
    @Query("SELECT * FROM checkouts ORDER BY createdAt DESC")
    // Membaca riwayat checkout lokal dari transaksi terbaru.
    suspend fun getAllCheckouts(): List<CheckoutEntity>

    @Insert
    // Menyimpan satu catatan checkout ke database lokal.
    suspend fun insertCheckout(checkout: CheckoutEntity)

    @Delete
    // Menghapus catatan checkout yang dipilih dari database lokal.
    suspend fun deleteCheckout(checkout: CheckoutEntity)
}
