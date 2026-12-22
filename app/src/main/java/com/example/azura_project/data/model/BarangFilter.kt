package com.example.azura_project.data.model

// Menyaring barang berdasarkan pencarian, kategori, kondisi, dan rentang harga serta mengurutkan harganya.

// Menentukan pilihan urutan harga: urutan awal, termurah, atau termahal.
enum class PriceOrder { DEFAULT, LOWEST, HIGHEST }

// Menyimpan batas harga, kondisi, dan pilihan urutan yang dipilih pengguna.
data class ProductFilters(
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val condition: String = "",
    val order: PriceOrder = PriceOrder.DEFAULT
)

// Menggabungkan syarat pencarian dan filter lalu mengurutkan harga; harga tidak valid ditempatkan terakhir saat pengurutan.
fun List<Barang>.filterBarang(
    query: String = "", category: String = "", filters: ProductFilters = ProductFilters()
): List<Barang> {
    val search = query.trim()
    val selectedCategory = category.trim()
    // Memilih barang yang memenuhi semua syarat aktif, bukan hanya salah satu syarat.
    val matched = filter { item ->
        val matchesCategory = selectedCategory.isEmpty() ||
            item.kategori?.trim()?.equals(selectedCategory, ignoreCase = true) == true
        val matchesSearch = search.isEmpty() ||
            listOf(item.namaBarang, item.kategori, item.deskripsi).any {
                it?.contains(search, ignoreCase = true) == true
            }
        val price = item.harga?.takeIf { it.isFinite() && it >= 0 }
        matchesCategory && matchesSearch &&
            (filters.condition.isBlank() || item.kondisi?.trim()?.equals(filters.condition.trim(), true) == true) &&
            (filters.minPrice == null || price != null && price >= filters.minPrice) &&
            (filters.maxPrice == null || price != null && price <= filters.maxPrice)
    }
    // Mengurutkan harga numerik dan menempatkan harga tidak valid di bagian akhir daftar.
    return when (filters.order) {
        PriceOrder.DEFAULT -> matched
        PriceOrder.LOWEST -> matched.sortedBy { it.harga?.takeIf { p -> p.isFinite() && p >= 0 } ?: Double.POSITIVE_INFINITY }
        PriceOrder.HIGHEST -> matched.sortedByDescending { it.harga?.takeIf { p -> p.isFinite() && p >= 0 } ?: Double.NEGATIVE_INFINITY }
    }
}
