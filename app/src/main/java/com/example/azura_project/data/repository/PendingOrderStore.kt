package com.example.azura_project.data.repository

import android.content.Context
import com.example.azura_project.data.model.CreateOrderRequest
import com.google.gson.Gson

/** Preserve the same request after a lost response, rotation or process death. */
class PendingOrderStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("pending_orders", Context.MODE_PRIVATE)
    private val gson = Gson()
    private fun key(userId: String, productId: Long) = "$userId:$productId"
    fun load(userId: String, productId: Long): CreateOrderRequest? {
        val json = prefs.getString(key(userId, productId), null) ?: return null
        return gson.fromJson(json, CreateOrderRequest::class.java)
            ?: error("Permintaan sebelumnya belum dapat dibaca. Periksa daftar pesanan.")
    }
    fun save(userId: String, request: CreateOrderRequest) {
        check(prefs.edit().putString(key(userId, request.productId), gson.toJson(request)).commit()) {
            "Permintaan belum dapat disimpan di perangkat. Coba lagi."
        }
    }
    fun clear(userId: String, productId: Long) {
        prefs.edit().remove(key(userId, productId)).commit()
    }
}
