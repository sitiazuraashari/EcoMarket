package com.example.azura_project.data.api

import com.example.azura_project.data.model.Barang
import com.example.azura_project.data.model.Pengguna
import retrofit2.Response
import retrofit2.http.*

interface ShopApiService {
    // TABEL BARANG - tetap tersedia untuk fitur Barang Bekas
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
}
