package com.example.azura_project.data.model

import com.google.gson.annotations.SerializedName

data class Pengguna(

    val id: Long? = null,

    val nama: String? = null,

    val email: String? = null,

    val password: String? = null,

    @SerializedName("no_telepon")
    val noTelepon: String? = null,

    val alamat: String? = null,

    val role: String? = null,

    @SerializedName("auth_user_id")
    val authUserId: String? = null
)