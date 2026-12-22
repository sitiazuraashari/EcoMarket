package com.example.azura_project

// Menguji pemilihan nama profil dan pemisahan cache agar pergantian akun tidak menampilkan nama akun lain.

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.azura_project.data.api.ShopApiService
import com.example.azura_project.data.model.*
import com.example.azura_project.data.repository.UserProfileRepository
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Response
import java.lang.reflect.Proxy

@RunWith(AndroidJUnit4::class)
class UserProfileTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefs = context.getSharedPreferences("profile-test", Context.MODE_PRIVATE)
    private val user = Gson().fromJson("""{"id":"new-user","email":"new@example.test","user_metadata":{"nama":"M. Luthfi Alfarizi"}}""", AuthUser::class.java)
    private var session: AuthSession? = AuthSession(accessToken = "test", user = user)
    private var response: Response<List<Pengguna>> = Response.success(emptyList())
    private var afterRequest: () -> Unit = {}
    private val api = Proxy.newProxyInstance(ShopApiService::class.java.classLoader, arrayOf(ShopApiService::class.java)) { _, method, args ->
        check(method.name == "getPenggunaByAuthId")
        assertEquals("eq.new-user", args!![1])
        afterRequest()
        response
    } as ShopApiService
    // Membuat repository pengujian dengan API dan sumber sesi yang dapat dikendalikan.
    private fun repository() = UserProfileRepository(prefs, api, { session }, { session })

    // Membersihkan preferensi dan sesi yang digunakan pengujian profil.
    @After fun clean() { prefs.edit().clear().commit() }

    // Memastikan nama registrasi dipakai saat profil belum termuat dan cache berasal dari akun lain.
    @Test fun registrationNameIsUsedWhenProfileHasNotLoadedAndOldAccountIsCached() {
        prefs.edit().putString("auth_user_id", "old-user").putString("nama", "Azura").commit()
        assertEquals("M. Luthfi Alfarizi", repository().cached().name)
        assertEquals("new@example.test", repository().cached().email)
    }

    // Memastikan nama hasil pembaruan tersimpan dan dapat dibaca oleh repository baru.
    @Test fun refreshedProfileUpdatesNameAndSurvivesNewRepository() = runBlocking {
        prefs.edit().putString("auth_user_id", "new-user").commit()
        response = Response.success(listOf(Pengguna(id = 1, nama = "Luthfi terbaru", authUserId = "new-user")))
        assertEquals("Luthfi terbaru", repository().refresh().name)
        assertEquals("Luthfi terbaru", repository().cached().name)
    }

    // Memastikan profil kosong tidak menghilangkan nama registrasi dan nama cache kosong diabaikan.
    @Test fun emptyProfileKeepsRegistrationNameAndBlankCacheIsIgnored() = runBlocking {
        prefs.edit().putString("auth_user_id", "new-user").putString("nama", " ").commit()
        assertEquals("M. Luthfi Alfarizi", repository().refresh().name)
    }

    // Memastikan respons profil yang terlambat tidak menimpa nama akun setelah pergantian login.
    @Test fun delayedProfileCannotOverwriteTheNextAccountsName() = runBlocking {
        prefs.edit().putString("auth_user_id", "new-user").commit()
        response = Response.success(listOf(Pengguna(id = 1, nama = "Nama akun pertama", authUserId = "new-user")))
        afterRequest = {
            session = AuthSession(user = AuthUser("other-user", "other@example.test", AuthUserMetadata(nama = "Pengguna kedua")))
            prefs.edit().putString("auth_user_id", "other-user").remove("nama").commit()
        }
        assertEquals("Pengguna kedua", repository().refresh().name)
        assertNull(prefs.getString("nama", null))
    }

    // Memastikan pengguna yang sudah logout tidak melihat nama cache akun lain.
    @Test fun signedOutUserNeverSeesAnotherAccountsCachedName() {
        prefs.edit().putString("auth_user_id", "new-user").putString("nama", "Nama privat").commit()
        session = null
        assertEquals("Pengguna EcoMarket", repository().cached().name)
        assertEquals("", repository().cached().email)
    }
}

