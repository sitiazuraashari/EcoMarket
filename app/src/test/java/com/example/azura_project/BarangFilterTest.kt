package com.example.azura_project

import com.example.azura_project.data.model.Barang
import com.example.azura_project.data.model.filterBarang
import com.example.azura_project.data.model.ProductFilters
import com.example.azura_project.data.model.PriceOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BarangFilterTest {
    @Test
    fun priceBoundsAreInclusiveAndCombineWithSearchCategoryAndCondition() {
        val low = Barang(namaBarang = "Novel A", kategori = "Buku", kondisi = " Bekas Baik ", harga = 10000.0)
        val high = low.copy(namaBarang = "Novel B", harga = 20000.0)
        val outside = low.copy(harga = 20001.0)
        val other = low.copy(kategori = "Fashion")
        val damaged = low.copy(kondisi = "Rusak")
        assertEquals(listOf(low, high), listOf(low, high, outside, other, damaged, Barang())
            .filterBarang("novel", "buku", ProductFilters(10000.0, 20000.0, "bekas baik")))
    }

    @Test
    fun sortingUsesNumericPricesAndPlacesMissingPricesLastInBothDirections() {
        val cheap = Barang(harga = 9000.0)
        val costly = Barang(harga = 100000.0)
        val unknown = Barang()
        val items = listOf(costly, unknown, cheap)
        assertEquals(listOf(cheap, costly, unknown), items.filterBarang(filters = ProductFilters(order = PriceOrder.LOWEST)))
        assertEquals(listOf(costly, cheap, unknown), items.filterBarang(filters = ProductFilters(order = PriceOrder.HIGHEST)))
        assertEquals(items, items.filterBarang())
    }

    @Test
    fun openEndedBoundsAcceptZeroAndExcludeUnknownAndInvalidPrices() {
        val free = Barang(harga = 0.0)
        val paid = Barang(harga = 100.0)
        val items = listOf(Barang(), free, paid, Barang(harga = Double.NaN), Barang(harga = -1.0))
        assertEquals(listOf(free), items.filterBarang(filters = ProductFilters(maxPrice = 0.0)))
        assertEquals(listOf(free, paid), items.filterBarang(filters = ProductFilters(minPrice = 0.0)))
        assertEquals(listOf(paid), items.filterBarang(filters = ProductFilters(minPrice = 1.0)))
    }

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
