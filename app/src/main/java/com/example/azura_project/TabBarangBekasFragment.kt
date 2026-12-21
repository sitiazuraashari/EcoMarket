package com.example.azura_project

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
import com.example.azura_project.databinding.DialogFormBarangBinding
import com.example.azura_project.databinding.FragmentTabBarangBekasBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class TabBarangBekasFragment : Fragment() {
    private var _binding: FragmentTabBarangBekasBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: SupabaseBarangAdapter
    private var allBarangList: List<Barang> = emptyList()
    private var initialQuery: String? = null
    private var selectedCategory = ""
    private var isLoading = false
    private var hasLoadError = false
    private var productFilters = ProductFilters()

    companion object {
        private const val ARG_QUERY = "arg_query"
        private const val ARG_CATEGORY = "arg_category"
        private const val STATE_CATEGORY = "selected_category"
        fun newInstance(query: String? = null, category: String = "", fixedCategory: Boolean = false, filters: ProductFilters = ProductFilters()): TabBarangBekasFragment {
            return TabBarangBekasFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_QUERY, query)
                    putString(ARG_CATEGORY, category)
                    putBoolean("fixed_category", fixedCategory)
                    filters.save(this)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initialQuery = arguments?.getString(ARG_QUERY)
        productFilters = restoreProductFilters(savedInstanceState ?: arguments)
        selectedCategory = savedInstanceState?.getString(STATE_CATEGORY)
            ?: arguments?.getString(ARG_CATEGORY).orEmpty()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentTabBarangBekasBinding.inflate(inflater, container, false)
        return binding.root
    }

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

        binding.btnRetryBarang.setOnClickListener { loadData() }
        loadData()
    }

    private fun loadData() {
        val b = _binding ?: return
        isLoading = true
        hasLoadError = false
        b.progressBarBarang.visibility = View.VISIBLE
        b.rvProducts.visibility = View.GONE
        b.layoutErrorBarang.visibility = View.GONE
        b.layoutEmptyBarang.visibility = View.GONE
        viewLifecycleOwner.lifecycleScope.launch {
            try {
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

    private fun applyFilters() {
        if (_binding == null || isLoading || hasLoadError) return
        val list = allBarangList.filterBarang(initialQuery.orEmpty(), selectedCategory, productFilters)
        adapter.updateData(list)
        _binding?.let { b ->
            b.rvProducts.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
            b.layoutEmptyBarang.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun showForm(item: Barang?) {
        val f = DialogFormBarangBinding.inflate(layoutInflater)
        f.txtDialogTitle.text = if (item == null) "Tambah Barang" else "Edit Barang"
        f.editNamaBarang.setText(item?.namaBarang.orEmpty())
        f.editKategori.setText(item?.kategori ?: selectedCategory)
        f.editHarga.setText(item?.harga?.toString().orEmpty())
        f.editKondisi.setText(item?.kondisi ?: "Bekas Baik")
        f.editDeskripsi.setText(item?.deskripsi.orEmpty())
        f.editStatus.setText(item?.status ?: "Tersedia")
        f.editDefects.setText(item?.catatanCacat.orEmpty())
        f.editPhotos.setText(item?.fotoUrls.orEmpty().joinToString("\n"))

        val dialog = AlertDialog.Builder(requireContext())
            .setView(f.root)
            .setPositiveButton(if (item == null) "Tambah" else "Simpan", null)
            .setNegativeButton("Batal", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nama = f.editNamaBarang.text.toString().trim()
                val harga = f.editHarga.text.toString().trim().toDoubleOrNull()
                if (nama.isBlank() || harga == null || !harga.isFinite() || harga < 0) {
                    toast("Nama dan harga valid wajib diisi")
                    return@setOnClickListener
                }
                if (item != null && item.id == null) {
                    toast("ID barang tidak tersedia")
                    return@setOnClickListener
                }
                val photos = f.editPhotos.text.toString().lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                if (photos.size > 8 || photos.any { !it.startsWith("https://") || !android.util.Patterns.WEB_URL.matcher(it).matches() }) {
                    f.editPhotos.error = "Maksimal 8 tautan HTTPS, satu per baris"
                    return@setOnClickListener
                }
                val data: MutableMap<String, Any?> = mutableMapOf(
                    "nama_barang" to nama,
                    "kategori" to f.editKategori.text.toString().trim(),
                    "harga" to harga,
                    "kondisi" to f.editKondisi.text.toString().trim(),
                    "deskripsi" to f.editDeskripsi.text.toString().trim(),
                    "status" to f.editStatus.text.toString().trim()
                )
                // Existing installations can still save basic products before the optional columns are deployed.
                if (item?.catatanCacat != null || !f.editDefects.text.isNullOrBlank()) {
                    data["catatan_cacat"] = f.editDefects.text.toString().trim()
                }
                if (item?.fotoUrls != null || photos.isNotEmpty()) data["foto_urls"] = photos
                saveData(item?.id, data, dialog)
            }
        }
        dialog.show()
    }

    private fun saveData(id: Long?, data: Map<String, Any?>, dialog: AlertDialog) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = if (id == null) {
                    RetrofitClient.instance.createBarang(barang = data)
                } else {
                    RetrofitClient.instance.updateBarang(idFilter = "eq.$id", barang = data)
                }
                if (response.isSuccessful && !response.body().isNullOrEmpty()) {
                    toast(if (id == null) "Barang ditambahkan" else "Barang diperbarui")
                    dialog.dismiss()
                    loadData()
                } else {
                    toast("Gagal simpan (${response.code()}): ${response.errorBody()?.string() ?: "Tidak ada data berubah"}")
                }
            } catch (e: Exception) {
                toast("Error simpan: ${e.message}")
            }
        }
    }

    private fun confirmDelete(item: Barang) {
        val id = item.id
        if (id == null) {
            toast("ID barang tidak tersedia")
            return
        }
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Barang")
            .setMessage("Hapus ${item.namaBarang}?")
            .setPositiveButton("Hapus") { _, _ ->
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

    private fun showError(message: String) {
        hasLoadError = true
        val b = _binding ?: return
        b.rvProducts.visibility = View.GONE
        b.layoutEmptyBarang.visibility = View.GONE
        b.layoutErrorBarang.visibility = View.VISIBLE
        b.txtErrorBarangMessage.text = message
    }

    private fun toast(message: String) {
        if (isAdded) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }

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

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_CATEGORY, selectedCategory)
        productFilters.save(outState)
    }

    override fun onDestroyView() {
        binding.rvProducts.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
