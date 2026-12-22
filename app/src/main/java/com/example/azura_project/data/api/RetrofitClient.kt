package com.example.azura_project.data.api

import android.content.Context
import com.example.azura_project.data.model.AuthSession
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    const val PROJECT_URL = "https://lvwfuxryvuhhmpjhhcnf.supabase.co"

    private const val BASE_URL = "$PROJECT_URL/rest/v1/"
    private const val DEFAULT_KEY = "sb_publishable_HhbirCVXCJR1GHPyJauk3Q_yRzDkecV"

    @Volatile
    private var apiKey: String = DEFAULT_KEY

    private data class SessionState(
        val session: AuthSession,
        val expiresAt: Long
    )

    @Volatile
    private var sessionState: SessionState? = null

    private val sessionMutex = Mutex()

    fun init(context: Context) {
        apiKey = context.getSharedPreferences(
            "supabase_pref", Context.MODE_PRIVATE
        ).getString("apikey", DEFAULT_KEY) ?: DEFAULT_KEY
    }

    fun saveApiKey(context: Context, key: String) {
        apiKey = key.trim()

        context.getSharedPreferences(
            "supabase_pref", Context.MODE_PRIVATE
        ).edit().putString("apikey", apiKey).apply()
    }

    // AUTH SESSION
    fun saveSession(session: AuthSession) {
        val now = System.currentTimeMillis() / 1000

        sessionState = SessionState(
            session = session,
            expiresAt = session.expiresAt
                ?: (now + (session.expiresIn ?: 0L))
        )
    }

    fun getSession(): AuthSession? =
        sessionState?.session

    fun clearSession() {
        sessionState = null
    }

    suspend fun getValidSession(): AuthSession? =
        sessionMutex.withLock {

            val current = sessionState ?: return@withLock null
            val now = System.currentTimeMillis() / 1000

            if (
                current.expiresAt > now + 60 &&
                !current.session.accessToken.isNullOrBlank()
            ) {
                return@withLock current.session
            }

            val refreshToken = current.session.refreshToken
                ?: return@withLock null

            val response = instance.refreshAuth(
                credentials = mapOf(
                    "refresh_token" to refreshToken
                )
            )

            val updatedSession = response.body()

            if (
                !response.isSuccessful ||
                updatedSession?.accessToken.isNullOrBlank()
            ) {
                if (sessionState === current) {
                    clearSession()
                }

                return@withLock null
            }

            if (sessionState !== current) {
                return@withLock null
            }

            val updated = updatedSession!!.copy(
                user = updatedSession.user
                    ?: current.session.user
            )

            saveSession(updated)

            updated
        }

    // STORAGE URL
    fun getImageUrl(path: String): String {
        return "$PROJECT_URL/storage/v1/object/public/barang-images/$path"
    }

    // HTTP CLIENT
    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->

            val request = chain.request()

            val builder = request.newBuilder()
                .header("apikey", apiKey)

            val token = getSession()?.accessToken

            if (
                request.url().toString().startsWith(BASE_URL) &&
                request.header("Authorization").isNullOrBlank() &&
                !token.isNullOrBlank()
            ) {
                builder.header(
                    "Authorization",
                    "Bearer $token"
                )
            }

            chain.proceed(builder.build())
        }
        .build()

    // RETROFIT UTAMA
    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    // API BARANG DAN PENGGUNA
    val instance: ShopApiService by lazy {
        retrofit.create(ShopApiService::class.java)
    }

    // API CHAT
    val chatInstance: ChatApiService by lazy {
        retrofit.create(ChatApiService::class.java)
    }

    val orderInstance: OrderApiService by lazy {
        retrofit.create(OrderApiService::class.java)
    }
}
