package com.example.azura_project.data.entity

// Mendefinisikan kolom satu barang dalam tabel keranjang lokal Room.

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cart_items")
data class CartEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val productName: String,

    val price: String,

    val quantity: Int = 1,

    val imageRes: Int = 0,

    val createdAt: Long = System.currentTimeMillis(),

    val productId: Long? = null
)