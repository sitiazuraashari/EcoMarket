package com.example.azura_project.ui.content

// Menampilkan pembuka aplikasi lalu menentukan tujuan berdasarkan validitas sesi login.

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.azura_project.R
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.ui.main.MainActivity
import com.example.azura_project.ui.user.LoginActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SplashScreenActivity : AppCompatActivity() {

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContentView(R.layout.activity_splash_screen)

        // Menyesuaikan jarak isi layar terhadap bilah sistem agar komponen tidak tertutup.
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        lifecycleScope.launch {

            // Memberi waktu dua detik untuk menampilkan pembuka sebelum memeriksa sesi.
            delay(2000)

            checkSession()
        }
    }

    // ==============================
    // CHECK LOGIN SESSION
    // ==============================

    // Memeriksa sesi lalu memilih beranda, login, atau tutorial; penanda login saja tidak dianggap sebagai sesi sah.
    private suspend fun checkSession() {

        val prefs = getSharedPreferences(
            "user_pref",
            MODE_PRIVATE
        )

        val isLogin = prefs.getBoolean(
            "isLogin",
            false
        )

        try {

            // Memindahkan operasi berkas atau database ke thread IO agar thread tampilan tetap responsif.
            val session = withContext(Dispatchers.IO) {

                RetrofitClient.init(applicationContext)

                RetrofitClient.getValidSession()
            }

            // Memilih beranda untuk sesi sah, login untuk sesi yang hilang, atau tutorial untuk pengguna baru.
            val targetActivity = when {

                session != null &&
                        !session.accessToken.isNullOrBlank() &&
                        !session.user?.id.isNullOrBlank() -> {

                    MainActivity::class.java
                }

                isLogin -> {

                    RetrofitClient.clearSession()

                    prefs.edit().clear().apply()

                    LoginActivity::class.java
                }

                else -> {

                    TutorialMessageActivity::class.java
                }
            }

            startActivity(
                Intent(
                    this@SplashScreenActivity,
                    targetActivity
                ).apply {

                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
            )

            finish()

        } catch (e: CancellationException) {

            throw e

        } catch (_: Exception) {

            showConnectionError()
        }
    }

    // ==============================
    // HANDLE CONNECTION ERROR
    // ==============================

    // Menampilkan pilihan mencoba pemeriksaan sesi lagi atau keluar ketika koneksi bermasalah.
    private fun showConnectionError() {

        if (isFinishing || isDestroyed) return

        AlertDialog.Builder(this)

            .setTitle("Koneksi Bermasalah")

            .setMessage(
                "Tidak dapat memeriksa sesi login. " +
                        "Periksa koneksi internet lalu coba kembali."
            )

            .setPositiveButton("Coba Lagi") { _, _ ->

                // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
                lifecycleScope.launch {

                    checkSession()
                }
            }

            .setNegativeButton("Keluar") { _, _ ->

                finish()
            }

            .setCancelable(false)

            .show()
    }
}