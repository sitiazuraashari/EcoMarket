package com.example.azura_project

import android.content.Context
import android.content.Intent
import com.example.azura_project.data.entity.FavoriteEntity
import com.example.azura_project.data.model.Barang
import com.google.gson.Gson
import java.text.NumberFormat
import java.util.Locale

fun Barang.detailIntent(context: Context) = Intent(context, DetailActivity::class.java).apply {
    putExtra(DetailActivity.EXTRA_TITLE, namaBarang ?: "Barang")
    putExtra(DetailActivity.EXTRA_PRICE, NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(harga ?: 0))
    putExtra(DetailActivity.EXTRA_IMAGE_RES, R.drawable.tas)
    putExtra(DetailActivity.EXTRA_DESC, deskripsi.orEmpty())
    putExtra(DetailActivity.EXTRA_CONDITION, kondisi.orEmpty())
    putExtra(DetailActivity.EXTRA_DEFECTS, catatanCacat.orEmpty())
    putStringArrayListExtra(DetailActivity.EXTRA_PHOTOS, ArrayList(fotoUrls.orEmpty()))
}

fun Barang.favorite() = FavoriteEntity(
    productName = namaBarang ?: "Tanpa nama",
    price = NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(harga ?: 0),
    imageRes = R.drawable.tas, description = deskripsi.orEmpty(), condition = kondisi.orEmpty(),
    defects = catatanCacat.orEmpty(), photoUrlsJson = Gson().toJson(fotoUrls.orEmpty())
)

fun decodePhotos(json: String): List<String> = runCatching {
    Gson().fromJson(json, Array<String>::class.java)?.toList().orEmpty()
}.getOrDefault(emptyList()).filter { it.startsWith("https://") }
