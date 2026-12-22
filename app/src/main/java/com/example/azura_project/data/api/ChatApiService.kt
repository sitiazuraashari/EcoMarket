package com.example.azura_project.data.api

// Mendefinisikan alamat API percakapan dan pesan yang dipanggil Retrofit ke Supabase.

import com.example.azura_project.data.model.Percakapan
import com.example.azura_project.data.model.Pesan
import retrofit2.Response
import retrofit2.http.*

interface ChatApiService {

    // MEMBUKA ATAU MEMBUAT PERCAKAPAN
    @Headers("Content-Profile: mobile")
    @POST("rpc/buka_percakapan")
    // Meminta server membuka atau mendapatkan percakapan untuk barang tertentu.
    suspend fun bukaPercakapan(
        @Header("Authorization") authorization: String,
        @Body data: Map<String, Long>
    ): Response<String>

    // DAFTAR PERCAKAPAN PENGGUNA
    @Headers("Accept-Profile: mobile")
    @GET("rpc/daftar_percakapan")
    // Mengambil daftar percakapan yang dapat diakses oleh akun login.
    suspend fun getPercakapan(
        @Header("Authorization") authorization: String
    ): Response<List<Percakapan>>

    // AMBIL PESAN BERDASARKAN PERCAKAPAN
    @Headers("Accept-Profile: mobile")
    @GET("pesan")
    // Mengambil pesan dalam percakapan yang dipilih.
    suspend fun getPesan(
        @Header("Authorization") authorization: String,
        @Query("percakapan_id") percakapanId: String,
        @Query("order") order: String = "created_at.desc,id.desc",
        @Query("limit") limit: Int = 100
    ): Response<List<Pesan>>

    // KIRIM PESAN
    @Headers(
        "Content-Profile: mobile",
        "Prefer: return=representation"
    )
    @POST("pesan")
    // Mengirim isi pesan untuk percakapan tertentu ke server.
    suspend fun kirimPesan(
        @Header("Authorization") authorization: String,
        @Body data: Map<String, String>
    ): Response<List<Pesan>>

    // TANDAI PESAN SUDAH DIBACA
    @Headers("Content-Profile: mobile")
    @POST("rpc/tandai_pesan_dibaca")
    // Meminta server menandai pesan pada percakapan sebagai telah dibaca.
    suspend fun tandaiDibaca(
        @Header("Authorization") authorization: String,
        @Body data: Map<String, String>
    ): Response<Unit>
}