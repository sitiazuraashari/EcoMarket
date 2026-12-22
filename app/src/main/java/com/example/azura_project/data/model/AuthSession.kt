package com.example.azura_project.data.model

// Memetakan respons Supabase Auth: token, masa berlaku, identitas akun, dan nama dari metadata registrasi.

import com.google.gson.annotations.SerializedName

data class AuthSession(

    @SerializedName("access_token")
    val accessToken: String? = null,

    @SerializedName("refresh_token")
    val refreshToken: String? = null,

    @SerializedName("expires_in")
    val expiresIn: Long? = null,

    @SerializedName("expires_at")
    val expiresAt: Long? = null,

    val user: AuthUser? = null
)

// Menyimpan ID, email, dan metadata akun dari Supabase Auth.
data class AuthUser(

    val id: String? = null,

    val email: String? = null,

    @SerializedName("user_metadata")
    val metadata: AuthUserMetadata? = null
)

// Menampung variasi nama profil yang dikirim dalam metadata Auth.
data class AuthUserMetadata(
    val nama: String? = null,
    @SerializedName("full_name") val fullName: String? = null,
    val name: String? = null
) {
    // Memilih nama tidak kosong dari metadata nama, full_name, atau name saat registrasi/login.
    fun displayName(): String? = listOf(nama, fullName, name)
        .firstOrNull { !it.isNullOrBlank() }?.trim()
}
