package com.example.azura_project.data.api

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Log
import com.example.azura_project.data.model.AuthSession
import com.google.gson.Gson
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object RetrofitClient {

    const val PROJECT_URL =
        "https://lvwfuxryvuhhmpjhhcnf.supabase.co"

    private const val BASE_URL = "$PROJECT_URL/rest/v1/"

    private const val DEFAULT_KEY =
        "sb_publishable_HhbirCVXCJR1GHPyJauk3Q_yRzDkecV"

    @Volatile
    private var apiKey: String = DEFAULT_KEY

    private var appContext: Context? = null

    private data class SessionState(
        val session: AuthSession,
        val expiresAt: Long
    )

    @Volatile
    private var sessionState: SessionState? = null

    private val sessionMutex = Mutex()

    // ==============================
    // INITIALIZATION
    // ==============================

    @Synchronized
    fun init(context: Context) {

        val app = context.applicationContext

        apiKey = app.getSharedPreferences(
            "supabase_pref",
            Context.MODE_PRIVATE
        ).getString("apikey", DEFAULT_KEY) ?: DEFAULT_KEY

        if (appContext != null) return

        appContext = app

        val prefs = app.getSharedPreferences(
            "user_pref",
            Context.MODE_PRIVATE
        )

        val isLogin = prefs.getBoolean("isLogin", false)

        if (!isLogin) {
            SecureSessionStorage.clear(app)
            return
        }

        val savedSession = SecureSessionStorage.read(app)

        val savedUserId = prefs.getString(
            "auth_user_id",
            null
        )

        if (
            savedSession != null &&
            !savedSession.accessToken.isNullOrBlank() &&
            !savedSession.user?.id.isNullOrBlank() &&
            savedSession.user?.id == savedUserId
        ) {

            sessionState = SessionState(
                session = savedSession,
                expiresAt = savedSession.expiresAt ?: 0L
            )

        } else {

            SecureSessionStorage.clear(app)
        }
    }

    fun saveApiKey(context: Context, key: String) {

        apiKey = key.trim()

        context.getSharedPreferences(
            "supabase_pref",
            Context.MODE_PRIVATE
        ).edit()
            .putString("apikey", apiKey)
            .apply()
    }

    // ==============================
    // SAVE SESSION
    // ==============================

    @Synchronized
    fun saveSession(session: AuthSession) {

        val now = System.currentTimeMillis() / 1000

        val expiresAt = session.expiresAt
            ?: (now + (session.expiresIn ?: 0L))

        val updatedSession = session.copy(
            expiresAt = expiresAt
        )

        sessionState = SessionState(
            session = updatedSession,
            expiresAt = expiresAt
        )

        appContext?.let { context ->

            try {

                SecureSessionStorage.write(
                    context,
                    updatedSession
                )

            } catch (_: Exception) {

                SecureSessionStorage.clear(context)

                Log.w(
                    "RetrofitClient",
                    "Sesi hanya tersedia selama aplikasi berjalan."
                )
            }
        }
    }

    fun getSession(): AuthSession? {
        return sessionState?.session
    }

    // ==============================
    // LOGOUT
    // ==============================

    @Synchronized
    fun clearSession() {

        sessionState = null

        appContext?.let { context ->

            SecureSessionStorage.clear(context)
        }
    }

    @Synchronized
    private fun clearIfCurrent(current: SessionState) {

        if (sessionState === current) {
            clearSession()
        }
    }

    @Synchronized
    private fun saveRefreshedSession(
        current: SessionState,
        updated: AuthSession
    ): AuthSession? {

        if (sessionState !== current) return null

        saveSession(updated)

        return getSession()
    }

    // ==============================
    // CHECK AND REFRESH SESSION
    // ==============================

    suspend fun getValidSession(): AuthSession? =
        sessionMutex.withLock {

            val current = sessionState
                ?: return@withLock null

            val now = System.currentTimeMillis() / 1000

            if (
                current.expiresAt > now + 60 &&
                !current.session.accessToken.isNullOrBlank()
            ) {

                return@withLock if (sessionState === current) {
                    current.session
                } else {
                    null
                }
            }

            val refreshToken = current.session.refreshToken

            if (refreshToken.isNullOrBlank()) {

                clearIfCurrent(current)

                return@withLock null
            }

            val response = instance.refreshAuth(
                credentials = mapOf(
                    "refresh_token" to refreshToken
                )
            )

            if (!response.isSuccessful) {

                response.errorBody()?.close()

                when (response.code()) {

                    400, 401, 403 -> {

                        clearIfCurrent(current)

                        return@withLock null
                    }

                    else -> {

                        throw IOException(
                            "Gagal memperbarui sesi (${response.code()})"
                        )
                    }
                }
            }

            val updatedSession = response.body()

            if (
                updatedSession == null ||
                updatedSession.accessToken.isNullOrBlank() ||
                updatedSession.refreshToken.isNullOrBlank()
            ) {

                throw IOException(
                    "Respons pembaruan sesi tidak lengkap"
                )
            }

            val updated = updatedSession.copy(

                user = updatedSession.user
                    ?: current.session.user
            )

            saveRefreshedSession(
                current,
                updated
            )
        }

    // ==============================
    // STORAGE URL
    // ==============================

    fun getImageUrl(path: String): String {

        return "$PROJECT_URL/storage/v1/object/public/barang-images/$path"
    }

    // ==============================
    // HTTP CLIENT
    // ==============================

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

        }.build()

    // ==============================
    // RETROFIT
    // ==============================

    private val retrofit: Retrofit by lazy {

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
    }

    val instance: ShopApiService by lazy {

        retrofit.create(ShopApiService::class.java)
    }

    val chatInstance: ChatApiService by lazy {

        retrofit.create(ChatApiService::class.java)
    }

    val orderInstance: OrderApiService by lazy {

        retrofit.create(OrderApiService::class.java)
    }
}

