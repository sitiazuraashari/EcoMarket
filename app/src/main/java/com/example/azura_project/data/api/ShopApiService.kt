package com.example.azura_project.data.api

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
    suspend fun signIn(
        @Query("grant_type") grantType: String = "password",
        @Body credentials: Map<String, String>
    ): Response<AuthSession>

    @POST("/auth/v1/token")
    suspend fun refreshAuth(
        @Query("grant_type") grantType: String = "refresh_token",
        @Body credentials: Map<String, String>
    ): Response<AuthSession>

    @POST("/auth/v1/signup")
    suspend fun signUp(
        @Body credentials: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ResponseBody>

    @POST("/auth/v1/logout")
    suspend fun signOut(
        @Header("Authorization") authorization: String
    ): Response<Unit>

    // TABEL BARANG
    @GET("barang")
    suspend fun getAllBarang(
        @Header("Accept-Profile") profile: String = "mobile",
        @Query("select") select: String = "*",
        @Query("order") order: String = "id.desc"
    ): Response<List<Barang>>

    @POST("barang")
    suspend fun createBarang(
        @Header("Content-Profile") profile: String = "mobile",
        @Header("Prefer") prefer: String = "return=representation",
        @Body barang: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<Barang>>

    @PATCH("barang")
    suspend fun updateBarang(
        @Header("Content-Profile") profile: String = "mobile",
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body barang: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<Barang>>

    @DELETE("barang")
    suspend fun deleteBarang(
        @Header("Content-Profile") profile: String = "mobile",
        @Query("id") idFilter: String
    ): Response<Unit>

    // TABEL PENGGUNA
    @GET("pengguna")
    suspend fun getAllPengguna(
        @Header("Accept-Profile") profile: String = "mobile",
        @Query("select") select: String = "*"
    ): Response<List<Pengguna>>

    @GET("pengguna")
    suspend fun getPenggunaByAuthId(
        @Header("Authorization") authorization: String,
        @Query("auth_user_id") authIdFilter: String,
        @Header("Accept-Profile") profile: String = "mobile",
        @Query("select") select: String =
            "id,nama,email,no_telepon,alamat,role,auth_user_id"
    ): Response<List<Pengguna>>

    @POST("pengguna")
    suspend fun createPengguna(
        @Header("Content-Profile") profile: String = "mobile",
        @Header("Prefer") prefer: String = "return=representation",
        @Body pengguna: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<Pengguna>>

    @PATCH("pengguna")
    suspend fun updatePengguna(
        @Header("Content-Profile") profile: String = "mobile",
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body pengguna: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<Pengguna>>

    @DELETE("pengguna")
    suspend fun deletePengguna(
        @Header("Content-Profile") profile: String = "mobile",
        @Query("id") idFilter: String
    ): Response<Unit>

    // STORAGE GAMBAR PRODUK
    @POST("/storage/v1/object/barang-images/{path}")
    @Headers("x-upsert: false")
    suspend fun uploadBarangImage(
        @Path(value = "path", encoded = true) path: String,
        @Header("Authorization") authorization: String,
        @Body image: RequestBody
    ): Response<ResponseBody>
}