package com.example.azura_project.ui.shopping

// Memvalidasi produk dan data penerima lalu membuat pesanan melalui Supabase dengan perlindungan percobaan ulang.

import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.azura_project.R
import com.example.azura_project.data.AppDatabase
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.model.CreateOrderRequest
import com.example.azura_project.data.model.OrderProduct
import com.example.azura_project.data.model.rupiah
import com.example.azura_project.data.repository.*
import com.example.azura_project.databinding.ActivityCheckoutBinding
import com.example.azura_project.ui.user.LoginActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.UUID

class CheckoutActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCheckoutBinding
    private lateinit var store: PendingOrderStore
    private val repo get() = OrderRepository.instance
    private val productId get() = intent.getLongExtra(EXTRA_PRODUCT_ID, 0)
    private var product: OrderProduct? = null
    private var pending: CreateOrderRequest? = null
    private var userId: String? = null
    private var busy = false
    // Menyediakan konstanta atau fungsi bersama yang dapat diakses tanpa membuat objek kelas.
    companion object {
        const val EXTRA_PRODUCT_ID = "extra_product_id"
        const val EXTRA_PRODUCT_NAME = "extra_product_name"
        const val EXTRA_PRODUCT_PRICE = "extra_product_price"
    }
    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_EcoMarket_Commerce)
        super.onCreate(savedInstanceState)
        RetrofitClient.init(this)
        enableEdgeToEdge()
        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        store = PendingOrderStore(this)
        setContentView(binding.root)
        // Menyesuaikan jarak isi layar terhadap bilah sistem agar komponen tidak tertutup.
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom); insets
        }
        binding.txtSummaryProductTitle.text = intent.getStringExtra(EXTRA_PRODUCT_NAME).orEmpty()
        binding.txtSummaryProductPrice.text = "Memuat harga terbaru…"
        binding.editFullName.filters = arrayOf(InputFilter.LengthFilter(120))
        binding.editPhone.filters = arrayOf(InputFilter.LengthFilter(30))
        binding.editAddress.filters = arrayOf(InputFilter.LengthFilter(1000))
        // Menghubungkan tombol kembali dengan navigasi ke tampilan sebelumnya.
        binding.btnBackCheckout.setOnClickListener { finish() }
        binding.btnOrderHistory.setOnClickListener { startActivity(Intent(this, OrderListActivity::class.java)) }
        binding.btnSubmitOrder.setOnClickListener {
            if (!busy) when {
                userId == null -> loadProduct()
                pending != null -> submit()
                product == null -> loadProduct()
                else -> submit()
            }
        }
        loadProduct()
    }
    // Menampilkan keterangan status proses checkout pada formulir.
    private fun status(text: String) { binding.txtCheckoutStatus.text = text }
    // Mengatur tombol dan isian checkout sesuai proses, validitas produk, serta permintaan tertunda.
    private fun refreshControls() {
        // Mengunci data penerima selama pengiriman atau saat hasil pesanan sebelumnya belum pasti.
        val locked = busy || pending != null
        binding.editFullName.isEnabled = !locked
        binding.editPhone.isEnabled = !locked
        binding.editAddress.isEnabled = !locked
        binding.btnSubmitOrder.isEnabled = !busy && productId > 0
        binding.btnSubmitOrder.text = when {
            busy -> "Mohon tunggu…"
            pending != null -> "Coba kirim lagi"
            product == null -> "Muat ulang barang"
            else -> "Buat pesanan"
        }
    }
    // Mengambil produk terbaru dari server dan memeriksa apakah akun aktif boleh membelinya.
    private fun loadProduct() {
        if (busy) return
        if (productId <= 0) {
            status("Barang lama belum memiliki tautan produk. Buka ulang barang dari katalog untuk checkout.")
            refreshControls(); return
        }
        busy = true; refreshControls()
        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        lifecycleScope.launch {
            try {
                val user = repo.userId()
                userId = user
                // Memulihkan checkout tertunda untuk akun dan barang yang sama agar tidak membuat permintaan baru.
                pending = store.load(user, productId)
                pending?.let {
                    binding.editFullName.setText(it.recipient)
                    binding.editPhone.setText(it.phone)
                    binding.editAddress.setText(it.address)
                }
                if (pending != null) {
                    status("Pesananmu belum terkonfirmasi. Ketuk Coba kirim lagi atau cek Pesanan saya.")
                    binding.txtSummaryProductPrice.text = intent.getStringExtra(EXTRA_PRODUCT_PRICE).orEmpty()
                } else {
                    // Mengambil harga dan status produk terbaru dari server sebelum mengizinkan checkout baru.
                    val item = repo.product(productId)
                    check(item.canBuy(user)) { "Barang tidak tersedia untuk dibeli atau merupakan barang milikmu sendiri." }
                    product = item
                    binding.txtSummaryProductTitle.text = item.name ?: "Barang"
                    binding.txtSummaryProductPrice.text = item.price?.rupiah()
                    status("Harga belum termasuk ongkir. Pembayaran belum tersedia di aplikasi. Pesanan akan diteruskan ke penjual untuk dikonfirmasi.")
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { showError(e) }
            finally { busy = false; refreshControls() }
        }
    }
    // Memvalidasi penerima, menyimpan ID permintaan sebelum mengirim, lalu membuka pesanan jika server mengonfirmasi keberhasilan.
    private fun submit() {
        val user = userId ?: return
        // Menyusun permintaan baru hanya jika belum ada checkout yang menunggu kepastian hasil.
        if (pending == null) {
            val name = binding.editFullName.text.toString().trim()
            val phone = binding.editPhone.text.toString().trim()
            val address = binding.editAddress.text.toString().trim()
            if (name.isBlank()) { binding.editFullName.error = "Nama lengkap wajib diisi"; return }
            if (phone.isBlank()) { binding.editPhone.error = "Nomor HP wajib diisi"; return }
            if (address.isBlank()) { binding.editAddress.error = "Alamat wajib diisi"; return }
            // Membuat ID unik permintaan sehingga pengiriman ulang dapat dikenali server sebagai pesanan yang sama.
            val request = CreateOrderRequest(productId, UUID.randomUUID().toString(), name, phone, address)
            try { store.save(user, request); pending = request }
            catch (e: Exception) { showError(e); return }
        }
        val request = pending ?: return
        busy = true; refreshControls(); status("Mengirim pesanan…")
        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        lifecycleScope.launch {
            try {
                if (repo.userId() != user) throw OrderLoginRequired()
                // Mengirim pesanan memakai data yang sudah tersimpan; server menetapkan harga serta pihak transaksi.
                val id = repo.create(request)
                store.clear(user, productId)
                pending = null
                // Membersihkan produk dari keranjang setelah pesanan tersimpan; kegagalan pembersihan lokal tidak membatalkan pesanan.
                try { AppDatabase.getInstance(applicationContext).cartDao().deleteByProductId(productId) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { /* The order is saved even if local cart cleanup fails. */ }
                Toast.makeText(this@CheckoutActivity, "Pesanan berhasil dibuat", Toast.LENGTH_SHORT).show()
                startActivity(OrderDetailActivity.intent(this@CheckoutActivity, id))
                finish()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                // Membuka kembali formulir hanya untuk penolakan yang pasti; kegagalan jaringan tetap mempertahankan permintaan lama.
                if (e is OrderApiException && e.definitelyRejected) {
                    store.clear(user, productId); pending = null; product = null
                }
                showError(e)
            } finally { busy = false; refreshControls() }
        }
    }
    // Menampilkan kegagalan operasi kepada pengguna.
    private fun showError(e: Exception) {
        status(if (e is IOException) "Koneksi terputus. Coba kirim lagi untuk memeriksa pesananmu. Pesanan tidak akan dibuat dua kali."
            else e.message ?: "Pesanan belum dapat dikonfirmasi. Coba lagi.")
        if (e is OrderLoginRequired) {
            Toast.makeText(this, "Silakan login kembali, lalu buka barang ini untuk melanjutkan.", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, LoginActivity::class.java)); finish()
        }
    }
}
