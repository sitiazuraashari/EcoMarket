package com.example.azura_project

// Menguji penggabungan foto produk tanpa duplikat serta penolakan URL dengan skema yang tidak didukung.

import com.example.azura_project.data.model.Barang
import com.example.azura_project.ui.product.productPhotos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductPhotosTest {
    // Memastikan foto dari kolom lama dan baru digabung tanpa URL ganda.
    @Test fun combinesNewAndLegacyPhotoFieldsWithoutDuplicates() {
        val item = Barang(gambar = "https://example.com/new.jpg", gambarUrl = "https://example.com/legacy.jpg",
            fotoUrls = listOf("https://example.com/new.jpg", "https://example.com/side.jpg"))
        assertEquals(listOf("https://example.com/new.jpg", "https://example.com/legacy.jpg", "https://example.com/side.jpg"), item.productPhotos())
    }
    // Memastikan foto kosong menghasilkan daftar kosong dan URL nonweb tidak digunakan.
    @Test fun missingPhotosAreEmptyAndNonWebSchemesAreIgnored() {
        assertTrue(Barang().productPhotos().isEmpty())
        assertTrue(Barang(gambar = "file:///private/photo.jpg", fotoUrls = listOf("", "content://photo/1")).productPhotos().isEmpty())
    }
}
