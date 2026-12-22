package com.example.azura_project.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.azura_project.data.dao.CartDao
import com.example.azura_project.data.dao.CheckoutDao
import com.example.azura_project.data.dao.FavoriteDao
import com.example.azura_project.data.entity.CartEntity
import com.example.azura_project.data.entity.CheckoutEntity
import com.example.azura_project.data.entity.FavoriteEntity

@Database(
    entities = [
        CheckoutEntity::class,
        CartEntity::class,
        FavoriteEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun checkoutDao(): CheckoutDao
    abstract fun cartDao(): CartDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {

        val MIGRATION_3_5 = object : Migration(3, 5) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    "ALTER TABLE favorites ADD COLUMN description TEXT NOT NULL DEFAULT ''"
                )

                db.execSQL(
                    "ALTER TABLE favorites ADD COLUMN condition TEXT NOT NULL DEFAULT ''"
                )

                db.execSQL(
                    "ALTER TABLE favorites ADD COLUMN defects TEXT NOT NULL DEFAULT ''"
                )

                db.execSQL(
                    "ALTER TABLE favorites ADD COLUMN photoUrlsJson TEXT NOT NULL DEFAULT '[]'"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL("""
                    CREATE TABLE checkouts_restored (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        fullName TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        address TEXT NOT NULL,
                        productName TEXT NOT NULL,
                        price TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    INSERT INTO checkouts_restored (
                        id, fullName, phone, address,
                        productName, price, createdAt
                    )
                    SELECT
                        id, fullName, phone, address,
                        productName, price, createdAt
                    FROM checkouts
                """.trimIndent())

                db.execSQL("DROP TABLE checkouts")

                db.execSQL(
                    "ALTER TABLE checkouts_restored RENAME TO checkouts"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    "ALTER TABLE cart_items ADD COLUMN productId INTEGER"
                )

                db.execSQL(
                    "ALTER TABLE favorites ADD COLUMN productId INTEGER"
                )

                db.execSQL(
                    "ALTER TABLE favorites ADD COLUMN sellerId TEXT"
                )
            }
        }

        // Migration untuk memisahkan favorit setiap akun
        val MIGRATION_6_7 = object : Migration(6, 7) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    "ALTER TABLE favorites ADD COLUMN ownerId TEXT NOT NULL DEFAULT ''"
                )

                db.execSQL(
                    "ALTER TABLE favorites ADD COLUMN productKey TEXT NOT NULL DEFAULT ''"
                )

                // Favorit lama belum mempunyai informasi pemilik
                db.execSQL(
                    "UPDATE favorites SET productKey = 'legacy:' || id"
                )

                db.execSQL(
                    "DROP INDEX IF EXISTS index_favorites_productName"
                )

                db.execSQL("""
                    CREATE UNIQUE INDEX
                    index_favorites_ownerId_productKey
                    ON favorites (ownerId, productKey)
                """.trimIndent())
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =

            INSTANCE ?: synchronized(this) {

                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "azura_app_database"
                )
                    .addMigrations(
                        MIGRATION_3_5,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .build()
                    .also {
                        INSTANCE = it
                    }
            }
    }
}