package com.example.azura_project.ui.main

// Menampilkan beranda, nama akun, katalog, pencarian, kategori, dan pintasan fitur belanja.



import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.azura_project.ui.shopping.CartActivity
import com.example.azura_project.ui.product.CatalogActivity
import com.example.azura_project.ui.product.DetailActivity
import com.example.azura_project.ui.user.LoginActivity
import com.example.azura_project.ui.main.MainActivity
import com.example.azura_project.ui.content.MessageFragment
import com.example.azura_project.R
import com.example.azura_project.ui.product.SupabaseBarangAdapter
import com.example.azura_project.ui.content.TipsFragment
import com.example.azura_project.ui.content.WebActivity
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.model.Barang
import com.example.azura_project.data.model.filterBarang
import com.example.azura_project.data.model.ProductFilters
import com.example.azura_project.ui.product.detailIntent
import com.example.azura_project.ui.product.showProductFilters
import com.example.azura_project.ui.product.restoreProductFilters
import com.example.azura_project.ui.product.save
import com.example.azura_project.ui.product.buttonLabel
import com.example.azura_project.databinding.FragmentHomeBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: SupabaseBarangAdapter
    private var allBarangList: List<Barang> = emptyList()
    private var searchQuery = ""
    private var selectedCategory = ""
    private var isLoading = false
    private var hasLoadError = false
    private var productFilters = ProductFilters()

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        productFilters = restoreProductFilters(savedInstanceState)
        searchQuery = savedInstanceState?.getString("search_query").orEmpty()
        selectedCategory = savedInstanceState?.getString("selected_category").orEmpty()
    }

    // Membentuk tampilan fragment dari layout XML agar dapat ditampilkan oleh activity.
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    // Menghubungkan komponen tampilan dengan data dan tindakan setelah view fragment tersedia.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Setup Header Actions (Message, Cart, Logout)
        // Membuka daftar notifikasi pesanan dan ulasan dari ikon beranda.
        binding.btnHeaderNotifications.setOnClickListener {
            startActivity(Intent(requireContext(), com.example.azura_project.ui.shopping.NotificationsActivity::class.java))
        }
        // Mengganti isi halaman dengan daftar percakapan pengguna.
        binding.btnHeaderMessage.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, MessageFragment())
                .addToBackStack(null)
                .commit()
        }

        // Membuka keranjang belanja lokal.
        binding.btnHeaderCart.setOnClickListener {
            startActivity(Intent(requireContext(), CartActivity::class.java))
        }

        // Saat ditekan: meminta konfirmasi sebelum menghapus sesi dan mengarahkan pengguna ke login.
        binding.btnHeaderLogout.setOnClickListener {
            showLogoutDialog()
        }

        // Setup Adapter & RecyclerView for Supabase Products
        adapter = SupabaseBarangAdapter(
            onItemClick = { item ->
                startActivity(item.detailIntent(requireContext()))
            },
            showEditDelete = false
        )

        binding.rvHomeProducts.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvHomeProducts.adapter = adapter
        binding.btnProductFilters.text = productFilters.buttonLabel()
        // Saat ditekan: menampilkan pilihan kondisi, batas harga, dan urutan; memvalidasi rentang sebelum menerapkan filter.
        binding.btnProductFilters.setOnClickListener {
            showProductFilters(layoutInflater, productFilters, allBarangList.mapNotNull { it.kondisi }) {
                productFilters = it
                binding.btnProductFilters.text = it.buttonLabel()
                applyFilters()
            }
        }

        // Setup Search Listener
        binding.editHomeSearch.setText(searchQuery)
        binding.editHomeSearch.addTextChangedListener(object : TextWatcher {
            // Callback wajib TextWatcher; tidak melakukan tindakan sebelum teks berubah.
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            // Meneruskan kata pencarian terbaru untuk memperbarui daftar produk.
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterProducts(s?.toString().orEmpty())
            }
            // Callback wajib TextWatcher; tidak melakukan tindakan tambahan setelah teks berubah.
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.editHomeSearch.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                val query = v.text.toString().trim()
                if (query.isNotEmpty()) {
                    val intent = Intent(requireContext(), CatalogActivity::class.java).apply {
                        putExtra(CatalogActivity.EXTRA_SEARCH_QUERY, query)
                        putExtra(CatalogActivity.EXTRA_CATEGORY, selectedCategory)
                        putExtra("product_filters", Bundle().also { productFilters.save(it) })
                    }
                    startActivity(intent)
                }
                true
            } else {
                false
            }
        }

        // Banner Promo & Button -> Open Web Article
        // Menyiapkan tindakan bersama untuk membuka artikel pada banner beranda.
        val openWebArticle = View.OnClickListener {
            val intent = Intent(requireContext(), WebActivity::class.java).apply {
                putExtra(
                    WebActivity.EXTRA_URL,
                    "https://bpd.telkomuniversity.ac.id/17-ide-kerajinan-barang-bekas-ubah-sampah-jadi-karya/"
                )
                putExtra(
                    WebActivity.EXTRA_TITLE,
                    "Ide Kerajinan Barang Bekas"
                )
            }
            startActivity(intent)
        }

        binding.cardBanner.setOnClickListener(openWebArticle)
        binding.btnBannerMulai.setOnClickListener(openWebArticle)

        // Catalog Button -> Open CatalogActivity (TabLayout & ViewPager2 & RecyclerView)
        binding.cardCatalog.setOnClickListener {
            startActivity(Intent(requireContext(), CatalogActivity::class.java).apply {
                putExtra(CatalogActivity.EXTRA_SEARCH_QUERY, searchQuery)
                putExtra(CatalogActivity.EXTRA_CATEGORY, selectedCategory)
                putExtra("product_filters", Bundle().also { productFilters.save(it) })
            })
        }

        // Tips Belanja Button
        binding.cardTips.setOnClickListener {
            openCategoryFragment(TipsFragment())
        }

        categoryButtons().forEach { (category, button) ->
            // Memilih kategori dan menerapkan kembali filter pada daftar barang.
            button.setOnClickListener {
                selectedCategory = category
                updateCategoryButtons()
                applyFilters()
            }
        }
        updateCategoryButtons()
    }

    // Mengambil daftar barang Supabase dan memperbarui keadaan pemuatan, kegagalan, serta hasil filter.
    private fun loadProductsFromSupabase() {
        val b = _binding ?: return
        isLoading = true
        hasLoadError = false
        b.progressBarHomeProducts.visibility = View.VISIBLE
        b.txtHomeProductsStatus.visibility = View.GONE
        b.rvHomeProducts.visibility = View.GONE
        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getAllBarang()
                if (response.isSuccessful) {
                    allBarangList = response.body().orEmpty()
                } else {
                    hasLoadError = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                hasLoadError = true
            } finally {
                isLoading = false
                _binding?.progressBarHomeProducts?.visibility = View.GONE
                applyFilters()
            }
        }
    }

    // Menyimpan kata pencarian dan menerapkan ulang filter produk.
    fun filterProducts(query: String) {
        searchQuery = query
        applyFilters()
    }

    // Menyaring data barang yang sudah dimuat dan menampilkan hasil atau keterangan daftar kosong.
    private fun applyFilters() {
        val b = _binding ?: return
        if (isLoading) return
        // Menggabungkan pencarian, kategori, dan filter sebelum mengisi adapter produk.
        val list = allBarangList.filterBarang(searchQuery, selectedCategory, productFilters)
        adapter.updateData(list)
        b.rvHomeProducts.visibility = if (hasLoadError || list.isEmpty()) View.GONE else View.VISIBLE
        b.txtHomeProductsStatus.visibility = if (hasLoadError || list.isEmpty()) View.VISIBLE else View.GONE
        b.txtHomeProductsStatus.setText(
            if (hasLoadError) R.string.products_load_failed else R.string.no_matching_products
        )
    }

    // Memasangkan nama kategori dengan tombol kategori di beranda.
    private fun categoryButtons() = mapOf(
        "" to binding.btnSemua,
        "Fashion" to binding.btnFashion,
        "Buku" to binding.btnBuku,
        "Rumah" to binding.btnRumah,
        "Elektronik" to binding.btnElektronik,
        "Daur Ulang" to binding.btnDaurUlang
    )

    // Mengubah warna tombol agar kategori yang sedang dipilih terlihat jelas.
    private fun updateCategoryButtons() {
        categoryButtons().forEach { (category, button) ->
            val selected = category == selectedCategory
            button.isSelected = selected
            button.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(
                requireContext(), if (selected) R.color.forest_leaf else R.color.category_unselected
            ))
            button.setTextColor(ContextCompat.getColor(
                requireContext(), if (selected) R.color.white else R.color.rich_soil
            ))
        }
    }

    // Menyimpan pilihan layar ke Bundle agar dapat dipulihkan saat activity atau fragment dibuat ulang.
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        productFilters.save(outState)
        outState.putString("search_query", searchQuery)
        outState.putString("selected_category", selectedCategory)
    }

    // Menampilkan nama dari cache akun aktif lalu menyegarkan profil dan daftar produk.
    override fun onResume() {
        super.onResume()
        (activity as? MainActivity)?.showMainToolbar(false)
        val profile = com.example.azura_project.data.repository.UserProfileRepository(requireContext())
        binding.txtNama.text = profile.cached().name
        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        viewLifecycleOwner.lifecycleScope.launch {
            val updated = profile.refresh()
            _binding?.txtNama?.text = updated.name
        }
        loadProductsFromSupabase()
    }

    // Meminta konfirmasi sebelum menghapus sesi dan mengarahkan pengguna ke login.
    private fun showLogoutDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Logout")
            .setMessage("Yakin mau logout?")
            .setPositiveButton("Ya") { _, _ ->
                val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
                sharedPref.edit().clear().apply()
                RetrofitClient.clearSession()

                val intent = Intent(requireContext(), LoginActivity::class.java)
                startActivity(intent)
                requireActivity().finish()
            }
            .setNegativeButton("Tidak", null)
            .show()
    }

    // Mengganti isi halaman utama dengan fragment tujuan.
    private fun openCategoryFragment(fragment: Fragment) {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .addToBackStack(null)
            .commit()
    }

    // Membuka detail produk dengan membawa data barang yang dipilih.
    private fun openDetail(
        title: String,
        price: String,
        imageRes: Int,
        rating: String,
        desc: String
    ) {
        val intent = Intent(requireContext(), DetailActivity::class.java).apply {
            putExtra(DetailActivity.EXTRA_TITLE, title)
            putExtra(DetailActivity.EXTRA_PRICE, price)
            putExtra(DetailActivity.EXTRA_IMAGE_RES, imageRes)
            putExtra(DetailActivity.EXTRA_RATING, rating)
            putExtra(DetailActivity.EXTRA_DESC, desc)
        }
        startActivity(intent)
    }

    // Melepas referensi view dan pekerjaan terkait agar fragment tidak memakai tampilan yang sudah dihancurkan.
    override fun onDestroyView() {
        binding.rvHomeProducts.adapter = null
        super.onDestroyView()
        _binding = null
    }
}
