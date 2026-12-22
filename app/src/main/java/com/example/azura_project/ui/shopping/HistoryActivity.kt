package com.example.azura_project.ui.shopping

// Menampilkan dan menghapus riwayat checkout lokal lama dari database Room.



import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.azura_project.data.AppDatabase
import com.example.azura_project.data.entity.CheckoutEntity
import com.example.azura_project.databinding.ActivityHistoryBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var historyAdapter: HistoryAdapter

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Menyesuaikan jarak isi layar terhadap bilah sistem agar komponen tidak tertutup.
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        // Menghubungkan tombol kembali dengan navigasi ke tampilan sebelumnya.
        binding.btnBackHistory.setOnClickListener {
            finish()
        }

        setupRecyclerView()
    }

    // Menyegarkan tampilan atau data yang diperlukan ketika pengguna kembali ke layar ini.
    override fun onResume() {
        super.onResume()
        loadHistoryData()
    }

    // Memasang pengatur susunan dan adapter agar daftar dapat menampilkan data serta menangani aksi item.
    private fun setupRecyclerView() {
        historyAdapter = HistoryAdapter(emptyList()) { checkout ->
            showDeleteConfirmationDialog(checkout)
        }

        binding.rvHistory.apply {
            layoutManager = LinearLayoutManager(this@HistoryActivity)
            adapter = historyAdapter
        }
    }

    // Membaca riwayat checkout lokal dan memperbarui daftar serta tampilan kosong.
    private fun loadHistoryData() {
        lifecycleScope.launch(Dispatchers.IO) {
            val list = AppDatabase.getInstance(applicationContext)
                .checkoutDao()
                .getAllCheckouts()

            withContext(Dispatchers.Main) {
                if (list.isEmpty()) {
                    binding.layoutEmptyHistory.visibility = View.VISIBLE
                    binding.rvHistory.visibility = View.GONE
                } else {
                    binding.layoutEmptyHistory.visibility = View.GONE
                    binding.rvHistory.visibility = View.VISIBLE
                    historyAdapter.updateData(list)
                }
            }
        }
    }

    // Meminta persetujuan pengguna sebelum menghapus catatan riwayat lokal.
    private fun showDeleteConfirmationDialog(checkout: CheckoutEntity) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Riwayat")
            .setMessage("Apakah kamu yakin ingin menghapus riwayat pemesanan '${checkout.productName}'?")
            .setPositiveButton("Hapus") { _, _ ->
                deleteHistoryItem(checkout)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // Menghapus catatan riwayat terpilih dari Room lalu memuat ulang daftar.
    private fun deleteHistoryItem(checkout: CheckoutEntity) {
        lifecycleScope.launch(Dispatchers.IO) {
            AppDatabase.getInstance(applicationContext)
                .checkoutDao()
                .deleteCheckout(checkout)

            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@HistoryActivity,
                    "Riwayat berhasil dihapus",
                    Toast.LENGTH_SHORT
                ).show()
                loadHistoryData()
            }
        }
    }
}
