package com.example.azura_project.data.repository

// Memilih nama akun dari cache yang sesuai, metadata registrasi, atau profil terbaru di Supabase.

import android.content.Context
import android.content.SharedPreferences
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.api.ShopApiService
import com.example.azura_project.data.model.AuthSession
import com.example.azura_project.data.model.Pengguna
import kotlinx.coroutines.CancellationException

// Menyediakan nama dan email yang siap ditampilkan pada beranda atau profil.
data class DisplayProfile(val name: String, val email: String)

/** Profile data is only reused when it belongs to the active auth user. */
class UserProfileRepository(
    private val prefs: SharedPreferences,
    private val api: ShopApiService = RetrofitClient.instance,
    private val currentSession: () -> AuthSession? = { RetrofitClient.getSession() },
    private val validSession: suspend () -> AuthSession? = { RetrofitClient.getValidSession() }
) {
    constructor(context: Context) : this(context.applicationContext.getSharedPreferences("user_pref", Context.MODE_PRIVATE))

    // Mengambil profil cache yang cocok dengan akun aktif; memakai nama metadata atau nama cadangan bila diperlukan.
    fun cached(): DisplayProfile {
        val user = currentSession()?.user
        val ownsCache = user?.id != null && prefs.getString("auth_user_id", null) == user.id
        val name = (if (ownsCache) prefs.getString("nama", null)?.trim()?.takeIf { it.isNotEmpty() } else null)
            ?: user?.metadata?.displayName() ?: "Pengguna EcoMarket"
        val email = user?.email ?: (if (ownsCache) prefs.getString("email", null) else null).orEmpty()
        return DisplayProfile(name, email)
    }

    // Menyimpan profil hanya jika auth_user_id cocok dengan sesi aktif dan mempertahankan nama yang masih valid.
    fun save(profile: Pengguna) {
        val id = currentSession()?.user?.id ?: return
        if (profile.authUserId != id || prefs.getString("auth_user_id", null) != id) return
        val edit = prefs.edit()
        profile.nama?.trim()?.takeIf { it.isNotEmpty() }?.let { edit.putString("nama", it) }
        profile.id?.let { edit.putLong("pengguna_id", it) }
        profile.role?.let { edit.putString("role", it) }
        edit.apply()
    }

    // Mengambil profil terbaru sesuai auth_user_id dan menyimpannya hanya jika akun pemilik masih aktif.
    suspend fun refresh(): DisplayProfile {
        try {
            val session = validSession() ?: return cached()
            val id = session.user?.id ?: return cached()
            val response = api.getPenggunaByAuthId(authorization = "Bearer ${session.accessToken}", authIdFilter = "eq.$id")
            if (response.isSuccessful) {
                response.body()?.firstOrNull { it.authUserId == id }?.let { save(it) }
            } else response.errorBody()?.close()
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { /* Keep the current user's cached or registration name when offline. */ }
        return cached()
    }
}
