package com.example.azura_project.data.repository

// Menyimpan permintaan checkout yang belum pasti hasilnya agar percobaan ulang memakai ID dan data yang sama.

import android.content.Context
import com.example.azura_project.data.model.CreateOrderRequest
import com.google.gson.Gson

/** Preserve the same request after a lost response, rotation or process death. */
class PendingOrderStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("pending_orders", Context.MODE_PRIVATE)
    private val gson = Gson()
    // Membentuk kunci penyimpanan dari akun dan produk agar percobaan checkout tidak tercampur.
    private fun key(userId: String, productId: Long) = "$userId:$productId"
    // Memulihkan permintaan checkout tertunda dari JSON untuk pasangan akun dan produk.
    fun load(userId: String, productId: Long): CreateOrderRequest? {
        val json = prefs.getString(key(userId, productId), null) ?: return null
        return gson.fromJson(json, CreateOrderRequest::class.java)
            ?: error("Permintaan sebelumnya belum dapat dibaca. Periksa daftar pesanan.")
    }
    // Menyimpan seluruh permintaan secara sinkron sebelum dikirim agar percobaan ulang tetap memakai ID yang sama.
    fun save(userId: String, request: CreateOrderRequest) {
        check(prefs.edit().putString(key(userId, request.productId), gson.toJson(request)).commit()) {
            "Permintaan belum dapat disimpan di perangkat. Coba lagi."
        }
    }
    // Menghapus permintaan tertunda setelah hasil checkout sudah dipastikan.
    fun clear(userId: String, productId: Long) {
        prefs.edit().remove(key(userId, productId)).commit()
    }
}
