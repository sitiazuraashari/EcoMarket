package com.example.azura_project.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "favorites",
    indices = [Index(value = ["productName"], unique = true)]
)
data class FavoriteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val productName: String,
    val price: String,
    val imageRes: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val description: String = "",
    val condition: String = "",
    val defects: String = "",
    val photoUrlsJson: String = "[]",
    val productId: Long? = null,
    val sellerId: String? = null
)
