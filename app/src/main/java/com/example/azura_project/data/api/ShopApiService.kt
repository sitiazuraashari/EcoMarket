package com.example.azura_project.data.api

// Mendefinisikan API autentikasi, pengelolaan barang dan pengguna, serta unggah foto ke Supabase Storage.

import com.example.azura_project.data.model.AuthSession
import com.example.azura_project.data.model.Barang
import com.example.azura_project.data.model.Pengguna
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface ShopApiService {

    // AUTHENTICATION
    @POST("/auth/v1/token")
    // Mengirim email dan password ke Supabase Auth untuk mendapatkan sesi login.
    suspend fun signIn(
        @Query("grant_type") grantType: String = "password",
        @Body credentials: Map<String, String>
    ): Response<AuthSession>

    @POST("/auth/v1/token")
    // Menukar refresh token dengan sesi baru melalui Supabase Auth.
    suspend fun refreshAuth(
        @Query("grant_type") grantType: String = "refresh_token",
        @Body credentials: Map<String, String>
    ): Response<AuthSession>

    @POST("/auth/v1/signup")
    // Mengirim pendaftaran beserta metadata profil ke Supabase Auth.
    suspend fun signUp(
        @Body credentials: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ResponseBody>

    @POST("/auth/v1/logout")
    // Meminta Supabase Auth mengakhiri sesi login.
    suspend fun signOut(
        @Header("Authorization") authorization: String
    ): Response<Unit>

    // TABEL BARANG
    @GET("barang")
    // Mengambil daftar barang dari tabel mobile.barang.
    suspend fun getAllBarang(
        @Header("Accept-Profile") profile: String = "mobile",
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.desc"
    ): Response<List<Barang>>

    @POST("barang")
    // Mengirim data barang baru ke tabel Supabase.
    suspend fun createBarang(
        @Header("Content-Profile") profile: String = "mobile",
        @Header("Prefer") prefer: String = "return=representation",
        @Body barang: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<Barang>>

    @PATCH("barang")
    // Memperbarui barang yang cocok dengan filter ID melalui API.
    suspend fun updateBarang(
        @Header("Content-Profile") profile: String = "mobile",
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body barang: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<Barang>>

    @DELETE("barang")
    // Menghapus barang yang cocok dengan filter ID melalui API.
    suspend fun deleteBarang(
        @Header("Content-Profile") profile: String = "mobile",
        @Query("id") idFilter: String
    ): Response<Unit>

    // TABEL PENGGUNA
    @GET("pengguna")
    // Mengambil daftar profil pengguna yang diizinkan oleh aturan akses server.
    suspend fun getAllPengguna(
        @Header("Accept-Profile") profile: String = "mobile",
        @Query("select") select: String = "*"
    ): Response<List<Pengguna>>

    @GET("pengguna")
    // Mengambil profil yang terhubung dengan ID akun Supabase Auth tertentu.
    suspend fun getPenggunaByAuthId(
        @Header("Authorization") authorization: String,
        @Query("auth_user_id") authIdFilter: String,
        @Header("Accept-Profile") profile: String = "mobile",
        @Query("select") select: String =
            "id,nama,email,no_telepon,alamat,role,auth_user_id"
    ): Response<List<Pengguna>>

    @POST("pengguna")
    // Menambahkan profil pengguna melalui API sesuai izin server.
    suspend fun createPengguna(
        @Header("Content-Profile") profile: String = "mobile",
        @Header("Prefer") prefer: String = "return=representation",
        @Body pengguna: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<Pengguna>>

    @PATCH("pengguna")
    // Memperbarui profil yang dipilih melalui API sesuai izin server.
    suspend fun updatePengguna(
        @Header("Content-Profile") profile: String = "mobile",
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body pengguna: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<Pengguna>>

    @DELETE("pengguna")
    // Menghapus profil yang dipilih melalui API sesuai izin server.
    suspend fun deletePengguna(
        @Header("Content-Profile") profile: String = "mobile",
        @Query("id") idFilter: String
    ): Response<Unit>

    // STORAGE GAMBAR PRODUK
    @POST("/storage/v1/object/barang-images/{path}")
    @Headers("x-upsert: false")
    // Mengirim berkas gambar ke bucket Storage barang-images dengan token pengguna.
    suspend fun uploadBarangImage(
        @Path(value = "path", encoded = true) path: String,
        @Header("Authorization") authorization: String,
        @Body image: RequestBody
    ): Response<ResponseBody>
}