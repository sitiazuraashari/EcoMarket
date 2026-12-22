package com.example.azura_project.ui.user

// Mengatur login Supabase dan pendaftaran akun dengan nama, telepon, serta alamat sebagai metadata.

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.databinding.ActivityLoginBinding
import com.example.azura_project.databinding.DialogFormPenggunaBinding
import com.example.azura_project.ui.main.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        RetrofitClient.init(this)

        // Saat ditekan: memvalidasi email/password, menyimpan sesi dan nama akun, mengambil profil, lalu membuka beranda setelah login berhasil.
        binding.btnLogin.setOnClickListener {
            signIn()
        }

        // Saat ditekan: menampilkan formulir registrasi, memvalidasi data, dan mengirim nama serta profil sebagai metadata pendaftaran.
        binding.txtSignUp.setOnClickListener {
            registerDialog()
        }

        // Saat ditekan: menampilkan formulir registrasi, memvalidasi data, dan mengirim nama serta profil sebagai metadata pendaftaran.
        binding.layoutSignUp.setOnClickListener {
            registerDialog()
        }

        binding.imgforgot.setOnClickListener {
            message("Hubungi pengelola untuk bantuan reset password.")
        }

        val social = View.OnClickListener {
            message("Login sosial belum tersedia.")
        }

        binding.btnGoogle.setOnClickListener(social)
        binding.btnApple.setOnClickListener(social)
        binding.btnFacebook.setOnClickListener(social)
    }

    // ==============================
    // LOGIN
    // ==============================

    // Memvalidasi email/password, menyimpan sesi dan nama akun, mengambil profil, lalu membuka beranda setelah login berhasil.
    private fun signIn() {

        val email = binding.editEmail.text.toString().trim()
        val password = binding.editPassword.text.toString()

        // Menolak format email yang tidak valid sebelum mengirim permintaan login.
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.editEmail.error = "Isi alamat email yang valid"
            return
        }

        // Mencegah login tanpa password dan menampilkan error pada isian.
        if (password.isBlank()) {
            binding.editPassword.error = "Password wajib diisi"
            return
        }

        binding.btnLogin.isEnabled = false

        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        lifecycleScope.launch {

            try {

                val response = RetrofitClient.instance.signIn(
                    credentials = mapOf(
                        "email" to email,
                        "password" to password
                    )
                )

                val session = response.body()

                if (
                    !response.isSuccessful ||
                    session?.accessToken.isNullOrBlank() ||
                    session?.user?.id.isNullOrBlank()
                ) {
                    response.errorBody()?.close()

                    message(
                        "Login gagal. Periksa email, password, dan konfirmasi email akun."
                    )

                    return@launch
                }

                // Menyimpan token login yang berhasil diperoleh agar permintaan berikutnya mengenali akun.
                RetrofitClient.saveSession(session!!)

                val prefs = getSharedPreferences(
                    "user_pref",
                    MODE_PRIVATE
                )

                // Mengganti cache akun sebelumnya dengan identitas dan nama metadata dari akun yang baru login.
                prefs.edit()
                    .clear()
                    .putBoolean("isLogin", true)
                    .putString("email", session.user?.email ?: email)
                    .putString("auth_user_id", session.user?.id)
                    .putString("nama", session.user?.metadata?.displayName())
                    .apply()

                // Ambil profil pengguna

                try {

                    val profile =
                        RetrofitClient.instance.getPenggunaByAuthId(
                            authorization = "Bearer ${session.accessToken}",
                            authIdFilter = "eq.${session.user?.id}"
                        )

                    if (profile.isSuccessful) {

                        profile.body()?.firstOrNull { it.authUserId == session.user?.id }?.let {

                            com.example.azura_project.data.repository.UserProfileRepository(this@LoginActivity).save(it)
                        }

                    } else {
                        profile.errorBody()?.close()
                    }

                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Profil dapat dimuat kembali nanti
                }

                startActivity(
                    Intent(
                        this@LoginActivity,
                        MainActivity::class.java
                    ).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                )

                finish()

            } catch (e: CancellationException) {
                throw e

            } catch (_: Exception) {

                message(
                    "Tidak dapat terhubung. Periksa koneksi lalu coba lagi."
                )

            } finally {

                binding.btnLogin.isEnabled = true
            }
        }
    }

    // ==============================
    // REGISTRASI
    // ==============================

    // Menampilkan formulir registrasi, memvalidasi data, dan mengirim nama serta profil sebagai metadata pendaftaran.
    private fun registerDialog() {

        val form = DialogFormPenggunaBinding.inflate(layoutInflater)

        form.txtPenggunaDialogTitle.text = "Create Account"
        form.btnSaveDialogPengguna.text = "Create Account"

        form.editPenggunaRole.setText("Pembeli")
        form.editPenggunaRole.isEnabled = false

        val dialog = AlertDialog.Builder(this)
            .setView(form.root)
            .setNegativeButton("Batal", null)
            .create()

        form.btnSaveDialogPengguna.setOnClickListener {

            val name = form.editPenggunaNama.text
                .toString().trim()

            val email = form.editPenggunaEmail.text
                .toString().trim()

            val password = form.editPenggunaPassword.text
                .toString()

            val phone = form.editPenggunaNoTelepon.text
                .toString().trim()

            val address = form.editPenggunaAlamat.text
                .toString().trim()

            if (
                name.isBlank() ||
                !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() ||
                password.length < 6
            ) {

                message(
                    "Isi nama, email valid, dan password minimal 6 karakter."
                )

                return@setOnClickListener
            }

            // Metadata untuk trigger Supabase

            // Menyusun data pendaftaran; metadata nama, telepon, dan alamat disertakan untuk pengisian profil oleh server.
            val data = mapOf<String, Any?>(
                "email" to email,
                "password" to password,

                "data" to mapOf(
                    "nama" to name,
                    "no_telepon" to phone,
                    "alamat" to address,

                    // Wajib untuk trigger EcoMarket
                    "ecomarket_signup" to true
                )
            )

            form.btnSaveDialogPengguna.isEnabled = false

            // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
            lifecycleScope.launch {

                try {

                    val response =
                        RetrofitClient.instance.signUp(
                            credentials = data
                        )

                    response.body()?.close()
                    response.errorBody()?.close()

                    // Menutup registrasi yang berhasil dan mengarahkan pengguna untuk konfirmasi email bila diperlukan.
                    if (response.isSuccessful) {

                        dialog.dismiss()

                        binding.editEmail.setText(email)
                        binding.editPassword.text?.clear()

                        message(
                            "Pendaftaran diterima. Konfirmasi email jika diperlukan, lalu login."
                        )

                    } else {

                        message(
                            "Pendaftaran gagal (${response.code()}). Periksa data atau hubungi pengelola."
                        )
                    }

                } catch (e: CancellationException) {

                    throw e

                } catch (_: Exception) {

                    message(
                        "Pendaftaran gagal. Periksa koneksi lalu coba lagi."
                    )

                } finally {

                    form.btnSaveDialogPengguna.isEnabled = true
                }
            }
        }

        dialog.show()
    }

    // ==============================
    // TOAST
    // ==============================

    // Menampilkan pemberitahuan kepada pengguna melalui Toast.
    private fun message(value: String) {
        Toast.makeText(
            this,
            value,
            Toast.LENGTH_LONG
        ).show()
    }
}
