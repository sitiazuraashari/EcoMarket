package com.example.azura_project

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.model.Pengguna
import com.example.azura_project.databinding.ActivityPenggunaBinding
import com.example.azura_project.databinding.DialogFormPenggunaBinding
import kotlinx.coroutines.launch

class PenggunaActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPenggunaBinding
    private var pengguna: Pengguna? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityPenggunaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.layoutPenggunaHeader.setPadding(
                binding.layoutPenggunaHeader.paddingLeft,
                systemBars.top + 16,
                binding.layoutPenggunaHeader.paddingRight,
                binding.layoutPenggunaHeader.paddingBottom
            )
            binding.main.setPadding(0, 0, 0, systemBars.bottom)
            insets
        }

        RetrofitClient.init(this)

        binding.btnBackPengguna.setOnClickListener { finish() }
        binding.btnRetryPengguna.setOnClickListener { loadData() }
        binding.btnAturApiKeyPengguna.setOnClickListener { keyDialog() }
        binding.btnEditPengguna.setOnClickListener {
            val user = pengguna
            if (user != null) editDialog(user) else pesan("Akun belum dimuat")
        }
        binding.btnDeletePengguna.setOnClickListener {
            val user = pengguna
            if (user != null) konfirmasiHapus(user) else pesan("Akun belum dimuat")
        }
        loadData()
    }

    private fun loadData() {
        val prefs = getSharedPreferences("user_pref", MODE_PRIVATE)
        val id = prefs.getLong("pengguna_id", -1L)
        val email = prefs.getString("email", null)

        binding.progressBarPengguna.visibility = View.VISIBLE
        binding.cardInformasiDisplay.visibility = View.GONE
        binding.layoutErrorPengguna.visibility = View.GONE
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getAllPengguna()
                if (response.isSuccessful) {
                    val list = response.body().orEmpty()
                    pengguna = list.firstOrNull { it.id == id }
                        ?: list.firstOrNull { !email.isNullOrBlank() && it.email.equals(email, ignoreCase = true) }
                        ?: list.firstOrNull()

                    if (pengguna != null) {
                        pengguna?.id?.let { validId -> prefs.edit().putLong("pengguna_id", validId).apply() }
                        pengguna?.email?.let { validEmail -> prefs.edit().putString("email", validEmail).apply() }
                        tampilData(pengguna!!)
                    } else {
                        tampilError("Belum ada data akun terdaftar.")
                    }
                } else tampilError("GET gagal (${response.code()}): ${response.errorBody()?.string().orEmpty()}")
            } catch (e: Exception) {
                tampilError("Koneksi gagal: ${e.localizedMessage}")
            } finally {
                binding.progressBarPengguna.visibility = View.GONE
            }
        }
    }

    private fun tampilData(user: Pengguna) {
        binding.cardInformasiDisplay.visibility = View.VISIBLE
        binding.layoutErrorPengguna.visibility = View.GONE
        binding.txtHeaderNama.text = user.nama ?: "-"
        binding.txtHeaderRole.text = user.role ?: "-"
        binding.txtDisplayEmail.text = user.email ?: "-"
        binding.txtDisplayPhone.text = user.noTelepon ?: "-"
        binding.txtDisplayAlamat.text = user.alamat ?: "-"
        binding.txtDisplayRole.text = user.role ?: "-"
        binding.btnEditPengguna.isEnabled = true
        binding.btnDeletePengguna.isEnabled = true
    }

    private fun editDialog(user: Pengguna) {
        val id = user.id ?: run { pesan("ID akun kosong"); return }
        val form = DialogFormPenggunaBinding.inflate(layoutInflater)
        form.txtPenggunaDialogTitle.text = "Edit Informasi Akun"
        form.btnSaveDialogPengguna.text = "Simpan Perubahan"
        form.editPenggunaNama.setText(user.nama)
        form.editPenggunaEmail.setText(user.email)
        form.editPenggunaNoTelepon.setText(user.noTelepon)
        form.editPenggunaAlamat.setText(user.alamat)
        form.editPenggunaRole.setText(user.role)
        form.editPenggunaRole.isEnabled = false

        val dialog = AlertDialog.Builder(this)
            .setView(form.root).setNegativeButton("Batal", null).create()
        form.btnSaveDialogPengguna.setOnClickListener {
            val nama = form.editPenggunaNama.text.toString().trim()
            val email = form.editPenggunaEmail.text.toString().trim()
            if (nama.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                pesan("Nama dan email valid wajib diisi")
                return@setOnClickListener
            }
            val data = mapOf<String, Any?>(
                "nama" to nama, "email" to email,
                "no_telepon" to form.editPenggunaNoTelepon.text.toString().trim(),
                "alamat" to form.editPenggunaAlamat.text.toString().trim()
            )
            form.btnSaveDialogPengguna.isEnabled = false
            lifecycleScope.launch {
                try {
                    val result = RetrofitClient.instance.updatePengguna(
                        idFilter = "eq.$id", pengguna = data)
                    if (result.isSuccessful && !result.body().isNullOrEmpty()) {
                        getSharedPreferences("user_pref", MODE_PRIVATE).edit()
                            .putString("email", email).apply()
                        pesan("Profil berhasil diubah")
                        dialog.dismiss()
                        loadData()
                    } else pesan("PATCH gagal (${result.code()}): ${result.errorBody()?.string().orEmpty()}")
                } catch (e: Exception) {
                    pesan("Error: ${e.localizedMessage}")
                } finally {
                    form.btnSaveDialogPengguna.isEnabled = true
                }
            }
        }
        dialog.show()
    }

    private fun konfirmasiHapus(user: Pengguna) {
        val id = user.id ?: run { pesan("ID akun kosong"); return }
        AlertDialog.Builder(this)
            .setTitle("Hapus Akun")
            .setMessage("Yakin ingin menghapus akun '${user.nama}'?")
            .setPositiveButton("Hapus") { _, _ -> hapusData(id) }
            .setNegativeButton("Batal", null).show()
    }

    private fun hapusData(id: Long) {
        lifecycleScope.launch {
            try {
                val result = RetrofitClient.instance.deletePengguna(idFilter = "eq.$id")
                if (!result.isSuccessful) {
                    pesan("DELETE gagal: ${result.code()}")
                    return@launch
                }
                val check = RetrofitClient.instance.getAllPengguna()
                if (!check.isSuccessful || check.body().orEmpty().any { it.id == id }) {
                    pesan("Penghapusan belum terverifikasi")
                    return@launch
                }
                getSharedPreferences("user_pref", MODE_PRIVATE).edit().clear().apply()
                pesan("Akun berhasil dihapus")
                startActivity(Intent(this@PenggunaActivity, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                finish()
            } catch (e: Exception) {
                pesan("Gagal menghapus: ${e.localizedMessage}")
            }
        }
    }

    private fun keyDialog() {
        val input = EditText(this).apply { hint = "Supabase Publishable Key" }
        AlertDialog.Builder(this).setTitle("Atur API Key").setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                if (input.text.toString().isNotBlank()) {
                    RetrofitClient.saveApiKey(this, input.text.toString())
                    loadData()
                }
            }.setNegativeButton("Batal", null).show()
    }

    private fun tampilError(message: String) {
        binding.progressBarPengguna.visibility = View.GONE
        binding.cardInformasiDisplay.visibility = View.GONE
        binding.layoutErrorPengguna.visibility = View.VISIBLE
        binding.txtErrorPenggunaMessage.text = message
    }

    private fun pesan(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
