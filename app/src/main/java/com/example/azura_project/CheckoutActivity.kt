package com.example.azura_project

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.azura_project.data.AppDatabase
import com.example.azura_project.data.entity.CheckoutEntity
import com.example.azura_project.databinding.ActivityCheckoutBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CheckoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCheckoutBinding

    companion object {
        const val EXTRA_PRODUCT_NAME = "extra_product_name"
        const val EXTRA_PRODUCT_PRICE = "extra_product_price"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityCheckoutBinding.inflate(layoutInflater)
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

        val productName = intent.getStringExtra(EXTRA_PRODUCT_NAME) ?: "Produk Azura"
        val productPrice = intent.getStringExtra(EXTRA_PRODUCT_PRICE) ?: "Rp0"

        binding.txtSummaryProductTitle.text = productName
        binding.txtSummaryProductPrice.text = productPrice

        binding.btnBackCheckout.setOnClickListener {
            finish()
        }

        binding.btnSubmitOrder.setOnClickListener {
            val name = binding.editFullName.text.toString().trim()
            val phone = binding.editPhone.text.toString().trim()
            val address = binding.editAddress.text.toString().trim()

            if (name.isEmpty()) {
                binding.editFullName.error = "Nama Lengkap harus diisi"
                return@setOnClickListener
            }
            if (phone.isEmpty()) {
                binding.editPhone.error = "Nomor HP harus diisi"
                return@setOnClickListener
            }
            if (address.isEmpty()) {
                binding.editAddress.error = "Alamat Lengkap harus diisi"
                return@setOnClickListener
            }

            val checkout = CheckoutEntity(
                fullName = name,
                phone = phone,
                address = address,
                productName = productName,
                price = productPrice
            )

            lifecycleScope.launch(Dispatchers.IO) {
                AppDatabase.getInstance(applicationContext).checkoutDao().insertCheckout(checkout)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CheckoutActivity,
                        "Pesanan berhasil disimpan!",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                }
            }
        }
    }
}
