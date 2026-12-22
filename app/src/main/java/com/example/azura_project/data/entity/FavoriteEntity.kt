package com.example.azura_project.data.entity

// Mendefinisikan data favorit lokal beserta identitas pemilik, produk, dan salinan detail barang.

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Membuat kunci produk dari ID barang, atau nama barang untuk data lama tanpa ID.
fun favoriteProductKey(
    productId: Long?,
    productName: String
): String {
    return if (productId != null && productId > 0L) {
        "id:$productId"
    } else {
        "name:$productName"
    }
}

@Entity(
    tableName = "favorites",
    indices = [
        Index(
            value = ["ownerId", "productKey"],
            unique = true
        )
    ]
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
    val sellerId: String? = null,

    // ID akun yang menyimpan favorit
    @ColumnInfo(defaultValue = "''")
    val ownerId: String = "",

    @ColumnInfo(defaultValue = "''")
    val productKey: String = favoriteProductKey(
        productId,
        productName
    )
)