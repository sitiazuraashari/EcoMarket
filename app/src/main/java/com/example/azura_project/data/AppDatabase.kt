package com.example.azura_project.data

// Menghubungkan aplikasi ke database Room di perangkat dan menyediakan migrasi agar data lama tetap terbaca.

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

    // Memberikan akses ke operasi tabel riwayat checkout lokal.
    abstract fun checkoutDao(): CheckoutDao
    // Memberikan akses ke operasi tabel keranjang lokal.
    abstract fun cartDao(): CartDao
    // Memberikan akses ke operasi tabel favorit lokal.
    abstract fun favoriteDao(): FavoriteDao

    // Menyediakan konstanta atau fungsi bersama yang dapat diakses tanpa membuat objek kelas.
    companion object {

        // Menambahkan deskripsi, kondisi, kekurangan, dan daftar foto ke tabel favorit lama.
        val MIGRATION_3_5 = object : Migration(3, 5) {

            // Menambahkan deskripsi, kondisi, kekurangan, dan daftar foto ke tabel favorit lama.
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

        // Membangun kembali tabel checkout dengan kolom yang benar sambil menyalin seluruh data lamanya.
        val MIGRATION_4_5 = object : Migration(4, 5) {

            // Membangun kembali tabel checkout dengan kolom yang benar sambil menyalin seluruh data lamanya.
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

        // Menambahkan ID produk pada keranjang/favorit serta ID penjual pada favorit.
        val MIGRATION_5_6 = object : Migration(5, 6) {

            // Menambahkan ID produk pada keranjang/favorit serta ID penjual pada favorit.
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
        // Menambahkan pemilik dan kunci produk favorit serta indeks unik agar favorit terpisah antar akun.
        val MIGRATION_6_7 = object : Migration(6, 7) {

            // Menambahkan pemilik dan kunci produk favorit serta indeks unik agar favorit terpisah antar akun.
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

        // Membuka satu instance Room yang dipakai bersama dan mendaftarkan jalur migrasi database.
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