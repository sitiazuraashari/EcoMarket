package com.example.azura_project.ui.product

// Menampilkan detail dan foto produk serta aksi favorit, keranjang, chat, checkout, dan ulasan penjual.

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.example.azura_project.R
import com.example.azura_project.data.AppDatabase
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.entity.CartEntity
import com.example.azura_project.data.entity.FavoriteEntity
import com.example.azura_project.data.repository.OrderRepository
import com.example.azura_project.databinding.ActivityDetailBinding
import com.example.azura_project.ui.content.ChatActivity
import com.example.azura_project.ui.shopping.CheckoutActivity
import com.example.azura_project.ui.shopping.SellerReviewsActivity
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailBinding

    private val db by lazy {
        AppDatabase.getInstance(applicationContext)
    }

    private lateinit var cartItem: CartEntity

    private lateinit var favoriteItem: FavoriteEntity

    private var sellerId: String? = null

    private var favoriteBusy = false

    private var cartBusy = false

    private var cartAlreadyExists = false

    private var photoCallback:
            ViewPager2.OnPageChangeCallback? = null

    // Menyediakan konstanta atau fungsi bersama yang dapat diakses tanpa membuat objek kelas.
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

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        RetrofitClient.init(this)

        enableEdgeToEdge()

        binding = ActivityDetailBinding.inflate(
            layoutInflater
        )

        setContentView(binding.root)

        // WINDOW INSETS

        // Menyesuaikan jarak isi layar terhadap bilah sistem agar komponen tidak tertutup.
        ViewCompat.setOnApplyWindowInsetsListener(
            binding.main
        ) { v, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        // DATA PRODUK

        // Membaca data barang yang dikirim dari katalog atau favorit untuk mengisi halaman detail.
        val title = intent.getStringExtra(EXTRA_TITLE)
            ?: "Produk EcoMarket"

        val price = intent.getStringExtra(EXTRA_PRICE)
            ?: "Rp50.000"

        val imageRes =
            intent.getIntExtra(EXTRA_IMAGE_RES, 0)

        val description =
            intent.getStringExtra(EXTRA_DESC).orEmpty()

        val condition =
            intent.getStringExtra(EXTRA_CONDITION).orEmpty()

        val defects =
            intent.getStringExtra(EXTRA_DEFECTS).orEmpty()

        val photos =
            intent.getStringArrayListExtra(EXTRA_PHOTOS)
                .orEmpty()
                .filter { it.startsWith("https://") }
                .distinct()

        val barangId =
            intent.getLongExtra(EXTRA_BARANG_ID, 0L)

        sellerId =
            intent.getStringExtra(EXTRA_SELLER_ID)

        binding.txtDetailTitle.text = title

        binding.btnDirectCheckout.text =
            "Checkout | $price"

        binding.txtDetailDesc.text =
            description.ifBlank {
                "Deskripsi belum tersedia."
            }

        binding.txtCondition.text =
            "Kondisi: ${condition.ifBlank {
                "Belum diinformasikan"
            }}"

        binding.txtDefects.text =
            "Catatan cacat: ${defects.ifBlank {
                "Belum diinformasikan penjual"
            }}"

        // RATING

        val rating =
            intent.getStringExtra(EXTRA_RATING).orEmpty()

        binding.layoutRating.visibility =
            if (rating.isBlank()) {
                View.GONE
            } else {
                View.VISIBLE
            }

        binding.txtDetailRating.text = rating

        binding.layoutQuantity.visibility = View.GONE

        // FOTO PRODUK

        binding.photoPager.adapter = ProductPhotoAdapter(

            photos,

            imageRes.takeIf {
                it != 0
            } ?: R.drawable.tas
        )

        // Memperbarui nomor foto aktif dan menyembunyikan indikator jika foto tidak memerlukannya.
        fun updatePhotoLabel(position: Int) {

            binding.txtPhotoCount.text =

                if (photos.isEmpty()) {

                    "Foto barang belum tersedia • gambar ilustrasi"

                } else {

                    "Foto ${position + 1}/${photos.size}" +

                            if (photos.size > 1) {
                                " • Geser untuk melihat sisi lain"
                            } else {
                                ""
                            }
                }
        }

        photoCallback =
            object : ViewPager2.OnPageChangeCallback() {

                // Menyesuaikan indikator atau kontrol dengan halaman yang sedang dipilih.
                override fun onPageSelected(position: Int) {

                    updatePhotoLabel(position)
                }
            }

        photoCallback?.let {

            binding.photoPager
                .registerOnPageChangeCallback(it)
        }

        val savedPosition =
            savedInstanceState?.getInt("photo_index") ?: 0

        binding.photoPager.setCurrentItem(

            savedPosition.coerceIn(
                0,
                photos.lastIndex.coerceAtLeast(0)
            ),

            false
        )

        updatePhotoLabel(
            binding.photoPager.currentItem
        )

        // TOMBOL KEMBALI

        // Menghubungkan tombol kembali dengan navigasi ke tampilan sebelumnya.
        binding.btnBackDetail.setOnClickListener {

            finish()
        }

        // CHAT PENJUAL

        binding.btnChatSeller.visibility =

            if (
                barangId > 0 &&
                (sellerId == null || !isOwnProduct())
            ) {

                View.VISIBLE

            } else {

                View.GONE
            }

        // Membuka percakapan produk setelah memastikan barang bukan milik akun sendiri.
        binding.btnChatSeller.setOnClickListener {

            if (isOwnProduct()) {

                toast("Kamu tidak bisa chat dengan akun sendiri")

                return@setOnClickListener
            }

            startActivity(
                ChatActivity.forProduct(
                    this,
                    barangId
                )
            )
        }

        // DATA FAVORIT

        favoriteItem = FavoriteEntity(

            productName = title,

            price = price,

            imageRes = imageRes.takeIf {
                it != 0
            } ?: R.drawable.tas,

            description = description,

            condition = condition,

            defects = defects,

            photoUrlsJson = Gson().toJson(photos),

            productId = barangId.takeIf {
                it > 0
            },

            sellerId = sellerId
        )

        binding.btnFavoriteDetail.isEnabled = false

        // Saat ditekan: menambah atau menghapus favorit milik akun aktif di Room lalu memperbarui ikon hati dan pesan hasilnya.
        binding.btnFavoriteDetail.setOnClickListener {

            toggleFavorite()
        }

        // DATA KERANJANG

        cartItem = CartEntity(

            productName = title,

            price = price,

            quantity = 1,

            imageRes = imageRes,

            productId = barangId.takeIf {
                it > 0
            }
        )

        binding.btnAddToCart.isEnabled = false

        // Saat ditekan: memeriksa login, kepemilikan, dan duplikasi sebelum menyimpan produk ke keranjang lokal.
        binding.btnAddToCart.setOnClickListener {

            addToCart()
        }

        // DIRECT CHECKOUT

        // Membuka checkout hanya untuk barang dengan ID server yang valid dan bukan milik sendiri.
        binding.btnDirectCheckout.setOnClickListener {

            if (barangId <= 0) {

                toast("Buka ulang barang dari katalog")

                return@setOnClickListener
            }

            if (isOwnProduct()) {

                toast("Kamu tidak dapat membeli barang sendiri")

                return@setOnClickListener
            }

            val checkoutIntent = Intent(
                this,
                CheckoutActivity::class.java
            ).apply {

                putExtra(
                    CheckoutActivity.EXTRA_PRODUCT_ID,
                    barangId
                )

                putExtra(
                    CheckoutActivity.EXTRA_PRODUCT_NAME,
                    title
                )

                putExtra(
                    CheckoutActivity.EXTRA_PRODUCT_PRICE,
                    price
                )
            }

            startActivity(checkoutIntent)
        }

        if (barangId <= 0) {

            binding.btnDirectCheckout.isEnabled = false

            binding.btnDirectCheckout.text =
                "Buka ulang barang dari katalog"

        } else if (isOwnProduct()) {

            binding.btnDirectCheckout.isEnabled = false

            binding.btnDirectCheckout.text =
                "Ini barang milikmu"
        }

        // ULASAN PENJUAL

        val seller = sellerId

        if (!seller.isNullOrBlank()) {

            binding.layoutRating.visibility = View.VISIBLE

            binding.layoutRating.minimumHeight =
                (48 * resources.displayMetrics.density).toInt()

            binding.layoutRating.setOnClickListener {

                startActivity(
                    SellerReviewsActivity.intent(
                        this,
                        seller
                    )
                )
            }
        }
    }

    // AMBIL ID AKUN AKTIF

    // Mengambil ID akun aktif untuk membatasi operasi favorit sesuai pemiliknya.
    private fun currentFavoriteUserId(): String? =

        RetrofitClient.getSession()?.user?.id
            ?.takeIf { it.isNotBlank() }

    // WARNA IKON FAVORIT

    // Mengubah warna ikon hati sesuai status favorit produk.
    private fun setFavoriteColor(
        isFavorite: Boolean
    ) {

        binding.btnFavoriteDetail.setColorFilter(

            Color.parseColor(

                if (isFavorite) {
                    "#E53935"
                } else {
                    "#B0BEC5"
                }
            )
        )
    }

    // CEK FAVORIT BERDASARKAN AKUN

    // Membaca status favorit dari Room dan menerapkannya hanya jika akun masih sama.
    private fun refreshFavoriteStatus() {

        if (
            !::favoriteItem.isInitialized ||
            favoriteBusy
        ) {
            return
        }

        val ownerId = currentFavoriteUserId()

        binding.btnFavoriteDetail.isEnabled = false

        setFavoriteColor(false)

        if (ownerId == null) return

        favoriteBusy = true

        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        lifecycleScope.launch {

            try {

                val isFavorite =
                    // Memindahkan operasi berkas atau database ke thread IO agar thread tampilan tetap responsif.
                    withContext(Dispatchers.IO) {

                        db.favoriteDao().isFavorite(

                            ownerId,

                            favoriteItem.productKey
                        )
                    }

                // Menerapkan hasil pembacaan favorit hanya jika pengguna belum berganti akun.
                if (currentFavoriteUserId() == ownerId) {

                    setFavoriteColor(isFavorite)
                }

            } catch (e: CancellationException) {

                throw e

            } catch (_: Exception) {

                if (currentFavoriteUserId() == ownerId) {

                    toast("Gagal memuat status favorit")
                }

            } finally {

                favoriteBusy = false

                binding.btnFavoriteDetail.isEnabled =
                    currentFavoriteUserId() == ownerId
            }
        }
    }

    // TAMBAH DAN HAPUS FAVORIT

    // Menambah atau menghapus favorit milik akun aktif di Room lalu memperbarui ikon hati dan pesan hasilnya.
    private fun toggleFavorite() {

        if (
            favoriteBusy ||
            !::favoriteItem.isInitialized
        ) {
            return
        }

        // Memerlukan akun aktif sebelum menyimpan favorit agar data mempunyai pemilik yang jelas.
        val ownerId = currentFavoriteUserId() ?: run {

            toast("Silakan login kembali")

            return
        }

        favoriteBusy = true

        binding.btnFavoriteDetail.isEnabled = false

        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        lifecycleScope.launch {

            try {

                // Memindahkan operasi berkas atau database ke thread IO agar thread tampilan tetap responsif.
                val added = withContext(Dispatchers.IO) {

                    db.favoriteDao().toggleFavorite(

                        favoriteItem.copy(
                            ownerId = ownerId
                        )
                    )
                }

                if (currentFavoriteUserId() == ownerId) {

                    setFavoriteColor(added)

                    toast(

                        if (added) {

                            "'${favoriteItem.productName}' disimpan ke Favorit"

                        } else {

                            "'${favoriteItem.productName}' dihapus dari Favorit"
                        }
                    )
                }

            } catch (e: CancellationException) {

                throw e

            } catch (_: Exception) {

                if (currentFavoriteUserId() == ownerId) {

                    toast("Gagal memperbarui favorit")
                }

            } finally {

                favoriteBusy = false

                binding.btnFavoriteDetail.isEnabled =
                    currentFavoriteUserId() == ownerId
            }
        }
    }

    // CEK PEMILIK BARANG

    // Memeriksa apakah penjual barang sama dengan akun yang sedang login.
    private fun isOwnProduct(): Boolean {

        val currentUserId =
            RetrofitClient.getSession()?.user?.id

        return !currentUserId.isNullOrBlank() &&
                !sellerId.isNullOrBlank() &&
                currentUserId == sellerId
    }

    // UPDATE TOMBOL KERANJANG

    // Menyesuaikan tampilan dan izin tombol keranjang dengan keadaan produk, akun, serta proses penambahan.
    private fun updateCartButton() {

        val currentUserId =
            RetrofitClient.getSession()?.user?.id

        when {

            currentUserId.isNullOrBlank() -> {

                binding.btnAddToCart.text =
                    "Login kembali"

                binding.btnAddToCart.isEnabled = false
            }

            isOwnProduct() -> {

                binding.btnAddToCart.text =
                    "Barang milikmu"

                binding.btnAddToCart.isEnabled = false
            }

            cartBusy -> {

                binding.btnAddToCart.text =
                    "Mohon tunggu..."

                binding.btnAddToCart.isEnabled = false
            }

            cartAlreadyExists -> {

                binding.btnAddToCart.text =
                    "Sudah di Keranjang"

                binding.btnAddToCart.isEnabled = false
            }

            else -> {

                binding.btnAddToCart.text =
                    "+ Keranjang"

                binding.btnAddToCart.isEnabled = true
            }
        }
    }

    // CEK STATUS KERANJANG

    // Memeriksa keberadaan produk di keranjang lokal lalu memperbarui tombolnya.
    private fun refreshCartStatus() {

        if (!::cartItem.isInitialized) return

        if (cartBusy) return

        if (
            isOwnProduct() ||
            RetrofitClient.getSession()?.user?.id.isNullOrBlank()
        ) {

            updateCartButton()

            return
        }

        cartBusy = true

        updateCartButton()

        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        lifecycleScope.launch {

            try {

                cartAlreadyExists =
                    // Memindahkan operasi berkas atau database ke thread IO agar thread tampilan tetap responsif.
                    withContext(Dispatchers.IO) {

                        db.cartDao().isInCart(

                            productId = cartItem.productId,

                            productName = cartItem.productName
                        )
                    }

            } catch (e: CancellationException) {

                throw e

            } catch (_: Exception) {

                toast("Gagal memeriksa keranjang")

            } finally {

                cartBusy = false

                updateCartButton()
            }
        }
    }

    // TAMBAH KERANJANG ANTI SPAM

    // Memeriksa login, kepemilikan, dan duplikasi sebelum menyimpan produk ke keranjang lokal.
    private fun addToCart() {

        if (cartBusy) return

        if (
            RetrofitClient.getSession()?.user?.id.isNullOrBlank()
        ) {

            toast("Silakan login kembali")

            updateCartButton()

            return
        }

        if (isOwnProduct()) {

            toast("Tidak bisa menambahkan barang milik sendiri")

            updateCartButton()

            return
        }

        // Menghentikan penambahan jika barang sudah berada dalam keranjang.
        if (cartAlreadyExists) {

            toast("Barang ini sudah ada di keranjang")

            updateCartButton()

            return
        }

        cartBusy = true

        updateCartButton()

        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        lifecycleScope.launch {

            try {

                val berhasilDitambahkan =
                    // Memindahkan operasi berkas atau database ke thread IO agar thread tampilan tetap responsif.
                    withContext(Dispatchers.IO) {

                        db.cartDao().insertCartItem(cartItem)
                    }

                cartAlreadyExists = true

                if (berhasilDitambahkan) {

                    toast(
                        "'${cartItem.productName}' berhasil ditambahkan ke Keranjang!"
                    )

                } else {

                    toast("Barang ini sudah ada di keranjang")
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                toast(
                    "Gagal menambahkan barang: ${e.localizedMessage}"
                )

            } finally {

                cartBusy = false

                updateCartButton()
            }
        }
    }

    // REFRESH SAAT MEMBUKA DETAIL

    // Menyegarkan status favorit, keranjang, dan reputasi penjual ketika detail kembali terlihat.
    override fun onResume() {

        super.onResume()

        refreshFavoriteStatus()

        refreshCartStatus()

        val seller = sellerId?.takeIf {
            it.isNotBlank()
        } ?: return

        binding.txtDetailRating.text =
            "Memuat reputasi penjual…"

        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        lifecycleScope.launch {

            try {

                val reputation =
                    OrderRepository.instance.reputation(
                        seller
                    )

                binding.txtDetailRating.text =
                    reputation?.let {

                        "Penjual ${it.average.toPlainString()}/5 • ${it.count} ulasan ›"

                    } ?: "Penjual belum memiliki ulasan ›"

            } catch (e: CancellationException) {

                throw e

            } catch (_: Exception) {

                binding.txtDetailRating.text =
                    "Lihat ulasan penjual ›"
            }
        }
    }

    // Menampilkan pemberitahuan singkat melalui Toast.
    private fun toast(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }

    // Menyimpan pilihan layar ke Bundle agar dapat dipulihkan saat activity atau fragment dibuat ulang.
    override fun onSaveInstanceState(
        outState: Bundle
    ) {

        super.onSaveInstanceState(outState)

        outState.putInt(
            "photo_index",
            binding.photoPager.currentItem
        )
    }

    // Melepas pekerjaan atau komponen terkait ketika activity ditutup.
    override fun onDestroy() {

        photoCallback?.let {

            binding.photoPager.unregisterOnPageChangeCallback(it)
        }

        binding.photoPager.adapter = null

        super.onDestroy()
    }
}