package com.example.azura_project.data.repository

// Menghubungkan layar chat dengan API, menyiapkan token login, dan memeriksa hasil permintaan.

import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.model.Percakapan
import com.example.azura_project.data.model.Pesan
import retrofit2.Response

object ChatRepository {

    private val api
        get() = RetrofitClient.chatInstance

    // Mengambil sesi yang valid dan menyusun header Bearer untuk mengakses API chat.
    private suspend fun authorization(): String {
        val session = RetrofitClient.getValidSession()
            ?: throw Exception("Silakan login kembali")

        val token = session.accessToken
            ?: throw Exception("Token tidak ditemukan")

        if (token.isBlank()) {
            throw Exception("Token tidak valid")
        }

        return "Bearer $token"
    }

    // Mengambil ID akun dari sesi login yang valid.
    suspend fun getCurrentUserId(): String {
        val session = RetrofitClient.getValidSession()
            ?: throw Exception("Silakan login kembali")

        return session.user?.id
            ?: throw Exception("ID pengguna tidak ditemukan")
    }

    // BUKA PERCAKAPAN
    // Meminta server membuka atau mendapatkan percakapan untuk barang tertentu.
    suspend fun bukaPercakapan(barangId: Long): String {

        val response = api.bukaPercakapan(
            authorization = authorization(),
            data = mapOf(
                "p_barang_id" to barangId
            )
        )

        return getResult(response)
    }

    // DAFTAR PERCAKAPAN
    // Mengambil daftar percakapan yang dapat diakses oleh akun login.
    suspend fun getPercakapan(): List<Percakapan> {

        val response = api.getPercakapan(
            authorization = authorization()
        )

        return getResult(response)
    }

    // DAFTAR PESAN
    // Mengambil pesan percakapan lalu membalik urutannya agar pesan lama tampil sebelum pesan terbaru.
    suspend fun getPesan(
        percakapanId: String
    ): List<Pesan> {

        val response = api.getPesan(
            authorization = authorization(),
            percakapanId = "eq.$percakapanId"
        )

        return getResult(response).reversed()
    }

    // KIRIM PESAN
    // Mengirim isi pesan untuk percakapan tertentu ke server.
    suspend fun kirimPesan(
        percakapanId: String,
        isi: String
    ) {
        val message = isi.trim()

        require(message.isNotBlank()) {
            "Pesan tidak boleh kosong"
        }

        require(message.length <= 2000) {
            "Pesan maksimal 2000 karakter"
        }

        val response = api.kirimPesan(
            authorization = authorization(),
            data = mapOf(
                "percakapan_id" to percakapanId,
                "isi" to message
            )
        )

        if (getResult(response).isEmpty()) {
            throw Exception("Pesan belum terverifikasi")
        }
    }

    // TANDAI PESAN DIBACA
    // Meminta server menandai pesan pada percakapan sebagai telah dibaca.
    suspend fun tandaiDibaca(
        percakapanId: String
    ) {
        val response = api.tandaiDibaca(
            authorization = authorization(),
            data = mapOf(
                "p_percakapan_id" to percakapanId
            )
        )

        if (!response.isSuccessful) {
            response.errorBody()?.close()
            throw Exception(
                "Gagal menandai pesan: ${response.code()}"
            )
        }
    }

    // Memeriksa keberhasilan respons HTTP dan mengambil datanya; melempar error jika gagal atau kosong.
    private fun <T> getResult(response: Response<T>): T {

        if (!response.isSuccessful) {
            response.errorBody()?.close()

            throw Exception(
                "Request gagal: ${response.code()}"
            )
        }

        return response.body()
            ?: throw Exception("Data tidak tersedia")
    }
}