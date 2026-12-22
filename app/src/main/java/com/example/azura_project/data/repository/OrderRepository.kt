package com.example.azura_project.data.repository

// Menghubungkan layar transaksi dengan API, membatasi data sesuai akun, dan menerjemahkan kegagalan server.

import com.example.azura_project.data.api.OrderApiService
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.model.*
import com.google.gson.Gson
import retrofit2.Response

// Menandai bahwa operasi pesanan memerlukan sesi login yang valid.
class OrderLoginRequired : Exception("Sesi berakhir. Silakan login kembali.")
// Menyimpan kode HTTP untuk membedakan penolakan pasti dari permintaan yang hasilnya belum jelas.
class OrderApiException(val status: Int, message: String) : Exception(message) {
    val definitelyRejected get() = status in 400..499 && status != 408 && status != 429
}
// Menggabungkan ID akun dan token yang dipakai untuk satu rangkaian permintaan.
data class OrderSession(val userId: String, val token: String)

class OrderRepository(
    private val api: OrderApiService,
    private val sessionProvider: suspend () -> OrderSession,
    private val currentUser: () -> String?
) {
    // Menyediakan konstanta atau fungsi bersama yang dapat diakses tanpa membuat objek kelas.
    companion object {
        @androidx.annotation.VisibleForTesting
        internal var testOverride: OrderRepository? = null
        val instance: OrderRepository get() = testOverride ?: defaultInstance
        private val defaultInstance by lazy {
            OrderRepository(RetrofitClient.orderInstance, {
                val session = RetrofitClient.getValidSession() ?: throw OrderLoginRequired()
                OrderSession(session.user?.id ?: throw OrderLoginRequired(),
                    session.accessToken?.takeIf { it.isNotBlank() } ?: throw OrderLoginRequired())
            }, { RetrofitClient.getSession()?.user?.id })
        }
    }
    // Mengambil ID pengguna melalui penyedia sesi yang valid.
    suspend fun userId(): String = sessionProvider().userId
    // Memetakan kode dan pesan kegagalan JSON yang dikembalikan API.
    private data class ApiError(val code: String?, val message: String?)

    // Menjalankan permintaan dengan token, menolak hasil dari akun yang sudah berganti, dan menerjemahkan error API.
    private suspend fun <T> call(block: suspend (String, String) -> Response<T>): Response<T> {
        val session = sessionProvider()
        val result = block("Bearer ${session.token}", session.userId)
        // Membuang hasil permintaan jika akun berubah selama menunggu respons agar data akun lama tidak muncul.
        if (currentUser() != session.userId) {
            result.errorBody()?.close()
            throw OrderLoginRequired()
        }
        if (!result.isSuccessful) {
            val error = result.errorBody()?.use { body ->
                runCatching { Gson().fromJson(body.string(), ApiError::class.java) }.getOrNull()
            }
            if (result.code() == 401) throw OrderLoginRequired()
            // Mengubah kode error server menjadi pesan yang menjelaskan login, izin, konflik, atau kegagalan layanan.
            val message = when {
                error?.code == "P0001" -> error.message ?: "Permintaan ditolak. Muat ulang pesanan."
                result.code() == 403 -> "Akun ini tidak memiliki akses ke data tersebut."
                error?.code == "23505" -> "Barang sudah dipesan atau permintaan sudah diproses. Cek daftar pesanan."
                result.code() == 404 -> "Layanan pesanan belum tersedia. Coba lagi nanti."
                else -> "Permintaan belum berhasil (${result.code()}). Coba lagi."
            }
            throw OrderApiException(result.code(), message)
        }
        return result
    }
    // Mengambil isi respons yang wajib ada dan melaporkan error jika server mengembalikan isi kosong.
    private fun <T> Response<T>.required(): T = body() ?: error("Respons pesanan kosong. Coba muat ulang.")
    // Mengambil daftar pesanan dengan parameter peran, status, dan halaman data.
    suspend fun orders(selling: Boolean, offset: Int = 0, status: String? = null) = call { token, user ->
        api.orders(token, buyer = if (selling) null else "eq.$user", seller = if (selling) "eq.$user" else null,
            offset = offset, status = status?.let { "eq.$it" })
    }.required()
    // Mengambil satu pesanan berdasarkan ID atau melaporkan jika tidak dapat diakses.
    suspend fun order(id: String) = call { t, _ -> api.orders(t, id = "eq.$id", limit = 1) }.required()
        .firstOrNull() ?: error("Pesanan tidak ditemukan atau tidak dapat diakses.")
    // Mengambil data produk terbaru untuk pemeriksaan sebelum checkout.
    suspend fun product(id: Long) = call { t, _ -> api.product(t, "eq.$id") }.required()
        .firstOrNull() ?: error("Barang tidak tersedia. Pilih barang lain dari katalog.")
    // Mengambil urutan riwayat perubahan status pesanan.
    suspend fun events(id: String) = call { t, _ -> api.events(t, "eq.$id") }.required()
    // Memeriksa ulasan yang sudah tersimpan untuk satu pesanan.
    suspend fun orderReview(id: String) = call { t, _ -> api.reviews(t, orderId = "eq.$id", limit = 1) }.required().firstOrNull()
    // Mengambil daftar ulasan dengan filter dan halaman data.
    suspend fun reviews(seller: String, offset: Int = 0) = call { t, _ -> api.reviews(t, seller = "eq.$seller", offset = offset) }.required()
    // Mengambil rata-rata rating dan jumlah ulasan penjual dari server.
    suspend fun reputation(seller: String) = call { t, _ -> api.reputation(t, "eq.$seller") }.required().firstOrNull()
    // Mengambil notifikasi dengan filter penerima, status baca, dan halaman data.
    suspend fun notifications(unread: Boolean, offset: Int = 0) = call { t, user ->
        api.notifications(t, "eq.$user", unread = if (unread) "is.null" else null, offset = offset)
    }.required()
    // Mengirim permintaan pembuatan pesanan melalui RPC Supabase.
    suspend fun create(request: CreateOrderRequest): String = call { t, _ -> api.create(t, request) }.required()
    // Mengirim perubahan status pesanan dan nomor resi opsional melalui RPC.
    suspend fun changeStatus(id: String, status: String, resi: String? = null) {
        call { t, _ -> api.changeStatus(t, ChangeOrderStatus(id, status, resi)) }
    }
    // Mengirim rating dan komentar untuk pesanan selesai melalui RPC.
    suspend fun review(id: String, rating: Int, comment: String): String =
        call { t, _ -> api.review(t, SubmitReview(id, rating, comment)) }.required()
    // Meminta server menandai notifikasi milik penerima sebagai sudah dibaca.
    suspend fun markRead(id: String) { call { t, _ -> api.markRead(t, ReadNotification(id)) } }
}