// ==============================
// SECURE SESSION STORAGE
// ==============================

private object SecureSessionStorage {

    private const val KEY_ALIAS =
        "ecomarket_session_key"

    private const val FILE_NAME =
        "ecomarket_session"

    private val gson = Gson()

    private fun sessionFile(context: Context): AtomicFile {

        return AtomicFile(
            File(context.noBackupFilesDir, FILE_NAME)
        )
    }

    private fun getKey(): SecretKey {

        val keyStore = KeyStore.getInstance(
            "AndroidKeyStore"
        )

        keyStore.load(null)

        val existingKey = keyStore.getKey(
            KEY_ALIAS,
            null
        ) as? SecretKey

        if (existingKey != null) {
            return existingKey
        }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        generator.init(

            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or
                        KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(
                    KeyProperties.BLOCK_MODE_GCM
                )
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE
                )
                .build()
        )

        return generator.generateKey()
    }

    fun write(
        context: Context,
        session: AuthSession
    ) {

        val cipher = Cipher.getInstance(
            "AES/GCM/NoPadding"
        )

        cipher.init(
            Cipher.ENCRYPT_MODE,
            getKey()
        )

        val iv = cipher.iv

        val encrypted = cipher.doFinal(
            gson.toJson(session).toByteArray(Charsets.UTF_8)
        )

        val bytes = byteArrayOf(
            iv.size.toByte()
        ) + iv + encrypted

        val file = sessionFile(context)

        val output = file.startWrite()

        try {

            output.write(bytes)

            file.finishWrite(output)

        } catch (e: Exception) {

            file.failWrite(output)

            throw e
        }
    }

    fun read(context: Context): AuthSession? {

        return try {

            val bytes = sessionFile(context).readFully()

            require(bytes.isNotEmpty())

            val ivSize = bytes[0].toInt() and 0xff

            require(ivSize in 12..16)
            require(bytes.size > 1 + ivSize + 16)

            val iv = bytes.copyOfRange(
                1,
                1 + ivSize
            )

            val encrypted = bytes.copyOfRange(
                1 + ivSize,
                bytes.size
            )

            val cipher = Cipher.getInstance(
                "AES/GCM/NoPadding"
            )

            cipher.init(
                Cipher.DECRYPT_MODE,
                getKey(),
                GCMParameterSpec(128, iv)
            )

            val json = String(
                cipher.doFinal(encrypted),
                Charsets.UTF_8
            )

            gson.fromJson(
                json,
                AuthSession::class.java
            )

        } catch (_: FileNotFoundException) {

            null

        } catch (_: Exception) {

            clear(context)

            null
        }
    }

    fun clear(context: Context) {

        runCatching {

            sessionFile(context).delete()
        }

        runCatching {

            val keyStore = KeyStore.getInstance(
                "AndroidKeyStore"
            )

            keyStore.load(null)

            if (keyStore.containsAlias(KEY_ALIAS)) {

                keyStore.deleteEntry(KEY_ALIAS)
            }
        }
    }
}