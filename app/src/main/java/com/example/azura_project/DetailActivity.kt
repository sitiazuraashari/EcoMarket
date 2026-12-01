package com.example.azura_project

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.azura_project.data.AppDatabase
import com.example.azura_project.data.entity.CartEntity
import com.example.azura_project.databinding.ActivityDetailBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailBinding

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_PRICE = "extra_price"
        const val EXTRA_IMAGE_RES = "extra_image_res"
        const val EXTRA_RATING = "extra_rating"
        const val EXTRA_DESC = "extra_desc"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

        binding.txtDetailTitle.text = title
        binding.btnDirectCheckout.text = "Checkout | $price"
        if (imageRes != 0) binding.imgProduct.setImageResource(imageRes)

        binding.btnBackDetail.setOnClickListener {
            finish()
        }

        // Tombol Add to Cart (Memasukkan ke Keranjang Toolbar)
        binding.btnAddToCart.setOnClickListener {
            val cartItem = CartEntity(
                productName = title,
                price = price,
                imageRes = imageRes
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
                putExtra(CheckoutActivity.EXTRA_PRODUCT_NAME, title)
                putExtra(CheckoutActivity.EXTRA_PRODUCT_PRICE, price)
            }
            startActivity(intent)
        }
    }
}
