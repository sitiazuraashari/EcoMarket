package com.example.azura_project.ui.product

import com.example.azura_project.ui.shopping.CheckoutActivity
import com.example.azura_project.R

import android.content.Intent
import com.example.azura_project.ui.content.ChatActivity
import com.example.azura_project.data.api.RetrofitClient
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.viewpager2.widget.ViewPager2
import com.google.gson.Gson
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.azura_project.data.AppDatabase
import com.example.azura_project.data.entity.CartEntity
import com.example.azura_project.data.entity.FavoriteEntity
import com.example.azura_project.databinding.ActivityDetailBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import com.example.azura_project.data.repository.OrderRepository
import com.example.azura_project.ui.shopping.SellerReviewsActivity

class DetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailBinding

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_PRICE = "extra_price"
        const val EXTRA_IMAGE_RES = "extra_image_res"
        const val EXTRA_RATING = "extra_rating"
        const val EXTRA_DESC = "extra_desc"
        const val EXTRA_CONDITION = "extra_condition"
        const val EXTRA_DEFECTS = "extra_defects"
        const val EXTRA_PHOTOS = "extra_photos"
        const val EXTRA_BARANG_ID = "extra_barang_id"
        const val EXTRA_SELLER_ID = "extra_seller_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RetrofitClient.init(this)
        enableEdgeToEdge()

        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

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

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Produk Azura"
        val price = intent.getStringExtra(EXTRA_PRICE) ?: "Rp50.000"
        val imageRes = intent.getIntExtra(EXTRA_IMAGE_RES, 0)
        val description = intent.getStringExtra(EXTRA_DESC).orEmpty()
        val condition = intent.getStringExtra(EXTRA_CONDITION).orEmpty()
        val defects = intent.getStringExtra(EXTRA_DEFECTS).orEmpty()
        val photos = intent.getStringArrayListExtra(EXTRA_PHOTOS).orEmpty().filter { it.startsWith("https://") }

        binding.txtDetailTitle.text = title
        val barangId = intent.getLongExtra(EXTRA_BARANG_ID, 0)
        val sellerId = intent.getStringExtra(EXTRA_SELLER_ID)
        binding.btnChatSeller.visibility = if (barangId > 0 &&
            (sellerId == null || sellerId != RetrofitClient.getSession()?.user?.id)) View.VISIBLE else View.GONE
        binding.btnChatSeller.setOnClickListener {
            startActivity(ChatActivity.forProduct(this, barangId))
        }
        binding.btnDirectCheckout.text = "Checkout | $price"
        binding.txtDetailDesc.text = description.ifBlank { "Deskripsi belum tersedia." }
        binding.txtCondition.text = "Kondisi: ${condition.ifBlank { "Belum diinformasikan" }}"
        binding.txtDefects.text = "Catatan cacat: ${defects.ifBlank { "Belum diinformasikan penjual" }}"
        val rating = intent.getStringExtra(EXTRA_RATING).orEmpty()
        binding.layoutRating.visibility = if (rating.isBlank()) View.GONE else View.VISIBLE
        binding.txtDetailRating.text = rating
        binding.layoutQuantity.visibility = View.GONE
        binding.photoPager.adapter = ProductPhotoAdapter(photos, imageRes.takeIf { it != 0 } ?: R.drawable.tas)
        fun updatePhotoLabel(position: Int) {
            binding.txtPhotoCount.text = if (photos.isEmpty()) "Foto barang belum tersedia • gambar ilustrasi"
                else "Foto ${position + 1}/${photos.size}" + if (photos.size > 1) " • Geser untuk melihat sisi lain" else ""
        }
        binding.photoPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = updatePhotoLabel(position)
        })
        binding.photoPager.setCurrentItem(savedInstanceState?.getInt("photo_index") ?: 0, false)
        updatePhotoLabel(binding.photoPager.currentItem)

        binding.btnBackDetail.setOnClickListener {
            finish()
        }

        val db = AppDatabase.getInstance(applicationContext)

        // Check favorite status in Room Database
        lifecycleScope.launch(Dispatchers.IO) {
            val isFav = db.favoriteDao().isFavorite(title)
            withContext(Dispatchers.Main) {
                if (isFav) {
                    binding.btnFavoriteDetail.setColorFilter(Color.parseColor("#E53935"))
                } else {
                    binding.btnFavoriteDetail.setColorFilter(Color.parseColor("#B0BEC5"))
                }
            }
        }

        // Toggle Favorite Button
        binding.btnFavoriteDetail.setOnClickListener {
            lifecycleScope.launch(Dispatchers.IO) {
                val isFav = db.favoriteDao().isFavorite(title)
                if (isFav) {
                    db.favoriteDao().deleteFavoriteByName(title)
                    withContext(Dispatchers.Main) {
                        binding.btnFavoriteDetail.setColorFilter(Color.parseColor("#B0BEC5"))
                        Toast.makeText(this@DetailActivity, "'$title' dihapus dari Favorit", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val fav = FavoriteEntity(
                        productName = title,
                        price = price,
                        imageRes = if (imageRes != 0) imageRes else R.drawable.tas,
                        description = description, condition = condition, defects = defects,
                        photoUrlsJson = Gson().toJson(photos),
                        productId = barangId.takeIf { it > 0 }, sellerId = sellerId
                    )
                    db.favoriteDao().insertFavorite(fav)
                    withContext(Dispatchers.Main) {
                        binding.btnFavoriteDetail.setColorFilter(Color.parseColor("#E53935"))
                        Toast.makeText(this@DetailActivity, "'$title' disimpan ke Favorit ❤️", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        // Tombol Add to Cart (Memasukkan ke Keranjang Toolbar)
        binding.btnAddToCart.setOnClickListener {
            val cartItem = CartEntity(
                productName = title,
                price = price,
                imageRes = imageRes,
                productId = barangId.takeIf { it > 0 }
            )

            lifecycleScope.launch(Dispatchers.IO) {
                AppDatabase.getInstance(applicationContext).cartDao().insertCartItem(cartItem)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@DetailActivity,
                        "'$title' berhasil ditambahkan ke Keranjang!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        // Tombol Direct Checkout (Langsung ke Form Checkout)
        binding.btnDirectCheckout.setOnClickListener {
            val intent = Intent(this, CheckoutActivity::class.java).apply {
                putExtra(CheckoutActivity.EXTRA_PRODUCT_ID, barangId)
                putExtra(CheckoutActivity.EXTRA_PRODUCT_NAME, title)
                putExtra(CheckoutActivity.EXTRA_PRODUCT_PRICE, price)
            }
            startActivity(intent)
        }
        if (barangId <= 0) {
            binding.btnDirectCheckout.isEnabled = false
            binding.btnDirectCheckout.text = "Buka ulang barang dari katalog"
        } else if (sellerId != null && sellerId == RetrofitClient.getSession()?.user?.id) {
            binding.btnDirectCheckout.isEnabled = false
            binding.btnDirectCheckout.text = "Ini barang milikmu"
        }
        if (!sellerId.isNullOrBlank()) {
            binding.layoutRating.visibility = View.VISIBLE
            binding.layoutRating.minimumHeight = (48 * resources.displayMetrics.density).toInt()
            binding.layoutRating.setOnClickListener {
                startActivity(SellerReviewsActivity.intent(this, sellerId))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val seller = intent.getStringExtra(EXTRA_SELLER_ID)?.takeIf { it.isNotBlank() } ?: return
        binding.txtDetailRating.text = "Memuat reputasi penjual…"
        lifecycleScope.launch {
            try {
                val reputation = OrderRepository.instance.reputation(seller)
                binding.txtDetailRating.text = reputation?.let {
                    "Penjual ${it.average.toPlainString()}/5 • ${it.count} ulasan ›"
                } ?: "Penjual belum memiliki ulasan ›"
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { binding.txtDetailRating.text = "Lihat ulasan penjual ›" }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("photo_index", binding.photoPager.currentItem)
    }
}
