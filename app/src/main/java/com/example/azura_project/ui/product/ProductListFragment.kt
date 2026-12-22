package com.example.azura_project.ui.product

// Menampilkan katalog Supabase, menerapkan filter, dan menyediakan pengelolaan barang milik penjual.

import com.example.azura_project.R

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.model.Barang
import com.example.azura_project.data.model.filterBarang
import com.example.azura_project.data.model.ProductFilters
import com.example.azura_project.databinding.FragmentProductListBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ProductListFragment : Fragment() {
    private var _binding: FragmentProductListBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: SupabaseBarangAdapter
    private var allBarangList: List<Barang> = emptyList()
    private var initialQuery: String? = null
    private var selectedCategory = ""
    private var isLoading = false
    private var hasLoadError = false
    private var productFilters = ProductFilters()

    // Menyediakan konstanta atau fungsi bersama yang dapat diakses tanpa membuat objek kelas.
    companion object {
        private const val ARG_QUERY = "arg_query"
        private const val ARG_CATEGORY = "arg_category"
        private const val STATE_CATEGORY = "selected_category"
        // Membuat fragment beserta argumen yang diperlukan untuk menampilkan atau mengedit data.
        fun newInstance(query: String? = null, category: String = "", fixedCategory: Boolean = false, filters: ProductFilters = ProductFilters()): ProductListFragment {
            return ProductListFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_QUERY, query)
                    putString(ARG_CATEGORY, category)
                    putBoolean("fixed_category", fixedCategory)
                    filters.save(this)
                }
            }
        }
    }

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initialQuery = arguments?.getString(ARG_QUERY)
        productFilters = restoreProductFilters(savedInstanceState ?: arguments)
        selectedCategory = savedInstanceState?.getString(STATE_CATEGORY)
            ?: arguments?.getString(ARG_CATEGORY).orEmpty()
    }

    // Membentuk tampilan fragment dari layout XML agar dapat ditampilkan oleh activity.
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProductListBinding.inflate(inflater, container, false)
        return binding.root
    }

    // Menghubungkan komponen tampilan dengan data dan tindakan setelah view fragment tersedia.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = SupabaseBarangAdapter(
            onItemClick = { item ->
                startActivity(item.detailIntent(requireContext()))
            },
            onEditClick = { showForm(it) },
            onDeleteClick = { confirmDelete(it) }
        )
        binding.rvProducts.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvProducts.adapter = adapter
        binding.scrollCategoryChips.visibility = if (arguments?.getBoolean("fixed_category") == true) View.GONE else View.VISIBLE
        binding.btnProductFilters.text = productFilters.buttonLabel()
        // Saat ditekan: menampilkan pilihan kondisi, batas harga, dan urutan; memvalidasi rentang sebelum menerapkan filter.
        binding.btnProductFilters.setOnClickListener {
            showProductFilters(layoutInflater, productFilters, allBarangList.mapNotNull { it.kondisi }) {
                productFilters = it
                binding.btnProductFilters.text = it.buttonLabel()
                applyFilters()
            }
        }

        binding.chipGroupCategory.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedCategory = when (checkedIds.firstOrNull()) {
                R.id.chipFashion -> "Fashion"
                R.id.chipBuku -> "Buku"
                R.id.chipRumah -> "Rumah"
                R.id.chipElektronik -> "Elektronik"
                R.id.chipDaurUlang -> "Daur Ulang"
                else -> ""
            }
            applyFilters()
        }

        binding.fabAddBarang.setOnClickListener {
            try {
                showForm(null)
            } catch (e: Exception) {
                Toast.makeText(
                    requireContext(),
                    "Gagal membuka form: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        // Saat ditekan: mengambil data dari Supabase dan memperbarui tampilan sesuai hasil permintaan.
        binding.btnRetryBarang.setOnClickListener { loadData() }
        loadData()
    }

    // Mengambil data dari Supabase dan memperbarui tampilan sesuai hasil permintaan.
    private fun loadData() {
        val b = _binding ?: return
        isLoading = true
        hasLoadError = false
        b.progressBarBarang.visibility = View.VISIBLE
        b.rvProducts.visibility = View.GONE
        b.layoutErrorBarang.visibility = View.GONE
        b.layoutEmptyBarang.visibility = View.GONE
        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Mengambil barang terbaru sebelum menerapkan pencarian dan filter di sisi aplikasi.
                val response = RetrofitClient.instance.getAllBarang()
                if (response.isSuccessful) {
                    allBarangList = response.body().orEmpty()
                } else {
                    showError("GET ${response.code()}: ${response.errorBody()?.string() ?: response.message()}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError("Koneksi gagal: ${e.message}")
            } finally {
                isLoading = false
                _binding?.progressBarBarang?.visibility = View.GONE
                applyFilters()
            }
        }
    }

    // Menyaring data barang yang sudah dimuat dan menampilkan hasil atau keterangan daftar kosong.
    private fun applyFilters() {
        if (_binding == null || isLoading || hasLoadError) return
        val list = allBarangList.filterBarang(initialQuery.orEmpty(), selectedCategory, productFilters)
        adapter.updateData(list)
        _binding?.let { b ->
            b.rvProducts.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
            b.layoutEmptyBarang.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    // Membuka formulir tambah atau edit barang dengan membawa barang dan kategori yang relevan.
    private fun showForm(item: Barang?) {
        if (RetrofitClient.getSession()?.accessToken.isNullOrBlank()) {
            toast("Silakan login untuk mengelola barang")
            return
        }
        parentFragmentManager.beginTransaction()
            .replace(R.id.catalog_fragment_container, ProductFormFragment.newInstance(item, selectedCategory))
            .addToBackStack(null)
            .commit()
    }

    // Meminta konfirmasi sebelum menghapus barang yang dipilih melalui API.
    private fun confirmDelete(item: Barang) {
        val currentUserId = RetrofitClient.getSession()?.user?.id
        if (currentUserId.isNullOrBlank() || item.penjualId != currentUserId) {
            toast("Hanya pemilik yang dapat menghapus barang")
            return
        }
        val id = item.id
        if (id == null) {
            toast("ID barang tidak tersedia")
            return
        }
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Barang")
            .setMessage("Hapus ${item.namaBarang}?")
            .setPositiveButton("Hapus") { _, _ ->
                // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val response = RetrofitClient.instance.deleteBarang(idFilter = "eq.$id")
                        if (response.isSuccessful) {
                            // DELETE may be 204 even when zero rows matched; reload to verify visually.
                            toast("Permintaan hapus selesai; periksa daftar")
                            loadData()
                        } else {
                            toast("Gagal hapus (${response.code()}): ${response.errorBody()?.string() ?: response.message()}")
                        }
                    } catch (e: Exception) {
                        toast("Error hapus: ${e.message}")
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // Menampilkan kegagalan operasi kepada pengguna.
    private fun showError(message: String) {
        hasLoadError = true
        val b = _binding ?: return
        b.rvProducts.visibility = View.GONE
        b.layoutEmptyBarang.visibility = View.GONE
        b.layoutErrorBarang.visibility = View.VISIBLE
        b.txtErrorBarangMessage.text = message
    }

    // Menampilkan pemberitahuan singkat melalui Toast.
    private fun toast(message: String) {
        if (isAdded) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }

    // Memulihkan pilihan tampilan setelah Android mengembalikan keadaan view.
    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        binding.chipGroupCategory.check(when (selectedCategory) {
            "Fashion" -> R.id.chipFashion
            "Buku" -> R.id.chipBuku
            "Rumah" -> R.id.chipRumah
            "Elektronik" -> R.id.chipElektronik
            "Daur Ulang" -> R.id.chipDaurUlang
            else -> R.id.chipSemua
        })
    }

    // Menyimpan pilihan layar ke Bundle agar dapat dipulihkan saat activity atau fragment dibuat ulang.
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_CATEGORY, selectedCategory)
        productFilters.save(outState)
    }

    // Melepas referensi view dan pekerjaan terkait agar fragment tidak memakai tampilan yang sudah dihancurkan.
    override fun onDestroyView() {
        binding.rvProducts.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
