package com.example.azura_project

import com.example.azura_project.data.model.Barang
import com.example.azura_project.data.model.filterBarang
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BarangFilterTest {
    private val novel = Barang(id = 1, namaBarang = "Novel Bekas", kategori = " Buku ")
    private val shelf = Barang(id = 2, namaBarang = "Rak Buku", kategori = "Rumah", deskripsi = "Tempat buku")
    private val bag = Barang(id = 3, namaBarang = "Tas", kategori = "Fashion", deskripsi = "Muatan buku")
    private val unknown = Barang(id = 4)
    private val items = listOf(novel, shelf, bag, unknown)

    @Test
    fun categoryUsesCategoryFieldRatherThanProductNameOrDescription() {
        assertEquals(listOf(novel), items.filterBarang(category = "buku"))
    }

    @Test
    fun searchAndCategoryMustBothMatch() {
        assertEquals(listOf(shelf), items.filterBarang(query = " BUKU ", category = "rumah"))
        assertTrue(items.filterBarang(query = "novel", category = "Fashion").isEmpty())
    }

    @Test
    fun allCategoriesPreservesSearchAndIncludesUncategorizedItemsWhenSearchIsEmpty() {
        assertEquals(listOf(novel, shelf, bag), items.filterBarang(query = "buku"))
        assertEquals(items, items.filterBarang())
    }

    @Test
    fun categoryDoesNotMatchOnlyPartOfAnotherCategory() {
        val differentCategory = Barang(kategori = "Buku Lainnya")
        assertTrue(listOf(differentCategory, unknown).filterBarang(category = "Buku").isEmpty())
    }
}
