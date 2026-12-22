package com.example.azura_project.data.model

// Memetakan kolom barang dari JSON Supabase ke properti Kotlin untuk katalog dan detail produk.

import com.google.gson.annotations.SerializedName

data class Barang(
    val id: Long? = null,
    @SerializedName("nama_barang") val namaBarang: String? = null,
    val kategori: String? = null,
    val harga: Double? = null,
    val kondisi: String? = null,
    val deskripsi: String? = null,
    val status: String? = null,
    val gambar: String? = null,
    @SerializedName("gambar_url") val gambarUrl: String? = null,
    @SerializedName("foto_urls") val fotoUrls: List<String>? = null,
    @SerializedName("catatan_cacat") val catatanCacat: String? = null,
    @SerializedName("penjual_id") val penjualId: String? = null
)