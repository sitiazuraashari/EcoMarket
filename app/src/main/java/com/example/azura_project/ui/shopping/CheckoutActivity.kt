package com.example.azura_project.ui.shopping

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
    companion object {
        const val EXTRA_PRODUCT_ID = "extra_product_id"
        const val EXTRA_PRODUCT_NAME = "extra_product_name"
        const val EXTRA_PRODUCT_PRICE = "extra_product_price"
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_EcoMarket_Commerce)
        super.onCreate(savedInstanceState)
        RetrofitClient.init(this)
        enableEdgeToEdge()
        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        store = PendingOrderStore(this)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom); insets
        }
        binding.txtSummaryProductTitle.text = intent.getStringExtra(EXTRA_PRODUCT_NAME).orEmpty()
        binding.txtSummaryProductPrice.text = "Memuat harga terbaru…"
        binding.editFullName.filters = arrayOf(InputFilter.LengthFilter(120))
        binding.editPhone.filters = arrayOf(InputFilter.LengthFilter(30))
        binding.editAddress.filters = arrayOf(InputFilter.LengthFilter(1000))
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
    private fun status(text: String) { binding.txtCheckoutStatus.text = text }
    private fun refreshControls() {
        val locked = busy || pending != null
        binding.editFullName.isEnabled = !locked
        binding.editPhone.isEnabled = !locked
        binding.editAddress.isEnabled = !locked
        binding.btnSubmitOrder.isEnabled = !busy && productId > 0
        binding.btnSubmitOrder.text = when {
            busy -> "Mohon tunggu…"
            pending != null -> "Coba kirim lagi"
            product == null -> "Muat ulang barang"
            else -> "Konfirmasi pesanan"
        }
    }
    private fun loadProduct() {
        if (busy) return
        if (productId <= 0) {
            status("Barang lama belum memiliki tautan produk. Buka ulang barang dari katalog untuk checkout.")
            refreshControls(); return
        }
        busy = true; refreshControls()
        lifecycleScope.launch {
            try {
                val user = repo.userId()
                userId = user
                pending = store.load(user, productId)
                pending?.let {
                    binding.editFullName.setText(it.recipient)
                    binding.editPhone.setText(it.phone)
                    binding.editAddress.setText(it.address)
                }
                if (pending != null) {
                    status("Pengiriman sebelumnya belum terkonfirmasi. Coba kirim lagi untuk memeriksa pesanan yang sama, atau buka Pesanan saya.")
                    binding.txtSummaryProductPrice.text = intent.getStringExtra(EXTRA_PRODUCT_PRICE).orEmpty()
                } else {
                    val item = repo.product(productId)
                    check(item.canBuy(user)) { "Barang tidak tersedia untuk dibeli atau merupakan barang milikmu sendiri." }
                    product = item
                    binding.txtSummaryProductTitle.text = item.name ?: "Barang"
                    binding.txtSummaryProductPrice.text = item.price?.rupiah()
                    status("Satu barang per pesanan. Harga akhir mengikuti harga barang saat pesanan dibuat. Belum termasuk pembayaran dan ongkir.")
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { showError(e) }
            finally { busy = false; refreshControls() }
        }
    }
    private fun submit() {
        val user = userId ?: return
        if (pending == null) {
            val name = binding.editFullName.text.toString().trim()
            val phone = binding.editPhone.text.toString().trim()
            val address = binding.editAddress.text.toString().trim()
            if (name.isBlank()) { binding.editFullName.error = "Nama lengkap wajib diisi"; return }
            if (phone.isBlank()) { binding.editPhone.error = "Nomor HP wajib diisi"; return }
            if (address.isBlank()) { binding.editAddress.error = "Alamat wajib diisi"; return }
            val request = CreateOrderRequest(productId, UUID.randomUUID().toString(), name, phone, address)
            try { store.save(user, request); pending = request }
            catch (e: Exception) { showError(e); return }
        }
        val request = pending ?: return
        busy = true; refreshControls(); status("Mengirim pesanan…")
        lifecycleScope.launch {
            try {
                if (repo.userId() != user) throw OrderLoginRequired()
                val id = repo.create(request)
                store.clear(user, productId)
                pending = null
                try { AppDatabase.getInstance(applicationContext).cartDao().deleteByProductId(productId) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { /* The order is saved even if local cart cleanup fails. */ }
                Toast.makeText(this@CheckoutActivity, "Pesanan berhasil dibuat", Toast.LENGTH_SHORT).show()
                startActivity(OrderDetailActivity.intent(this@CheckoutActivity, id))
                finish()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                if (e is OrderApiException && e.definitelyRejected) {
                    store.clear(user, productId); pending = null; product = null
                }
                showError(e)
            } finally { busy = false; refreshControls() }
        }
    }
    private fun showError(e: Exception) {
        status(if (e is IOException) "Koneksi terputus. Coba lagi; permintaan yang sama akan digunakan agar pesanan tidak ganda."
            else e.message ?: "Pesanan belum dapat dikonfirmasi. Coba lagi.")
        if (e is OrderLoginRequired) {
            Toast.makeText(this, "Silakan login kembali, lalu buka barang ini untuk melanjutkan.", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, LoginActivity::class.java)); finish()
        }
    }
}
