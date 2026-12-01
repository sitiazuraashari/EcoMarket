package com.example.azura_project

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
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        RetrofitClient.init(this)

        binding.btnLogin.setOnClickListener { loginDemo() }
        binding.txtSignUp.setOnClickListener { registerDialog() }
        binding.layoutSignUp.setOnClickListener { registerDialog() }
        binding.imgforgot.setOnClickListener {
            pesan("Silakan hubungi admin / registrasi ulang jika lupa password.")
        }
        val socialListener = View.OnClickListener {
            pesan("Login sosial (Google/Apple/Facebook) belum tersedia untuk mode demo.")
        }
        binding.btnGoogle.setOnClickListener(socialListener)
        binding.btnApple.setOnClickListener(socialListener)
        binding.btnFacebook.setOnClickListener(socialListener)
    }

    // DEMO untuk tugas REST API, BUKAN autentikasi yang aman.
    private fun loginDemo() {
        val email = binding.editEmail.text.toString().trim()
        val password = binding.editPassword.text.toString()
        if (email.isBlank() || email != password) {
            pesan("Untuk login demo, password harus sama dengan email")
            return
        }
        binding.btnLogin.isEnabled = false
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getAllPengguna()
                val user = if (response.isSuccessful) response.body()
                    ?.firstOrNull { it.email.equals(email, ignoreCase = true) } else null
                if (user?.id != null) {
                    getSharedPreferences("user_pref", MODE_PRIVATE).edit()
                        .putBoolean("isLogin", true)
                        .putLong("pengguna_id", user.id)
                        .putString("email", user.email)
                        .apply()
                    startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                    finish()
                } else {
                    pesan(if (response.isSuccessful) "Akun tidak ditemukan, silakan Sign Up" else "GET gagal: ${response.code()}")
                }
            } catch (e: Exception) {
                pesan("Koneksi gagal: ${e.localizedMessage}")
            } finally {
                binding.btnLogin.isEnabled = true
            }
        }
    }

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
            val nama = form.editPenggunaNama.text.toString().trim()
            val email = form.editPenggunaEmail.text.toString().trim()
            val phone = form.editPenggunaNoTelepon.text.toString().trim()
            val alamat = form.editPenggunaAlamat.text.toString().trim()
            if (nama.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                pesan("Isi nama dan alamat email yang valid")
                return@setOnClickListener
            }
            val data = mapOf<String, Any?>(
                "nama" to nama, "email" to email,
                "no_telepon" to phone, "alamat" to alamat, "role" to "Pembeli"
            )
            form.btnSaveDialogPengguna.isEnabled = false
            lifecycleScope.launch {
                try {
                    val check = RetrofitClient.instance.getAllPengguna()
                    if (!check.isSuccessful) {
                        pesan("Gagal memeriksa email: ${check.code()}")
                        return@launch
                    }
                    if (check.body().orEmpty().any { it.email.equals(email, ignoreCase = true) }) {
                        pesan("Email sudah terdaftar")
                        return@launch
                    }
                    val result = RetrofitClient.instance.createPengguna(pengguna = data)
                    if (result.isSuccessful && !result.body().isNullOrEmpty()) {
                        pesan("Akun dibuat, silakan login")
                        binding.editEmail.setText(email)
                        binding.editPassword.text?.clear()
                        dialog.dismiss()
                    } else {
                        pesan("POST gagal: ${result.code()} ${result.errorBody()?.string().orEmpty()}")
                    }
                } catch (e: Exception) {
                    pesan("Registrasi gagal: ${e.localizedMessage}")
                } finally {
                    form.btnSaveDialogPengguna.isEnabled = true
                }
            }
        }
        dialog.show()
    }

    private fun pesan(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
