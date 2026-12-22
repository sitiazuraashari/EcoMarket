package com.example.azura_project.data.api

// Mendefinisikan API pesanan, ulasan, reputasi, dan notifikasi; perubahan data dikirim melalui RPC Supabase.

import com.example.azura_project.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface OrderApiService {
    @GET("pesanan") @Headers("Accept-Profile: mobile")
    // Mengambil daftar pesanan dengan parameter peran, status, dan halaman data.
    suspend fun orders(@Header("Authorization") auth: String,
        @Query("pembeli_id") buyer: String? = null, @Query("penjual_id") seller: String? = null,
        @Query("id") id: String? = null, @Query("order") order: String = "created_at.desc,id.desc",
        @Query("limit") limit: Int = 30, @Query("offset") offset: Int = 0,
        @Query("status") status: String? = null): Response<List<Order>>

    @GET("barang") @Headers("Accept-Profile: mobile")
    // Mengambil data produk terbaru untuk pemeriksaan sebelum checkout.
    suspend fun product(@Header("Authorization") auth: String, @Query("id") id: String,
        @Query("select") select: String = "id,nama_barang,harga,penjual_id,status"): Response<List<OrderProduct>>

    @GET("riwayat_status_pesanan") @Headers("Accept-Profile: mobile")
    // Mengambil urutan riwayat perubahan status pesanan.
    suspend fun events(@Header("Authorization") auth: String, @Query("pesanan_id") id: String,
        @Query("order") order: String = "created_at.asc,id.asc"): Response<List<OrderEvent>>

    @GET("ulasan") @Headers("Accept-Profile: mobile")
    // Mengambil daftar ulasan dengan filter dan halaman data.
    suspend fun reviews(@Header("Authorization") auth: String,
        @Query("penjual_id") seller: String? = null, @Query("pesanan_id") orderId: String? = null,
        @Query("order") order: String = "created_at.desc,id.desc",
        @Query("limit") limit: Int = 30, @Query("offset") offset: Int = 0): Response<List<BuyerReview>>

    @GET("reputasi_penjual") @Headers("Accept-Profile: mobile")
    // Mengambil rata-rata rating dan jumlah ulasan penjual dari server.
    suspend fun reputation(@Header("Authorization") auth: String,
        @Query("penjual_id") seller: String): Response<List<SellerReputation>>

    @GET("notifikasi") @Headers("Accept-Profile: mobile")
    // Mengambil notifikasi dengan filter penerima, status baca, dan halaman data.
    suspend fun notifications(@Header("Authorization") auth: String,
        @Query("penerima_id") recipient: String, @Query("dibaca_at") unread: String? = null,
        @Query("order") order: String = "created_at.desc,id.desc",
        @Query("limit") limit: Int = 30, @Query("offset") offset: Int = 0): Response<List<OrderNotification>>

    @POST("rpc/buat_pesanan") @Headers("Content-Profile: mobile")
    // Mengirim permintaan pembuatan pesanan melalui RPC Supabase.
    suspend fun create(@Header("Authorization") auth: String, @Body request: CreateOrderRequest): Response<String>
    @POST("rpc/ubah_status_pesanan") @Headers("Content-Profile: mobile")
    // Mengirim perubahan status pesanan dan nomor resi opsional melalui RPC.
    suspend fun changeStatus(@Header("Authorization") auth: String, @Body request: ChangeOrderStatus): Response<Unit>
    @POST("rpc/kirim_ulasan") @Headers("Content-Profile: mobile")
    // Mengirim rating dan komentar untuk pesanan selesai melalui RPC.
    suspend fun review(@Header("Authorization") auth: String, @Body request: SubmitReview): Response<String>
    @POST("rpc/tandai_notifikasi_dibaca") @Headers("Content-Profile: mobile")
    // Meminta server menandai notifikasi milik penerima sebagai sudah dibaca.
    suspend fun markRead(@Header("Authorization") auth: String, @Body request: ReadNotification): Response<Unit>
}
