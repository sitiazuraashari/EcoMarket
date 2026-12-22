package com.example.azura_project.data.model

// Memetakan ringkasan percakapan untuk daftar chat pembeli dan penjual.

import com.google.gson.annotations.SerializedName

data class Percakapan(
    val id: String = "",

    @SerializedName("barang_id")
    val barangId: Long? = null,

    @SerializedName("nama_barang")
    val namaBarang: String = "",

    @SerializedName("lawan_id")
    val lawanId: String = "",

    @SerializedName("nama_lawan")
    val namaLawan: String = "",

    @SerializedName("pesan_terakhir")
    val pesanTerakhir: String = "",

    @SerializedName("waktu_terakhir")
    val waktuTerakhir: String = "",

    @SerializedName("belum_dibaca")
    val belumDibaca: Long = 0
)