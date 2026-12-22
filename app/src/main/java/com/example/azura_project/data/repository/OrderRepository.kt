package com.example.azura_project.data.repository

import com.example.azura_project.data.api.OrderApiService
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.model.*
import com.google.gson.Gson
import retrofit2.Response

class OrderLoginRequired : Exception("Sesi berakhir. Silakan login kembali.")
class OrderApiException(val status: Int, message: String) : Exception(message) {
    val definitelyRejected get() = status in 400..499 && status != 408 && status != 429
}
data class OrderSession(val userId: String, val token: String)

class OrderRepository(
    private val api: OrderApiService,
    private val sessionProvider: suspend () -> OrderSession,
    private val currentUser: () -> String?
) {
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
    suspend fun userId(): String = sessionProvider().userId
    private data class ApiError(val code: String?, val message: String?)

    private suspend fun <T> call(block: suspend (String, String) -> Response<T>): Response<T> {
        val session = sessionProvider()
        val result = block("Bearer ${session.token}", session.userId)
        if (currentUser() != session.userId) {
            result.errorBody()?.close()
            throw OrderLoginRequired()
        }
        if (!result.isSuccessful) {
            val error = result.errorBody()?.use { body ->
                runCatching { Gson().fromJson(body.string(), ApiError::class.java) }.getOrNull()
            }
            if (result.code() == 401) throw OrderLoginRequired()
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
    private fun <T> Response<T>.required(): T = body() ?: error("Respons pesanan kosong. Coba muat ulang.")
    suspend fun orders(selling: Boolean, offset: Int = 0, status: String? = null) = call { token, user ->
        api.orders(token, buyer = if (selling) null else "eq.$user", seller = if (selling) "eq.$user" else null,
            offset = offset, status = status?.let { "eq.$it" })
    }.required()
    suspend fun order(id: String) = call { t, _ -> api.orders(t, id = "eq.$id", limit = 1) }.required()
        .firstOrNull() ?: error("Pesanan tidak ditemukan atau tidak dapat diakses.")
    suspend fun product(id: Long) = call { t, _ -> api.product(t, "eq.$id") }.required()
        .firstOrNull() ?: error("Barang tidak tersedia. Pilih barang lain dari katalog.")
    suspend fun events(id: String) = call { t, _ -> api.events(t, "eq.$id") }.required()
    suspend fun orderReview(id: String) = call { t, _ -> api.reviews(t, orderId = "eq.$id", limit = 1) }.required().firstOrNull()
    suspend fun reviews(seller: String, offset: Int = 0) = call { t, _ -> api.reviews(t, seller = "eq.$seller", offset = offset) }.required()
    suspend fun reputation(seller: String) = call { t, _ -> api.reputation(t, "eq.$seller") }.required().firstOrNull()
    suspend fun notifications(unread: Boolean, offset: Int = 0) = call { t, user ->
        api.notifications(t, "eq.$user", unread = if (unread) "is.null" else null, offset = offset)
    }.required()
    suspend fun create(request: CreateOrderRequest): String = call { t, _ -> api.create(t, request) }.required()
    suspend fun changeStatus(id: String, status: String, resi: String? = null) {
        call { t, _ -> api.changeStatus(t, ChangeOrderStatus(id, status, resi)) }
    }
    suspend fun review(id: String, rating: Int, comment: String): String =
        call { t, _ -> api.review(t, SubmitReview(id, rating, comment)) }.required()
    suspend fun markRead(id: String) { call { t, _ -> api.markRead(t, ReadNotification(id)) } }
}
