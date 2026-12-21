package com.example.azura_project.data.model

enum class PriceOrder { DEFAULT, LOWEST, HIGHEST }

data class ProductFilters(
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val condition: String = "",
    val order: PriceOrder = PriceOrder.DEFAULT
)

fun List<Barang>.filterBarang(
    query: String = "", category: String = "", filters: ProductFilters = ProductFilters()
): List<Barang> {
    val search = query.trim()
    val selectedCategory = category.trim()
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
    return when (filters.order) {
        PriceOrder.DEFAULT -> matched
        PriceOrder.LOWEST -> matched.sortedBy { it.harga?.takeIf { p -> p.isFinite() && p >= 0 } ?: Double.POSITIVE_INFINITY }
        PriceOrder.HIGHEST -> matched.sortedByDescending { it.harga?.takeIf { p -> p.isFinite() && p >= 0 } ?: Double.NEGATIVE_INFINITY }
    }
}
