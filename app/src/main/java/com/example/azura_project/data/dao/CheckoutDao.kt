package com.example.azura_project.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.azura_project.data.entity.CheckoutEntity

@Dao
interface CheckoutDao {
    @Query("SELECT * FROM checkouts ORDER BY createdAt DESC")
    suspend fun getAllCheckouts(): List<CheckoutEntity>

    @Insert
    suspend fun insertCheckout(checkout: CheckoutEntity)

    @Delete
    suspend fun deleteCheckout(checkout: CheckoutEntity)
}
