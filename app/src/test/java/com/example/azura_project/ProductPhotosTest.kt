package com.example.azura_project

import com.example.azura_project.data.model.Barang
import com.example.azura_project.ui.product.productPhotos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductPhotosTest {
    @Test fun combinesNewAndLegacyPhotoFieldsWithoutDuplicates() {
        val item = Barang(gambar = "https://example.com/new.jpg", gambarUrl = "https://example.com/legacy.jpg",
            fotoUrls = listOf("https://example.com/new.jpg", "https://example.com/side.jpg"))
        assertEquals(listOf("https://example.com/new.jpg", "https://example.com/legacy.jpg", "https://example.com/side.jpg"), item.productPhotos())
    }
    @Test fun missingPhotosAreEmptyAndNonWebSchemesAreIgnored() {
        assertTrue(Barang().productPhotos().isEmpty())
        assertTrue(Barang(gambar = "file:///private/photo.jpg", fotoUrls = listOf("", "content://photo/1")).productPhotos().isEmpty())
    }
}
