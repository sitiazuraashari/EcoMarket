package com.example.azura_project.data.model

fun List<Barang>.filterBarang(query: String = "", category: String = ""): List<Barang> {
    val search = query.trim()
    val selectedCategory = category.trim()
    return filter { item ->
        val matchesCategory = selectedCategory.isEmpty() ||
            item.kategori?.trim()?.equals(selectedCategory, ignoreCase = true) == true
        val matchesSearch = search.isEmpty() ||
            listOf(item.namaBarang, item.kategori, item.deskripsi).any {
                it?.contains(search, ignoreCase = true) == true
            }
        matchesCategory && matchesSearch
    }
}
