package com.example.azura_project.data.model

// Memetakan isi pesan, pengirim, percakapan, dan waktu pesan dari Supabase.

import com.google.gson.annotations.SerializedName

data class Pesan(
    val id: String = "",

    @SerializedName("percakapan_id")
    val percakapanId: String = "",

    @SerializedName("pengirim_id")
    val pengirimId: String = "",

    val isi: String = "",

    @SerializedName("dibaca_at")
    val dibacaAt: String? = null,

    @SerializedName("created_at")
    val createdAt: String = ""
)