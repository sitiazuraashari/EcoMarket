package com.example.azura_project.ui.product

// Mengubah data barang menjadi data navigasi detail, favorit, dan daftar URL foto yang dapat ditampilkan.

import com.example.azura_project.R

import android.content.Context
import android.content.Intent
import com.example.azura_project.data.entity.FavoriteEntity
import com.example.azura_project.data.model.Barang
import com.example.azura_project.data.api.RetrofitClient
import com.google.gson.Gson
import java.text.NumberFormat
import java.util.Locale

// Menyusun Intent detail yang membawa identitas, harga, kondisi, kekurangan, dan foto barang.
fun Barang.detailIntent(context: Context) = Intent(context, DetailActivity::class.java).apply {
    id?.let { putExtra(DetailActivity.EXTRA_BARANG_ID, it) }
    putExtra(DetailActivity.EXTRA_SELLER_ID, penjualId)
    putExtra(DetailActivity.EXTRA_TITLE, namaBarang ?: "Barang")
    putExtra(DetailActivity.EXTRA_PRICE, NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(harga ?: 0))
    putExtra(DetailActivity.EXTRA_IMAGE_RES, R.drawable.tas)
    putExtra(DetailActivity.EXTRA_DESC, deskripsi.orEmpty())
    putExtra(DetailActivity.EXTRA_CONDITION, kondisi.orEmpty())
    putExtra(DetailActivity.EXTRA_DEFECTS, catatanCacat.orEmpty())
    putStringArrayListExtra(DetailActivity.EXTRA_PHOTOS, ArrayList(productPhotos()))
}

// Mengubah data barang menjadi salinan data favorit lokal.
fun Barang.favorite() = FavoriteEntity(
    productName = namaBarang ?: "Tanpa nama",
    price = NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(harga ?: 0),
    imageRes = R.drawable.tas, description = deskripsi.orEmpty(), condition = kondisi.orEmpty(),
    defects = catatanCacat.orEmpty(), photoUrlsJson = Gson().toJson(productPhotos()),
    productId = id, sellerId = penjualId
)

// Menggabungkan kolom foto baru dan gambar lama, membuang duplikat serta URL yang tidak didukung.
fun Barang.productPhotos(): List<String> = (listOfNotNull(gambar, gambarUrl) + fotoUrls.orEmpty())
    .map { it.trim() }.filter { it.isNotBlank() }
    .mapNotNull { value ->
        when {
            value.startsWith("https://") -> value
            value.startsWith("/storage/v1/object/public/") -> RetrofitClient.PROJECT_URL + value
            !value.contains(":") && !value.startsWith("/") -> RetrofitClient.getImageUrl(value)
            else -> null
        }
    }.distinct()

// Membaca daftar URL foto dari JSON; mengembalikan daftar kosong jika data tidak dapat dibaca.
fun decodePhotos(json: String): List<String> = runCatching {
    Gson().fromJson(json, Array<String>::class.java)?.toList().orEmpty()
}.getOrDefault(emptyList()).filter { it.startsWith("https://") }
