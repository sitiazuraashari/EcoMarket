package com.example.azura_project.data.api

import android.content.Context
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val BASE_URL = "https://lvwfuxryvuhhmpjhhcnf.supabase.co/rest/v1/"
    private const val DEFAULT_KEY = "sb_publishable_HhbirCVXCJR1GHPyJauk3Q_yRzDkecV"
    private var apiKey: String = DEFAULT_KEY

    fun init(context: Context) {
        apiKey = context.getSharedPreferences("supabase_pref", Context.MODE_PRIVATE)
            .getString("apikey", DEFAULT_KEY) ?: DEFAULT_KEY
    }

    fun saveApiKey(context: Context, key: String) {
        apiKey = key.trim()
        context.getSharedPreferences("supabase_pref", Context.MODE_PRIVATE)
            .edit().putString("apikey", apiKey).apply()
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder()
                .header("apikey", apiKey)
                .build())
        }.build()

    val instance: ShopApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ShopApiService::class.java)
    }
}
