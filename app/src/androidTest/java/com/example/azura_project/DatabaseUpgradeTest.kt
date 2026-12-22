package com.example.azura_project

// Menguji migrasi Room memakai database lama buatan agar kolom dan data tetap sesuai setelah upgrade.

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.azura_project.data.AppDatabase
import com.example.azura_project.data.entity.CartEntity
import com.example.azura_project.data.entity.CheckoutEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseUpgradeTest {
    @Test
    // Memastikan migrasi dari versi 3 mempertahankan data lokal yang sudah ada.
    fun upgradeFromVersion3PreservesExistingData() = verifyUpgrade(3)

    @Test
    // Memastikan migrasi versi 4 mengembalikan struktur checkout dan menjaga isinya.
    fun upgradeFromVersion4RestoresCheckoutColumnsAndPreservesExistingData() = verifyUpgrade(4)

    @Test
    // Memastikan migrasi versi 5 mempertahankan data dan menambahkan referensi produk.
    fun upgradeFromVersion5PreservesDataAndAddsProductReferences() = verifyUpgrade(5)

    // Membuat database versi lama, menjalankan migrasi, lalu membandingkan data dan struktur hasilnya.
    private fun verifyUpgrade(fromVersion: Int) = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "upgrade-feature-test-$fromVersion.db"
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            old.execSQL("CREATE TABLE favorites (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, productName TEXT NOT NULL, price TEXT NOT NULL, imageRes INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
            old.execSQL("CREATE UNIQUE INDEX index_favorites_productName ON favorites(productName)")
            old.execSQL("CREATE TABLE checkouts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, fullName TEXT NOT NULL, phone TEXT NOT NULL, address TEXT NOT NULL, productName TEXT NOT NULL, price TEXT NOT NULL, createdAt INTEGER NOT NULL)")
            old.execSQL("CREATE TABLE cart_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, productName TEXT NOT NULL, price TEXT NOT NULL, quantity INTEGER NOT NULL, imageRes INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
            old.execSQL("INSERT INTO favorites VALUES (1, 'Buku uji', 'Rp25.000', 0, 123)")
            old.execSQL("INSERT INTO checkouts VALUES (1, 'Pembeli uji', '0800000000', 'Alamat uji', 'Buku uji', 'Rp25.000', 123)")
            old.execSQL("INSERT INTO cart_items VALUES (1, 'Keranjang lama', 'Rp10.000', 2, 0, 123)")
            if (fromVersion >= 4) {
                // Reproduce the schema of the previously built APK, including its now-removed fields.
                old.execSQL("ALTER TABLE favorites ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                old.execSQL("ALTER TABLE favorites ADD COLUMN condition TEXT NOT NULL DEFAULT ''")
                old.execSQL("ALTER TABLE favorites ADD COLUMN defects TEXT NOT NULL DEFAULT ''")
                old.execSQL("ALTER TABLE favorites ADD COLUMN photoUrlsJson TEXT NOT NULL DEFAULT '[]'")
                old.execSQL("UPDATE favorites SET condition = 'Bekas Baik', defects = 'Goresan kecil'")
            }
            if (fromVersion == 4) {
                old.execSQL("ALTER TABLE checkouts ADD COLUMN trackingToken TEXT NOT NULL DEFAULT ''")
                old.execSQL("ALTER TABLE checkouts ADD COLUMN orderStatus TEXT NOT NULL DEFAULT ''")
                old.execSQL("ALTER TABLE checkouts ADD COLUMN synced INTEGER NOT NULL DEFAULT 0")
                old.execSQL("ALTER TABLE checkouts ADD COLUMN statusCheckedAt INTEGER NOT NULL DEFAULT 0")
            }
            old.version = fromVersion
        }
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(AppDatabase.MIGRATION_3_5, AppDatabase.MIGRATION_4_5, AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7).build()
        try {
            assertTrue(db.favoriteDao().getAllFavorites("akun-a").isEmpty())
            db.openHelper.writableDatabase.execSQL("UPDATE favorites SET ownerId = 'akun-a'")
            val favorite = db.favoriteDao().getAllFavorites("akun-a").single()
            assertEquals("Buku uji", favorite.productName)
            assertEquals("[]", favorite.photoUrlsJson)
            if (fromVersion >= 4) {
                assertEquals("Bekas Baik", favorite.condition)
                assertEquals("Goresan kecil", favorite.defects)
            }
            val order = db.checkoutDao().getAllCheckouts().single()
            assertEquals(CheckoutEntity(1, "Pembeli uji", "0800000000", "Alamat uji", "Buku uji", "Rp25.000", 123), order)
            db.openHelper.readableDatabase.query("SELECT * FROM checkouts LIMIT 0").use { cursor ->
                assertEquals(setOf("id", "fullName", "phone", "address", "productName", "price", "createdAt"), cursor.columnNames.toSet())
            }
            db.checkoutDao().insertCheckout(order.copy(id = 0, productName = "Pesanan baru"))
            assertEquals(2, db.checkoutDao().getAllCheckouts().size)
            assertEquals("Keranjang lama", db.cartDao().getAllCartItems().single().productName)
            assertNull(db.cartDao().getAllCartItems().single().productId)
            assertNull(favorite.productId)
            assertNull(favorite.sellerId)
            assertEquals(0, db.favoriteDao().deleteFavorite("akun-b", favorite.id))
            assertEquals(1, db.favoriteDao().deleteFavorite("akun-a", favorite.id))
            assertFalse(db.favoriteDao().isFavorite("akun-a", favorite.productKey))
            db.favoriteDao().insertFavorite(favorite)
            assertEquals(favorite, db.favoriteDao().getAllFavorites("akun-a").single())
            db.cartDao().insertCartItem(CartEntity(productName = favorite.productName, price = favorite.price))
            assertEquals("Rp25.000", db.cartDao().getAllCartItems().first { it.productName == favorite.productName }.price)
            assertTrue(db.favoriteDao().isFavorite("akun-a", favorite.productKey))
            // pemisahan antarakun
            assertTrue(db.favoriteDao().getAllFavorites("akun-b").isEmpty())
            assertFalse(db.favoriteDao().isFavorite("akun-b", favorite.productKey))
            assertTrue(db.favoriteDao().toggleFavorite(favorite.copy(ownerId = "akun-b")))
            assertEquals(1, db.favoriteDao().getAllFavorites("akun-b").size)
            assertFalse(db.favoriteDao().toggleFavorite(favorite.copy(ownerId = "akun-b")))
            assertEquals(1, db.favoriteDao().getAllFavorites("akun-a").size)
            assertTrue(db.favoriteDao().getAllFavorites("akun-b").isEmpty())
            db.cartDao().insertCartItem(CartEntity(productName = "Barang server", price = "Rp30.000", productId = 99L))
            assertEquals(99L, db.cartDao().getAllCartItems().first { it.productName == "Barang server" }.productId)
            db.cartDao().deleteByProductId(99L)
            assertTrue(db.cartDao().getAllCartItems().none { it.productId == 99L })
            assertTrue(db.cartDao().getAllCartItems().any { it.productName == "Keranjang lama" })
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }
}
