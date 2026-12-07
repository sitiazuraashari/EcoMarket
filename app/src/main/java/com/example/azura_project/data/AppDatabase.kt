package com.example.azura_project.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.azura_project.data.dao.CartDao
import com.example.azura_project.data.dao.CheckoutDao
import com.example.azura_project.data.dao.FavoriteDao
import com.example.azura_project.data.entity.CartEntity
import com.example.azura_project.data.entity.CheckoutEntity
import com.example.azura_project.data.entity.FavoriteEntity

@Database(
    entities = [CheckoutEntity::class, CartEntity::class, FavoriteEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun checkoutDao(): CheckoutDao
    abstract fun cartDao(): CartDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "azura_app_database"
                )
                .fallbackToDestructiveMigration()
                .build().also { INSTANCE = it }
            }
    }
}
