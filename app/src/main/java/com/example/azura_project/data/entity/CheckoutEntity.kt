package com.example.azura_project.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "checkouts")
data class CheckoutEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val fullName: String,
    val phone: String,
    val address: String,
    val productName: String,
    val price: String,
    val createdAt: Long = System.currentTimeMillis()
)
