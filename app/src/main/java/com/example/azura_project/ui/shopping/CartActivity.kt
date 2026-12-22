package com.example.azura_project.ui.shopping

// Menampilkan keranjang lokal, menghapus barang, dan meneruskan produk yang dipilih ke checkout.



import android.content.Intent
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
import com.example.azura_project.data.entity.CartEntity
import com.example.azura_project.databinding.ActivityCartBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CartActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCartBinding
    private lateinit var cartAdapter: CartAdapter
    private var currentCartList: List<CartEntity> = emptyList()

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityCartBinding.inflate(layoutInflater)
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
        binding.btnBackCart.setOnClickListener {
            finish()
        }

        setupRecyclerView()

        binding.btnCheckoutCart.setOnClickListener {
            if (currentCartList.isEmpty()) {
                Toast.makeText(this, "Keranjang belanja kamu masih kosong!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (currentCartList.size == 1) checkout(currentCartList.first())
            else com.google.android.material.dialog.MaterialAlertDialogBuilder(this,
                com.example.azura_project.R.style.ThemeOverlay_EcoMarket_ProductFilters)
                .setTitle("Pilih barang • 1 unit per pesanan")
                .setItems(currentCartList.map { "${it.productName} • ${it.price}" }.toTypedArray()) { _, index ->
                    checkout(currentCartList[index])
                }.setNegativeButton("Kembali", null).show()
        }
    }

    // Memeriksa referensi produk lalu membuka formulir checkout untuk barang keranjang yang dipilih.
    private fun checkout(item: CartEntity) {
        if (item.productId == null || item.productId <= 0) {
            Toast.makeText(this, "Barang lama belum memiliki tautan produk. Tambahkan kembali dari katalog.", Toast.LENGTH_LONG).show()
            return
        }
        startActivity(Intent(this, CheckoutActivity::class.java).apply {
            putExtra(CheckoutActivity.EXTRA_PRODUCT_ID, item.productId)
            putExtra(CheckoutActivity.EXTRA_PRODUCT_NAME, item.productName)
            putExtra(CheckoutActivity.EXTRA_PRODUCT_PRICE, item.price)
        })
    }

    // Menyegarkan tampilan atau data yang diperlukan ketika pengguna kembali ke layar ini.
    override fun onResume() {
        super.onResume()
        loadCartData()
    }

    // Memasang pengatur susunan dan adapter agar daftar dapat menampilkan data serta menangani aksi item.
    private fun setupRecyclerView() {
        cartAdapter = CartAdapter(emptyList()) { cartItem ->
            deleteCartItem(cartItem)
        }

        binding.rvCart.apply {
            layoutManager = LinearLayoutManager(this@CartActivity)
            adapter = cartAdapter
        }
    }

    // Membaca keranjang Room di thread IO lalu memperbarui daftar dan tampilan kosong.
    private fun loadCartData() {
        lifecycleScope.launch(Dispatchers.IO) {
            val list = AppDatabase.getInstance(applicationContext)
                .cartDao()
                .getAllCartItems()

            withContext(Dispatchers.Main) {
                currentCartList = list
                if (list.isEmpty()) {
                    binding.layoutEmptyCart.visibility = View.VISIBLE
                    binding.rvCart.visibility = View.GONE
                    binding.txtCartItemCount.text = "0 Produk"
                    binding.btnCheckoutCart.isEnabled = false
                } else {
                    binding.layoutEmptyCart.visibility = View.GONE
                    binding.rvCart.visibility = View.VISIBLE
                    binding.txtCartItemCount.text = "${list.size} Produk"
                    binding.btnCheckoutCart.isEnabled = true
                    cartAdapter.updateData(list)
                }
            }
        }
    }

    // Menghapus barang yang dipilih dari keranjang lokal.
    private fun deleteCartItem(cartItem: CartEntity) {
        lifecycleScope.launch(Dispatchers.IO) {
            AppDatabase.getInstance(applicationContext)
                .cartDao()
                .deleteCartItem(cartItem)

            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@CartActivity,
                    "Item berhasil dihapus dari keranjang",
                    Toast.LENGTH_SHORT
                ).show()
                loadCartData()
            }
        }
    }
}
