package com.example.azura_project.ui.user

// Mengatur tampilan dan pengelolaan data profil pengguna melalui API Supabase.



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
import kotlinx.coroutines.CancellationException

class PenggunaActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPenggunaBinding
    private var pengguna: Pengguna? = null

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityPenggunaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Menyesuaikan jarak isi layar terhadap bilah sistem agar komponen tidak tertutup.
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

        // Menghubungkan tombol kembali dengan navigasi ke tampilan sebelumnya.
        binding.btnBackPengguna.setOnClickListener { finish() }
        // Saat ditekan: mengambil profil berdasarkan ID Auth akun aktif lalu mengisi kartu informasi dan cache profil.
        binding.btnRetryPengguna.setOnClickListener { loadData() }
        // Saat ditekan: menampilkan dialog untuk mengatur API key yang digunakan koneksi aplikasi.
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

    // Mengambil profil berdasarkan ID Auth akun aktif lalu mengisi kartu informasi dan cache profil.
    private fun loadData() {
        val prefs = getSharedPreferences("user_pref", MODE_PRIVATE)

        binding.progressBarPengguna.visibility = View.VISIBLE
        binding.cardInformasiDisplay.visibility = View.GONE
        binding.layoutErrorPengguna.visibility = View.GONE
        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        lifecycleScope.launch {
            try {
                val session = RetrofitClient.getValidSession()
                    ?: throw IllegalStateException("Silakan login kembali")
                val authId = session.user?.id ?: throw IllegalStateException("Identitas akun tidak tersedia")
                val response = RetrofitClient.instance.getPenggunaByAuthId(
                    authorization = "Bearer ${session.accessToken}", authIdFilter = "eq.$authId")
                if (response.isSuccessful) {
                    pengguna = response.body().orEmpty().firstOrNull { it.authUserId == authId }

                    if (pengguna != null) {
                        pengguna?.id?.let { validId -> prefs.edit().putLong("pengguna_id", validId).apply() }
                        pengguna?.email?.let { validEmail -> prefs.edit().putString("email", validEmail).apply() }
                        tampilData(pengguna!!)
                        com.example.azura_project.data.repository.UserProfileRepository(this@PenggunaActivity).save(pengguna!!)
                    } else {
                        tampilError("Belum ada data akun terdaftar.")
                    }
                } else tampilError("GET gagal (${response.code()}): ${response.errorBody()?.string().orEmpty()}")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                tampilError("Koneksi gagal: ${e.localizedMessage}")
            } finally {
                binding.progressBarPengguna.visibility = View.GONE
            }
        }
    }

    // Mengisi kartu profil dengan nama, email, telepon, alamat, dan peran pengguna yang diterima.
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

    // Menampilkan data profil dalam dialog edit dan menyimpan perubahan melalui API.
    private fun editDialog(user: Pengguna) {
        val id = user.id ?: run { pesan("ID akun kosong"); return }
        val form = DialogFormPenggunaBinding.inflate(layoutInflater)
        form.txtPenggunaDialogTitle.text = "Edit Informasi Akun"
        form.btnSaveDialogPengguna.text = "Simpan Perubahan"
        form.editPenggunaNama.setText(user.nama)
        form.editPenggunaEmail.setText(user.email)
        form.editPenggunaEmail.isEnabled = false
        form.containerPenggunaPassword.visibility = View.GONE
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
                "nama" to nama,
                "no_telepon" to form.editPenggunaNoTelepon.text.toString().trim(),
                "alamat" to form.editPenggunaAlamat.text.toString().trim()
            )
            form.btnSaveDialogPengguna.isEnabled = false
            // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
            lifecycleScope.launch {
                try {
                    val result = RetrofitClient.instance.updatePengguna(
                        idFilter = "eq.$id", pengguna = data)
                    if (result.isSuccessful && !result.body().isNullOrEmpty()) {
                        result.body()?.firstOrNull { it.authUserId == user.authUserId }?.let {
                            com.example.azura_project.data.repository.UserProfileRepository(this@PenggunaActivity).save(it)
                        }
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

    // Menampilkan konfirmasi sebelum meminta penghapusan pengguna.
    private fun konfirmasiHapus(user: Pengguna) {
        val id = user.id ?: run { pesan("ID akun kosong"); return }
        AlertDialog.Builder(this)
            .setTitle("Hapus Profil")
            .setMessage("Hapus data profil '${user.nama}'? Akun login tetap ada; hubungi pengelola untuk menghapus akun login.")
            .setPositiveButton("Hapus") { _, _ -> hapusData(id) }
            .setNegativeButton("Batal", null).show()
    }

    // Menghapus profil, memeriksa hasil penghapusan di server, lalu membersihkan sesi dan membuka login; akun Auth tetap ada.
    private fun hapusData(id: Long) {
        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        lifecycleScope.launch {
            try {
                val result = RetrofitClient.instance.deletePengguna(idFilter = "eq.$id")
                if (!result.isSuccessful) {
                    pesan("DELETE gagal: ${result.code()}")
                    return@launch
                }
                val session = RetrofitClient.getValidSession()
                    ?: throw IllegalStateException("Silakan login kembali")
                val check = RetrofitClient.instance.getPenggunaByAuthId(
                    authorization = "Bearer ${session.accessToken}", authIdFilter = "eq.${session.user?.id}")
                if (!check.isSuccessful || check.body().orEmpty().any { it.id == id }) {
                    pesan("Penghapusan belum terverifikasi")
                    return@launch
                }
                getSharedPreferences("user_pref", MODE_PRIVATE).edit().clear().apply()
                RetrofitClient.clearSession()
                pesan("Profil berhasil dihapus")
                startActivity(Intent(this@PenggunaActivity, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                finish()
            } catch (e: Exception) {
                pesan("Gagal menghapus: ${e.localizedMessage}")
            }
        }
    }

    // Menampilkan dialog untuk mengatur API key yang digunakan koneksi aplikasi.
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

    // Menampilkan informasi kegagalan permintaan data pengguna.
    private fun tampilError(message: String) {
        binding.progressBarPengguna.visibility = View.GONE
        binding.cardInformasiDisplay.visibility = View.GONE
        binding.layoutErrorPengguna.visibility = View.VISIBLE
        binding.txtErrorPenggunaMessage.text = message
    }

    // Menampilkan pesan singkat jika context fragment atau activity masih tersedia.
    private fun pesan(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
